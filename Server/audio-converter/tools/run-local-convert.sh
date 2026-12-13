#!/usr/bin/env bash
# Usage: tools/run-local-convert.sh song.wav 8D song-8d.wav
# Compiles the dependency-free audio engine (everything except the FFmpeg and ONNX classes) and runs it.
set -euo pipefail
cd "$(dirname "$0")/.."
OUT=target/local-convert
mkdir -p "$OUT"
# only the plain-Java audio engine: no Spring, no JavaCV, no ONNX
find src/main/java \( -path '*/audio/*' -o -name 'EffectType.java' \) -name '*.java' \
  ! -name 'JavaCvCodec.java' ! -name 'DemucsOnnxSeparator.java' > "$OUT/sources.txt"
javac --release 17 -d "$OUT" @"$OUT/sources.txt" tools/LocalConvert.java
java -cp "$OUT" LocalConvert "$@"
