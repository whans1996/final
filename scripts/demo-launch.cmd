@echo off
rem 자동 시연 실행 (DM-1 AC7, docs/specs/DM-1-auto-demo.md). 바탕화면 "시연" 아이콘이 이 파일을 부른다.
rem 계정: 사용자 환경변수 DEMO_EMAIL, DEMO_PASSWORD (비밀번호를 파일이나 명령줄에 쓰지 않는다)
rem 나머지 인자: %USERPROFILE%\.vibenote\demo.args 한 줄 (예: --url https://github.com/owner/repo --fallback 12 --base https://주소 --api https://주소)
chcp 65001 >nul
setlocal
cd /d "%~dp0.."
if not defined DEMO_EMAIL goto noaccount
if not defined DEMO_PASSWORD goto noaccount
set "ARGS_FILE=%USERPROFILE%\.vibenote\demo.args"
if not exist "%ARGS_FILE%" goto noargs
set /p DEMO_ARGS=<"%ARGS_FILE%"
node scripts\demo.mjs --demo --auto --human %DEMO_ARGS% %*
set "RC=%errorlevel%"
echo.
echo [시연] 끝났습니다. 아무 키나 누르면 창을 닫습니다.
pause >nul
exit /b %RC%

:noaccount
echo [시연] DEMO_EMAIL 또는 DEMO_PASSWORD 환경변수가 없습니다. scripts\demo-setup.cmd를 먼저 실행하세요.
pause
exit /b 2

:noargs
echo [시연] %ARGS_FILE% 파일이 없습니다. 한 줄로 적으세요: --url ^<저장소 주소^> --fallback ^<사전 분석 ID^> --base ^<FE 주소^> --api ^<BE 주소^>
pause
exit /b 2
