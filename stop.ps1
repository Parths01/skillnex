# ============================================================
# SKILLNEX – Stop All Services (Backend & Frontend)
# ============================================================
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "   Stopping Skillnex AI Learning Platform " -ForegroundColor Red
Write-Host "==========================================" -ForegroundColor Cyan

# 1. Stop backend processes on port 8085
Write-Host "`n[1/3] Terminating services on port 8085 (Backend)..." -ForegroundColor Yellow
$backendConns = Get-NetTCPConnection -LocalPort 8085 -ErrorAction SilentlyContinue
if ($backendConns) {
    $pids = $backendConns | Select-Object -ExpandProperty OwningProcess -Unique
    foreach ($p in $pids) {
        try {
            Stop-Process -Id $p -Force -ErrorAction SilentlyContinue
            Write-Host "  -> Stopped process PID $p" -ForegroundColor Green
        } catch {}
    }
} else {
    Write-Host "  -> Port 8085 is free." -ForegroundColor Gray
}

# 2. Stop frontend processes on ports 5173 / 5174
Write-Host "`n[2/3] Terminating services on ports 5173/5174 (Frontend)..." -ForegroundColor Yellow
foreach ($port in @(5173, 5174)) {
    $frontConns = Get-NetTCPConnection -LocalPort $port -ErrorAction SilentlyContinue
    if ($frontConns) {
        $pids = $frontConns | Select-Object -ExpandProperty OwningProcess -Unique
        foreach ($p in $pids) {
            try {
                Stop-Process -Id $p -Force -ErrorAction SilentlyContinue
                Write-Host "  -> Stopped process PID $p on port $port" -ForegroundColor Green
            } catch {}
        }
    }
}

# 3. Clean up any remaining Java or Node child instances related to learnova/skillnex
Write-Host "`n[3/3] Scanning for orphaned Maven/Node instances..." -ForegroundColor Yellow
Get-CimInstance Win32_Process | Where-Object { 
    $_.CommandLine -like "*learnova*" -or $_.CommandLine -like "*skillnex*"
} | ForEach-Object {
    try {
        Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue
        Write-Host "  -> Terminated process $($_.Name) (PID $($_.ProcessId))" -ForegroundColor Green
    } catch {}
}

Write-Host "`n========================================================" -ForegroundColor Green
Write-Host " All Skillnex services have been stopped successfully!" -ForegroundColor Green
Write-Host "========================================================" -ForegroundColor Green
