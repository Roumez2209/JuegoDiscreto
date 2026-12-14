#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
root=$PWD
bash gradlew :lwjgl3:jar
out="$root/build/poker-visual-test"
mkdir -p "$out" "$root/build/poker-captures"
jars=( "$root"/lwjgl3/build/libs/GraphSyndicate-*.jar )
for jar in "${jars[@]}"; do
    [[ ${jar##*/} =~ ^GraphSyndicate-[0-9.]+\.jar$ ]] || continue
    javac -encoding UTF-8 -cp "$jar" -d "$out" tools/poker-visual-test/PokerCapture.java \
        core/src/test/java/com/graphsyndicate/core/screens/table/PokerSceneChecks.java
    cd assets
    for deal in "3 false ." "33 false empate" "0 false derrota" "13 false trio" "34 false casi" "42 true retirada"; do
        read -r seed fold folder <<< "$deal"
        captures="$root/build/poker-captures/$folder"
        mkdir -p "$captures"
        java "-Dcaptures=$captures" "-Dpoker.seed=$seed" "-Dpoker.fold=$fold" -cp "$out:$jar" com.graphsyndicate.domain.PokerCapture
    done
    exit 0
done
echo "Desktop JAR not found" >&2
exit 1
