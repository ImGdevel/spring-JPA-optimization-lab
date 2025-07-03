@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion

REM 동시성 제어 벤치마크 테스트 실행 스크립트 (Windows Batch)

REM 파라미터: postId, concurrentUsers
set POST_ID=%1
if "%POST_ID%"=="" set POST_ID=1

set CONCURRENT_USERS=%2
if "%CONCURRENT_USERS%"=="" set CONCURRENT_USERS=100

set HOST=localhost
set PORT=8080
set BASE_URL=http://%HOST%:%PORT%/api/concurrency

echo ================================
echo  동시성 제어 벤치마크 테스트
echo ================================
echo.

REM [1/4] Docker PostgreSQL 시작
echo [1/4] Docker PostgreSQL 시작 중
docker-compose up -d postgres
if errorlevel 1 (
    echo [X] Docker 시작 실패
    pause
    exit /b 1
)
echo [OK] PostgreSQL 컨테이너 시작 완료
echo [i] PostgreSQL 준비 상태 확인 중
set WAIT_COUNT=0
:wait_postgres
docker exec test-postgres pg_isready -U testuser -d testdb >nul 2>&1
if errorlevel 1 (
    set /a WAIT_COUNT+=1
    if !WAIT_COUNT! gtr 60 (
        echo [X] PostgreSQL 시작 시간 초과 (60초^)
        pause
        exit /b 1
    )
    ping 127.0.0.1 -n 2 >nul
    goto wait_postgres
)
echo [OK] PostgreSQL 준비 완료 (!WAIT_COUNT!초 소요^)
echo.

REM [2/4] Spring Boot 서버 시작
echo [2/4] Spring Boot 서버 시작 중

REM 서버가 이미 실행 중인지 확인
curl -s --connect-timeout 3 %BASE_URL%/data-stats >nul 2>&1
if errorlevel 1 (
    echo [i] 서버 시작 필요
    start "Spring Boot Server" cmd /c "gradlew.bat bootRun -x test"
    echo [i] 서버 준비 상태 확인 중
    set SERVER_WAIT=0
    :wait_server
    ping 127.0.0.1 -n 2 >nul
    curl -s --connect-timeout 2 %BASE_URL%/data-stats >nul 2>&1
    if errorlevel 1 (
        set /a SERVER_WAIT+=1
        if !SERVER_WAIT! gtr 120 (
            echo [X] 서버 시작 시간 초과 (120초^)
            pause
            exit /b 1
        )
        goto wait_server
    )
    echo [OK] 서버 준비 완료 (!SERVER_WAIT!초 소요^)
) else (
    echo [OK] 서버가 이미 실행 중입니다
)
echo.

REM [3/4] 테스트 데이터 확인/생성
echo [3/4] 테스트 데이터 확인 중
curl -s %BASE_URL%/data-stats > temp_stats.json
for /f "tokens=2 delims=:" %%a in ('type temp_stats.json ^| findstr "users"') do set USERS_RAW=%%a
for /f "tokens=1 delims=," %%a in ("!USERS_RAW!") do set USERS=%%a

if "!USERS!"=="0" (
    echo [i] 동시성 테스트 데이터 생성 중
    curl -X POST %BASE_URL%/generate-data -s >nul
    echo [OK] 데이터 생성 완료 (사용자: 1000명, 게시글: 10개, 댓글: 100개^)
    echo     -^> 1000명 사용자 중 %CONCURRENT_USERS%명이 postId=%POST_ID%에 동시 접근하는 시나리오
) else (
    echo [OK] 테스트 데이터 존재
)
del temp_stats.json >nul 2>&1
echo.

REM [4/4] 벤치마크 실행
echo [4/4] 동시성 제어 벤치마크 실행 중
echo    포스트 ID: %POST_ID%
echo    동시 요청 수: %CONCURRENT_USERS%명
echo.

curl -s "%BASE_URL%/run-all-benchmarks?postId=%POST_ID%&concurrentUsers=%CONCURRENT_USERS%" > benchmark_result.json

echo.
echo ========================================
echo        벤치마크 테스트 결과
echo ========================================
echo.

echo 시나리오 1: 조회수 증가
echo.

REM JSON 결과 간단히 표시 (상세는 파일에서 확인)
type benchmark_result.json | findstr "executionTimeMs"
echo.

echo 시나리오 2: 좋아요 추가
echo.
echo (결과는 benchmark_results 디렉토리에서 확인^)
echo.

del benchmark_result.json >nul 2>&1

echo ========================================
echo.
echo [OK] 벤치마크 완료!
echo [i] 상세 리포트: benchmark_results 디렉토리
echo     - concurrency_benchmark.csv (CSV 데이터^)
echo     - concurrency_report.md (마크다운 리포트^)
echo     - benchmark.json (원본 JSON^)
echo.

REM 정리 작업
echo 정리 작업
echo [i] 서버 종료 중
for /f "tokens=5" %%a in ('netstat -ano ^| findstr :8080 ^| findstr LISTENING') do (
    taskkill /F /PID %%a >nul 2>&1
)
echo [OK] 서버 종료 완료
echo.

echo [i] Docker 컨테이너는 계속 실행됩니다
echo [i] 종료하려면: docker-compose down
echo.
echo [완료] 모든 작업이 완료되었습니다.
pause
