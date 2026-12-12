<#
.SYNOPSIS
    Stops AgriNexus AI local services listening on ports 8000, 8080, and 5173.
.DESCRIPTION
    Safe to run from any working directory. Stops only processes currently listening
    on the AI service (8000), Spring Boot backend (8080), and Vite frontend (5173) ports.
#>

$ErrorActionPreference = "Continue"
$Ports = @(8000, 8080, 5173)
$StoppedIds = @{}

Write-Host "Checking AgriNexus AI local ports (8000, 8080, 5173)..." -ForegroundColor Cyan

foreach ($port in $Ports) {
    $conns = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
    if (-not $conns) {
        Write-Host ("  [ok] Port {0} is already free." -f $port) -ForegroundColor DarkGray
        continue
    }

    foreach ($c in $conns) {
        $procId = [int]$c.OwningProcess
        if ($procId -le 0 -or $StoppedIds.ContainsKey($procId)) {
            continue
        }
        $proc = Get-Process -Id $procId -ErrorAction SilentlyContinue
        $procName = if ($proc) { $proc.ProcessName } else { "unknown" }
        try {
            Stop-Process -Id $procId -Force -ErrorAction Stop
            $StoppedIds[$procId] = $true
            Write-Host ("  [stopped] Port {0}: {1} (PID {2})" -f $port, $procName, $procId) -ForegroundColor Yellow
        } catch {
            Write-Warning ("  Failed to stop PID {0} ({1}) on port {2}: {3}" -f $procId, $procName, $port, $_.Exception.Message)
        }
    }
}

Start-Sleep -Milliseconds 300
Write-Host "Done stopping local services." -ForegroundColor Green
