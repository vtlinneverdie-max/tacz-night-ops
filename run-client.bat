@echo off
chcp 65001 >nul
cd /d "%~dp0"
echo Starting Minecraft 1.20.1 Dev Client (TaCZ + TaCZ: Night Ops)...
call .\gradlew.bat --no-daemon runClient
pause
