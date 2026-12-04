# filepath: scripts/build-rust.sh
#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

if ! command -v cargo-ndk &> /dev/null; then
    echo "Installing cargo-ndk..."
    cargo install cargo-ndk
fi

TARGETS=(aarch64-linux-android armv7-linux-androideabi)

for TARGET in "${TARGETS[@]}"; do
    echo "Building Rust library for $TARGET..."
    cargo ndk -t "$TARGET" -o ../app/src/main/jniLibs build --release
done

echo "Rust build complete. .so files are in app/src/main/jniLibs/"
