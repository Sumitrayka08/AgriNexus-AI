<#
.SYNOPSIS
    Re-runnable no-login external verifier for AgriNexus AI production deployments.
.DESCRIPTION
    Checks Backend, AI Service, and Frontend routes/CORS/headers using 90s cold-start
    timeouts and retries. Never requires credentials and never prints secrets.
#>
param(
    [string]$BackendUrl = "https://backend-2-w4b0.onrender.com",
    [string]$AiUrl = "https://agrinexus-ai-service-rf6v.onrender.com",
    [string]$FrontendUrl = "https://agrinexus-ai-frontend.vercel.app"
)

$ErrorActionPreference = "Continue"
$env:HTTP_PROXY = ""
$env:HTTPS_PROXY = ""

$be = $BackendUrl.TrimEnd('/')
$ai = $AiUrl.TrimEnd('/')
$fe = $FrontendUrl.TrimEnd('/')

$results = New-Object System.Collections.Generic.List[object]

function Add-LiveRow {
    param([string]$Check, [bool]$Passed, [int]$StatusCode, [long]$LatencyMs, [string]$Details)
    $results.Add([PSCustomObject]@{
        Check      = $Check
        Result     = if ($Passed) { "PASS" } else { "FAIL" }
        HttpStatus = $StatusCode
        LatencyMs  = $LatencyMs
        Details    = $Details
    })
}

function Invoke-WithColdRetry {
    param([string]$Method, [string]$Url, [hashtable]$Headers = @{}, [int]$MaxAttempts = 3)
    for ($i = 1; $i -le $MaxAttempts; $i++) {
        $sw = [System.Diagnostics.Stopwatch]::StartNew()
        try {
            $resp = Invoke-WebRequest -Method $Method -Uri $Url -Headers $Headers -TimeoutSec 90 -UseBasicParsing
            $sw.Stop()
            return @{ Ok = $true; Status = [int]$resp.StatusCode; Headers = $resp.Headers; Content = $resp.Content; Ms = $sw.ElapsedMilliseconds; Error = "" }
        } catch {
            $sw.Stop()
            $code = 0
            if ($_.Exception.Response -and $_.Exception.Response.StatusCode) {
                $code = [int]$_.Exception.Response.StatusCode
            }
            if ($code -ge 400 -and $code -lt 500 -and $i -eq 1) {
                return @{ Ok = $false; Status = $code; Headers = @{}; Content = ""; Ms = $sw.ElapsedMilliseconds; Error = $_.Exception.Message }
            }
            if ($i -eq $MaxAttempts) {
                return @{ Ok = $false; Status = $code; Headers = @{}; Content = ""; Ms = $sw.ElapsedMilliseconds; Error = $_.Exception.Message }
            }
            Start-Sleep -Seconds 5
        }
    }
}

# 1. Backend /api/health + X-Request-Id
$rHealth = Invoke-WithColdRetry "GET" "$be/api/health"
$xReqId = $null
if ($rHealth.Ok -and $rHealth.Headers) { $xReqId = $rHealth.Headers["X-Request-Id"] }
$up = $false
if ($rHealth.Ok -and $rHealth.Content) {
    try { $up = ((($rHealth.Content | ConvertFrom-Json).status) -eq "UP") } catch { $up = $false }
}
Add-LiveRow "Backend GET /api/health" ($rHealth.Ok -and $up -and -not [string]::IsNullOrWhiteSpace($xReqId)) $rHealth.Status $rHealth.Ms ("X-Request-Id=" + ($xReqId -join ","))

# 2. Public status endpoint (if deployed)
$rPub = Invoke-WithColdRetry "GET" "$be/api/public/status" @{} 1
Add-LiveRow "Backend GET /api/public/status" ($rPub.Ok -and $rPub.Status -eq 200) $rPub.Status $rPub.Ms $rPub.Error

# 3. Swagger & OpenAPI disabled in prod
$rSwag = Invoke-WithColdRetry "GET" "$be/swagger-ui/index.html" @{} 1
$rDocs = Invoke-WithColdRetry "GET" "$be/v3/api-docs" @{} 1
Add-LiveRow "Swagger disabled in prod" (-not $rSwag.Ok -and ($rSwag.Status -eq 404 -or $rSwag.Status -eq 401 -or $rSwag.Status -eq 403)) $rSwag.Status $rSwag.Ms "Expected non-200"
Add-LiveRow "OpenAPI docs disabled in prod" (-not $rDocs.Ok -and ($rDocs.Status -eq 404 -or $rDocs.Status -eq 401 -or $rDocs.Status -eq 403)) $rDocs.Status $rDocs.Ms "Expected non-200"

# 4. Unauthenticated admin returns 401
$rAdm = Invoke-WithColdRetry "GET" "$be/api/admin/analytics" @{} 1
Add-LiveRow "Unauth /api/admin/analytics -> 401" ($rAdm.Status -eq 401) $rAdm.Status $rAdm.Ms $rAdm.Error

# 5. CORS allowed origin & rejected evil origin
$corsOkHeaders = @{ "Origin" = $fe; "Access-Control-Request-Method" = "POST"; "Access-Control-Request-Headers" = "content-type,authorization" }
$rCorsOk = Invoke-WithColdRetry "OPTIONS" "$be/api/auth/login" $corsOkHeaders 2
$acaoOk = if ($rCorsOk.Headers -and $rCorsOk.Headers["Access-Control-Allow-Origin"]) { [string]$rCorsOk.Headers["Access-Control-Allow-Origin"] } else { "" }
Add-LiveRow "CORS allows Vercel origin" ($rCorsOk.Ok -and $acaoOk -eq $fe) $rCorsOk.Status $rCorsOk.Ms ("ACAO=" + $acaoOk)

$corsEvilHeaders = @{ "Origin" = "https://evil.example.com"; "Access-Control-Request-Method" = "POST" }
$rCorsEvil = Invoke-WithColdRetry "OPTIONS" "$be/api/auth/login" $corsEvilHeaders 1
$acaoEvil = if ($rCorsEvil.Headers -and $rCorsEvil.Headers["Access-Control-Allow-Origin"]) { [string]$rCorsEvil.Headers["Access-Control-Allow-Origin"] } else { "" }
Add-LiveRow "CORS rejects unknown origin" ([string]::IsNullOrEmpty($acaoEvil)) $rCorsEvil.Status $rCorsEvil.Ms ("ACAO=" + $acaoEvil)

# 6. AI service /health (38 classes), /model-info, /crops
$rAi = Invoke-WithColdRetry "GET" "$ai/health"
$aiOk = $false
$aiCls = 0
if ($rAi.Ok -and $rAi.Content) {
    try {
        $j = $rAi.Content | ConvertFrom-Json
        $aiCls = [int]$j.supported_classes
        $aiOk = ($j.status -eq "healthy" -and $aiCls -eq 38)
    } catch { $aiOk = $false }
}
Add-LiveRow "AI GET /health (38 classes)" $aiOk $rAi.Status $rAi.Ms ("classes=" + $aiCls)

$rAiInfo = Invoke-WithColdRetry "GET" "$ai/model-info" @{} 2
$rAiCrops = Invoke-WithColdRetry "GET" "$ai/crops" @{} 2
Add-LiveRow "AI GET /model-info & /crops" ($rAiInfo.Ok -and $rAiCrops.Ok) $rAiInfo.Status ($rAiInfo.Ms + $rAiCrops.Ms) "Model metadata & crop filter list"

# 7. Frontend public routes, PWA assets, and target backend bundle check
foreach ($path in @("/", "/login", "/register", "/verify/SAMPLE-CHECK", "/manifest.webmanifest", "/sw.js")) {
    $rFe = Invoke-WithColdRetry "GET" "$fe$path" @{} 2
    Add-LiveRow "Frontend GET $path" ($rFe.Ok -and $rFe.Status -eq 200) $rFe.Status $rFe.Ms ("len=" + $rFe.Content.Length)
    if ($path -eq "/" -and $rFe.Ok -and $rFe.Content -match '/assets/(index-[A-Za-z0-9_-]+\.js)') {
        $jsFile = $Matches[1]
        $rJs = Invoke-WithColdRetry "GET" "$fe/assets/$jsFile" @{} 2
        $hasProdApi = $rJs.Ok -and $rJs.Content.Contains("backend-2-w4b0.onrender.com") -and (-not $rJs.Content.Contains("localhost:8080"))
        Add-LiveRow "Frontend bundle references production API" $hasProdApi $rJs.Status $rJs.Ms $jsFile
    }
}

Write-Host ""
Write-Host "=== AgriNexus AI External Live Verification ===" -ForegroundColor Cyan
$results | Format-Table -AutoSize

$failed = ($results | Where-Object { $_.Result -ne "PASS" } | Measure-Object).Count
if ($failed -gt 0) {
    Write-Host ("FAILED checks: {0}" -f $failed) -ForegroundColor Red
    exit 1
}

Write-Host ("All {0} no-login external checks PASSED." -f $results.Count) -ForegroundColor Green
exit 0
