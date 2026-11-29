param(
    [ValidateSet('check', 'test', 'build', 'client', 'harness', 'replacejar', '/replacejar')]
    [string]$Task = 'check'
)

$ErrorActionPreference = 'Stop'
$replaceJar = $Task -in @('replacejar', '/replacejar')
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
    $gradleArguments = @($Task)
    if ($Task -eq 'harness' -or $replaceJar) {
        $gradleArguments = @('check', 'jar', '--console=plain')
    }
    & "$PSScriptRoot/gradlew.bat" @gradleArguments
    $gradleExitCode = $LASTEXITCODE
    if ($gradleExitCode -ne 0 -or -not $replaceJar) {
        exit $gradleExitCode
    }

    $properties = ConvertFrom-StringData (Get-Content -LiteralPath "$PSScriptRoot/gradle.properties" -Raw)
    $jarName = "skyblock-companion-$($properties.mod_version).jar"
    $source = Join-Path $PSScriptRoot "build/libs/$jarName"
    $destination = Join-Path $env:APPDATA "PrismLauncher/instances/26.2/minecraft/mods/$jarName"
    if (-not (Test-Path -LiteralPath $destination -PathType Leaf)) {
        throw "Expected the existing Vellum JAR at $destination."
    }

    $sourceHash = (Get-FileHash -LiteralPath $source).Hash
    Copy-Item -LiteralPath $source -Destination $destination -Force
    if ((Get-FileHash -LiteralPath $destination).Hash -ne $sourceHash) {
        throw "The installed Vellum JAR differs from $source."
    }
    Write-Output "Replaced $destination"
} finally {
    $env:JAVA_HOME = $previousJavaHome
    $env:GRADLE_USER_HOME = $previousGradleHome
    Pop-Location
}
