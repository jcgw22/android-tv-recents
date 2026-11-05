#!/bin/bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Downloads the build tools into .tools/ and verifies each one against a pinned checksum.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TOOLS="$ROOT/.tools"
CENTRAL=https://repo1.maven.org/maven2
mkdir -p "$TOOLS"

sha256() {
    if command -v sha256sum >/dev/null; then sha256sum "$1"; else shasum -a 256 "$1"; fi | cut -d' ' -f1
}

fetch() {
    local name="$1" url="$2" expected="$3"
    if [ ! -f "$TOOLS/$name" ] || [ "$(sha256 "$TOOLS/$name")" != "$expected" ]; then
        curl -fsSL --retry 3 -o "$TOOLS/$name" "$url"
    fi
    local actual
    actual="$(sha256 "$TOOLS/$name")"
    if [ "$actual" != "$expected" ]; then
        rm -f "$TOOLS/$name"
        echo "Checksum mismatch for $name: got $actual" >&2
        exit 1
    fi
}

fetch android-all.jar \
    "$CENTRAL/org/robolectric/android-all/14-robolectric-10818077/android-all-14-robolectric-10818077.jar" \
    6be2218c6a53fe3c57bc22ebdc723edcb7270a8a6f187545708aa5c0ed813977
fetch dalvik-dx.jar \
    "$CENTRAL/com/jakewharton/android/repackaged/dalvik-dx/16.0.1/dalvik-dx-16.0.1.jar" \
    1e4b645628e3bdb097b5331d669e177ef235a551582a8c646dbe36865e541907
fetch apksig.jar \
    "$CENTRAL/com/android/tools/build/apksig/2.3.0/apksig-2.3.0.jar" \
    9637078c0016244e4be0941836295365a7e2e5b164c59cb7885783c40460bfee
fetch apktool.jar \
    https://github.com/iBotPeaches/Apktool/releases/download/v3.0.3/apktool_3.0.3.jar \
    dbf930b076c6b9be08d57c449cacefc3bdd6b71ebd59b3066fc0e1f5b14f9423

case "$(uname -s)" in
    Darwin) PREBUILT=prebuilt/macosx/aapt2 ;;
    Linux) PREBUILT=prebuilt/linux/aapt2 ;;
    *) echo "Unsupported OS" >&2; exit 1 ;;
esac
unzip -oqj "$TOOLS/apktool.jar" "$PREBUILT" -d "$TOOLS"
chmod +x "$TOOLS/aapt2"
