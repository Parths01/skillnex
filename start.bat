@echo off
setlocal EnableExtensions DisableDelayedExpansion
pushd "%~dp0" || exit /b 1

if not defined JAVA_HOME (
    for /d %%J in ("%ProgramFiles%\Eclipse Adoptium\jdk-*") do if exist "%%~fJ\bin\javac.exe" set "JAVA_HOME=%%~fJ"
)
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
for %%T in (java.exe mvn.cmd node.exe npm.cmd) do (
    where /q %%T || (
        echo Missing %%T. Install the Windows prerequisites listed in README.md.
        goto :failed
    )
)

if not exist "frontend\node_modules\.bin\vite.cmd" (
    pushd frontend
    call npm.cmd ci
    if errorlevel 1 (
        popd
        goto :failed
    )
    popd
)

start "Skillnex Backend" "%ComSpec%" /d /c "node scripts\windows-service.mjs backend || pause"
start "Skillnex Frontend" "%ComSpec%" /d /c "node scripts\windows-service.mjs frontend || pause"
popd
exit /b 0

:failed
popd
pause
exit /b 1
