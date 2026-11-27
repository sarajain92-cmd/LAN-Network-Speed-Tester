@echo off
setlocal
cd /d "%~dp0\.."
title NetPulse Server

if exist "dist\bundle\NetPulse\NetPulse.exe" (
    start "" "dist\bundle\NetPulse\NetPulse.exe" --server
) else (
    start "" "C:\Program Files\Java\jdk-21\bin\javaw.exe" -jar "dist\NetPulse.jar" --server
)
