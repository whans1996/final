@echo off
rem 발표 PC 준비 (어느 PC에서든 한 번). 자세한 설명: docs/환경설정.md "자동 시연"
chcp 65001 >nul
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0demo-setup.ps1"
pause
