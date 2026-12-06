#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
GO_CORE_DIR="$ROOT_DIR/go-core"
OUTPUT_DIR="$ROOT_DIR/app/libs"
OUTPUT_AAR="$OUTPUT_DIR/vpncore.aar"

if ! command -v go >/dev/null 2>&1; then
  echo "Error: Go 1.24+ is required." >&2
  exit 1
fi

if ! command -v gomobile >/dev/null 2>&1; then
  echo "Installing gomobile..."
  go install golang.org/x/mobile/cmd/gomobile@latest
  gomobile init
fi

mkdir -p "$OUTPUT_DIR"
cd "$GO_CORE_DIR"
go get github.com/xtls/xray-core@latest github.com/xjasonlyu/tun2socks/v2@latest
go get -tool golang.org/x/mobile/cmd/gobind@latest
gomobile bind -v -target=android/arm64,android/arm -androidapi 24 -trimpath -ldflags="-s -w -checklinkname=0" -o "$OUTPUT_AAR" .
echo "Built: $OUTPUT_AAR"
