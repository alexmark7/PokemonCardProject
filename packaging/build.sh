#!/usr/bin/env bash
# Linux build tools: JavaFX-enabled JDK 26, MinGW-w64 and ImageMagick.
set -euo pipefail
cd "$(dirname "$0")/.."
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
find src/main/java -name '*.java' > "$work/sources"
javac --add-modules javafx.controls,javafx.fxml -d "$work/classes" @"$work/sources"
jar --create --file PokemonCollector/collector.jar --main-class pokemon.Main \
    -C "$work/classes" . -C src/main/resources .
magick PokemonCollector/data/app-icon.png -define icon:auto-resize=256,128,64,48,32,16 "$work/icon.ico"
echo "1 ICON \"$work/icon.ico\"" > "$work/icon.rc"
x86_64-w64-mingw32-windres "$work/icon.rc" -O coff -o "$work/icon.res"
x86_64-w64-mingw32-gcc -Os -s -municode -mwindows -static packaging/windows.c \
    "$work/icon.res" -o PokemonCollector/PokemonCollector.exe
