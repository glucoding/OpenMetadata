# Start Docker Desktop (if needed) and bring up the OpenMetadata quickstart stack.
# Usage: powershell -ExecutionPolicy Bypass -File docker/start-windows.ps1
# ASCII-only so Windows PowerShell 5.1 does not choke on UTF-8 without BOM.

$ErrorActionPreference = 'Continue'
$RepoRoot = Split-Path -Parent $PSScriptRoot
$ComposeFile = Join-Path $RepoRoot 'docker\docker-compose-quickstart\docker-compose.yml'

$DockerDesktopCandidates = @(
    (Join-Path $env:ProgramFiles 'Docker\Docker\Docker Desktop.exe'),
    (Join-Path ${env:ProgramFiles(x86)} 'Docker\Docker\Docker Desktop.exe'),
    (Join-Path $env:LOCALAPPDATA 'Programs\Docker\Docker\Docker Desktop.exe')
)
$DockerDesktop = $DockerDesktopCandidates | Where-Object { Test-Path -LiteralPath $_ } | Select-Object -First 1

function Test-DockerDaemon {
    cmd.exe /c "docker info >nul 2>&1"
    return ($LASTEXITCODE -eq 0)
}

if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
    throw 'docker is not on PATH. Install Docker Desktop first.'
}

if (-not (Test-DockerDaemon)) {
    Write-Host 'Docker engine is not running.'
    if (-not $DockerDesktop) {
        throw 'Docker Desktop.exe was not found. Start Docker Desktop from the Start menu, wait until it is running, then re-run this script.'
    }

    $svc = Get-Service -Name 'com.docker.service' -ErrorAction SilentlyContinue
    if ($svc -and $svc.Status -ne 'Running') {
        Write-Host 'Starting com.docker.service...'
        try {
            Start-Service -Name 'com.docker.service'
        } catch {
            Write-Host ('Could not start com.docker.service (may need admin): {0}' -f $_.Exception.Message)
        }
    }

    Write-Host ('Starting Docker Desktop: {0}' -f $DockerDesktop)
    Start-Process -FilePath $DockerDesktop | Out-Null

    Write-Host 'Waiting for Docker engine (up to 6 minutes). Leave the whale icon running in the tray.'
    $deadline = (Get-Date).AddMinutes(6)
    do {
        Start-Sleep -Seconds 5
        if (Test-DockerDaemon) { break }
        Write-Host 'Waiting for Docker engine...'
    } while ((Get-Date) -lt $deadline)

    if (-not (Test-DockerDaemon)) {
        throw 'Docker Desktop was launched, but the engine pipe is still missing. Open Docker Desktop, wait until it says Running, then re-run this script.'
    }
}

Write-Host 'Docker engine is ready.'
Set-Location -LiteralPath $RepoRoot

function Set-OmImages([string]$Tag) {
    $env:OPENMETADATA_SERVER_IMAGE = "docker.getcollate.io/openmetadata/server:$Tag"
    $env:OPENMETADATA_INGESTION_IMAGE = "docker.getcollate.io/openmetadata/ingestion:$Tag"
    $env:OPENMETADATA_DB_IMAGE = "docker.getcollate.io/openmetadata/db:$Tag"
    Write-Host ('Using images: server/ingestion/db :{0}' -f $Tag)
}

function Invoke-Compose([string]$Args) {
    cmd.exe /c ("docker compose -f `"$ComposeFile`" $Args")
    return $LASTEXITCODE
}

Set-OmImages '2.0.0-SNAPSHOT'
Write-Host 'Pulling images (first time can take several minutes)...'
$pullCode = Invoke-Compose 'pull'
if ($pullCode -ne 0) {
    Write-Host '2.0.0-SNAPSHOT pull failed. Falling back to 1.12.0-SNAPSHOT published images.'
    Set-OmImages '1.12.0-SNAPSHOT'
    $pullCode = Invoke-Compose 'pull'
    if ($pullCode -ne 0) {
        throw 'docker compose pull failed for both 2.0.0-SNAPSHOT and 1.12.0-SNAPSHOT.'
    }
}

Write-Host 'Starting OpenMetadata Quickstart...'
$upCode = Invoke-Compose 'up -d'
if ($upCode -ne 0) {
    throw ('docker compose up failed with exit code {0}' -f $upCode)
}

Write-Host 'Waiting for OpenMetadata API (up to 8 minutes)...'
$ok = $false
$deadline = (Get-Date).AddMinutes(8)
do {
    Start-Sleep -Seconds 10
    try {
        $resp = Invoke-WebRequest -UseBasicParsing -Uri 'http://localhost:8585/api/v1/system/version' -TimeoutSec 5
        if ($resp.StatusCode -eq 200) {
            Write-Host $resp.Content
            $ok = $true
            break
        }
    } catch {
        Write-Host 'API not ready yet, retrying...'
    }
} while ((Get-Date) -lt $deadline)

cmd.exe /c ("docker compose -f `"$ComposeFile`" ps")

if (-not $ok) {
    Write-Host 'Containers started, but API did not return 200 within 8 minutes. Check docker compose logs.'
    exit 2
}

Write-Host ''
Write-Host 'OpenMetadata is ready.'
Write-Host '  UI:      http://localhost:8585'
Write-Host '  login:   admin / admin'
Write-Host '  Airflow: http://localhost:8080  (admin / admin)'
Write-Host '  ES:      http://localhost:9200'
Write-Host '  MySQL:   localhost:3306'
