param(
    [string]$Task = "assembleDebug"
)

$ErrorActionPreference = "Stop"

if (-not $env:JAVA_HOME) {
    throw "Set JAVA_HOME to a JDK 17 installation."
}

& "$PSScriptRoot\gradlew.bat" $Task --console=plain
