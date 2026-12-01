@echo off
chcp 65001 >nul
cd /d "%~dp0"
title Lab 1 - aplicatia cu timere (echipa 12)
where javac >nul 2>&1 || set "PATH=%USERPROFILE%\.jdks\openjdk-25.0.2\bin;%PATH%"
echo Compilare: javac -encoding UTF-8 -d out src\*.java
javac -encoding UTF-8 -d out src\*.java || (echo Eroare la compilare & pause & exit /b 1)
echo Compilare reusita. Pornire: java -cp out TimerMain
java -cp out TimerMain
pause
