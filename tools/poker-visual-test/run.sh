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
        core/src/test/java/com/graphsyndicate/core/screens/table/PokerSceneChecks.java \
        domain/src/test/java/com/graphsyndicate/domain/ScriptedTable.java
    cd assets
    for deal in "poker 3 passive 1 WON" "poker 42 passive 0 LOST" "poker 1 passive 1 DRAW" \
                "poker 42 fold 0" "poker 3 all-in 1" "poker 42 bet 0" \
                "oracle 0 example 1" "oracle 73 generated 0" "intro 0 story 0"; do
        read -r mode seed style character outcome <<< "$deal"
        captures="$root/build/poker-captures/$mode-$seed-$style"
        mkdir -p "$captures"
        extra=()
        if [[ -n ${outcome:-} ]]; then extra+=("-Dpoker.outcome=$outcome"); fi
        java "${extra[@]}" "-Dcaptures=$captures" "-Dcapture.mode=$mode" "-Dpoker.seed=$seed" "-Dpoker.style=$style" \
            "-Dcapture.character=$character" -cp "$out:$jar" com.graphsyndicate.domain.PokerCapture
    done
    exit 0
done
echo "Desktop JAR not found" >&2
exit 1
