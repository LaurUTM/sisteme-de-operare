@echo off
setlocal
cd /d "%~dp0"
if not exist out mkdir out
javac -source 1.8 -target 1.8 -encoding UTF-8 -d out src\lab5\BatterySaverMonitor.java
if errorlevel 1 (
  echo Compilarea a esuat.
  exit /b 1
)
echo Compilare reusita.
