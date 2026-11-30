@echo off
setlocal
if not exist "%~dp0out\vmtranslator\main\Main.class" (
    call "%~dp0build.bat"
    if errorlevel 1 exit /b 1
)
java -cp "%~dp0out" vmtranslator.main.Main %*
