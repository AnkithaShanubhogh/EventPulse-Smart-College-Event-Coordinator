@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"

call "tools\locate-jdk.bat"
if errorlevel 1 exit /b 1
echo [BUILD] Using JDK at "%JDK_HOME%"

if not exist lib\flatlaf-3.8.jar (
    echo [ERROR] Missing lib\flatlaf-3.8.jar
    exit /b 1
)

if exist bin rmdir /s /q bin >nul 2>&1
if not exist bin mkdir bin >nul 2>&1

> sources.txt (
    for /r "src" %%f in (*.java) do (
        set "FILE=%%f"
        echo "!FILE:\=/!"
    )
    if exist test for /r "test" %%f in (*.java) do (
        set "FILE=%%f"
        echo "!FILE:\=/!"
    )
)

"%JDK_HOME%\bin\javac.exe" --release 17 -encoding UTF-8 -cp "lib\*" -d bin @sources.txt
set RESULT=%ERRORLEVEL%
del sources.txt >nul 2>&1

if not "%RESULT%"=="0" (
    echo.
    echo [BUILD FAILED]
    exit /b %RESULT%
)

if exist assets (
    if not exist bin\assets mkdir bin\assets >nul 2>&1
    xcopy /e /i /y assets bin\assets >nul
)

echo [BUILD OK] Classes written to bin\
endlocal
