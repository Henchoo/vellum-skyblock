param(
    [ValidateSet('check', 'test', 'build', 'client', 'harness', 'replacejar', '/replacejar')]
    [string]$Task = 'check'
)

$ErrorActionPreference = 'Stop'
$replaceJar = $Task -in @('replacejar', '/replacejar')

function Get-InstalledVellumJar($directory, $minecraftVersion) {
    $escapedVersion = [regex]::Escape($minecraftVersion)
    Get-ChildItem -LiteralPath $directory -File | Where-Object {
        $_.Name -match "^(?:vellum|skyblock-companion)-\d+\.\d+\.\d+(?:-mc$escapedVersion)?\.jar$"
    }
}

$localJdk = Get-ChildItem -LiteralPath "$PSScriptRoot/.tooling" -Directory -Filter 'jdk-25*' -ErrorAction SilentlyContinue |
    Where-Object { Test-Path -LiteralPath "$($_.FullName)/bin/javac.exe" } |
    Sort-Object Name -Descending |
    Select-Object -First 1

$previousJavaHome = $env:JAVA_HOME
$previousGradleHome = $env:GRADLE_USER_HOME
Push-Location -LiteralPath $PSScriptRoot
try {
    if ($replaceJar) {
        $properties = ConvertFrom-StringData (Get-Content -LiteralPath "$PSScriptRoot/gradle.properties" -Raw)
        $jarName = "vellum-$($properties.mod_version)-mc$($properties.minecraft_version).jar"
        $modsDirectory = Join-Path $env:APPDATA "PrismLauncher/instances/$($properties.minecraft_version)/minecraft/mods"
        $destination = Join-Path $modsDirectory $jarName
        if (Test-Path -LiteralPath $modsDirectory -PathType Container) {
            $installed = @(Get-InstalledVellumJar $modsDirectory $properties.minecraft_version)
            if ($installed.Count -eq 1) {
                try {
                    [IO.File]::Open($installed[0].FullName, [IO.FileMode]::Open, [IO.FileAccess]::Read, [IO.FileShare]::None).Dispose()
                } catch [IO.IOException] {
                    $fileError = $_.Exception.GetBaseException().HResult -band 0xFFFF
                    if ($fileError -notin @(32, 33)) { throw }
                    Write-Warning "Prism's installed JAR is locked. Close Minecraft and rerun /replacejar when ready."
                    exit 3
                }
            }
        }
    }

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
    if ($replaceJar) {
        $gradleArguments += "-Pmod_version=$($properties.mod_version)"
    }
    & "$PSScriptRoot/gradlew.bat" @gradleArguments
    $gradleExitCode = $LASTEXITCODE
    if ($gradleExitCode -ne 0 -or -not $replaceJar) {
        exit $gradleExitCode
    }

    $source = Join-Path $PSScriptRoot "build/libs/$jarName"
    $sourceHash = (Get-FileHash -LiteralPath $source).Hash
    $downloadsDirectory = Join-Path $env:USERPROFILE 'Downloads'
    $download = Join-Path $downloadsDirectory $jarName
    if (-not (Test-Path -LiteralPath $download -PathType Leaf)) {
        $stagedDownload = Join-Path $downloadsDirectory "vellum-$([guid]::NewGuid()).tmp"
        try {
            Copy-Item -LiteralPath $source -Destination $stagedDownload
            if ((Get-FileHash -LiteralPath $stagedDownload).Hash -ne $sourceHash) {
                throw "The staged Downloads JAR differs from $source."
            }
            [IO.File]::Move($stagedDownload, $download)
        } finally {
            if (Test-Path -LiteralPath $stagedDownload) {
                Remove-Item -LiteralPath $stagedDownload
            }
        }
    }
    if ((Get-FileHash -LiteralPath $download).Hash -ne $sourceHash) {
        throw "Downloads already contains a different JAR named $jarName."
    }
    Write-Output "Ready in Downloads: $download"

    $installed = @(Get-InstalledVellumJar $modsDirectory $properties.minecraft_version)
    if ($installed.Count -ne 1) {
        throw "Expected exactly one Vellum JAR in $modsDirectory. Found $($installed.Count)."
    }
    $installedJar = $installed[0].FullName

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
    $stagedJar = Join-Path $modsDirectory "vellum-$([guid]::NewGuid()).tmp"
    try {
        Copy-Item -LiteralPath $source -Destination $stagedJar
        if ((Get-FileHash -LiteralPath $stagedJar).Hash -ne $sourceHash) {
            throw "The staged Vellum JAR differs from $source."
        }
        # A running JVM may still load classes using offsets from the old JAR.
        # Replace the file instead of overwriting its contents through existing handles.
        try {
            [IO.File]::Replace($stagedJar, $installedJar, [NullString]::Value)
        } catch [IO.IOException] {
            $fileError = $_.Exception.GetBaseException().HResult -band 0xFFFF
            if ($fileError -notin @(32, 33)) { throw }
            Write-Warning "Prism's installed JAR is locked. Close Minecraft and rerun /replacejar when ready."
            exit 3
        }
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
