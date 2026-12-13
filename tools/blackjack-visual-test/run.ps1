$ErrorActionPreference = 'Stop'
$root = (Resolve-Path "$PSScriptRoot/../..").Path
Push-Location $root
try {
    & .\gradlew.bat :lwjgl3:jar
    if ($LASTEXITCODE) { throw 'Desktop build failed' }
    $out = (New-Item -ItemType Directory -Force build/blackjack-visual).FullName
    $jar = (Get-ChildItem lwjgl3/build/libs -Filter '*.jar' |
        Where-Object Name -Match '^GraphSyndicate-[0-9.]+\.jar$').FullName
    & "$env:JAVA_HOME/bin/javac" -encoding UTF-8 -cp $jar -d $out "$PSScriptRoot/BlackjackCapture.java"
    if ($LASTEXITCODE) { throw 'Capture compilation failed' }
    Set-Location assets
    foreach ($size in '1024x768','1280x720','1920x1080') {
        $width,$height = $size -split 'x'
        & "$env:JAVA_HOME/bin/java" "-Dcapture=$out/$size.png" -cp "$out;$jar" com.graphsyndicate.domain.BlackjackCapture $width $height
        if ($LASTEXITCODE) { throw "Desktop check failed at $size" }
    }
} finally {
    Pop-Location
}
