# 벤치마크 테스트 실행 스크립트 (PowerShell)
# UTF-8 인코딩 설정
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

param(
    [int]$Limit = 1000
)

$HOST_NAME = "localhost"
$PORT = 8080
$BASE_URL = "http://${HOST_NAME}:${PORT}/api/benchmark"
$LOG_FILE = "benchmark-run.log"

function Write-Log {
    param($Message)
    $timestamp = Get-Date -Format "yyyy-MM-dd HH:mm:ss"
    $logMessage = "[$timestamp] $Message"
    Write-Host $logMessage
    Add-Content -Path $LOG_FILE -Value $logMessage
}

function Write-Step {
    param($Step, $Message)
    Write-Host "`n" -NoNewline
    Write-Host "[$Step] " -ForegroundColor Yellow -NoNewline
    Write-Host $Message
    Write-Log "[$Step] $Message"
}

function Write-Success {
    param($Message)
    Write-Host "[√] " -ForegroundColor Green -NoNewline
    Write-Host $Message
    Write-Log "[SUCCESS] $Message"
}

function Write-Error-Message {
    param($Message)
    Write-Host "[X] " -ForegroundColor Red -NoNewline
    Write-Host $Message
    Write-Log "[ERROR] $Message"
}

function Write-Info {
    param($Message)
    Write-Host "[i] " -ForegroundColor Cyan -NoNewline
    Write-Host $Message
    Write-Log "[INFO] $Message"
}

# 로그 파일 초기화
Clear-Content -Path $LOG_FILE -ErrorAction SilentlyContinue
Write-Log "=== 벤치마크 테스트 시작 (Limit: $Limit) ==="

Write-Host "================================" -ForegroundColor Blue
Write-Host " 벤치마크 테스트 실행 스크립트" -ForegroundColor Blue
Write-Host "================================" -ForegroundColor Blue
Write-Host ""

try {
    # [1/6] Docker MySQL 시작
    Write-Step "1/6" "Docker MySQL 시작 중..."
    Write-Log "docker-compose up -d mysql 실행"

    $dockerResult = docker-compose up -d mysql 2>&1
    Write-Log "Docker output: $dockerResult"

    if ($LASTEXITCODE -ne 0) {
        Write-Error-Message "Docker 시작 실패"
        Write-Log "Docker exit code: $LASTEXITCODE"
        exit 1
    }

    Write-Success "MySQL 컨테이너 시작 완료"
    Write-Info "10초 대기 중 (MySQL 초기화)..."
    Start-Sleep -Seconds 10

    # testdb 데이터베이스 생성 확인
    Write-Log "testdb 데이터베이스 생성 확인 중..."
    try {
        docker exec test-mysql mysql -uroot -p1234 -e "CREATE DATABASE IF NOT EXISTS testdb;" 2>&1 | Out-Null
        Write-Success "testdb 데이터베이스 준비 완료"
        Write-Log "testdb 생성/확인 완료"
    }
    catch {
        Write-Log "testdb 생성 시도 중 경고 (무시 가능): $_"
    }

    # [2/6] Spring Boot 서버 시작
    Write-Step "2/6" "Spring Boot 서버 시작 중..."
    Write-Log "서버 상태 확인 중..."

    $serverRunning = $false
    try {
        $response = Invoke-WebRequest -Uri "$BASE_URL/data-stats" -TimeoutSec 3 -ErrorAction Stop
        $serverRunning = $true
        Write-Success "서버가 이미 실행 중입니다"
        Write-Log "서버 응답: $($response.StatusCode)"
    }
    catch {
        Write-Log "서버 연결 실패, 시작 필요"
    }

    if (-not $serverRunning) {
        Write-Info "서버가 실행 중이지 않습니다. 서버를 시작합니다..."
        Write-Log "서버 시작 명령 실행: gradlew bootRun -x test"

        # 새 PowerShell 창에서 서버 시작
        $serverProcess = Start-Process powershell -ArgumentList "-NoExit", "-Command", ".\gradlew.bat bootRun -x test" -PassThru
        Write-Log "서버 프로세스 ID: $($serverProcess.Id)"

        Write-Info "30초 대기 중 (애플리케이션 시작)..."
        Start-Sleep -Seconds 30
        Write-Success "서버 시작 시도 완료"
    }

    # [3/6] 테스트 데이터 확인
    Write-Step "3/6" "테스트 데이터 확인 중..."
    Write-Log "데이터 상태 조회 중..."

    try {
        $dataStats = Invoke-RestMethod -Uri "$BASE_URL/data-stats" -TimeoutSec 5
        Write-Log "데이터 상태: Users=$($dataStats.users), Posts=$($dataStats.posts), Comments=$($dataStats.comments)"

        Write-Host "   사용자: $($dataStats.users)명, 포스트: $($dataStats.posts)개, 댓글: $($dataStats.comments)개"

        if ($dataStats.users -eq 0) {
            Write-Info "데이터가 없습니다. 테스트 데이터를 생성합니다..."
            Write-Log "테스트 데이터 생성 요청 중..."

            $generateResult = Invoke-RestMethod -Uri "$BASE_URL/generate-data" -Method Post -TimeoutSec 120
            Write-Log "데이터 생성 완료: $($generateResult.message)"
            Write-Success "테스트 데이터 생성 완료 (1000명 사용자, 10000개 포스트, 50000개 댓글)"
        }
        else {
            Write-Success "테스트 데이터 존재"
        }
    }
    catch {
        Write-Error-Message "서버 연결 실패: $_"
        Write-Log "Error: $($_.Exception.Message)"
        Write-Log "서버가 제대로 시작되지 않았을 수 있습니다."
        exit 1
    }

    # [4/6] 벤치마크 실행
    Write-Step "4/6" "벤치마크 실행 중 (limit=$Limit)..."
    Write-Log "벤치마크 실행 요청: limit=$Limit"

    try {
        $result = Invoke-RestMethod -Uri "$BASE_URL/run-all-benchmarks?limit=$Limit" -TimeoutSec 300
        Write-Log "벤치마크 결과 수신 완료"

        Write-Host "`n━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" -ForegroundColor Blue
        Write-Host "         벤치마크 테스트 결과" -ForegroundColor Blue
        Write-Host "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" -ForegroundColor Blue
        Write-Host ""

        # JSON 결과 출력
        $result | ConvertTo-Json -Depth 10
        Write-Host ""

        Write-Success "벤치마크 실행 완료"
    }
    catch {
        Write-Error-Message "벤치마크 실행 실패: $_"
        Write-Log "Error: $($_.Exception.Message)"
        exit 1
    }

    # [5/6] 결과 리포트 확인
    Write-Step "5/6" "결과 리포트 확인"

    $latestReport = Get-ChildItem -Path "benchmark_results" -Filter "*.md" | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if ($latestReport) {
        Write-Success "최신 리포트: $($latestReport.Name)"
        Write-Log "리포트 파일: $($latestReport.FullName)"
    }
    Write-Info "상세 리포트: benchmark_results 디렉토리"

    # [6/6] 정리 작업
    Write-Step "6/6" "정리 작업"

    # 서버 종료
    Write-Info "서버 종료 중..."
    Write-Log "포트 8080 사용 프로세스 확인 중..."

    $serverProcesses = Get-NetTCPConnection -LocalPort 8080 -ErrorAction SilentlyContinue | Select-Object -ExpandProperty OwningProcess -Unique

    if ($serverProcesses) {
        foreach ($pid in $serverProcesses) {
            Write-Log "프로세스 종료: PID=$pid"
            Stop-Process -Id $pid -Force -ErrorAction SilentlyContinue
        }
        Write-Success "서버 종료 완료"
    }
    else {
        Write-Info "실행 중인 서버 없음"
    }

    # Docker는 계속 실행 (수동으로 docker-compose down 실행)
    Write-Host ""
    Write-Info "Docker 컨테이너는 계속 실행됩니다"
    Write-Info "종료하려면: docker-compose down"

    Write-Host ""
    Write-Host "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" -ForegroundColor Green
    Write-Success "모든 작업이 완료되었습니다!"
    Write-Log "=== 벤치마크 테스트 완료 ==="
    Write-Host "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" -ForegroundColor Green
}
catch {
    Write-Host ""
    Write-Error-Message "예상치 못한 오류 발생: $_"
    Write-Log "FATAL ERROR: $($_.Exception.Message)"
    Write-Log "Stack trace: $($_.ScriptStackTrace)"
    exit 1
}

Write-Host ""
Write-Info "로그 파일: $LOG_FILE"
