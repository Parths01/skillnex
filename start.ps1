# ============================================================
# SKILLNEX – Start All Services (Backend & Frontend)
# ============================================================
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "   Starting Skillnex AI Learning Platform " -ForegroundColor Green
Write-Host "==========================================" -ForegroundColor Cyan

$rootDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$backendDir = Join-Path $rootDir "backend"
$frontendDir = Join-Path $rootDir "frontend"

# Configure Java 17 environment
$javaPath = "C:\Program Files\Eclipse Adoptium\jdk-17.0.20.101-hotspot"
if (Test-Path $javaPath) {
    $env:JAVA_HOME = $javaPath
    $env:Path = "$env:JAVA_HOME\bin;$env:Path"
}

# 0. Automatically free ports 8085 and 5173 if currently occupied
foreach ($p in @(8085, 5173, 5174)) {
    $conns = Get-NetTCPConnection -LocalPort $p -ErrorAction SilentlyContinue
    if ($conns) {
        $pids = $conns | Select-Object -ExpandProperty OwningProcess -Unique
        foreach ($pidToKill in $pids) {
            try { Stop-Process -Id $pidToKill -Force -ErrorAction SilentlyContinue } catch {}
        }
    }
}

# 1. Start Backend (Spring Boot on Port 8085)
Write-Host "`n[1/2] Launching Spring Boot Backend on http://localhost:8085..." -ForegroundColor Yellow
$backendProcess = Start-Process powershell -ArgumentList "-NoExit", "-Command", "`$env:JAVA_HOME = '$env:JAVA_HOME'; `$env:Path = '$env:JAVA_HOME\bin;' + `$env:Path; Set-Location '$backendDir'; mvn spring-boot:run" -PassThru

# 2. Start Frontend (Vite Dev Server)
Write-Host "`n[2/2] Launching Vite Frontend on http://localhost:5173..." -ForegroundColor Yellow
$frontendProcess = Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$frontendDir'; npm run dev" -PassThru

Write-Host "`n========================================================" -ForegroundColor Green
Write-Host " Skillnex services have been started in separate windows!" -ForegroundColor Green
Write-Host " - Backend API:  http://localhost:8085" -ForegroundColor White
Write-Host " - Frontend UI:  http://localhost:5173 (or 5174)" -ForegroundColor White
Write-Host " - H2 Console:   http://localhost:8085/h2-console" -ForegroundColor White
Write-Host " - To stop:      Run .\stop.ps1" -ForegroundColor Gray
Write-Host "========================================================" -ForegroundColor Green
