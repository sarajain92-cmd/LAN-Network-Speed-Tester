@echo off
setlocal
cd /d "%~dp0\.."
title NetPulse Quick Demo (Both Server and Client)

echo Starting NetPulse Server and Client for local demonstration...
if exist "dist\bundle\NetPulse\NetPulse.exe" (
    start "" "dist\bundle\NetPulse\NetPulse.exe" --both
) else (
    start "" "C:\Program Files\Java\jdk-21\bin\javaw.exe" -jar "dist\NetPulse.jar" --both
)
