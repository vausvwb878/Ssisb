#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
RUST_DIR="$ROOT_DIR/rust-engine"
JNI_LIBS_DIR="$ROOT_DIR/app/src/main/jniLibs"

if ! command -v cargo >/dev/null 2>&1; then
  echo "Error: cargo not found. Install Rust toolchain via https://rustup.rs" >&2
  exit 1
fi

if [[ -z "${ANDROID_NDK_HOME:-}" ]]; then
  echo "Error: ANDROID_NDK_HOME is not set." >&2
  echo "Set it to your Android NDK path, e.g.: export ANDROID_NDK_HOME=/path/to/ndk" >&2
  exit 1
fi

HOST_TAG="linux-x86_64"
TOOLCHAIN_BIN="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/$HOST_TAG/bin"
export PATH="$TOOLCHAIN_BIN:$PATH"

echo "Adding Rust targets..."
rustup target add aarch64-linux-android armv7-linux-androideabi

echo "Building libcf_tunnel_engine.so for arm64-v8a..."
(cd "$RUST_DIR" && cargo build --release --target aarch64-linux-android)
mkdir -p "$JNI_LIBS_DIR/arm64-v8a"
cp "$RUST_DIR/target/aarch64-linux-android/release/libcf_tunnel_engine.so" "$JNI_LIBS_DIR/arm64-v8a/"

echo "Building libcf_tunnel_engine.so for armeabi-v7a..."
(cd "$RUST_DIR" && cargo build --release --target armv7-linux-androideabi)
mkdir -p "$JNI_LIBS_DIR/armeabi-v7a"
cp "$RUST_DIR/target/armv7-linux-androideabi/release/libcf_tunnel_engine.so" "$JNI_LIBS_DIR/armeabi-v7a/"

echo "Native libraries installed into $JNI_LIBS_DIR"
ls -la "$JNI_LIBS_DIR"/*
