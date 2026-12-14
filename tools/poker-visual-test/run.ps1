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
    & (Join-Path $env:JAVA_HOME 'bin/javac') -encoding UTF-8 -cp $jar -d $out "$PSScriptRoot/PokerCapture.java" $sceneChecks `
        'domain/src/test/java/com/graphsyndicate/domain/ScriptedTable.java'
    if ($LASTEXITCODE) { throw 'Capture launcher compilation failed' }

    Set-Location assets
    foreach ($deal in @(
        @{ Mode = 'poker'; Seed = 3; Style = 'passive'; Character = 1; Outcome = 'WON' },
        @{ Mode = 'poker'; Seed = 42; Style = 'passive'; Character = 0; Outcome = 'LOST' },
        @{ Mode = 'poker'; Seed = 1; Style = 'passive'; Character = 1; Outcome = 'DRAW' },
        @{ Mode = 'poker'; Seed = 42; Style = 'fold'; Character = 0 },
        @{ Mode = 'poker'; Seed = 3; Style = 'all-in'; Character = 1 },
        @{ Mode = 'poker'; Seed = 42; Style = 'bet'; Character = 0 },
        @{ Mode = 'oracle'; Seed = 0; Style = 'example'; Character = 1 },
        @{ Mode = 'oracle'; Seed = 73; Style = 'generated'; Character = 0 },
        @{ Mode = 'intro'; Seed = 0; Style = 'story'; Character = 0 }
    )) {
        $folder = "$($deal.Mode)-$($deal.Seed)-$($deal.Style)"
        $captures = New-Item -ItemType Directory -Force "$root/build/poker-captures/$folder"
        $extra = @()
        if ($deal.Outcome) { $extra += "-Dpoker.outcome=$($deal.Outcome)" }
        & (Join-Path $env:JAVA_HOME 'bin/java') @extra "-Dcaptures=$($captures.FullName)" `
            "-Dcapture.mode=$($deal.Mode)" "-Dpoker.seed=$($deal.Seed)" "-Dpoker.style=$($deal.Style)" `
            "-Dcapture.character=$($deal.Character)" -cp "$out;$jar" com.graphsyndicate.domain.PokerCapture
        if ($LASTEXITCODE) { throw "Scene verification failed for $folder" }
    }
} finally {
    Pop-Location
}
