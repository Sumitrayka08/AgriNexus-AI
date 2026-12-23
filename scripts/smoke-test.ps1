<#
.SYNOPSIS
    Runs live smoke tests against the locally running AgriNexus AI stack (8000, 8080, 5173).
.DESCRIPTION
    Runnable standalone from any directory. Reads demo credentials from backend\.env.local
    and never prints passwords or JWT tokens.
#>

$ErrorActionPreference = "Stop"

$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$BackendEnvPath = Join-Path $RepoRoot "backend\.env.local"
$FrontendEnvPath = Join-Path $RepoRoot "frontend\.env.local"
$SampleImagePath = Join-Path $RepoRoot "frontend\e2e\fixtures\sample-leaf.png"

# Ensure local requests never go through an outbound system HTTP proxy
$env:NO_PROXY = "127.0.0.1,localhost"
$env:HTTP_PROXY = ""
$env:HTTPS_PROXY = ""

function Read-DotEnvMap {
    param([string]$FilePath)
    $map = @{}
    if (-not (Test-Path $FilePath)) {
        return $map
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
        $map[$key] = $val
    }
    return $map
}

$backendEnv = Read-DotEnvMap $BackendEnvPath
$frontendEnv = Read-DotEnvMap $FrontendEnvPath

$farmerPass = if ($backendEnv.ContainsKey("FARMER_PASSWORD") -and $backendEnv["FARMER_PASSWORD"]) { $backendEnv["FARMER_PASSWORD"] } else { $env:FARMER_PASSWORD }
$expertPass = if ($backendEnv.ContainsKey("EXPERT_PASSWORD") -and $backendEnv["EXPERT_PASSWORD"]) { $backendEnv["EXPERT_PASSWORD"] } else { $env:EXPERT_PASSWORD }
$adminPass  = if ($backendEnv.ContainsKey("ADMIN_PASSWORD")  -and $backendEnv["ADMIN_PASSWORD"])  { $backendEnv["ADMIN_PASSWORD"] }  else { $env:ADMIN_PASSWORD }

$results = New-Object System.Collections.Generic.List[object]

function Add-CheckResult {
    param([int]$Num, [string]$Name, [bool]$Passed, [string]$Details)
    $status = if ($Passed) { "PASS" } else { "FAIL" }
    $color = if ($Passed) { "Green" } else { "Red" }
    Write-Host ("[{0}] #{1} {2} - {3}" -f $status, $Num, $Name, $Details) -ForegroundColor $color
    $results.Add([PSCustomObject]@{
        Check   = $Num
        Name    = $Name
        Status  = $status
        Details = $Details
    })
}

function Invoke-JsonApi {
    param(
        [string]$Method,
        [string]$Url,
        [object]$Body = $null,
        [hashtable]$Headers = @{}
    )
    $params = @{
        Method          = $Method
        Uri             = $Url
        UseBasicParsing = $true
        TimeoutSec      = 20
        Headers         = $Headers
    }
    if ($null -ne $Body) {
        $params.ContentType = "application/json"
        $params.Body = ($Body | ConvertTo-Json -Depth 10)
    }
    return Invoke-WebRequest @params
}

# Check 1: AI /health returns healthy with 38 classes
try {
    $aiResp = (Invoke-WebRequest -Uri "http://localhost:8000/health" -UseBasicParsing -TimeoutSec 10).Content | ConvertFrom-Json
    $ok1 = ($aiResp.status -eq "healthy") -and ([int]$aiResp.supported_classes -eq 38)
    Add-CheckResult 1 "AI Service /health" $ok1 ("status={0}, supported_classes={1}, model={2}" -f $aiResp.status, $aiResp.supported_classes, $aiResp.model)
} catch {
    Add-CheckResult 1 "AI Service /health" $false $_.Exception.Message
}

# Check 2: Backend /api/health returns UP
try {
    $beResp = (Invoke-WebRequest -Uri "http://localhost:8080/api/health" -UseBasicParsing -TimeoutSec 10).Content | ConvertFrom-Json
    $ok2 = ($beResp.status -eq "UP")
    Add-CheckResult 2 "Backend /api/health" $ok2 ("status={0}" -f $beResp.status)
} catch {
    Add-CheckResult 2 "Backend /api/health" $false $_.Exception.Message
}

# Check 3: CORS preflight OPTIONS from http://localhost:5173 to /api/auth/login
try {
    $preflightHeaders = @{
        "Origin"                         = "http://localhost:5173"
        "Access-Control-Request-Method"  = "POST"
        "Access-Control-Request-Headers" = "content-type,authorization"
    }
    $optResp = Invoke-WebRequest -Method OPTIONS -Uri "http://localhost:8080/api/auth/login" -Headers $preflightHeaders -UseBasicParsing -TimeoutSec 10
    $acao = $optResp.Headers["Access-Control-Allow-Origin"]
    $acam = $optResp.Headers["Access-Control-Allow-Methods"]
    $acac = $optResp.Headers["Access-Control-Allow-Credentials"]
    $ok3 = ($optResp.StatusCode -eq 200 -or $optResp.StatusCode -eq 204) -and ($acao -eq "http://localhost:5173")
    Add-CheckResult 3 "CORS Preflight (http://localhost:5173)" $ok3 ("HTTP={0}, ACAO={1}, ACAM={2}, ACAC={3}" -f $optResp.StatusCode, $acao, $acam, $acac)
} catch {
    Add-CheckResult 3 "CORS Preflight (http://localhost:5173)" $false $_.Exception.Message
}

# Check 4: Login for farmer, expert, admin + /api/auth/me
$farmerToken = $null
$adminToken = $null
try {
    if (-not $farmerPass -or -not $expertPass -or -not $adminPass) {
        throw "Demo credentials missing in backend\.env.local (FARMER_PASSWORD, EXPERT_PASSWORD, ADMIN_PASSWORD)"
    }
    $farmerLogin = (Invoke-JsonApi POST "http://localhost:8080/api/auth/login" @{ email = "farmer@agrinexus.com"; password = $farmerPass }).Content | ConvertFrom-Json
    $expertLogin = (Invoke-JsonApi POST "http://localhost:8080/api/auth/login" @{ email = "expert@agrinexus.com"; password = $expertPass }).Content | ConvertFrom-Json
    $adminLogin  = (Invoke-JsonApi POST "http://localhost:8080/api/auth/login" @{ email = "admin@agrinexus.com";  password = $adminPass }).Content | ConvertFrom-Json

    $farmerToken = $farmerLogin.token
    $adminToken = $adminLogin.token
    $meResp = (Invoke-JsonApi GET "http://localhost:8080/api/auth/me" $null @{ Authorization = "Bearer $farmerToken" }).Content | ConvertFrom-Json

    $ok4 = ($farmerToken.Length -gt 10) -and ($expertLogin.token.Length -gt 10) -and ($adminToken.Length -gt 10) -and ($meResp.role -eq "FARMER")
    Add-CheckResult 4 "All 3 Logins + /api/auth/me" $ok4 ("farmer={0}, expert={1}, admin={2}, me.role={3}" -f $farmerLogin.user.role, $expertLogin.user.role, $adminLogin.user.role, $meResp.role)
} catch {
    Add-CheckResult 4 "All 3 Logins + /api/auth/me" $false $_.Exception.Message
}

# Check 5: RBAC - Farmer gets 403 on /api/admin/analytics, Admin gets 200
try {
    if (-not $farmerToken -or -not $adminToken) { throw "Skipped because login failed" }
    $farmerStatus = 0
    try {
        $r = Invoke-JsonApi GET "http://localhost:8080/api/admin/analytics" $null @{ Authorization = "Bearer $farmerToken" }
        $farmerStatus = [int]$r.StatusCode
    } catch {
        if ($_.Exception.Response) {
            $farmerStatus = [int]$_.Exception.Response.StatusCode
        } else {
            throw
        }
    }
    $adminResp = Invoke-JsonApi GET "http://localhost:8080/api/admin/analytics" $null @{ Authorization = "Bearer $adminToken" }
    $ok5 = ($farmerStatus -eq 403) -and ([int]$adminResp.StatusCode -eq 200)
    Add-CheckResult 5 "RBAC (/api/admin/analytics)" $ok5 ("farmerHTTP={0}, adminHTTP={1}" -f $farmerStatus, [int]$adminResp.StatusCode)
} catch {
    Add-CheckResult 5 "RBAC (/api/admin/analytics)" $false $_.Exception.Message
}

# Check 6: Farm + Crop creation, Recommendation, and Leaf Disease Image Scan
try {
    if (-not $farmerToken) { throw "Skipped because farmer login failed" }
    $farmerHeaders = @{ Authorization = "Bearer $farmerToken" }

    $farm = (Invoke-JsonApi POST "http://localhost:8080/api/farms" @{
        farmName = "Smoke Test Farm"
        location = "Nashik"
        area = 4.0
        soilType = "Loamy"
        irrigationMethod = "Drip"
        latitude = 20.0
        longitude = 73.78
    } $farmerHeaders).Content | ConvertFrom-Json

    $crop = (Invoke-JsonApi POST "http://localhost:8080/api/crops" @{
        farmId = $farm.id
        cropName = "Tomato"
        variety = "Hybrid"
        season = "Kharif"
        status = "GROWING"
    } $farmerHeaders).Content | ConvertFrom-Json

    $rec = (Invoke-JsonApi POST "http://localhost:8080/api/recommendations" @{
        soilType = "Loamy"
        ph = 6.5
        nitrogen = 85
        phosphorus = 45
        potassium = 50
        temperature = 27
        humidity = 70
        rainfall = 120
        season = "Kharif"
        farmId = $farm.id
        useLiveWeather = $true
    } $farmerHeaders).Content | ConvertFrom-Json

    if (-not (Test-Path $SampleImagePath)) {
        throw "Sample leaf image missing at $SampleImagePath"
    }
    Add-Type -AssemblyName System.Net.Http
    $httpClient = [System.Net.Http.HttpClient]::new()
    try {
        $httpClient.DefaultRequestHeaders.Authorization = [System.Net.Http.Headers.AuthenticationHeaderValue]::new("Bearer", $farmerToken)
        $multipart = [System.Net.Http.MultipartFormDataContent]::new()
        $fileBytes = [System.IO.File]::ReadAllBytes($SampleImagePath)
        $byteContent = [System.Net.Http.ByteArrayContent]::new($fileBytes)
        $byteContent.Headers.ContentType = [System.Net.Http.Headers.MediaTypeHeaderValue]::Parse("image/png")
        $multipart.Add($byteContent, "file", "sample-leaf.png")
        $imgResp = $httpClient.PostAsync("http://localhost:8080/api/crop-image/analyze?gradcam=true", $multipart).GetAwaiter().GetResult()
        $imgBody = $imgResp.Content.ReadAsStringAsync().GetAwaiter().GetResult()
        if (-not $imgResp.IsSuccessStatusCode) {
            throw ("Image analyze returned HTTP {0}: {1}" -f [int]$imgResp.StatusCode, $imgBody)
        }
        $analysis = $imgBody | ConvertFrom-Json
    } finally {
        $httpClient.Dispose()
    }

    $ok6 = ($farm.id -gt 0) -and ($crop.id -gt 0) -and (-not [string]::IsNullOrWhiteSpace($rec.recommendedCrop)) -and (-not [string]::IsNullOrWhiteSpace($analysis.disease))
    Add-CheckResult 6 "Farm/Crop/Recommendation/Disease E2E" $ok6 ("farmId={0}, cropId={1}, rec={2}, disease={3} ({4}%)" -f $farm.id, $crop.id, $rec.recommendedCrop, $analysis.disease, $analysis.confidence)
} catch {
    Add-CheckResult 6 "Farm/Crop/Recommendation/Disease E2E" $false $_.Exception.Message
}

# Check 7: Frontend dev server serving + live resolved API base URL check
try {
    $feRoot = Invoke-WebRequest -Uri "http://localhost:5173/" -UseBasicParsing -TimeoutSec 10
    $apiJsModule = (Invoke-WebRequest -Uri "http://localhost:5173/src/services/api.js" -UseBasicParsing -TimeoutSec 10).Content

    $resolvedApi = $null
    if ($apiJsModule -match 'VITE_API_BASE_URL\s*:\s*"([^"]+)"') {
        $resolvedApi = $Matches[1]
    } elseif ($frontendEnv.ContainsKey("VITE_API_BASE_URL") -and $frontendEnv["VITE_API_BASE_URL"]) {
        $resolvedApi = $frontendEnv["VITE_API_BASE_URL"]
    } elseif ($apiJsModule -match '(http://localhost:8080/api)') {
        $resolvedApi = $Matches[1]
    }

    $ok7 = ([int]$feRoot.StatusCode -eq 200) -and ($resolvedApi -eq "http://localhost:8080/api")
    Add-CheckResult 7 "Frontend Serving & API URL" $ok7 ("HTTP={0}, resolvedApiUrl={1}" -f [int]$feRoot.StatusCode, $resolvedApi)
} catch {
    Add-CheckResult 7 "Frontend Serving & API URL" $false $_.Exception.Message
}

# Check 8: Phases G-I Verification (Spray Window, Voice Intent, Brief, Schemes, Loss Verify, Equipment & Pooling)
try {
    $spray = (Invoke-JsonApi GET "http://localhost:8080/api/advice/spray-window?crop=Tomato&lang=en" $null $farmerHeaders).Content | ConvertFrom-Json
    $voiceQ = (Invoke-JsonApi POST "http://localhost:8080/api/voice/query" @{ text = "If it rains tomorrow when should I spray?"; lang = "en" } $farmerHeaders).Content | ConvertFrom-Json
    $brief = (Invoke-JsonApi GET "http://localhost:8080/api/brief/today?lang=en" $null $farmerHeaders).Content | ConvertFrom-Json
    $matched = (Invoke-JsonApi GET "http://localhost:8080/api/schemes/matched?lang=en" $null $farmerHeaders).Content | ConvertFrom-Json
    $eqSearch = (Invoke-JsonApi GET "http://localhost:8080/api/equipment" $null $farmerHeaders).Content | ConvertFrom-Json
    $poolSearch = (Invoke-JsonApi GET "http://localhost:8080/api/pools" $null $farmerHeaders).Content | ConvertFrom-Json

    $ok8 = (-not [string]::IsNullOrWhiteSpace($spray.currentStatus)) -and
           ($voiceQ.intent -eq "SPRAY_WINDOW") -and
           (-not [string]::IsNullOrWhiteSpace($brief.spokenText)) -and
           ($matched.schemes.Count -ge 1) -and
           ($null -ne $eqSearch) -and
           ($null -ne $poolSearch)
    Add-CheckResult 8 "Phases G-I Voice/Spray/Schemes/Marketplace" $ok8 ("spray={0}, voice={1}, schemes={2}" -f $spray.currentStatus, $voiceQ.intent, $matched.schemes.Count)
} catch {
    Add-CheckResult 8 "Phases G-I Voice/Spray/Schemes/Marketplace" $false $_.Exception.Message
}

# Check 9: Phases L-M Features (Public Status, Draft Import -> Verify Workflow, Localized Alerts)
try {
    $pubSt = (Invoke-WebRequest -Uri "http://localhost:8080/api/public/status" -UseBasicParsing -TimeoutSec 10).Content | ConvertFrom-Json
    $adminHeaders = @{ Authorization = "Bearer $adminToken" }
    $draftRes = (Invoke-JsonApi POST "http://localhost:8080/api/admin/schemes/import-drafts" @{} $adminHeaders).Content | ConvertFrom-Json
    $alertsHi = (Invoke-JsonApi GET "http://localhost:8080/api/alerts?lang=hi" $null $farmerHeaders).Content | ConvertFrom-Json
    $allMatched = (Invoke-JsonApi GET "http://localhost:8080/api/schemes/matched?lang=en" $null $farmerHeaders).Content | ConvertFrom-Json
    $hasDraftExposed = @($allMatched.schemes | Where-Object { $_.status -eq "DRAFT" }).Count -gt 0

    $ok9 = ($pubSt.status -eq "UP") -and (-not $hasDraftExposed) -and ($null -ne $draftRes.totalDrafts) -and ($alertsHi.generatedAtIst -match "IST")
    Add-CheckResult 9 "Phases L-M Public Status / Draft Isolation / IST Alerts" $ok9 ("status={0}, totalDrafts={1}, draftHidden={2}" -f $pubSt.status, $draftRes.totalDrafts, (-not $hasDraftExposed))
} catch {
    Add-CheckResult 9 "Phases L-M Public Status / Draft Isolation / IST Alerts" $false $_.Exception.Message
}

Write-Host ""
Write-Host "=== Smoke Test Summary ===" -ForegroundColor Cyan
$results | Format-Table -AutoSize

$failed = ($results | Where-Object { $_.Status -ne "PASS" } | Measure-Object).Count
if ($failed -gt 0) {
    Write-Error ("{0} smoke test check(s) failed." -f $failed)
    exit 1
}

Write-Host ("All {0} smoke tests passed!" -f $results.Count) -ForegroundColor Green
exit 0
