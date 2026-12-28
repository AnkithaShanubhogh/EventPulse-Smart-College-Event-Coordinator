@echo off
setlocal
cd /d "%~dp0"
call build.bat
if errorlevel 1 exit /b 1
call "tools\locate-jdk.bat"
if errorlevel 1 exit /b 1
"%JDK_HOME%\bin\java.exe" -Dfile.encoding=UTF-8 "-Djava.awt.headless=true" -cp "bin;lib\*" com.eventpulse.tools.BackgroundGifGenerator "assets/backgrounds" %*
if errorlevel 1 exit /b 1
if not exist "bin\assets\backgrounds" mkdir "bin\assets\backgrounds" >nul 2>&1
copy /y "assets\backgrounds\*.gif" "bin\assets\backgrounds\" >nul
set "RESULT=%ERRORLEVEL%"
endlocal & exit /b %RESULT%
