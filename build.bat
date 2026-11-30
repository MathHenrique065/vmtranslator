@echo off
setlocal
if not exist "%~dp0out" mkdir "%~dp0out"
javac -encoding UTF-8 -d "%~dp0out" "%~dp0src\main\java\vmtranslator\parser\*.java" "%~dp0src\main\java\vmtranslator\codewriter\*.java" "%~dp0src\main\java\vmtranslator\main\*.java"
if errorlevel 1 exit /b 1
echo Build concluido com sucesso em out\
