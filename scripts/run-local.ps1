<#
.SYNOPSIS
    Starts the complete AgriNexus AI stack locally on Windows (PowerShell 5.1, no Docker).
.DESCRIPTION
    Works from any working directory or double-click. Checks Java 17+, Node.js, npm, and Python,
    creates ai-services\venv and frontend\node_modules if missing, bootstraps backend\.env.local
    and frontend\.env.local safely, frees ports 8000/8080/5173, launches the 3 services in
    separate PowerShell windows (-NoExit), waits for readiness, runs scripts\smoke-test.ps1,
    and opens http://localhost:5173.
#>

param(
    [switch]$DryRun,
    [switch]$NoBrowser,
    [switch]$SkipSmokeTest
)

$ErrorActionPreference = "Stop"
$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$AiDir = Join-Path $RepoRoot "ai-services"
$BackendDir = Join-Path $RepoRoot "backend"
$FrontendDir = Join-Path $RepoRoot "frontend"

$BackendExamplePath = Join-Path $BackendDir ".env.local.example"
$BackendEnvPath = Join-Path $BackendDir ".env.local"
$FrontendExamplePath = Join-Path $FrontendDir ".env.local.example"
$FrontendEnvPath = Join-Path $FrontendDir ".env.local"

function New-RandomSecret {
    param([int]$Length = 48)
    $chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"
    $bytes = New-Object byte[] $Length
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try {
        $rng.GetBytes($bytes)
    } finally {
        $rng.Dispose()
    }
    $sb = New-Object System.Text.StringBuilder
    foreach ($b in $bytes) {
        [void]$sb.Append($chars[$b % $chars.Length])
    }
    return $sb.ToString()
}

function Convert-SecureStringToPlain {
    param([System.Security.SecureString]$Secure)
    if (-not $Secure -or $Secure.Length -eq 0) {
        return ""
    }
    $ptr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($Secure)
    try {
        return [System.Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)
    } finally {
        [System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr)
    }
}

function Import-EnvFileToProcess {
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

Write-Host "=== AgriNexus AI Local Launcher (Windows) ===" -ForegroundColor Green
Write-Host ("Repository: {0}" -f $RepoRoot) -ForegroundColor DarkGray

# 1. Verify required toolchains
$javaCmd = Get-Command java -ErrorAction SilentlyContinue
if (-not $javaCmd) {
    Write-Host "[ERROR] Java 17+ was not found on PATH." -ForegroundColor Red
    Write-Host "Fix: Install Eclipse Temurin JDK 17 from https://adoptium.net/ and ensure 'java' is on PATH." -ForegroundColor Yellow
    exit 1
}
$javaVersionOut = (& cmd /c "java -version 2>&1" | Out-String)
if ($javaVersionOut -match '"(\d+)[\.\d_]*"') {
    $major = [int]$Matches[1]
    if ($major -lt 17) {
        Write-Host ("[ERROR] Java 17 or newer is required (found Java {0})." -f $major) -ForegroundColor Red
        Write-Host "Fix: Install JDK 17+ from https://adoptium.net/ and update JAVA_HOME / PATH." -ForegroundColor Yellow
        exit 1
    }
    Write-Host ("[ok] Java {0} detected" -f $major) -ForegroundColor Green
}

$nodeCmd = Get-Command node -ErrorAction SilentlyContinue
$npmCmd = Get-Command npm -ErrorAction SilentlyContinue
if (-not $nodeCmd -or -not $npmCmd) {
    Write-Host "[ERROR] Node.js and npm are required on PATH." -ForegroundColor Red
    Write-Host "Fix: Install Node.js 20+ LTS from https://nodejs.org/ and reopen your terminal." -ForegroundColor Yellow
    exit 1
}
Write-Host ("[ok] Node.js {0} / npm {1} detected" -f (& node -v).Trim(), (& npm -v).Trim()) -ForegroundColor Green

$pythonCmd = Get-Command python -ErrorAction SilentlyContinue
if (-not $pythonCmd) {
    Write-Host "[ERROR] Python 3.10+ was not found on PATH." -ForegroundColor Red
    Write-Host "Fix: Install Python 3.10+ from https://www.python.org/downloads/ and check 'Add Python to PATH'." -ForegroundColor Yellow
    exit 1
}
Write-Host ("[ok] {0} detected" -f (& python --version 2>&1).ToString().Trim()) -ForegroundColor Green

# 2. Ensure backend/.env.local exists (create from example on first run)
if (-not (Test-Path $BackendEnvPath)) {
    Write-Host ""
    Write-Host "[setup] Creating backend\.env.local from backend\.env.local.example..." -ForegroundColor Yellow
    if (-not (Test-Path $BackendExamplePath)) {
        throw "Missing template: $BackendExamplePath"
    }

    $jwtSecret = New-RandomSecret -Length 48
    $adminPass = "Adm!" + (New-RandomSecret -Length 12)
    $expertPass = "Exp!" + (New-RandomSecret -Length 12)
    $farmerPass = "Frm!" + (New-RandomSecret -Length 12)

    $secureMysqlPass = Read-Host -AsSecureString "Enter local MySQL root password (or press Enter to use H2 in-memory mode)"
    $mysqlPass = Convert-SecureStringToPlain $secureMysqlPass
    $dbMode = if ([string]::IsNullOrEmpty($mysqlPass)) { "h2" } else { "auto" }

    $content = Get-Content $BackendExamplePath -Raw
    $content = $content -replace "(?m)^LOCAL_DB_MODE=.*$", ("LOCAL_DB_MODE=" + $dbMode)
    $content = $content -replace "(?m)^DB_PASSWORD=.*$", ("DB_PASSWORD=" + $mysqlPass)
    $content = $content -replace "(?m)^JWT_SECRET=.*$", ("JWT_SECRET=" + $jwtSecret)
    $content = $content -replace "(?m)^ADMIN_PASSWORD=.*$", ("ADMIN_PASSWORD=" + $adminPass)
    $content = $content -replace "(?m)^EXPERT_PASSWORD=.*$", ("EXPERT_PASSWORD=" + $expertPass)
    $content = $content -replace "(?m)^FARMER_PASSWORD=.*$", ("FARMER_PASSWORD=" + $farmerPass)

    if (-not $DryRun) {
        [System.IO.File]::WriteAllText($BackendEnvPath, $content, [System.Text.UTF8Encoding]::new($false))
        Write-Host ("[ok] Saved {0} (LOCAL_DB_MODE={1}). Demo passwords are stored only in that git-ignored file." -f $BackendEnvPath, $dbMode) -ForegroundColor Green
    } else {
        Write-Host ("[dry-run] Would create {0} (LOCAL_DB_MODE={1})." -f $BackendEnvPath, $dbMode) -ForegroundColor Cyan
    }
    $mysqlPass = $null
} else {
    Write-Host ("[ok] Found {0}" -f $BackendEnvPath) -ForegroundColor Green
}

# 3. Ensure frontend/.env.local exists
if (-not (Test-Path $FrontendEnvPath)) {
    Write-Host "[setup] Creating frontend\.env.local from frontend\.env.local.example..." -ForegroundColor Yellow
    if (-not $DryRun) {
        Copy-Item -Path $FrontendExamplePath -Destination $FrontendEnvPath -Force
    }
}
Write-Host ("[ok] Found {0}" -f $FrontendEnvPath) -ForegroundColor Green

# 4. Prepare Python venv for ai-services
$VenvPython = Join-Path $AiDir "venv\Scripts\python.exe"
if (-not (Test-Path $VenvPython)) {
    Write-Host "[setup] Creating Python virtual environment in ai-services\venv..." -ForegroundColor Yellow
    if (-not $DryRun) {
        & python -m venv (Join-Path $AiDir "venv")
        & $VenvPython -m pip install --upgrade pip
        & $VenvPython -m pip install -r (Join-Path $AiDir "requirements.txt")
    }
} else {
    Write-Host "[ok] Found ai-services\venv" -ForegroundColor Green
}

# Verify uvicorn exists inside venv (install if missing)
if ((Test-Path $VenvPython) -and (-not $DryRun)) {
    & $VenvPython -c "import uvicorn" 2>$null
    if ($LASTEXITCODE -ne 0) {
        Write-Host "[setup] Installing missing AI dependencies (requirements.txt) into ai-services\venv..." -ForegroundColor Yellow
        & $VenvPython -m pip install -r (Join-Path $AiDir "requirements.txt")
    }
}

# 5. Prepare frontend node_modules
if (-not (Test-Path (Join-Path $FrontendDir "node_modules"))) {
    Write-Host "[setup] Installing frontend dependencies..." -ForegroundColor Yellow
    if (-not $DryRun) {
        Push-Location $FrontendDir
        try {
            if (Test-Path (Join-Path $FrontendDir "package-lock.json")) {
                & npm ci
            } else {
                & npm install
            }
        } finally {
            Pop-Location
        }
    }
} else {
    Write-Host "[ok] Found frontend\node_modules" -ForegroundColor Green
}

if ($DryRun) {
    Write-Host "[dry-run] Preflight complete. Ready to free ports 8000/8080/5173 and launch all 3 services." -ForegroundColor Cyan
    exit 0
}

# 6. Free ports 8000, 8080, 5173 before launch
& (Join-Path $PSScriptRoot "stop-local.ps1")

# 7. Launch AI, Backend, and Frontend in separate PowerShell windows via -File (no quoting issues)
$launchHelper = Join-Path $PSScriptRoot "_launch-service.ps1"

Write-Host "[start] Launching AI Microservice window (http://localhost:8000)..." -ForegroundColor Cyan
Start-Process powershell -WorkingDirectory $AiDir -ArgumentList @("-NoExit", "-ExecutionPolicy", "Bypass", "-File", $launchHelper, "-Service", "ai", "-RepoRoot", $RepoRoot) | Out-Null

Write-Host "[start] Launching Spring Boot Backend window (http://localhost:8080)..." -ForegroundColor Cyan
Start-Process powershell -WorkingDirectory $BackendDir -ArgumentList @("-NoExit", "-ExecutionPolicy", "Bypass", "-File", $launchHelper, "-Service", "backend", "-RepoRoot", $RepoRoot) | Out-Null

Write-Host "[start] Launching React + Vite Frontend window (http://localhost:5173)..." -ForegroundColor Cyan
Start-Process powershell -WorkingDirectory $FrontendDir -ArgumentList @("-NoExit", "-ExecutionPolicy", "Bypass", "-File", $launchHelper, "-Service", "frontend", "-RepoRoot", $RepoRoot) | Out-Null

# 10. Wait for all 3 endpoints to become healthy
$env:NO_PROXY = "127.0.0.1,localhost"
$env:HTTP_PROXY = ""
$env:HTTPS_PROXY = ""

function Wait-Endpoint {
    param([string]$Label, [string]$Url, [int]$TimeoutSeconds = 120)
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    Write-Host ("[wait] Waiting for {0} ({1})..." -f $Label, $Url) -ForegroundColor Yellow
    while ((Get-Date) -lt $deadline) {
        try {
            $resp = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec 4
            if ([int]$resp.StatusCode -ge 200 -and [int]$resp.StatusCode -lt 300) {
                Write-Host ("[ready] {0} responded HTTP {1}" -f $Label, [int]$resp.StatusCode) -ForegroundColor Green
                return
            }
        } catch {
            Start-Sleep -Seconds 2
        }
    }
    Write-Host ("[TIMEOUT] {0} did not become ready within {1}s. Inspect its PowerShell window for errors." -f $Label, $TimeoutSeconds) -ForegroundColor Red
    exit 1
}

Wait-Endpoint "AI Service" "http://localhost:8000/health" 90
Wait-Endpoint "Spring Boot Backend" "http://localhost:8080/api/health" 150
Wait-Endpoint "React/Vite Frontend" "http://localhost:5173/" 45

# 11. Run smoke tests
if (-not $SkipSmokeTest) {
    Write-Host ""
    Write-Host "[verify] Running smoke tests..." -ForegroundColor Cyan
    & (Join-Path $PSScriptRoot "smoke-test.ps1")
    if ($LASTEXITCODE -ne 0) {
        Write-Host "[ERROR] Smoke tests failed. Review the table above and the 3 service windows." -ForegroundColor Red
        exit $LASTEXITCODE
    }
}

Write-Host ""
Write-Host "AgriNexus AI is running locally:" -ForegroundColor Green
Write-Host "  Frontend : http://localhost:5173"
Write-Host "  Backend  : http://localhost:8080/api/health"
Write-Host "  Swagger  : http://localhost:8080/swagger-ui.html"
Write-Host "  AI Model : http://localhost:8000/health"
Write-Host "  Stop all : .\scripts\stop-local.ps1"

if (-not $NoBrowser) {
    Start-Process "http://localhost:5173"
}
