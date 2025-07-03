@echo off
setlocal enabledelayedexpansion

REM 조회수 증가 동시성 테스트 스크립트 (Windows)

set POST_ID=%1
if "%POST_ID%"=="" set POST_ID=1

set CONCURRENT_USERS=%2
if "%CONCURRENT_USERS%"=="" set CONCURRENT_USERS=100

set METHOD=%3
if "%METHOD%"=="" set METHOD=atomic

echo ======================================
echo 조회수 동시성 테스트
echo ======================================
echo 포스트 ID: %POST_ID%
echo 동시 요청 수: %CONCURRENT_USERS%
echo 방법: %METHOD%
echo ======================================
echo.

echo 초기 조회수 확인 중...
curl -s "http://localhost:8080/api/concurrency/posts/%POST_ID%/view-count"
echo.

echo 동시 요청 %CONCURRENT_USERS%개 실행 중...
for /L %%i in (1,1,%CONCURRENT_USERS%) do (
    start /b curl -s -X POST "http://localhost:8080/api/concurrency/posts/%POST_ID%/view?method=%METHOD%" ^> nul
)

echo 완료 대기 중...
timeout /t 5 /nobreak ^> nul

echo.
echo 최종 조회수 확인 중...
curl -s "http://localhost:8080/api/concurrency/posts/%POST_ID%/view-count"
echo.
echo ======================================
