$ErrorActionPreference = 'Stop'
$project = Join-Path $PSScriptRoot '../../..'
$fixture = Join-Path ([IO.Path]::GetTempPath()) "celestia-replacejar-$([guid]::NewGuid())"
$previousAppData = $env:APPDATA

try {
    $env:APPDATA = $fixture
    $build = Join-Path $fixture 'build/libs'
    $mods = Join-Path $fixture 'PrismLauncher/instances/26.3/minecraft/mods'
    New-Item -ItemType Directory $build, $mods | Out-Null
    Copy-Item -LiteralPath (Join-Path $project 'dev.ps1') -Destination $fixture
    '@exit /b 0' | Set-Content -LiteralPath (Join-Path $fixture 'gradlew.bat')
    "mod_version=1.0.0`nminecraft_version=26.3" | Set-Content -LiteralPath (Join-Path $fixture 'gradle.properties')

    $name = 'celestia-1.0.0-mc26.3.jar'
    $installed = Join-Path $mods $name
    [IO.File]::WriteAllText($installed, 'old contents')
    [IO.File]::WriteAllText((Join-Path $build $name), 'new contents')
    $stream = [IO.File]::Open($installed, 'Open', 'Read', 'ReadWrite, Delete')
    try {
        & (Join-Path $fixture 'dev.ps1') /replacejar
        if ($LASTEXITCODE -ne 0) { throw "Installer returned $LASTEXITCODE" }
        $reader = [IO.StreamReader]::new($stream)
        if ($reader.ReadToEnd() -ne 'old contents') { throw 'The installer changed an already-open file.' }
        if ([IO.File]::ReadAllText($installed) -ne 'new contents') { throw 'The new file is missing.' }
        if (@(Get-ChildItem -LiteralPath $mods).Count -ne 1) { throw 'The installer left a staging file.' }
    } finally {
        $stream.Dispose()
    }

    $game = Split-Path $mods
    $config = Join-Path $game 'config'
    $null = New-Item -ItemType Directory $config
    Rename-Item -LiteralPath $installed -NewName 'former-name-0.9.0-mc26.3.jar'
    [IO.File]::WriteAllText((Join-Path $config 'former-name-slayer-drops-example.properties'), 'saved totals')
    [IO.File]::WriteAllText((Join-Path $game 'former-name-chat-history.json'), 'old chat')
    [IO.File]::WriteAllText((Join-Path $game 'celestia-chat-history.json'), 'new chat')
    & (Join-Path $fixture 'dev.ps1') /replacejar -PreviousModId former-name
    if ($LASTEXITCODE -ne 0) { throw "Upgrade returned $LASTEXITCODE" }
    if ([IO.File]::ReadAllText($installed) -ne 'new contents') { throw 'The renamed JAR is missing.' }
    if (@(Get-ChildItem -LiteralPath $mods).Count -ne 1) { throw 'The old JAR is still installed.' }
    foreach ($prefix in @('former-name', 'celestia')) {
        if ([IO.File]::ReadAllText((Join-Path $config "$prefix-slayer-drops-example.properties")) -ne 'saved totals') {
            throw "The tracker data for $prefix is missing."
        }
    }
    if ([IO.File]::ReadAllText((Join-Path $game 'celestia-chat-history.json')) -ne 'new chat') {
        throw 'The installer overwrote existing Celestia chat history.'
    }
} finally {
    $env:APPDATA = $previousAppData
    if (Test-Path -LiteralPath $fixture) {
        $resolved = (Resolve-Path -LiteralPath $fixture).Path
        if ($resolved -eq $fixture) { Remove-Item -LiteralPath $resolved -Recurse -Force }
    }
}
