@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"

rem Rebuilds the browser bundle served from play/ (CheerpJ runs the real jar).
call build.bat
if errorlevel 1 (
    echo [WEB FAILED] build.bat did not complete.
    exit /b 1
)

for %%I in (javac.exe) do set "JDK_BIN=%%~dp$PATH:I"

rem javac may be a launcher shim (Oracle javapath) without jar.exe next to it.
set "JDK_HOME="
for /f "tokens=2 delims==" %%J in ('java -XshowSettings:properties -version 2^>^&1 ^| findstr /i "java.home"') do set "JDK_HOME=%%J"
if defined JDK_HOME for /f "tokens=* delims= " %%K in ("!JDK_HOME!") do set "JDK_HOME=%%K"

if defined JDK_BIN if exist "!JDK_BIN!jar.exe" set "JDK_HOME=!JDK_BIN!.."
if not exist "!JDK_HOME!\bin\jar.exe" (
    rem Prefer JDK 17+ (long jar options and --release 17 need it).
    for /d %%D in ("C:\Program Files\Java\jdk-17*" "C:\Program Files\Java\jdk-2*") do (
        if exist "%%D\bin\jar.exe" set "JDK_HOME=%%D"
    )
)
if not exist "!JDK_HOME!\bin\jar.exe" (
    for /d %%D in ("C:\Program Files\Java\jdk*") do (
        if exist "%%D\bin\jar.exe" set "JDK_HOME=%%D"
    )
)
if not exist "!JDK_HOME!\bin\jar.exe" (
    echo [ERROR] Could not locate jar.exe. Install a full JDK or set JAVA_HOME.
    exit /b 1
)

set "STAGE=build\web-stage"
if exist "%STAGE%" rmdir /s /q "%STAGE%" >nul 2>&1
mkdir "%STAGE%" >nul 2>&1
xcopy /e /i /y "bin\com" "%STAGE%\com" >nul
del /q "%STAGE%\com\eventpulse\TestRunner*.class" >nul 2>&1
del /q "%STAGE%\com\eventpulse\ScreenshotRunner*.class" >nul 2>&1
if exist "assets\login-hero.png" (
    mkdir "%STAGE%\assets" >nul 2>&1
    copy /y "assets\login-hero.png" "%STAGE%\assets\login-hero.png" >nul
    if exist "assets\eventpulse.ico" copy /y "assets\eventpulse.ico" "%STAGE%\assets\eventpulse.ico" >nul
)

if not exist "play\app" mkdir "play\app" >nul 2>&1

"!JDK_HOME!\bin\jar.exe" --create --file "play\app\EventPulse.jar" --main-class com.eventpulse.Main -C "%STAGE%" .
if errorlevel 1 (
    echo [WEB FAILED] Could not create play\app\EventPulse.jar
    exit /b 1
)

copy /y "lib\flatlaf-3.8.jar" "play\app\flatlaf-3.8.jar" >nul
if errorlevel 1 exit /b 1
if exist "play\app\mysql-connector-j-8.4.0.jar" del /q "play\app\mysql-connector-j-8.4.0.jar" >nul 2>&1

echo.
echo [WEB OK] Browser bundle rebuilt in play\
echo          Open play\index.html through an HTTP server, or push to deploy.
endlocal
