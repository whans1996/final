@echo off
rem 바탕화면 "발표" 아이콘이 부른다 (scripts/present.mjs). 창이 닫히면 끝난다
chcp 65001 >nul
cd /d "%~dp0.."
node scripts\present.mjs %*
if errorlevel 1 pause
