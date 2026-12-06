package vpncore

import (
	"context"
	"encoding/json"
	"errors"
	"fmt"
	"sync"
	"sync/atomic"
	"syscall"
	"time"

	"github.com/xjasonlyu/tun2socks/v2/engine"
	"github.com/xtls/xray-core/core"
	"github.com/xtls/xray-core/features/stats"
	_ "github.com/xtls/xray-core/main/distro/all"
	"github.com/xtls/xray-core/transport/internet"
)

type tunnelState struct {
	mu          sync.Mutex
	running     atomic.Bool
	cancel      context.CancelFunc
	wg          sync.WaitGroup
	xrayInst    *core.Instance
	statsMgr    stats.Manager
	protector   SocketProtector
	logger      LogHandler
	startTime   time.Time
	txBytes     atomic.Int64
	rxBytes     atomic.Int64
	txSpeed     atomic.Int64
	rxSpeed     atomic.Int64
	activeConns atomic.Int32
}

var (
	tunnel          = &tunnelState{}
	dialerCtrlOnce  sync.Once
	protectorHolder atomic.Value // stores SocketProtector wrapper
)

type protectorBox struct {
	p SocketProtector
}

func registerGlobalDialerController() {
	dialerCtrlOnce.Do(func() {
		_ = internet.RegisterDialerController(func(network, address string, c syscall.RawConn) error {
			val := protectorHolder.Load()
			box, ok := val.(protectorBox)
			if !ok || box.p == nil {
				return nil
			}
			var protectErr error
			ctrlErr := c.Control(func(fd uintptr) {
				if !box.p.Protect(int32(fd)) {
					protectErr = fmt.Errorf("VpnService.protect(%d) returned false", fd)
				}
			})
			if ctrlErr != nil {
				return ctrlErr
			}
			return protectErr
		})
	})
}

// StartTunnel launches Xray-core + tun2socks/v2 over the detached Android VpnService TUN fd.
// Note: Go takes ownership of tunFd (via tun2socks fd://) and closes it on StopTunnel().
func StartTunnel(tunFd int32, configJSON string, protector SocketProtector, logger LogHandler) error {
	tunnel.mu.Lock()
	defer tunnel.mu.Unlock()

	if tunnel.running.Load() {
		stopLocked()
	}

	if tunFd < 0 {
		return errors.New("invalid TUN file descriptor")
	}

	var cfg tunnelConfig
	if err := json.Unmarshal([]byte(configJSON), &cfg); err != nil {
		return fmt.Errorf("invalid tunnel config: %w", err)
	}
	if cfg.MTU <= 0 {
		cfg.MTU = 1500
	}

	tunnel.protector = protector
	tunnel.logger = logger
	protectorHolder.Store(protectorBox{p: protector})
	registerGlobalDialerController()

	xrayBytes, err := buildXrayConfig(cfg)
	if err != nil {
		return fmt.Errorf("failed to build proxy config: %w", err)
	}

	logMsg("INFO", fmt.Sprintf("Starting Xray core -> %s (%s %s:%d)",
		cfg.Node.Name, cfg.Node.Protocol, cfg.Node.Host, cfg.Node.Port))

	inst, err := core.StartInstance("json", xrayBytes)
	if err != nil {
		return fmt.Errorf("xray start failed: %w", err)
	}

	var mgr stats.Manager
	if feat := inst.GetFeature(stats.ManagerType()); feat != nil {
		if m, ok := feat.(stats.Manager); ok {
			mgr = m
		}
	}

	key := &engine.Key{
		Device:     fmt.Sprintf("fd://%d", tunFd),
		Proxy:      fmt.Sprintf("socks5://127.0.0.1:%d", localSocksPort),
		MTU:        int(cfg.MTU),
		LogLevel:   "warn",
		UDPTimeout: 60 * time.Second,
	}
	engine.Insert(key)
	engine.Start()

	ctx, cancel := context.WithCancel(context.Background())
	tunnel.xrayInst = inst
	tunnel.statsMgr = mgr
	tunnel.cancel = cancel
	tunnel.startTime = time.Now()
	tunnel.txBytes.Store(0)
	tunnel.rxBytes.Store(0)
	tunnel.txSpeed.Store(0)
	tunnel.rxSpeed.Store(0)
	tunnel.activeConns.Store(0)
	tunnel.running.Store(true)

	tunnel.wg.Add(1)
	go runStatsSampler(ctx)

	logMsg("INFO", "Go Xray + tun2socks engine active (TCP/UDP/DNS)")
	return nil
}

// StopTunnel tears down tun2socks and Xray-core cleanly without deadlocking.
func StopTunnel() error {
	tunnel.mu.Lock()
	defer tunnel.mu.Unlock()
	stopLocked()
	return nil
}

// IsRunning reports whether the Go tunnel engine is currently active.
func IsRunning() bool {
	return tunnel.running.Load()
}

// GetTrafficStats returns real-time Xray outbound upload/download bytes and speeds.
func GetTrafficStats() *TrafficStats {
	var uptime int64
	if tunnel.running.Load() && !tunnel.startTime.IsZero() {
		uptime = int64(time.Since(tunnel.startTime).Seconds())
	}
	return &TrafficStats{
		TxBytes:     tunnel.txBytes.Load(),
		RxBytes:     tunnel.rxBytes.Load(),
		TxSpeed:     tunnel.txSpeed.Load(),
		RxSpeed:     tunnel.rxSpeed.Load(),
		ActiveConns: tunnel.activeConns.Load(),
		UptimeSec:   uptime,
	}
}

func stopLocked() {
	if !tunnel.running.Load() && tunnel.xrayInst == nil {
		return
	}
	logMsg("INFO", "Stopping Go tunnel engine...")
	tunnel.running.Store(false)

	if tunnel.cancel != nil {
		tunnel.cancel()
		tunnel.cancel = nil
	}

	func() {
		defer func() { _ = recover() }()
		engine.Stop()
	}()

	if tunnel.xrayInst != nil {
		_ = tunnel.xrayInst.Close()
		tunnel.xrayInst = nil
	}
	tunnel.statsMgr = nil
	tunnel.wg.Wait()

	tunnel.txSpeed.Store(0)
	tunnel.rxSpeed.Store(0)
	tunnel.activeConns.Store(0)
	logMsg("INFO", "Go tunnel engine stopped.")
}

func runStatsSampler(ctx context.Context) {
	defer tunnel.wg.Done()
	ticker := time.NewTicker(1 * time.Second)
	defer ticker.Stop()

	var prevTx, prevRx int64
	for {
		select {
		case <-ctx.Done():
			return
		case <-ticker.C:
			curTx, curRx := readXrayTrafficCounters()
			tunnel.txBytes.Store(curTx)
			tunnel.rxBytes.Store(curRx)
			if curTx >= prevTx {
				tunnel.txSpeed.Store(curTx - prevTx)
			}
			if curRx >= prevRx {
				tunnel.rxSpeed.Store(curRx - prevRx)
			}
			prevTx = curTx
			prevRx = curRx
		}
	}
}

func readXrayTrafficCounters() (int64, int64) {
	mgr := tunnel.statsMgr
	if mgr == nil {
		return 0, 0
	}
	var up, down int64
	for _, tag := range []string{"proxy", "direct"} {
		if c := mgr.GetCounter("outbound>>>" + tag + ">>>traffic>>>uplink"); c != nil {
			up += c.Value()
		}
		if c := mgr.GetCounter("outbound>>>" + tag + ">>>traffic>>>downlink"); c != nil {
			down += c.Value()
		}
	}
	return up, down
}

func logMsg(level string, message string) {
	if tunnel.logger != nil {
		tunnel.logger.OnLog(level, message)
	}
}
