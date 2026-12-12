$ErrorActionPreference = 'Stop'

if ([Environment]::OSVersion.Platform -ne [PlatformID]::Win32NT) {
    throw 'This script requires Windows to encrypt the key with DPAPI.'
}

$key = Read-Host 'Paste your Hypixel API key' -AsSecureString
try {
    if ($key.Length -eq 0) {
        throw 'Enter a Hypixel API key.'
    }

    $directory = Join-Path $env:LOCALAPPDATA 'Vellum'
    $destination = Join-Path $directory 'hypixel-api-key.dpapi'
    $staged = Join-Path $directory ("hypixel-api-key-" + [guid]::NewGuid() + ".tmp")
    $encrypted = ConvertFrom-SecureString -SecureString $key

    [IO.Directory]::CreateDirectory($directory) | Out-Null
    try {
        [IO.File]::WriteAllText($staged, $encrypted)
        if ([IO.File]::Exists($destination)) {
            [IO.File]::Replace($staged, $destination, [NullString]::Value)
        } else {
            [IO.File]::Move($staged, $destination)
        }
    } finally {
        [IO.File]::Delete($staged)
    }

    Write-Host "Saved the encrypted key to $destination"
} finally {
    $key.Dispose()
}
