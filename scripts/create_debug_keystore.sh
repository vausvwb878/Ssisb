#!/usr/bin/env bash
set -euo pipefail

KEYSTORE_PATH="debug.keystore"
if [ ! -f "$KEYSTORE_PATH" ]; then
    echo "Creating debug keystore..."
    keytool -genkeypair \
        -alias androiddebugkey \
        -keypass android \
        -keystore "$KEYSTORE_PATH" \
        -storepass android \
        -dname "CN=Android Debug,O=Android,C=US" \
        -keyalg RSA \
        -keysize 2048 \
        -validity 10000
    echo "Debug keystore created at $KEYSTORE_PATH"
else
    echo "Debug keystore already exists at $KEYSTORE_PATH"
fi
