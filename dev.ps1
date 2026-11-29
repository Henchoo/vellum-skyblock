param(
    [ValidateSet('check', 'test', 'build', 'client')]
    [string]$Task = 'check'
)

$ErrorActionPreference = 'Stop'
$localJdk = Get-ChildItem -LiteralPath "$PSScriptRoot/.tooling" -Directory -Filter 'jdk-25*' -ErrorAction SilentlyContinue |
    Where-Object { Test-Path -LiteralPath "$($_.FullName)/bin/javac.exe" } |
    Sort-Object Name -Descending |
    Select-Object -First 1

$previousJavaHome = $env:JAVA_HOME
$previousGradleHome = $env:GRADLE_USER_HOME
Push-Location -LiteralPath $PSScriptRoot
try {
    if ($localJdk) {
        $env:JAVA_HOME = $localJdk.FullName
    }
    if (-not $env:GRADLE_USER_HOME) {
        $env:GRADLE_USER_HOME = Join-Path $PSScriptRoot '.tooling/gradle'
    }
    if ($Task -eq 'client') {
        $Task = 'runClient'
    }
    & "$PSScriptRoot/gradlew.bat" $Task
    exit $LASTEXITCODE
} finally {
    $env:JAVA_HOME = $previousJavaHome
    $env:GRADLE_USER_HOME = $previousGradleHome
    Pop-Location
}
