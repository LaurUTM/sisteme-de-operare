@echo off
setlocal
cd /d "%~dp0"
chcp 65001 >nul
if not exist out\lab5\BatterySaverMonitor.class (
  echo Compileaza mai intai cu compile.bat.
  exit /b 1
)
java -Dfile.encoding=UTF-8 -cp out lab5.BatterySaverMonitor
