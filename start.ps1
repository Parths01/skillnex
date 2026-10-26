# ============================================================
# SKILLNEX – Start All Services (Backend & Frontend)
# ============================================================
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "   Starting Skillnex AI Learning Platform " -ForegroundColor Green
Write-Host "==========================================" -ForegroundColor Cyan

$rootDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$backendDir = Join-Path $rootDir "backend"
$frontendDir = Join-Path $rootDir "frontend"

# Load the local Gemini key for child processes; an existing environment variable takes precedence.
$envFile = Join-Path $rootDir ".env"
if (Test-Path -LiteralPath $envFile) {
    foreach ($line in Get-Content -LiteralPath $envFile) {
        if ($line -match '^\s*GEMINI_API_KEY\s*=\s*(.*?)\s*$' -and [string]::IsNullOrWhiteSpace($env:GEMINI_API_KEY)) {
            $env:GEMINI_API_KEY = $Matches[1].Trim('"').Trim("'")
        }
    }
}

# Configure Java environment (detect installed Adoptium JDK or use existing JAVA_HOME)
$javaCandidate = Get-ChildItem "C:\Program Files\Eclipse Adoptium\jdk-*" -ErrorAction SilentlyContinue | Select-Object -Last 1 -ExpandProperty FullName
if ($javaCandidate -and (Test-Path $javaCandidate)) {
    $env:JAVA_HOME = $javaCandidate.TrimEnd('\', '/')
    $env:Path = "$env:JAVA_HOME\bin;$env:Path"
} elseif ($env:JAVA_HOME) {
    $env:JAVA_HOME = $env:JAVA_HOME.TrimEnd('\', '/')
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
$frontendProcess = Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$frontendDir'; npm.cmd run dev" -PassThru

Write-Host "`n========================================================" -ForegroundColor Green
Write-Host " Skillnex services have been started in separate windows!" -ForegroundColor Green
Write-Host " - Backend API:  http://localhost:8085" -ForegroundColor White
Write-Host " - Frontend UI:  http://localhost:5173 (or 5174)" -ForegroundColor White
Write-Host " - H2 Console:   http://localhost:8085/h2-console" -ForegroundColor White
Write-Host " - To stop:      Run .\stop.ps1" -ForegroundColor Gray
Write-Host "========================================================" -ForegroundColor Green
