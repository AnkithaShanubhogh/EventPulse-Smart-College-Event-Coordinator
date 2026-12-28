@echo off
rem Sets JDK_HOME for the calling script to a JDK 17 or newer.
rem Works even when "java" on PATH is an older runtime (for example Java 8).
if defined EVENTPULSE_JDK_HOME (
    if exist "%EVENTPULSE_JDK_HOME%\bin\java.exe" (
        if exist "%EVENTPULSE_JDK_HOME%\bin\javac.exe" (
            set "JDK_HOME=%EVENTPULSE_JDK_HOME%"
            exit /b 0
        )
    )
)

set "JDK_HOME="
for /f "usebackq delims=" %%J in (`powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0find-jdk.ps1" 2^>nul`) do (
    if not defined JDK_HOME set "JDK_HOME=%%J"
)

if not defined JDK_HOME (
    echo [ERROR] JDK 17 or newer was not found.
    echo         Install JDK 17 and set JAVA_HOME, or add its bin folder to PATH.
    exit /b 1
)
exit /b 0
