param(
    [Parameter(Mandatory = $true)]
    [string]$BackendUrl,
    [Parameter(Mandatory = $true)]
    [string]$AiUrl,
    [string]$FrontendUrl = ""
)

$ErrorActionPreference = "Stop"

$cleanBackend = $BackendUrl.TrimEnd('/')
$cleanAi = $AiUrl.TrimEnd('/')
$cleanFrontend = if ($FrontendUrl) { $FrontendUrl.TrimEnd('/') } else { "" }

Write-Host "=== AgriNexus AI Expo Morning Warm-Up ===" -ForegroundColor Cyan
Write-Host "Waking Render instances cleanly with retries (allow up to ~90s for cold starts)..."
Write-Host ""

function Invoke-WarmProbe {
    param(
        [string]$Name,
        [string]$Url,
        [int]$MaxAttempts = 4,
        [int]$TimeoutSec = 45
    )

    for ($attempt = 1; $attempt -le $MaxAttempts; $attempt++) {
        $sw = [System.Diagnostics.Stopwatch]::StartNew()
        try {
            $resp = Invoke-WebRequest -Uri $Url -Method Get -TimeoutSec $TimeoutSec -UseBasicParsing
            $sw.Stop()
            return [PSCustomObject]@{
                Service    = $Name
                Status     = "READY"
                HttpStatus = [int]$resp.StatusCode
                Attempts   = $attempt
                LatencyMs  = $sw.ElapsedMilliseconds
                Details    = ($resp.Content -replace '\s+', ' ').Substring(0, [Math]::Min(70, $resp.Content.Length))
            }
        } catch {
            $sw.Stop()
            $code = 0
            if ($_.Exception.Response -and $_.Exception.Response.StatusCode) {
                $code = [int]$_.Exception.Response.StatusCode
            }
            Write-Host "  [$Name] attempt $attempt/$MaxAttempts returned HTTP=$code after $($sw.ElapsedMilliseconds)ms — retrying..." -ForegroundColor Yellow
            if ($attempt -lt $MaxAttempts) {
                Start-Sleep -Seconds 10
            } else {
                return [PSCustomObject]@{
                    Service    = $Name
                    Status     = "FAIL"
                    HttpStatus = $code
                    Attempts   = $attempt
                    LatencyMs  = $sw.ElapsedMilliseconds
                    Details    = $_.Exception.Message
                }
            }
        }
    }
}

$results = @()
$results += Invoke-WarmProbe -Name "AI /health" -Url "$cleanAi/health"
$results += Invoke-WarmProbe -Name "AI /crops" -Url "$cleanAi/crops"
$results += Invoke-WarmProbe -Name "Backend /api/health" -Url "$cleanBackend/api/health"
if ($cleanFrontend) {
    $results += Invoke-WarmProbe -Name "Frontend /" -Url "$cleanFrontend/" -MaxAttempts 2 -TimeoutSec 25
}

Write-Host ""
$results | Format-Table -AutoSize

$failed = $results | Where-Object { $_.Status -ne "READY" }
if ($failed.Count -gt 0) {
    Write-Host "Some services did not become READY. Re-run scripts\warm-up.ps1 before starting live demos." -ForegroundColor Red
    exit 1
}

Write-Host "All services warm and ready for the expo demo!" -ForegroundColor Green
exit 0
