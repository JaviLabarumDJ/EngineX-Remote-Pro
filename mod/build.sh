#!/bin/sh
# Build static ARMv7 & ARM64 helpers for enginex-remote-pro and pack the Mod archive.
set -eu
DIR=$(cd -- "$(dirname -- "$0")" && pwd)
cd "$DIR/src"

go test -race ./...
mkdir -p "$DIR/bin"
CGO_ENABLED=0 GOOS=linux GOARCH=arm GOARM=7 go build -trimpath -ldflags="-s -w" -o "$DIR/bin/enginex-remoted-armv7" .
CGO_ENABLED=0 GOOS=linux GOARCH=arm64 go build -trimpath -ldflags="-s -w" -o "$DIR/bin/enginex-remoted-arm64" .
chmod +x "$DIR/bin/enginex-remoted-armv7" "$DIR/bin/enginex-remoted-arm64" "$DIR/start.sh"

mkdir -p "$DIR/../dist"
cd "$DIR"
# Pack armv7 build cleanly under EngineX's 16 MiB uncompressed archive cap (covers Gen-1 & Gen-2 armhf decks)
tar --exclude='./src' --exclude='./bin/enginex-remoted-arm64' -czf "$DIR/../dist/enginex-remote-pro-1.3.0.tar.gz" .
# Also pack arm64 build for PRIME 4 G2 / SYSTEM ONE
tar --exclude='./src' --exclude='./bin/enginex-remoted-armv7' -czf "$DIR/../dist/enginex-remote-pro-1.3.0-arm64.tar.gz" .
echo "Built mod packages in $DIR/../dist/"
