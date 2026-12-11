# Run the actual desktop renderer against the test fixtures with the project's Java 21 JDK.
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
Push-Location $root
try {
    & .\gradlew.bat :lwjgl3:jar
    if ($LASTEXITCODE) { throw 'Desktop build failed' }

    $out = (New-Item -ItemType Directory -Force 'build/poker-visual-test').FullName
    $jar = Get-ChildItem 'lwjgl3/build/libs/GraphSyndicate-*.jar' |
        Where-Object Name -Match '^GraphSyndicate-[0-9.]+\.jar$' |
        Select-Object -First 1 -ExpandProperty FullName
    $sceneChecks = 'core/src/test/java/com/graphsyndicate/core/screens/table/PokerSceneChecks.java'
    & (Join-Path $env:JAVA_HOME 'bin/javac') -encoding UTF-8 -cp $jar -d $out "$PSScriptRoot/PokerCapture.java" $sceneChecks
    if ($LASTEXITCODE) { throw 'Capture launcher compilation failed' }

    Set-Location assets
    & (Join-Path $env:JAVA_HOME 'bin/java') "-Dcaptures=$root/build/poker-captures" -cp "$out;$jar" PokerCapture
    if ($LASTEXITCODE) { throw 'Poker scene checks or framebuffer capture failed' }
} finally {
    Pop-Location
}
