#!/bin/bash
# SPDX-License-Identifier: GPL-3.0-or-later
set -euo pipefail
cd "$(dirname "$0")"
root=$PWD
: "${ANDROID_HOME:?SDK Android requis}"
: "${ANDROID_NDK_HOME:?NDK Android r28c requis}"
tools="$ANDROID_HOME/build-tools/35.0.0"
android="$ANDROID_HOME/platforms/android-35/android.jar"
export CARGO_TARGET_DIR="${CARGO_TARGET_DIR:-$root/build/rust}"
case "$(uname -s)" in
  Darwin) host=darwin-x86_64;;
  Linux) host=linux-x86_64;;
  *) echo 'Utiliser macOS ou Linux.'; exit 1;;
esac
bin="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/$host/bin"
mkdir -p build
out="$(mktemp -d "$root/build/apk.XXXXXXXX")"
mkdir -p "$out"/{classes,lib/arm64-v8a,assets}
cp tinyasr/models/*.gz "$out/assets/"
cp LICENSE tinyasr/LICENSE-EXCEPTION.md SILERO-LICENSE NOTICE.md "$out/assets/"
cargo build --manifest-path tinyasr/Cargo.toml --release --locked --offline --features c-api --target aarch64-linux-android
"$bin/aarch64-linux-android33-clang" -shared -fPIC -O3 -fvisibility=hidden -Wall -Wextra -Werror \
  -Itinyasr/include bridge.c "$CARGO_TARGET_DIR/aarch64-linux-android/release/libtinyasr.a" \
  -Wl,-z,defs,-z,max-page-size=16384,--exclude-libs,ALL,-soname,libbulle.so,--gc-sections \
  -lm -ldl -llog -s -o "$out/lib/arm64-v8a/libbulle.so"
"$tools/aapt2" compile --dir res -o "$out/res.zip"
"$tools/aapt2" link -I "$android" --manifest AndroidManifest.xml -A "$out/assets" -0 gz -o "$out/basic.apk" "$out/res.zip"
javac --release 11 -encoding UTF-8 -cp "$android" -d "$out/classes" src/fr/bulle/dictee/*.java
jar cf "$out/app.jar" -C "$out/classes" .
"$tools/d8" --release --min-api 33 --lib "$android" --output "$out" "$out/app.jar"
(cd "$out" && zip -q basic.apk classes.dex lib/arm64-v8a/libbulle.so)
"$tools/zipalign" -f -P 16 4 "$out/basic.apk" "$out/aligned.apk"
umask 077
if [[ ! -e build/signing.p12 ]]; then
    openssl rand -hex 32 > build/password
    keytool -genkeypair -alias bulle -dname "CN=Bulle local" -storetype PKCS12 \
       -keystore build/signing.p12 -storepass:file build/password -keyalg RSA -keysize 3072 -validity 10000
fi
"$tools/apksigner" sign --ks build/signing.p12 --ks-pass file:build/password --v4-signing-enabled false \
  --out build/Bulle.apk "$out/aligned.apk"
"$tools/apksigner" verify --verbose --print-certs build/Bulle.apk
"$tools/zipalign" -c -P 16 4 build/Bulle.apk
"$tools/aapt" dump permissions build/Bulle.apk
echo "$root/build/Bulle.apk"
