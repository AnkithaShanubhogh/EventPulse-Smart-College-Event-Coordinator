@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"

set "APP_NAME=EventPulse"
set "APP_VERSION=1.0.0"
set "ARCH=windows-x64"
set "APP_DIR=dist\%APP_NAME%"

echo [PACKAGE] Building %APP_NAME% %APP_VERSION% for %ARCH% ...
call build.bat
if errorlevel 1 exit /b 1

rem --- locate a JDK 17+ that ships jlink ---
set "JDK_HOME="
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\jlink.exe" set "JDK_HOME=%JAVA_HOME%"
if not defined JDK_HOME if exist "C:\Program Files\Java\jdk-17\bin\jlink.exe" set "JDK_HOME=C:\Program Files\Java\jdk-17"
if not defined JDK_HOME (
    for /f "delims=" %%I in ('where jlink 2^>nul') do (
        if not defined JDK_HOME (
            for %%J in ("%%~dpI..") do set "JDK_HOME=%%~fJ"
        )
    )
)
if defined JDK_HOME if not exist "%JDK_HOME%\bin\jlink.exe" set "JDK_HOME="
if not defined JDK_HOME (
    echo [PACKAGE] jlink was not found. Install a JDK 17 or newer and set JAVA_HOME.
    exit /b 1
)
echo [PACKAGE] Using JDK at "%JDK_HOME%"

rem --- application icon (generated once from the hero artwork) ---
if not exist "assets\eventpulse.ico" (
    if exist "tools\make-icon.ps1" (
        powershell -NoProfile -ExecutionPolicy Bypass -File "tools\make-icon.ps1"
    )
)

if exist dist rmdir /s /q dist
if not exist build mkdir build >nul 2>&1
mkdir "%APP_DIR%\app\lib" >nul 2>&1
mkdir "%APP_DIR%\data" >nul 2>&1

rem --- application jar: classes, bundled artwork, third-party libraries ---
> "build\manifest.txt" (
    echo Manifest-Version: 1.0
    echo Main-Class: com.eventpulse.Main
    echo Class-Path: lib/flatlaf-3.8.jar lib/mysql-connector-j-8.4.0.jar
    echo.
)
"%JDK_HOME%\bin\jar.exe" --create --file "%APP_DIR%\app\%APP_NAME%.jar" --manifest "build\manifest.txt" -C bin .
if errorlevel 1 exit /b 1
copy /y "lib\*.jar" "%APP_DIR%\app\lib\" >nul
if errorlevel 1 exit /b 1

rem --- self-contained Java runtime (signed java.exe, no unsigned launcher) ---
echo [PACKAGE] Building bundled Java runtime ...
"%JDK_HOME%\bin\jlink.exe" ^
    --add-modules java.desktop,java.logging,java.sql,java.naming,java.management,java.prefs,java.security.sasl,jdk.crypto.ec,jdk.unsupported ^
    --output "%APP_DIR%\runtime" ^
    --strip-debug ^
    --no-header-files ^
    --no-man-pages ^
    --compress=2
if errorlevel 1 exit /b 1

if exist "assets\eventpulse.ico" copy /y "assets\eventpulse.ico" "%APP_DIR%\eventpulse.ico" >nul
copy /y "db.properties.example" "%APP_DIR%\" >nul

rem --- launcher: uses the bundled runtime's signed java.exe, so Windows
rem     Application Control / Smart App Control does not block it ---
> "%APP_DIR%\Start EventPulse.bat" (
    echo @echo off
    echo cd /d "%%~dp0"
    echo start "" "runtime\bin\javaw.exe" -cp "app\%APP_NAME%.jar;app\lib\*" com.eventpulse.Main
)

rem --- optional desktop shortcut with the EventPulse icon ---
> "%APP_DIR%\Create Desktop Shortcut.bat" (
    echo @echo off
    echo cd /d "%%~dp0"
    echo powershell -NoProfile -ExecutionPolicy Bypass -File "make-shortcut.ps1"
    echo pause
)
copy /y "tools\make-shortcut.ps1" "%APP_DIR%\make-shortcut.ps1" >nul
if errorlevel 1 exit /b 1

> "%APP_DIR%\README.txt" (
    echo EventPulse %APP_VERSION% - Smart College Event Coordinator
    echo =========================================================
    echo.
    echo 1. Extract this folder somewhere you can write to ^(Documents, Desktop, a USB drive^).
    echo 2. Double-click "Start EventPulse.bat".
    echo    Optional: run "Create Desktop Shortcut.bat" for a desktop icon.
    echo 3. Your data is saved in the "data" folder next to this file.
    echo.
    echo Java is bundled - no separate Java install is needed.
    echo Requirements: Windows 10/11, 64-bit.
    echo.
    echo If Windows shows "Windows protected your PC" or Smart App Control
    echo blocks a file, right-click the downloaded ZIP, choose Properties,
    echo tick "Unblock", click OK, then extract it again.
    echo.
    echo Demo accounts ^(change the administrator password after first sign-in^):
    echo   Administrator : admin / admin123
    echo   Student       : 1AB21CS001 / student123
    echo.
    echo MySQL is optional. Copy db.properties.example to db.properties and
    echo fill in your server details to use MySQL instead of the CSV files.
)

echo [PACKAGE] Smoke-testing the bundled runtime ...
set "SMOKE=%TEMP%\eventpulse-smoke-%RANDOM%"
if exist "%SMOKE%" rmdir /s /q "%SMOKE%"
"%APP_DIR%\runtime\bin\java.exe" -cp "%APP_DIR%\app\%APP_NAME%.jar;%APP_DIR%\app\lib\*" com.eventpulse.ScreenshotRunner LIGHT "%SMOKE%"
if errorlevel 1 (
    echo [PACKAGE] Bundled runtime smoke test failed.
    exit /b 1
)
if exist "%SMOKE%" rmdir /s /q "%SMOKE%"

echo [PACKAGE] Creating portable zip ...
powershell -NoProfile -ExecutionPolicy Bypass -Command "Compress-Archive -Path '%APP_DIR%' -DestinationPath 'dist\%APP_NAME%-%APP_VERSION%-%ARCH%.zip' -Force"
if errorlevel 1 exit /b 1

echo.
echo [PACKAGE OK] dist\%APP_NAME%-%APP_VERSION%-%ARCH%.zip
endlocal
