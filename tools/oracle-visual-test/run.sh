#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
root=$PWD
./gradlew "$@" :lwjgl3:jar :lwjgl3:developmentClasses
out="$root/build/oracle-visual-test"
captures="$root/build/oracle-animation/despues"
mkdir -p "$out" "$captures"
development="$root/lwjgl3/build/classes/java/development"
for jar in "$root"/lwjgl3/build/libs/GraphSyndicate-*.jar; do
    [[ ${jar##*/} =~ ^GraphSyndicate-[0-9.]+\.jar$ ]] || continue
    javac --release 21 -encoding UTF-8 -cp "$jar:$development" -d "$out" tools/oracle-visual-test/OracleCapture.java
    cd assets
    for dimensions in "1024 768 false" "1280 720 false" "1366 768 false" "1920 1080 true"; do
        read -r width height reduced <<< "$dimensions"
        java --enable-native-access=ALL-UNNAMED -cp "$out:$development:$jar" OracleCapture "$width" "$height" "$reduced" "$captures"
    done
    exit 0
done
echo "No se encontró el JAR de escritorio." >&2
exit 1
