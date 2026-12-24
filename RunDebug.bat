@echo off
chcp 65001 > nul
title SchoolSystem - Diagnostic Console & Startup Script
echo ====================================================
echo   SchoolSystem - Diagnostic & Debug Mode
echo ====================================================
echo.
cd /d "%~dp0"

echo Current Working Directory: %CD%
echo Checking Java / OpenJDK Runtime...

if exist "runtime\bin\java.exe" (
    echo Launching with bundled runtime...
    "runtime\bin\java.exe" -jar app\SchoolSystem.jar
) else if exist "SchoolSystem.exe" (
    echo Launching packaged executable...
    SchoolSystem.exe
) else (
    echo Launching using system java...
    java -jar app\SchoolSystem.jar
)

echo.
echo ====================================================
echo Application exited with code: %ERRORLEVEL%
echo ====================================================
pause
