@echo off
chcp 65001 > nul
cd /d "%~dp0"
where java >nul 2>&1
if errorlevel 1 goto javayok
title CepLab Uzaktan Arduino Laboratuvari - Sunucu PC
java -cp CepLab.jar ceplab.uzaktanlab.servis.ArduinoLabSunucu
pause
exit /b
:javayok
echo Java bulunamadi. Java 17 veya daha yeni bir surum kurun.
pause
