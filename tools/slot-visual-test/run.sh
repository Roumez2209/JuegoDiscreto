#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
root=$PWD
./gradlew "$@" :lwjgl3:jar :lwjgl3:developmentClasses
out="$root/build/slot-visual-test"
captures="$root/build/slot-captures"
mkdir -p "$out" "$captures"
jars=("$root"/lwjgl3/build/libs/GraphSyndicate-*.jar)
for jar in "${jars[@]}"; do
    [[ ${jar##*/} =~ ^GraphSyndicate-[0-9.]+\.jar$ ]] || continue
    development="$root/lwjgl3/build/classes/java/development"
    javac --release 21 -encoding UTF-8 -cp "$jar:$development" -d "$out" tools/slot-visual-test/SlotCapture.java
    cd assets
    for dimensions in "1024 768" "1280 720" "1366 768" "1536 864" "1920 1080" "2048 1152" "2560 1600"; do
        read -r width height <<< "$dimensions"
        java --enable-native-access=ALL-UNNAMED --add-exports=java.base/jdk.internal.misc=ALL-UNNAMED \
            -cp "$out:$development:$jar" com.graphsyndicate.domain.SlotCapture "$width" "$height" "$captures"
    done
    exit 0
done
echo "Desktop JAR not found" >&2
exit 1
