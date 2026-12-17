param(
    [string]$BaseUrl = ""
)

$ErrorActionPreference = "Stop"

$repoRoot = Split-Path -Parent $PSScriptRoot
$frontendDir = Join-Path $repoRoot "frontend"
$captureScript = Join-Path $PSScriptRoot "capture-screenshots.mjs"

if (-not (Test-Path $captureScript)) {
    Write-Host "ERROR: Missing $captureScript" -ForegroundColor Red
    exit 1
}

$serverProcess = $null
try {
    if (-not $BaseUrl) {
        $port = 4181
        $BaseUrl = "http://127.0.0.1:$port"
        Write-Host "Starting temporary Vite preview server at $BaseUrl..." -ForegroundColor Cyan
        $serverProcess = Start-Process -FilePath "cmd.exe" `
            -ArgumentList "/c", "npx vite preview --host 127.0.0.1 --port $port --strictPort" `
            -WorkingDirectory $frontendDir `
            -WindowStyle Hidden `
            -PassThru

        $ready = $false
        for ($i = 0; $i -lt 30; $i++) {
            try {
                $resp = Invoke-WebRequest -Uri $BaseUrl -TimeoutSec 2 -UseBasicParsing
                if ($resp.StatusCode -eq 200) {
                    $ready = $true
                    break
                }
            } catch {
                Start-Sleep -Milliseconds 500
            }
        }
        if (-not $ready) {
            throw "Timed out waiting for temporary Vite preview server at $BaseUrl"
        }
    }

    $env:CAPTURE_BASE_URL = $BaseUrl
    $env:NO_PROXY = "127.0.0.1,localhost"
    $env:HTTP_PROXY = ""
    $env:HTTPS_PROXY = ""
    & node $captureScript
    if ($LASTEXITCODE -ne 0) {
        exit $LASTEXITCODE
    }
    Write-Host "Screenshots saved to docs\screenshots\" -ForegroundColor Green
} finally {
    if ($serverProcess -and -not $serverProcess.HasExited) {
        Stop-Process -Id $serverProcess.Id -Force -ErrorAction SilentlyContinue
    }
}
