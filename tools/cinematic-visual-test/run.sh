#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
root=$PWD
./gradlew "$@" :lwjgl3:jar
out="$root/build/cinematic-visual-test"
captures="$root/build/cinematic-captures"
mkdir -p "$out" "$captures"
for jar in "$root"/lwjgl3/build/libs/GraphSyndicate-*.jar; do
    [[ ${jar##*/} =~ ^GraphSyndicate-[0-9.]+\.jar$ ]] || continue
    javac --release 21 -encoding UTF-8 -cp "$jar" -d "$out" tools/cinematic-visual-test/CinematicCapture.java
    cd assets
    for dimensions in "1024 768 0" "1280 720 1" "1366 768 0" "1920 1080 1"; do
        read -r width height character <<< "$dimensions"
        java --enable-native-access=ALL-UNNAMED -cp "$out:$jar" com.graphsyndicate.domain.CinematicCapture "$width" "$height" "$character" "$captures"
    done
    exit 0
done
echo "No se encontró el JAR de escritorio." >&2
exit 1
