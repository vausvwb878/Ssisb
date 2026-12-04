#!/usr/bin/env bash
set -euo pipefail

RAW_DIR="app/src/main/res/raw"
mkdir -p "$RAW_DIR"

echo "Downloading Space Grotesk..."
wget -q -O "$RAW_DIR/space_grotesk_variable.ttf" \
    "https://github.com/google/fonts/raw/main/ofl/spacegrotesk/SpaceGrotesk%5Bwght%5D.ttf"

echo "Downloading Plus Jakarta Sans..."
wget -q -O "$RAW_DIR/plus_jakarta_sans_variable.ttf" \
    "https://github.com/google/fonts/raw/main/ofl/plusjakartasans/PlusJakartaSans%5Bwght%5D.ttf"

echo "Downloading JetBrains Mono..."
wget -q -O "$RAW_DIR/jetbrains_mono_regular.ttf" \
    "https://github.com/JetBrains/JetBrainsMono/raw/master/fonts/ttf/JetBrainsMono-Regular.ttf"
wget -q -O "$RAW_DIR/jetbrains_mono_medium.ttf" \
    "https://github.com/JetBrains/JetBrainsMono/raw/master/fonts/ttf/JetBrainsMono-Medium.ttf"
wget -q -O "$RAW_DIR/jetbrains_mono_semibold.ttf" \
    "https://github.com/JetBrains/JetBrainsMono/raw/master/fonts/ttf/JetBrainsMono-SemiBold.ttf"

echo "Fonts downloaded to $RAW_DIR"
echo "Note: For production, extract static weights from variable fonts using fonttools"
