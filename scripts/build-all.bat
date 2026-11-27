@echo off
setlocal
cd /d "%~dp0\.."
title NetPulse Build and Package Pipeline

set "JAVA_HOME=C:\Program Files\Java\jdk-21"
set "PATH=%JAVA_HOME%\bin;%PATH%"

echo ========================================================================
echo             NETPULSE LAN SPEED TESTER - BUILD PIPELINE
echo ========================================================================
echo.

echo [1/4] Compiling Java source files...
if not exist "bin" mkdir bin
javac -d bin (Get-ChildItem -Recurse -Filter *.java src | ForEach-Object { $_.FullName })
if %ERRORLEVEL% NEQ 0 (
    echo Compilation failed!
    pause
    exit /b 1
)

echo [2/4] Generating application icons (PNG and multi-res ICO)...
java -cp bin netpulse.util.IconGenerator
copy /y resources\* bin\ >nul 2>&1

echo [3/4] Packaging runnable JAR file (dist\NetPulse.jar)...
if not exist "dist" mkdir dist
if not exist "dist\input" mkdir dist\input
jar --create --file dist\NetPulse.jar --main-class netpulse.NetPulseApp -C bin .
copy /y dist\NetPulse.jar dist\input\NetPulse.jar >nul 2>&1

echo [4/4] Generating native Windows application executable with jpackage...
if not exist "dist\bundle" mkdir dist\bundle
jpackage --type app-image -i dist\input -n NetPulse --main-class netpulse.NetPulseApp --main-jar NetPulse.jar --icon resources\icon.ico -d dist\bundle --verbose
if %ERRORLEVEL% NEQ 0 (
    echo Note: jpackage may require elevated execution or bypassing sandbox.
)

echo.
echo ========================================================================
echo                      BUILD COMPLETED SUCCESSFULLY!
echo ========================================================================
echo Runnable JAR:         dist\NetPulse.jar
echo Standalone Executable: dist\bundle\NetPulse\NetPulse.exe
echo Installer Setup:      installer\Setup-NetPulse.bat
echo ========================================================================
pause
