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
    $jarName = "vellum-$($properties.mod_version)-mc$($properties.minecraft_version).jar"
    $source = Join-Path $PSScriptRoot "build/libs/$jarName"
    $modsDirectory = Join-Path $env:APPDATA "PrismLauncher/instances/$($properties.minecraft_version)/minecraft/mods"
    $destination = Join-Path $modsDirectory $jarName
    $candidates = @(
        $destination
        (Join-Path $modsDirectory "vellum-$($properties.mod_version).jar")
        (Join-Path $modsDirectory "skyblock-companion-$($properties.mod_version).jar")
    )
    $installed = @($candidates | Where-Object { Test-Path -LiteralPath $_ -PathType Leaf })
    if ($installed.Count -ne 1) {
        throw "Expected exactly one Vellum JAR in $modsDirectory. Found $($installed.Count) matching: $($candidates -join ', ')."
    }

    # Carry settings forward when upgrading an existing Prism instance.
    $configDirectory = Join-Path (Split-Path $modsDirectory) 'config'
    foreach ($setting in @('model-scales', 'held-item', 'chat')) {
        $oldConfig = Join-Path $configDirectory "skyblock_companion-$setting.properties"
        $newSetting = if ($setting -eq 'chat') { 'chat-options' } else { $setting }
        $newConfig = Join-Path $configDirectory "vellum-$newSetting.properties"
        if ((Test-Path -LiteralPath $oldConfig -PathType Leaf) -and !(Test-Path -LiteralPath $newConfig)) {
            Copy-Item -LiteralPath $oldConfig -Destination $newConfig
        }
    }
    $installedJar = $installed[0]
    $sourceHash = (Get-FileHash -LiteralPath $source).Hash
    $stagedJar = Join-Path $modsDirectory "vellum-$([guid]::NewGuid()).tmp"
    try {
        Copy-Item -LiteralPath $source -Destination $stagedJar
        if ((Get-FileHash -LiteralPath $stagedJar).Hash -ne $sourceHash) {
            throw "The staged Vellum JAR differs from $source."
        }
        # A running JVM may still load classes using offsets from the old JAR.
        # Replace the file instead of overwriting its contents through existing handles.
        [IO.File]::Replace($stagedJar, $installedJar, [NullString]::Value)
        if ($installedJar -ne $destination) {
            Rename-Item -LiteralPath $installedJar -NewName $jarName
        }
    } finally {
        if (Test-Path -LiteralPath $stagedJar) {
            Remove-Item -LiteralPath $stagedJar
        }
    }
    Write-Output "Replaced $destination"
} finally {
    $env:JAVA_HOME = $previousJavaHome
    $env:GRADLE_USER_HOME = $previousGradleHome
    Pop-Location
}
