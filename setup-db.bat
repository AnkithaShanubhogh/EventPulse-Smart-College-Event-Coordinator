@echo off
setlocal
cd /d "%~dp0"
call build.bat
if errorlevel 1 exit /b 1
call "tools\locate-jdk.bat"
if errorlevel 1 exit /b 1
"%JDK_HOME%\bin\java.exe" -Dfile.encoding=UTF-8 -cp "bin;lib\*" com.eventpulse.DatabaseSetup
set "RESULT=%ERRORLEVEL%"
pause
endlocal & exit /b %RESULT%
