@echo off
setlocal
cd /d "%~dp0\.."
title NetPulse Client

if exist "dist\bundle\NetPulse\NetPulse.exe" (
    start "" "dist\bundle\NetPulse\NetPulse.exe" --client
) else (
    start "" "C:\Program Files\Java\jdk-21\bin\javaw.exe" -jar "dist\NetPulse.jar" --client
)
