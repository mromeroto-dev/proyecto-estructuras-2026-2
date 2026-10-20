#!/usr/bin/env sh
# Compila y ejecuta el proyecto en Linux / macOS / Git Bash
set -e
cd "$(dirname "$0")"
rm -rf out
mkdir out
find src -name "*.java" > out/fuentes.txt
javac --release 17 -encoding UTF-8 -d out @out/fuentes.txt
java -cp out estructuras.Main
