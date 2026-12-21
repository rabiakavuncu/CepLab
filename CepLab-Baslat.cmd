@echo off
chcp 65001 > nul
cd /d "%~dp0"
where java >nul 2>&1
if errorlevel 1 goto javayok
java -jar CepLab.jar
if errorlevel 1 pause
exit /b
:javayok
echo Java bulunamadi. Java 17 veya daha yeni bir surum kurun.
pause
