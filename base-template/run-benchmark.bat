@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion

echo ================================
echo  벤치마크 테스트 실행 스크립트
echo ================================
echo.

REM 파라미터로 limit 설정 (기본값 1000)
set LIMIT=%1
if "%LIMIT%"=="" set LIMIT=1000

set HOST=localhost
set PORT=8080
set BASE_URL=http://%HOST%:%PORT%/api/benchmark

echo [1/6] Docker MySQL 시작 중...
docker-compose up -d mysql
if errorlevel 1 (
    echo [X] Docker 시작 실패
    pause
    exit /b 1
)
echo [√] MySQL 컨테이너 시작 완료
echo     10초 대기 중 (MySQL 초기화)...
timeout /t 10 /nobreak >nul

REM testdb 데이터베이스 생성
echo [i] testdb 데이터베이스 확인 중...
docker exec test-mysql mysql -uroot -p1234 -e "CREATE DATABASE IF NOT EXISTS testdb;" >nul 2>&1
echo [√] testdb 데이터베이스 준비 완료
echo.

echo [2/6] Spring Boot 서버 시작 중...
curl -s --connect-timeout 3 %BASE_URL%/data-stats >nul 2>&1
if errorlevel 1 (
    echo [i] 서버가 실행 중이지 않습니다. 서버를 시작합니다...
    start "Spring Boot Server" cmd /c "gradlew bootRun -x test"
    echo     30초 대기 중 (애플리케이션 시작)...
    timeout /t 30 /nobreak >nul
    echo [√] 서버 시작 시도 완료 (새 창 확인)
) else (
    echo [√] 서버가 이미 실행 중입니다
)
echo.

echo [3/6] 테스트 데이터 확인 중...
curl -s %BASE_URL%/data-stats > temp_stats.json
for /f "tokens=2 delims=:" %%a in ('type temp_stats.json ^| findstr "users"') do set USERS_RAW=%%a
for /f "tokens=1 delims=," %%a in ("!USERS_RAW!") do set USERS=%%a

if "!USERS!"=="0" (
    echo [!] 데이터가 없습니다. 테스트 데이터를 생성합니다...
    curl -X POST %BASE_URL%/generate-data -s
    echo [√] 테스트 데이터 생성 완료 (1000명 사용자, 10000개 포스트, 50000개 댓글^)
) else (
    echo [√] 테스트 데이터 존재
)
del temp_stats.json >nul 2>&1
echo.

echo [4/6] 벤치마크 실행 중 (limit=%LIMIT%)...
echo.
curl -s "%BASE_URL%/run-all-benchmarks?limit=%LIMIT%"
echo.
echo.

echo ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
echo          벤치마크 테스트 결과
echo ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
echo.
echo [완료] 벤치마크가 실행되었습니다.
echo        상세 결과는 위의 JSON 출력과 리포트 파일을 확인하세요.
echo.

echo ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
echo.

echo [5/6] 결과 리포트 확인
dir /B /O-D benchmark_results\*.md | findstr /N "^" | findstr "^1:"
echo.

echo [√] 벤치마크 완료!
echo [i] 상세 리포트: benchmark_results 디렉토리
echo.

REM 서버 종료
echo [6/6] 정리 작업
echo [정리] 서버 종료 중...
for /f "tokens=5" %%a in ('netstat -ano ^| findstr :8080 ^| findstr LISTENING') do (
    taskkill //F //PID %%a >nul 2>&1
)
echo [√] 서버 종료 완료
echo.

REM Docker 종료 (선택적)
echo [정리] Docker 컨테이너 종료 확인...
set /p STOP_DOCKER="Docker MySQL 컨테이너도 종료하시겠습니까? (y/N): "
if /i "%STOP_DOCKER%"=="y" (
    echo Docker 컨테이너 종료 중...
    docker-compose down
    echo [√] Docker 컨테이너 종료 완료
) else (
    echo [i] Docker 컨테이너는 계속 실행됩니다.
)
echo.
echo [완료] 모든 작업이 완료되었습니다.
pause