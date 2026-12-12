<#
.SYNOPSIS
    Internal window launcher used by scripts\run-local.ps1 so env loading and commands never suffer PowerShell 5.1 quoting issues.
#>
param(
    [Parameter(Mandatory = $true)]
    [ValidateSet("ai", "backend", "frontend")]
    [string]$Service,

    [Parameter(Mandatory = $true)]
    [string]$RepoRoot
)

$ErrorActionPreference = "Stop"

$env:NO_PROXY = "127.0.0.1,localhost"
$env:HTTP_PROXY = ""
$env:HTTPS_PROXY = ""

function Import-LocalEnvFile {
    param([string]$FilePath)
    if (-not (Test-Path $FilePath)) {
        return
    }
    foreach ($line in Get-Content $FilePath) {
        $trimmed = $line.Trim()
        if ($trimmed -eq "" -or $trimmed.StartsWith("#")) {
            continue
        }
        $idx = $trimmed.IndexOf("=")
        if ($idx -lt 1) {
            continue
        }
        $key = $trimmed.Substring(0, $idx).Trim()
        $val = $trimmed.Substring($idx + 1).Trim()
        if (($val.StartsWith('"') -and $val.EndsWith('"')) -or ($val.StartsWith("'") -and $val.EndsWith("'"))) {
            $val = $val.Substring(1, $val.Length - 2)
        }
        [Environment]::SetEnvironmentVariable($key, $val, "Process")
    }
}

$AiDir = Join-Path $RepoRoot "ai-services"
$BackendDir = Join-Path $RepoRoot "backend"
$FrontendDir = Join-Path $RepoRoot "frontend"
$BackendEnvPath = Join-Path $BackendDir ".env.local"
$FrontendEnvPath = Join-Path $FrontendDir ".env.local"

switch ($Service) {
    "ai" {
        Import-LocalEnvFile $BackendEnvPath
        Set-Location $AiDir
        $venvPython = Join-Path $AiDir "venv\Scripts\python.exe"
        Write-Host "=== AgriNexus AI Service (http://localhost:8000) ===" -ForegroundColor Cyan
        & $venvPython -m uvicorn app:app --host 0.0.0.0 --port 8000
    }
    "backend" {
        Import-LocalEnvFile $BackendEnvPath
        if (-not $env:SPRING_PROFILES_ACTIVE) {
            $env:SPRING_PROFILES_ACTIVE = "dev"
        }
        if (-not $env:LOCAL_DB_MODE) {
            $env:LOCAL_DB_MODE = "auto"
        }
        Set-Location $BackendDir
        $mvnw = Join-Path $BackendDir "mvnw.cmd"
        Write-Host ("=== AgriNexus Backend (http://localhost:8080 | profile={0} | LOCAL_DB_MODE={1}) ===" -f $env:SPRING_PROFILES_ACTIVE, $env:LOCAL_DB_MODE) -ForegroundColor Cyan
        & $mvnw spring-boot:run
    }
    "frontend" {
        Import-LocalEnvFile $FrontendEnvPath
        if (-not $env:VITE_API_BASE_URL) {
            $env:VITE_API_BASE_URL = "http://localhost:8080/api"
        }
        Set-Location $FrontendDir
        Write-Host ("=== AgriNexus Frontend (http://localhost:5173 | VITE_API_BASE_URL={0}) ===" -f $env:VITE_API_BASE_URL) -ForegroundColor Cyan
        & npm run dev
    }
}
