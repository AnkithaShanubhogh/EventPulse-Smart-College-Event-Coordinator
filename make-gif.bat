@echo off
cd /d "%~dp0"
call build.bat
if errorlevel 1 exit /b 1
java -cp "bin;lib\*" com.eventpulse.tools.GifHeroGenerator "assets/login-hero.png" "assets/login-hero.gif" 960 540 45 15
if errorlevel 1 exit /b 1
if exist bin\assets (
    copy /y "assets\login-hero.gif" "bin\assets\login-hero.gif" >nul
)
