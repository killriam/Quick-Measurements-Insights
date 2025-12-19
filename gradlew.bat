@echo off
REM Minimal Gradle wrapper launcher for Windows
setlocal
set DIRNAME=%~dp0
java -jar "%DIRNAME%gradle\wrapper\gradle-wrapper.jar" %*
endlocal

