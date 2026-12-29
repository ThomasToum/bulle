#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${JSON_JAR:?Indiquer le chemin absolu du JAR org.json:json:20250517 de Maven Central}"
export CARGO_TARGET_DIR="${CARGO_TARGET_DIR:-$PWD/build/rust}"
mkdir -p build/test
dir="$PWD/build/test"
cargo build --manifest-path tinyasr/Cargo.toml --release --locked --offline --features c-api
J=$(/usr/libexec/java_home)
clang -O2 -dynamiclib -I"$J/include" -I"$J/include/darwin" -Itinyasr/include bridge.c \
 "$CARGO_TARGET_DIR/release/libtinyasr.a" -o "$dir/libbulle.dylib"
gzip -dc tinyasr/models/fr-de.tzf.gz > "$dir/fr.tzf"
gzip -dc tinyasr/models/silero_vad.onnx.gz > "$dir/silero.onnx"
say -v Thomas -o "$dir/sms.aiff" 'Bonjour, je suis dans le train. Je vais arriver dans dix minutes.'
ffmpeg -loglevel error -y -i "$dir/sms.aiff" -ar 16000 -ac 1 -f s16le "$dir/sms.pcm"
javac -encoding UTF-8 -cp "$JSON_JAR" -d "$dir" src/fr/bulle/dictee/{Engine,Rules}.java tests/*.java
java -ea -cp "$dir" fr.bulle.dictee.RulesTest
java --enable-native-access=ALL-UNNAMED -Djava.library.path="$dir" -cp "$JSON_JAR:$dir" \
 fr.bulle.dictee.Smoke "$dir/fr.tzf" "$dir/silero.onnx" "$dir/sms.pcm"
