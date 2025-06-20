#!/bin/bash

# 색상 정의
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# 기본 설정
HOST="localhost"
PORT="8080"
BASE_URL="http://${HOST}:${PORT}/api/benchmark"
LIMIT="${1:-1000}"  # 첫 번째 인자로 limit 전달, 기본값 1000

echo -e "${BLUE}================================${NC}"
echo -e "${BLUE}  벤치마크 테스트 실행 스크립트${NC}"
echo -e "${BLUE}================================${NC}"
echo ""

# Docker MySQL 시작
echo -e "${YELLOW}[1/6] Docker MySQL 시작 중...${NC}"
docker-compose up -d mysql
if [ $? -ne 0 ]; then
    echo -e "${RED}❌ Docker 시작 실패${NC}"
    exit 1
fi
echo -e "${GREEN}✓ MySQL 컨테이너 시작 완료${NC}"
echo "   10초 대기 중 (MySQL 초기화)..."
sleep 10

# testdb 데이터베이스 생성
echo -e "${BLUE}ℹ testdb 데이터베이스 확인 중...${NC}"
docker exec test-mysql mysql -uroot -p1234 -e "CREATE DATABASE IF NOT EXISTS testdb;" 2>/dev/null
echo -e "${GREEN}✓ testdb 데이터베이스 준비 완료${NC}"
echo ""

# 서버 시작
echo -e "${YELLOW}[2/6] Spring Boot 서버 시작 중...${NC}"
if ! curl -s --connect-timeout 3 "${BASE_URL}/data-stats" > /dev/null 2>&1; then
    echo -e "${BLUE}ℹ 서버가 실행 중이지 않습니다. 서버를 시작합니다...${NC}"
    ./gradlew bootRun -x test > /dev/null 2>&1 &
    echo "   30초 대기 중 (애플리케이션 시작)..."
    sleep 30
    echo -e "${GREEN}✓ 서버 시작 시도 완료${NC}"
else
    echo -e "${GREEN}✓ 서버가 이미 실행 중입니다${NC}"
fi
echo ""

# 데이터 상태 확인
echo -e "${YELLOW}[3/6] 테스트 데이터 확인 중...${NC}"
DATA_STATS=$(curl -s "${BASE_URL}/data-stats")
USERS=$(echo $DATA_STATS | grep -o '"users":[0-9]*' | cut -d':' -f2)
POSTS=$(echo $DATA_STATS | grep -o '"posts":[0-9]*' | cut -d':' -f2)
COMMENTS=$(echo $DATA_STATS | grep -o '"comments":[0-9]*' | cut -d':' -f2)

echo "   사용자: ${USERS}명, 포스트: ${POSTS}개, 댓글: ${COMMENTS}개"

if [ "$USERS" = "0" ] || [ -z "$USERS" ]; then
    echo -e "${YELLOW}⚠ 데이터가 없습니다. 테스트 데이터를 생성합니다...${NC}"
    curl -X POST "${BASE_URL}/generate-data" -o /dev/null -s
    echo -e "${GREEN}✓ 테스트 데이터 생성 완료 (1000명 사용자, 10000개 포스트, 50000개 댓글)${NC}"
else
    echo -e "${GREEN}✓ 테스트 데이터 존재${NC}"
fi
echo ""

# 벤치마크 실행
echo -e "${YELLOW}[4/6] 벤치마크 실행 중 (limit=${LIMIT})...${NC}"
echo ""

RESULT=$(curl -s "${BASE_URL}/run-all-benchmarks?limit=${LIMIT}")

# 결과 파싱 및 출력
echo -e "${BLUE}━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━${NC}"
echo -e "${BLUE}         벤치마크 테스트 결과${NC}"
echo -e "${BLUE}━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━${NC}"
echo ""

# 각 방법별 결과 추출
for method in "nPlusOne" "fetchJoin" "entityGraph" "batchSize"; do
    METHOD_DATA=$(echo $RESULT | grep -o "\"${method}\":{[^}]*}")

    if [ ! -z "$METHOD_DATA" ]; then
        EXEC_TIME=$(echo $METHOD_DATA | grep -o '"executionTimeMs":[0-9]*' | cut -d':' -f2)
        MEMORY=$(echo $METHOD_DATA | grep -o '"memoryUsedMB":[0-9]*' | cut -d':' -f2)
        QUERY_COUNT=$(echo $METHOD_DATA | grep -o '"queryCount":[0-9]*' | cut -d':' -f2)
        SELECT_COUNT=$(echo $METHOD_DATA | grep -o '"selectCount":[0-9]*' | cut -d':' -f2)
        DATA_SIZE=$(echo $METHOD_DATA | grep -o '"dataSize":[0-9]*' | cut -d':' -f2)

        case $method in
            "nPlusOne")
                echo -e "${RED}N+1 Problem:${NC}"
                ;;
            "fetchJoin")
                echo -e "${GREEN}Fetch Join:${NC}"
                ;;
            "entityGraph")
                echo -e "${GREEN}Entity Graph:${NC}"
                ;;
            "batchSize")
                echo -e "${YELLOW}Batch Size:${NC}"
                ;;
        esac

        echo "  실행시간: ${EXEC_TIME}ms | 메모리: ${MEMORY}MB | 쿼리: ${QUERY_COUNT}개 (SELECT: ${SELECT_COUNT}) | 데이터: ${DATA_SIZE}개"
        echo ""
    fi
done

echo -e "${BLUE}━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━${NC}"
echo ""

echo -e "${YELLOW}[5/6] 결과 리포트 확인${NC}"
echo -e "${GREEN}✓ 벤치마크 완료!${NC}"
echo -e "${YELLOW}📊 상세 리포트는 benchmark_results/ 디렉토리를 확인하세요.${NC}"
echo ""

# 서버 종료
echo -e "${YELLOW}[6/6] 정리 작업${NC}"
echo -e "${YELLOW}[정리] 서버 종료 중...${NC}"
SERVER_PID=$(lsof -ti:${PORT} 2>/dev/null)
if [ ! -z "$SERVER_PID" ]; then
    kill -9 $SERVER_PID 2>/dev/null
    echo -e "${GREEN}✓ 서버 종료 완료 (PID: $SERVER_PID)${NC}"
else
    echo -e "${YELLOW}⚠ 실행 중인 서버를 찾을 수 없습니다.${NC}"
fi
echo ""

# Docker 종료 (선택적)
echo -e "${YELLOW}[정리] Docker 컨테이너 종료 확인...${NC}"
read -p "Docker MySQL 컨테이너도 종료하시겠습니까? (y/N): " STOP_DOCKER
if [[ "$STOP_DOCKER" =~ ^[Yy]$ ]]; then
    echo "Docker 컨테이너 종료 중..."
    docker-compose down
    echo -e "${GREEN}✓ Docker 컨테이너 종료 완료${NC}"
else
    echo -e "${BLUE}ℹ Docker 컨테이너는 계속 실행됩니다.${NC}"
fi
echo ""
echo -e "${GREEN}[완료] 모든 작업이 완료되었습니다.${NC}"
