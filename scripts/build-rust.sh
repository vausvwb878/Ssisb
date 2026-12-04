#!/usr/bin/env bash
set -euo pipefail

echo "Building Rust native libraries for Android..."

cargo ndk -t arm64-v8a -t armeabi-v7a build --release

ANDROID_LIB_DIR="app/src/main/jniLibs"
rm -rf "$ANDROID_LIB_DIR"
mkdir -p "$ANDROID_LIB_DIR/arm64-v8a"
mkdir -p "$ANDROID_LIB_DIR/armeabi-v7a"

cp "target/aarch64-linux-android/release/libonemusic_rust.so" "$ANDROID_LIB_DIR/arm64-v8a/"
cp "target/armv7-linux-androideabi/release/libonemusic_rust.so" "$ANDROID_LIB_DIR/armeabi-v7a/"

echo "Native libraries copied to $ANDROID_LIB_DIR"
