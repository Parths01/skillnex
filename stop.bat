@echo off
setlocal
node "%~dp0scripts\windows-service.mjs" stop
if errorlevel 1 (
    pause
    exit /b 1
)
