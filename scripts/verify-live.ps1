<#
.SYNOPSIS
    Verifies live production deployments of AgriNexus AI (Render Backend, Render AI Service, Vercel Frontend).
.DESCRIPTION
    Does NOT accept, store, log, or print any password, token, or secret.
    Includes generous timeouts and up to 3 retries on initial health probes to allow free-tier Render instances to wake up.
.PARAMETER BackendUrl
    Base URL of the deployed Spring Boot backend (e.g., https://agrinexus-backend.onrender.com).
.PARAMETER AiUrl
    Base URL of the deployed Python FastAPI AI service (e.g., https://agrinexus-ai-service-rf6v.onrender.com).
.PARAMETER FrontendUrl
    Base URL of the deployed React frontend (e.g., https://agrinexus-ai-frontend.vercel.app).
#>

[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$BackendUrl,

    [Parameter(Mandatory = $true)]
    [string]$AiUrl,

    [Parameter(Mandatory = $true)]
    [string]$FrontendUrl
)

$ErrorActionPreference = "Stop"

function Normalize-BaseUrl {
    param([string]$Url)
    return $Url.Trim().TrimEnd("/")
}

$BackendUrl  = Normalize-BaseUrl $BackendUrl
$AiUrl       = Normalize-BaseUrl $AiUrl
$FrontendUrl = Normalize-BaseUrl $FrontendUrl

try {
    $feUri = [System.Uri]$FrontendUrl
    $FrontendOrigin = $feUri.GetLeftPart([System.UriPartial]::Authority)
} catch {
    $FrontendOrigin = $FrontendUrl
}

$results = New-Object System.Collections.Generic.List[object]

function Add-CheckResult {
    param([int]$CheckNum, [string]$Name, [bool]$Passed, [string]$Details)
    $status = if ($Passed) { "PASS" } else { "FAIL" }
    $color  = if ($Passed) { "Green" } else { "Red" }
    Write-Host ("[{0}] #{1} {2} - {3}" -f $status, $CheckNum, $Name, $Details) -ForegroundColor $color
    $results.Add([PSCustomObject]@{
        Check   = $CheckNum
        Name    = $Name
        Status  = $status
        Details = $Details
    })
}

function Get-HeaderValue {
    param($Headers, [string]$HeaderName)
    if ($null -eq $Headers) {
        return $null
    }
    foreach ($key in $Headers.Keys) {
        if ([string]::Equals($key, $HeaderName, [System.StringComparison]::OrdinalIgnoreCase)) {
            $val = $Headers[$key]
            if ($val -is [System.Array]) {
                return ($val -join ", ")
            }
            return [string]$val
        }
    }
    return $null
}

function Invoke-HttpRaw {
    param(
        [string]$Method = "GET",
        [string]$Uri,
        [hashtable]$Headers = @{},
        [string]$Body = $null,
        [string]$ContentType = $null,
        [int]$TimeoutSec = 60,
        [int]$MaxRetries = 0,
        [int]$RetryDelaySec = 15
    )

    $attempt = 0
    $maxAttempts = 1 + [Math]::Max(0, $MaxRetries)

    while ($attempt -lt $maxAttempts) {
        $attempt++
        try {
            $params = @{
                Method          = $Method
                Uri             = $Uri
                UseBasicParsing = $true
                TimeoutSec      = $TimeoutSec
                Headers         = $Headers
            }
            if ($null -ne $Body) {
                $params.Body = $Body
            }
            if ($ContentType) {
                $params.ContentType = $ContentType
            }
            $resp = Invoke-WebRequest @params
            return [PSCustomObject]@{
                StatusCode = [int]$resp.StatusCode
                Headers    = $resp.Headers
                Content    = $resp.Content
                Error      = $null
                Attempts   = $attempt
            }
        } catch {
            $webResp = $_.Exception.Response
            if ($null -ne $webResp) {
                $statusCode = [int]$webResp.StatusCode
                $respHeaders = @{}
                if ($null -ne $webResp.Headers) {
                    foreach ($hKey in $webResp.Headers.AllKeys) {
                        $respHeaders[$hKey] = $webResp.Headers[$hKey]
                    }
                }
                $respBody = ""
                try {
                    $stream = $webResp.GetResponseStream()
                    if ($null -ne $stream) {
                        $reader = New-Object System.IO.StreamReader($stream)
                        $respBody = $reader.ReadToEnd()
                        $reader.Close()
                    }
                } catch {
                    $respBody = ""
                }
                # Retry 502/503/504 while free-tier Render services are waking up
                if (($statusCode -ge 502 -and $statusCode -le 504) -and $attempt -lt $maxAttempts) {
                    Write-Host ("  Waiting {0}s for {1} (HTTP {2}, attempt {3}/{4})..." -f $RetryDelaySec, $Uri, $statusCode, $attempt, $maxAttempts) -ForegroundColor Yellow
                    Start-Sleep -Seconds $RetryDelaySec
                    continue
                }
                return [PSCustomObject]@{
                    StatusCode = $statusCode
                    Headers    = $respHeaders
                    Content    = $respBody
                    Error      = $_.Exception.Message
                    Attempts   = $attempt
                }
            }

            if ($attempt -lt $maxAttempts) {
                Write-Host ("  Retrying {0} in {1}s (attempt {2}/{3}): {4}" -f $Uri, $RetryDelaySec, $attempt, $maxAttempts, $_.Exception.Message) -ForegroundColor Yellow
                Start-Sleep -Seconds $RetryDelaySec
                continue
            }

            return [PSCustomObject]@{
                StatusCode = 0
                Headers    = @{}
                Content    = ""
                Error      = $_.Exception.Message
                Attempts   = $attempt
            }
        }
    }
}

Write-Host "=== AgriNexus AI Live Verification ===" -ForegroundColor Cyan
Write-Host ("Backend : {0}" -f $BackendUrl)
Write-Host ("AI      : {0}" -f $AiUrl)
Write-Host ("Frontend: {0}" -f $FrontendUrl)
Write-Host ""

# Check 1: Backend /api/health returns UP (retry up to 3 times for Render cold start)
$beHealth = Invoke-HttpRaw -Method "GET" -Uri "$BackendUrl/api/health" -TimeoutSec 75 -MaxRetries 3 -RetryDelaySec 20
$ok1 = $false
$detail1 = if ($beHealth.Error -and $beHealth.StatusCode -eq 0) { $beHealth.Error } else { "HTTP $($beHealth.StatusCode)" }
if ($beHealth.StatusCode -eq 200 -and $beHealth.Content) {
    try {
        $json = $beHealth.Content | ConvertFrom-Json
        $ok1 = ($json.status -eq "UP")
        $detail1 = "HTTP 200, status=$($json.status), attempts=$($beHealth.Attempts)"
    } catch {
        $detail1 = "HTTP 200, invalid JSON"
    }
}
Add-CheckResult 1 "Backend /api/health" $ok1 $detail1

# Check 2: AI /health returns healthy with 38 classes (retry up to 3 times for Render cold start)
$aiHealth = Invoke-HttpRaw -Method "GET" -Uri "$AiUrl/health" -TimeoutSec 75 -MaxRetries 3 -RetryDelaySec 20
$ok2 = $false
$detail2 = if ($aiHealth.Error -and $aiHealth.StatusCode -eq 0) { $aiHealth.Error } else { "HTTP $($aiHealth.StatusCode)" }
if ($aiHealth.StatusCode -eq 200 -and $aiHealth.Content) {
    try {
        $json = $aiHealth.Content | ConvertFrom-Json
        $ok2 = ($json.status -eq "healthy") -and ([int]$json.supported_classes -eq 38)
        $detail2 = "HTTP 200, status=$($json.status), supported_classes=$($json.supported_classes), attempts=$($aiHealth.Attempts)"
    } catch {
        $detail2 = "HTTP 200, invalid JSON"
    }
}
Add-CheckResult 2 "AI /health (38 classes)" $ok2 $detail2

# Check 3: Frontend root (/) and SPA rewrite (/register) return 200
$feRoot = Invoke-HttpRaw -Method "GET" -Uri "$FrontendUrl/" -TimeoutSec 45 -MaxRetries 2 -RetryDelaySec 10
$feRegister = Invoke-HttpRaw -Method "GET" -Uri "$FrontendUrl/register" -TimeoutSec 45 -MaxRetries 1 -RetryDelaySec 5
$ok3 = ($feRoot.StatusCode -eq 200) -and ($feRegister.StatusCode -eq 200)
$rootInfo = if ($feRoot.Error -and $feRoot.StatusCode -eq 0) { $feRoot.Error } else { "HTTP $($feRoot.StatusCode)" }
$regInfo = if ($feRegister.Error -and $feRegister.StatusCode -eq 0) { $feRegister.Error } else { "HTTP $($feRegister.StatusCode)" }
Add-CheckResult 3 "Frontend root & /register SPA" $ok3 ("/ -> {0}, /register -> {1}" -f $rootInfo, $regInfo)

# Check 4: CORS preflight from allowed frontend origin returns exact Access-Control-Allow-Origin
$allowedCorsHeaders = @{
    "Origin"                         = $FrontendOrigin
    "Access-Control-Request-Method"  = "POST"
    "Access-Control-Request-Headers" = "content-type,authorization"
}
$corsOkResp = Invoke-HttpRaw -Method "OPTIONS" -Uri "$BackendUrl/api/auth/login" -Headers $allowedCorsHeaders -TimeoutSec 45
$acaoAllowed = Get-HeaderValue $corsOkResp.Headers "Access-Control-Allow-Origin"
$ok4 = (($corsOkResp.StatusCode -eq 200 -or $corsOkResp.StatusCode -eq 204) -and ($acaoAllowed -eq $FrontendOrigin))
$detail4 = if ($corsOkResp.StatusCode -eq 0) { $corsOkResp.Error } else { "HTTP $($corsOkResp.StatusCode), ACAO=$acaoAllowed" }
Add-CheckResult 4 "CORS preflight (allowed origin)" $ok4 $detail4

# Check 5: CORS preflight from unknown origin does NOT return Access-Control-Allow-Origin
$unknownCorsHeaders = @{
    "Origin"                         = "https://unknown-origin.example.invalid"
    "Access-Control-Request-Method"  = "POST"
    "Access-Control-Request-Headers" = "content-type,authorization"
}
$corsBadResp = Invoke-HttpRaw -Method "OPTIONS" -Uri "$BackendUrl/api/auth/login" -Headers $unknownCorsHeaders -TimeoutSec 45
$acaoUnknown = Get-HeaderValue $corsBadResp.Headers "Access-Control-Allow-Origin"
$ok5 = ($corsBadResp.StatusCode -ne 0) -and ([string]::IsNullOrWhiteSpace($acaoUnknown))
$detail5 = if ($corsBadResp.StatusCode -eq 0) { $corsBadResp.Error } else { "HTTP $($corsBadResp.StatusCode), ACAO=$(if ($acaoUnknown) { $acaoUnknown } else { '<none>' })" }
Add-CheckResult 5 "CORS preflight (unknown origin rejected)" $ok5 $detail5

# Check 6: Swagger UI (/swagger-ui/index.html) is disabled in prod
$swaggerResp = Invoke-HttpRaw -Method "GET" -Uri "$BackendUrl/swagger-ui/index.html" -TimeoutSec 45
$ok6 = ($swaggerResp.StatusCode -eq 404 -or $swaggerResp.StatusCode -eq 401 -or $swaggerResp.StatusCode -eq 403)
$detail6 = if ($swaggerResp.StatusCode -eq 0) { $swaggerResp.Error } else { "HTTP $($swaggerResp.StatusCode)" }
Add-CheckResult 6 "Swagger UI disabled in prod" $ok6 $detail6

# Check 7: Unauthenticated /api/admin/analytics returns 401
$adminUnauth = Invoke-HttpRaw -Method "GET" -Uri "$BackendUrl/api/admin/analytics" -TimeoutSec 45
$ok7 = ($adminUnauth.StatusCode -eq 401)
$detail7 = if ($adminUnauth.StatusCode -eq 0) { $adminUnauth.Error } else { "HTTP $($adminUnauth.StatusCode)" }
Add-CheckResult 7 "Unauthenticated /api/admin/analytics -> 401" $ok7 $detail7

# Check 8: Legacy/unaccepted login probe for admin@agrinexus.com is rejected (never stores or prints passwords)
$probeCredential = if ($env:LEGACY_DEMO_PROBE) { $env:LEGACY_DEMO_PROBE } else { "REDACTED-legacy-demo-check" }
$probePayload = @{
    email    = "admin@agrinexus.com"
    password = $probeCredential
} | ConvertTo-Json -Compress
$loginProbeResp = Invoke-HttpRaw -Method "POST" -Uri "$BackendUrl/api/auth/login" -Body $probePayload -ContentType "application/json" -TimeoutSec 45
$ok8 = ($loginProbeResp.StatusCode -eq 400 -or $loginProbeResp.StatusCode -eq 401 -or $loginProbeResp.StatusCode -eq 403)
$detail8 = if ($loginProbeResp.StatusCode -eq 0) { $loginProbeResp.Error } else { "HTTP $($loginProbeResp.StatusCode) (login rejected)" }
Add-CheckResult 8 "Legacy admin demo login rejected" $ok8 $detail8

Write-Host ""
Write-Host "=== Summary ===" -ForegroundColor Cyan
$results | Format-Table -AutoSize

$failed = @($results | Where-Object { $_.Status -eq "FAIL" }).Count
if ($failed -gt 0) {
    Write-Host ("{0} check(s) FAILED." -f $failed) -ForegroundColor Red
    exit 1
}

Write-Host "All 8 live verification checks PASSED." -ForegroundColor Green
exit 0
