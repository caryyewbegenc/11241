$ErrorActionPreference = "Stop"

$RootDir = Split-Path -Parent $PSScriptRoot
$GoCoreDir = Join-Path $RootDir "go-core"
$OutputDir = Join-Path $RootDir "app\libs"
$OutputAar = Join-Path $OutputDir "vpncore.aar"

if (-not (Get-Command go -ErrorAction SilentlyContinue)) {
    Write-Error "Go is not installed or not in PATH. Install Go 1.24+ first."
}

if (-not (Get-Command gomobile -ErrorAction SilentlyContinue)) {
    Write-Host "Installing gomobile..." -ForegroundColor Cyan
    go install golang.org/x/mobile/cmd/gomobile@latest
    gomobile init
}

New-Item -ItemType Directory -Force -Path $OutputDir | Out-Null

Push-Location $GoCoreDir
try {
    Write-Host "Resolving xray-core, tun2socks, and gobind..." -ForegroundColor Cyan
    go get github.com/xtls/xray-core@latest github.com/xjasonlyu/tun2socks/v2@latest
    go get -tool golang.org/x/mobile/cmd/gobind@latest
    Write-Host "Building vpncore.aar for Android (arm64, arm)..." -ForegroundColor Cyan
    gomobile bind -v -target=android/arm64,android/arm -androidapi 24 -trimpath -ldflags="-s -w -checklinkname=0" -o $OutputAar .
    Write-Host "Successfully built: $OutputAar" -ForegroundColor Green
}
finally {
    Pop-Location
}
