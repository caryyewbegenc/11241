package vpncore

import (
	"encoding/json"
	"fmt"
	"strings"
)

const localSocksPort = 10808

// buildXrayConfig converts tunnelConfig into a complete standalone Xray JSON configuration
// (no external geoip.dat/geosite.dat files required).
func buildXrayConfig(cfg tunnelConfig) ([]byte, error) {
	outbound, err := buildProxyOutbound(cfg.Node, cfg.AllowInsecure)
	if err != nil {
		return nil, err
	}

	rules := []map[string]any{}
	if cfg.BypassLAN {
		rules = append(rules, map[string]any{
			"type": "field",
			"ip": []string{
				"10.0.0.0/8",
				"172.16.0.0/12",
				"192.168.0.0/16",
				"127.0.0.0/8",
				"fc00::/7",
				"::1/128",
			},
			"outboundTag": "direct",
		})
	}

	config := map[string]any{
		"log": map[string]any{
			"loglevel": "warning",
		},
		"stats": map[string]any{},
		"policy": map[string]any{
			"levels": map[string]any{
				"0": map[string]any{
					"statsUserUplink":   true,
					"statsUserDownlink": true,
				},
			},
			"system": map[string]any{
				"statsOutboundUplink":   true,
				"statsOutboundDownlink": true,
			},
		},
		"inbounds": []map[string]any{
			{
				"tag":      "socks-in",
				"listen":   "127.0.0.1",
				"port":     localSocksPort,
				"protocol": "socks",
				"settings": map[string]any{
					"auth": "noauth",
					"udp":  true,
				},
				"sniffing": map[string]any{
					"enabled":      true,
					"destOverride": []string{"http", "tls", "quic"},
				},
			},
		},
		"outbounds": []map[string]any{
			outbound,
			{
				"tag":      "direct",
				"protocol": "freedom",
			},
			{
				"tag":      "block",
				"protocol": "blackhole",
			},
		},
		"routing": map[string]any{
			"domainStrategy": "AsIs",
			"rules":          rules,
		},
	}

	return json.Marshal(config)
}

func buildProxyOutbound(node serverNode, allowInsecure bool) (map[string]any, error) {
	proto := strings.ToLower(strings.TrimSpace(node.Protocol))
	switch proto {
	case "vless", "happ":
		user := map[string]any{
			"id":         node.UUID,
			"encryption": firstNonEmpty(node.Encryption, "none"),
		}
		if node.Flow != "" {
			user["flow"] = node.Flow
		}
		return map[string]any{
			"tag":      "proxy",
			"protocol": "vless",
			"settings": map[string]any{
				"vnext": []map[string]any{
					{
						"address": node.Host,
						"port":    node.Port,
						"users":   []map[string]any{user},
					},
				},
			},
			"streamSettings": buildStreamSettings(node, allowInsecure),
		}, nil

	case "vmess":
		return map[string]any{
			"tag":      "proxy",
			"protocol": "vmess",
			"settings": map[string]any{
				"vnext": []map[string]any{
					{
						"address": node.Host,
						"port":    node.Port,
						"users": []map[string]any{
							{
								"id":       node.UUID,
								"alterId":  0,
								"security": firstNonEmpty(node.Encryption, "auto"),
							},
						},
					},
				},
			},
			"streamSettings": buildStreamSettings(node, allowInsecure),
		}, nil

	case "trojan":
		return map[string]any{
			"tag":      "proxy",
			"protocol": "trojan",
			"settings": map[string]any{
				"servers": []map[string]any{
					{
						"address":  node.Host,
						"port":     node.Port,
						"password": node.UUID,
					},
				},
			},
			"streamSettings": buildStreamSettings(node, allowInsecure),
		}, nil

	case "shadowsocks":
		method := node.Security
		password := node.UUID
		if idx := strings.Index(node.UUID, ":"); idx != -1 {
			if method == "" {
				method = node.UUID[:idx]
			}
			password = node.UUID[idx+1:]
		}
		return map[string]any{
			"tag":      "proxy",
			"protocol": "shadowsocks",
			"settings": map[string]any{
				"servers": []map[string]any{
					{
						"address":  node.Host,
						"port":     node.Port,
						"method":   firstNonEmpty(method, "aes-256-gcm"),
						"password": password,
					},
				},
			},
		}, nil

	case "hysteria2", "hy2":
		alpn := splitCSV(node.ALPN)
		if len(alpn) == 0 {
			alpn = []string{"h3"}
		}
		return map[string]any{
			"tag":      "proxy",
			"protocol": "hysteria",
			"settings": map[string]any{
				"version": 2,
				"address": node.Host,
				"port":    node.Port,
			},
			"streamSettings": map[string]any{
				"network":  "hysteria",
				"security": "tls",
				"tlsSettings": map[string]any{
					"serverName":    firstNonEmpty(node.SNI, node.Host),
					"alpn":          alpn,
					"allowInsecure": allowInsecure,
				},
				"hysteriaSettings": map[string]any{
					"version": 2,
					"auth":    node.UUID,
				},
			},
		}, nil

	default:
		return nil, fmt.Errorf("unsupported proxy protocol: %s", node.Protocol)
	}
}

func buildStreamSettings(node serverNode, allowInsecure bool) map[string]any {
	network := strings.ToLower(firstNonEmpty(node.Network, "tcp"))
	security := strings.ToLower(firstNonEmpty(node.Security, "none"))
	stream := map[string]any{
		"network":  network,
		"security": security,
	}

	switch security {
	case "tls":
		tlsCfg := map[string]any{
			"serverName":    firstNonEmpty(node.SNI, node.Host),
			"allowInsecure": allowInsecure,
		}
		if alpn := splitCSV(node.ALPN); len(alpn) > 0 {
			tlsCfg["alpn"] = alpn
		}
		if node.Fingerprint != "" {
			tlsCfg["fingerprint"] = node.Fingerprint
		}
		stream["tlsSettings"] = tlsCfg

	case "reality":
		stream["realitySettings"] = map[string]any{
			"serverName":  firstNonEmpty(node.SNI, node.Host),
			"fingerprint": firstNonEmpty(node.Fingerprint, "chrome"),
			"publicKey":   node.PublicKey,
			"shortId":     node.ShortID,
			"spiderX":     node.SpiderX,
		}
	}

	hostHeader := firstNonEmpty(node.HeaderHost, node.SNI, node.Host)
	path := firstNonEmpty(node.Path, "/")

	switch network {
	case "ws":
		wsCfg := map[string]any{
			"path": path,
		}
		if hostHeader != "" {
			wsCfg["headers"] = map[string]string{"Host": hostHeader}
		}
		stream["wsSettings"] = wsCfg

	case "httpupgrade":
		stream["httpupgradeSettings"] = map[string]any{
			"path": path,
			"host": hostHeader,
		}

	case "xhttp", "splithttp":
		stream["xhttpSettings"] = map[string]any{
			"path": path,
			"host": hostHeader,
		}

	case "grpc":
		stream["grpcSettings"] = map[string]any{
			"serviceName": strings.TrimPrefix(node.Path, "/"),
		}
	}

	return stream
}

func splitCSV(raw string) []string {
	if strings.TrimSpace(raw) == "" {
		return nil
	}
	parts := strings.Split(raw, ",")
	var out []string
	for _, p := range parts {
		if trimmed := strings.TrimSpace(p); trimmed != "" {
			out = append(out, trimmed)
		}
	}
	return out
}
