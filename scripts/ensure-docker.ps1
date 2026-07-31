# Ensures Docker Engine is reachable; starts Docker Desktop on Windows if needed.
$ErrorActionPreference = 'Continue'

function Test-DockerReady {
    docker info 2>$null | Out-Null
    return ($LASTEXITCODE -eq 0)
}

if (Test-DockerReady) {
    Write-Output 'Docker is already ready.'
    exit 0
}

$dockerExe = @(
    "$env:ProgramFiles\Docker\Docker\Docker Desktop.exe",
    "${env:ProgramFiles(x86)}\Docker\Docker\Docker Desktop.exe",
    "$env:LOCALAPPDATA\Docker\Docker Desktop.exe"
) | Where-Object { Test-Path $_ } | Select-Object -First 1

if (-not $dockerExe) {
    Write-Error 'Docker Desktop.exe not found. Install Docker Desktop or start the engine manually.'
    exit 1
}

Write-Output "Starting: $dockerExe"
Start-Process -FilePath $dockerExe

$deadline = (Get-Date).AddMinutes(3)
while ((Get-Date) -lt $deadline) {
    Start-Sleep -Seconds 5
    if (Test-DockerReady) {
        Write-Output 'Docker is ready.'
        exit 0
    }
    Write-Output ("waiting... {0:HH:mm:ss}" -f (Get-Date))
}

Write-Error 'Docker did not become ready within 3 minutes.'
exit 1
