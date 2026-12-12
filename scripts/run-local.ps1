<#
.SYNOPSIS
    Starts AgriNexus AI locally on Windows without Docker (AI service, Spring Boot backend, React/Vite frontend).
.DESCRIPTION
    1. Verifies Java 17+, Node.js, and Python are installed.
    2. Creates ai-services\venv and installs Python requirements if missing.
    3. Installs frontend npm packages if node_modules is missing.
    4. Loads environment variables from .env, backend\.env.local, and frontend\.env.local.
    5. Launches AI (8000), Backend (8080), and Frontend (5173) in separate PowerShell windows.
#>

param(
    [switch]$DryRun
)

$ErrorActionPreference = "Stop"
$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path

function Import-EnvFile {
    param([string]$FilePath)
    if (-not (Test-Path $FilePath)) {
        return
    }
    Write-Host "[env] Loading $FilePath" -ForegroundColor Cyan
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

Write-Host "=== AgriNexus AI Local Launcher ===" -ForegroundColor Green

# 1. Check Java 17+
$javaCmd = Get-Command java -ErrorAction SilentlyContinue
if (-not $javaCmd) {
    Write-Error "Java 17+ is required but 'java' was not found on PATH."
}
$javaVersionOut = (& cmd /c "java -version 2>&1" | Out-String)
if ($javaVersionOut -match '"(\d+)[\.\d_]*"') {
    $major = [int]$Matches[1]
    if ($major -lt 17) {
        Write-Error "Java 17 or newer is required (found Java $major)."
    }
    Write-Host "[ok] Java $major detected" -ForegroundColor Green
}

# 2. Check Node.js
$nodeCmd = Get-Command node -ErrorAction SilentlyContinue
if (-not $nodeCmd) {
    Write-Error "Node.js is required but 'node' was not found on PATH."
}
Write-Host "[ok] Node.js $((& node -v).Trim()) detected" -ForegroundColor Green

# 3. Check Python
$pythonCmd = Get-Command python -ErrorAction SilentlyContinue
if (-not $pythonCmd) {
    Write-Error "Python 3.10+ is required but 'python' was not found on PATH."
}
Write-Host "[ok] $((& python --version 2>&1).ToString().Trim()) detected" -ForegroundColor Green

# 4. Load env files
Import-EnvFile (Join-Path $RepoRoot ".env")
Import-EnvFile (Join-Path $RepoRoot "backend\.env.local")
Import-EnvFile (Join-Path $RepoRoot "frontend\.env.local")

if (-not $env:SPRING_PROFILES_ACTIVE) {
    $env:SPRING_PROFILES_ACTIVE = "dev"
}
if (-not $env:AI_SERVICE_URL) {
    $env:AI_SERVICE_URL = "http://localhost:8000"
}
if (-not $env:VITE_API_BASE_URL) {
    $env:VITE_API_BASE_URL = "http://localhost:8080/api"
}

if (-not $env:JWT_SECRET -or $env:JWT_SECRET.Length -lt 32 -or $env:JWT_SECRET -like "replace-with*") {
    Write-Warning "JWT_SECRET is missing or still uses placeholder text. Copy backend\.env.local.example to backend\.env.local and set a strong 32+ char JWT_SECRET (generating an ephemeral local key for this session)."
    $bytes = New-Object byte[] 32
    [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    $env:JWT_SECRET = [Convert]::ToBase64String($bytes)
}

# 5. Prepare AI virtual environment if missing
$AiDir = Join-Path $RepoRoot "ai-services"
$VenvPython = Join-Path $AiDir "venv\Scripts\python.exe"
if (-not (Test-Path $VenvPython)) {
    Write-Host "[setup] Creating Python virtual environment in ai-services\venv..." -ForegroundColor Yellow
    if (-not $DryRun) {
        & python -m venv (Join-Path $AiDir "venv")
        & $VenvPython -m pip install --upgrade pip
        & $VenvPython -m pip install -r (Join-Path $AiDir "requirements.txt")
    }
} else {
    Write-Host "[ok] AI virtual environment found at ai-services\venv" -ForegroundColor Green
}

# 6. Prepare frontend dependencies if missing
$FrontendDir = Join-Path $RepoRoot "frontend"
if (-not (Test-Path (Join-Path $FrontendDir "node_modules"))) {
    Write-Host "[setup] Installing frontend dependencies via npm ci..." -ForegroundColor Yellow
    if (-not $DryRun) {
        Push-Location $FrontendDir
        try {
            & npm ci
        } finally {
            Pop-Location
        }
    }
} else {
    Write-Host "[ok] frontend\node_modules found" -ForegroundColor Green
}

$BackendDir = Join-Path $RepoRoot "backend"

if ($DryRun) {
    Write-Host "[dry-run] Preflight complete. Ready to launch AI (8000), Backend (8080), Frontend (5173)." -ForegroundColor Cyan
    exit 0
}

Write-Host "[start] Launching AI Microservice (http://localhost:8000)..." -ForegroundColor Cyan
Start-Process powershell -WorkingDirectory $AiDir -ArgumentList @(
    "-NoExit",
    "-Command",
    "& '.\venv\Scripts\uvicorn.exe' app:app --host 0.0.0.0 --port 8000"
)

Write-Host "[start] Launching Spring Boot Backend (http://localhost:8080)..." -ForegroundColor Cyan
Start-Process powershell -WorkingDirectory $BackendDir -ArgumentList @(
    "-NoExit",
    "-Command",
    ".\mvnw.cmd spring-boot:run"
)

Write-Host "[start] Launching React + Vite Frontend (http://localhost:5173)..." -ForegroundColor Cyan
Start-Process powershell -WorkingDirectory $FrontendDir -ArgumentList @(
    "-NoExit",
    "-Command",
    "npm run dev -- --port 5173"
)

Write-Host ""
Write-Host "Services launching in separate terminal windows:" -ForegroundColor Green
Write-Host "  Frontend : http://localhost:5173"
Write-Host "  Backend  : http://localhost:8080/api/health"
Write-Host "  Swagger  : http://localhost:8080/swagger-ui.html"
Write-Host "  AI Model : http://localhost:8000/health"
