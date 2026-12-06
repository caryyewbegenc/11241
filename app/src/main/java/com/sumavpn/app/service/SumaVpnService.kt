package com.sumavpn.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.IpPrefix
import android.net.TrafficStats
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.Process
import androidx.core.app.NotificationCompat
import com.sumavpn.app.MainActivity
import com.sumavpn.app.R
import com.sumavpn.app.core.GoCoreBridge
import com.sumavpn.app.data.VpnRepository
import com.sumavpn.app.data.model.ServerNode
import com.sumavpn.app.data.model.TrafficSnapshot
import com.sumavpn.app.data.model.TunnelConfig
import com.sumavpn.app.data.model.VpnStatus
import com.sumavpn.app.util.Formatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.InetAddress

class SumaVpnService : VpnService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lifecycleMutex = Mutex()
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

    @Volatile
    private var tunInterface: ParcelFileDescriptor? = null

    @Volatile
    private var connectJob: Job? = null

    @Volatile
    private var statsJob: Job? = null

    @Volatile
    private var activeNode: ServerNode? = null

    @Volatile
    private var isStopping: Boolean = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DISCONNECT -> {
                stopVpnTunnelAsync()
                return START_NOT_STICKY
            }

            ACTION_CONNECT -> {
                val nodeJson = intent.getStringExtra(EXTRA_NODE_JSON)
                val node = nodeJson?.let {
                    runCatching { json.decodeFromString<ServerNode>(it) }.getOrNull()
                }
                if (node == null) {
                    VpnStateHolder.setStatus(VpnStatus.ERROR, errorMessage = getString(R.string.error_no_server))
                    stopSelf()
                    return START_NOT_STICKY
                }
                startVpnTunnel(node)
                return START_REDELIVER_INTENT
            }

            else -> return START_NOT_STICKY
        }
    }

    private fun startVpnTunnel(node: ServerNode) {
        isStopping = false
        connectJob?.cancel()
        activeNode = node

        VpnStateHolder.setStatus(
            status = VpnStatus.CONNECTING,
            node = node,
            errorMessage = null,
            isGoCoreActive = GoCoreBridge.isNativeGoCoreLoaded
        )
        VpnStateHolder.appendLog("INFO", "Preparing TUN interface for ${node.name} (${node.protocol})")

        promoteToForeground(
            title = getString(R.string.notification_connecting_title, node.name),
            body = getString(R.string.notification_connecting_body)
        )

        connectJob = serviceScope.launch {
            lifecycleMutex.withLock {
                if (isStopping) return@withLock
                tearDownLocked()

                val settings = VpnRepository(applicationContext).settingsFlow.first()

                val builder = Builder()
                    .setSession("Suma VPN - ${node.name}")
                    .setMtu(settings.mtu.coerceIn(1280, 1500))
                    .addAddress("10.0.0.2", 30)
                    .addDnsServer(settings.dnsServer)
                    .addDnsServer(settings.fallbackDns)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    builder.setMetered(false)
                }

                runCatching { builder.addDisallowedApplication(packageName) }

                builder.addRoute("0.0.0.0", 0)
                if (settings.bypassLan && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val privateCidrs = listOf(
                        "10.0.0.0" to 8,
                        "172.16.0.0" to 12,
                        "192.168.0.0" to 16,
                        "127.0.0.0" to 8
                    )
                    privateCidrs.forEach { (addr, prefix) ->
                        runCatching {
                            builder.excludeRoute(IpPrefix(InetAddress.getByName(addr), prefix))
                        }
                    }
                }

                if (settings.enableIpv6) {
                    builder.addAddress("fd00::2", 126)
                    builder.addRoute("::", 0)
                }

                val pfd = runCatching { builder.establish() }.getOrNull()
                if (pfd == null) {
                    VpnStateHolder.appendLog("ERROR", "Failed to establish VpnService TUN interface")
                    VpnStateHolder.setStatus(
                        status = VpnStatus.ERROR,
                        node = node,
                        errorMessage = getString(R.string.error_tun_failed)
                    )
                    withContext(Dispatchers.Main) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                    return@withLock
                }

                val configJson = json.encodeToString(
                    TunnelConfig(
                        node = node,
                        dns = settings.dnsServer,
                        fallbackDns = settings.fallbackDns,
                        mtu = settings.mtu,
                        bypassLan = settings.bypassLan,
                        enableIpv6 = settings.enableIpv6,
                        allowInsecure = settings.allowInsecure
                    )
                )

                // Hand off detached FD exclusively to Go when vpncore.aar is loaded so Android fdsan never double-closes.
                val nativeLoaded = GoCoreBridge.isNativeGoCoreLoaded
                val passedFd = if (nativeLoaded) {
                    tunInterface = null
                    pfd.detachFd()
                } else {
                    tunInterface = pfd
                    pfd.fd
                }

                val startResult = GoCoreBridge.startTunnel(
                    tunFd = passedFd,
                    configJson = configJson,
                    protector = { fd -> protect(fd) },
                    logger = { level, msg -> VpnStateHolder.appendLog(level, msg) }
                )

                if (startResult.isFailure) {
                    val err = startResult.exceptionOrNull()?.localizedMessage ?: "Go core start failed"
                    VpnStateHolder.appendLog("ERROR", err)
                    if (nativeLoaded) {
                        runCatching { ParcelFileDescriptor.adoptFd(passedFd).close() }
                    } else {
                        runCatching { tunInterface?.close() }
                        tunInterface = null
                    }
                    VpnStateHolder.setStatus(VpnStatus.ERROR, node = node, errorMessage = err)
                    withContext(Dispatchers.Main) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                    return@withLock
                }

                VpnStateHolder.setStatus(
                    status = VpnStatus.CONNECTED,
                    node = node,
                    errorMessage = null,
                    isGoCoreActive = nativeLoaded
                )
                startStatsLoop(node)
            }
        }
    }

    private fun startStatsLoop(node: ServerNode) {
        statsJob?.cancel()
        val connectedAt = System.currentTimeMillis()
        val uid = Process.myUid()
        val baseUidRx = TrafficStats.getUidRxBytes(uid).coerceAtLeast(0L)
        val baseUidTx = TrafficStats.getUidTxBytes(uid).coerceAtLeast(0L)
        var prevUidRx = baseUidRx
        var prevUidTx = baseUidTx

        statsJob = serviceScope.launch {
            while (isActive && !isStopping) {
                val goStats = GoCoreBridge.getTrafficStats()
                val curUidRx = TrafficStats.getUidRxBytes(uid).coerceAtLeast(baseUidRx)
                val curUidTx = TrafficStats.getUidTxBytes(uid).coerceAtLeast(baseUidTx)

                val snapshot = if (goStats != null && (goStats.rxBytes > 0L || goStats.txBytes > 0L)) {
                    goStats
                } else {
                    TrafficSnapshot(
                        txBytes = (curUidTx - baseUidTx).coerceAtLeast(0L),
                        rxBytes = (curUidRx - baseUidRx).coerceAtLeast(0L),
                        txSpeed = (curUidTx - prevUidTx).coerceAtLeast(0L),
                        rxSpeed = (curUidRx - prevUidRx).coerceAtLeast(0L),
                        uptimeSec = (System.currentTimeMillis() - connectedAt) / 1000L
                    )
                }
                prevUidRx = curUidRx
                prevUidTx = curUidTx

                VpnStateHolder.updateStats(snapshot)

                runCatching {
                    val notificationManager = getSystemService(NotificationManager::class.java)
                    val title = getString(R.string.notification_connected_title, node.name)
                    val body = "↓ ${Formatters.formatSpeed(snapshot.rxSpeed)}  •  ↑ ${Formatters.formatSpeed(snapshot.txSpeed)}  •  ${Formatters.formatDuration(snapshot.uptimeSec)}"
                    notificationManager.notify(NOTIFICATION_ID, buildNotification(title, body))
                }

                delay(1000L)
            }
        }
    }

    private fun stopVpnTunnelAsync() {
        if (isStopping) return
        isStopping = true
        connectJob?.cancel()
        statsJob?.cancel()
        VpnStateHolder.setStatus(VpnStatus.DISCONNECTING, activeNode)

        serviceScope.launch {
            lifecycleMutex.withLock {
                tearDownLocked()
            }
            VpnStateHolder.resetDisconnected()
            withContext(Dispatchers.Main) {
                runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
                stopSelf()
            }
        }
    }

    private fun tearDownLocked() {
        statsJob?.cancel()
        statsJob = null
        runCatching { GoCoreBridge.stopTunnel() }
        runCatching { tunInterface?.close() }
        tunInterface = null
    }

    override fun onRevoke() {
        VpnStateHolder.appendLog("WARN", "VPN permission revoked by system")
        stopVpnTunnelAsync()
        super.onRevoke()
    }

    override fun onDestroy() {
        isStopping = true
        connectJob?.cancel()
        statsJob?.cancel()
        val pfdToClose = tunInterface
        tunInterface = null

        // Run native Go stop off the main thread to avoid blocking or fdsan races.
        Thread {
            runCatching { GoCoreBridge.stopTunnel() }
            runCatching { pfdToClose?.close() }
        }.start()

        if (VpnStateHolder.state.value.status != VpnStatus.ERROR &&
            VpnStateHolder.state.value.status != VpnStatus.DISCONNECTED
        ) {
            VpnStateHolder.resetDisconnected()
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun promoteToForeground(title: String, body: String) {
        val notification = buildNotification(title, body)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(title: String, body: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val disconnectIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, SumaVpnService::class.java).apply { action = ACTION_DISCONNECT },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_vpn_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, getString(R.string.action_disconnect), disconnectIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    companion object {
        const val ACTION_CONNECT = "com.sumavpn.app.action.CONNECT"
        const val ACTION_DISCONNECT = "com.sumavpn.app.action.DISCONNECT"
        const val EXTRA_NODE_JSON = "extra_node_json"
        private const val CHANNEL_ID = "sumavpn_tunnel_channel"
        private const val NOTIFICATION_ID = 4201
    }
}
