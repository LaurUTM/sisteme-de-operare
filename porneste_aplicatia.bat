@echo off
chcp 65001 >nul
cd /d "%~dp0"
echo Compilare...
javac -encoding UTF-8 -d out src\*.java || (echo Eroare la compilare & pause & exit /b 1)
echo Pornire aplicatie...
java -cp out TimerMain
