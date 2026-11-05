#!/bin/bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Builds out/tvrecents-<version>.zip. See README.md for the requirements.
#
# Release builds set SIGNING_KEYSTORE and SIGNING_PASSWORD. Without them, a throwaway
# development key is generated in keys/.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
TOOLS="$ROOT/.tools"
OUT="$ROOT/out"
[ -d /opt/homebrew/opt/openjdk@17/bin ] && export PATH="/opt/homebrew/opt/openjdk@17/bin:$PATH"

"$ROOT/tools/fetch-deps.sh"

prop() { sed -n "s/^$1=//p" "$ROOT/module/module.prop"; }
VERSION="$(prop version)"
VERSION_CODE="$(prop versionCode)"
AAPT2="$TOOLS/aapt2"
FRAMEWORK="$TOOLS/android-all.jar"
VERSION_ARGS=(--version-code "$VERSION_CODE" --version-name "$VERSION")

rm -rf "$OUT"
mkdir -p "$OUT"/{app/gen,app/classes,sign}

if [ -z "${SIGNING_KEYSTORE:-}" ]; then
    export SIGNING_KEYSTORE="$ROOT/keys/dev.p12" SIGNING_PASSWORD=development
    if [ ! -f "$SIGNING_KEYSTORE" ]; then
        mkdir -p "$ROOT/keys"
        keytool -genkeypair -alias tvrecents -keyalg RSA -keysize 2048 -validity 10000 \
            -storetype PKCS12 -keystore "$SIGNING_KEYSTORE" -storepass "$SIGNING_PASSWORD" \
            -dname "CN=TV Recents development" 2>/dev/null
    fi
    echo "Signing with the development key"
fi

# apksig 2.3.0 uses JDK internals that are closed by default.
JAVA_EXPORTS=(--add-exports java.base/sun.security.x509=ALL-UNNAMED
    --add-exports java.base/sun.security.pkcs=ALL-UNNAMED
    --add-exports java.base/sun.security.util=ALL-UNNAMED)
javac -nowarn -cp "$TOOLS/apksig.jar" -d "$OUT/sign" "$ROOT/tools/Sign.java"
sign() {
    java "${JAVA_EXPORTS[@]}" -cp "$OUT/sign:$TOOLS/apksig.jar" Sign "$SIGNING_KEYSTORE" "$1" "$2"
}

# App
"$AAPT2" compile --dir "$ROOT/app/res" -o "$OUT/app/res.zip"
"$AAPT2" link -o "$OUT/app/unsigned.apk" -I "$FRAMEWORK" \
    --manifest "$ROOT/app/AndroidManifest.xml" --min-sdk-version 34 --target-sdk-version 34 \
    "${VERSION_ARGS[@]}" --java "$OUT/app/gen" --auto-add-overlay "$OUT/app/res.zip"
find "$ROOT/app/src" "$OUT/app/gen" -name '*.java' > "$OUT/app/sources.txt"
javac -nowarn --release 8 -Xlint:none -cp "$FRAMEWORK" -d "$OUT/app/classes" "@$OUT/app/sources.txt"
java -cp "$TOOLS/dalvik-dx.jar" com.android.dx.command.Main --dex --min-sdk-version=26 \
    --output="$OUT/app/classes.dex" "$OUT/app/classes"
(cd "$OUT/app" && zip -q -0 unsigned.apk classes.dex)
sign "$OUT/app/unsigned.apk" "$OUT/TvRecents.apk"

# Framework overlays
build_overlay() {
    local dir="$1" apk="$2"
    mkdir -p "$OUT/$dir"
    "$AAPT2" compile --dir "$ROOT/$dir/res" -o "$OUT/$dir/res.zip"
    "$AAPT2" link -o "$OUT/$dir/unsigned.apk" -I "$FRAMEWORK" \
        --manifest "$ROOT/$dir/AndroidManifest.xml" --min-sdk-version 34 --target-sdk-version 34 \
        "${VERSION_ARGS[@]}" --no-resource-removal "$OUT/$dir/res.zip"
    sign "$OUT/$dir/unsigned.apk" "$OUT/$apk"
}
build_overlay overlay TvRecentsFrameworkOverlay.apk
build_overlay guide-overlay TvRecentsGuideOverlay.apk

# Magisk module
cp -R "$ROOT/module" "$OUT/module"
mkdir -p "$OUT/module/system/priv-app/TvRecents" "$OUT/module/system/product/overlay"
cp "$OUT/TvRecents.apk" "$OUT/module/system/priv-app/TvRecents/TvRecents.apk"
cp "$OUT/TvRecentsFrameworkOverlay.apk" "$OUT/TvRecentsGuideOverlay.apk" \
    "$OUT/module/system/product/overlay/"
cp "$ROOT/LICENSE" "$ROOT/NOTICE" "$OUT/module/"
ZIP="$OUT/tvrecents-$VERSION.zip"
(cd "$OUT/module" && zip -q -r -X "$ZIP" . -x '.DS_Store' '*/.DS_Store')
ls -la "$ZIP"
