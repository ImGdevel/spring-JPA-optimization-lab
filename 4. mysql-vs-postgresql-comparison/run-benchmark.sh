#!/bin/bash

# 벤치마크 테스트 실행 스크립트 (Linux/Mac)

# 색상 정의
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
CYAN='\033[0;36m'
NC='\033[0m' # No Color

# 설정
HOST="localhost"
PORT="8080"
BASE_URL="http://${HOST}:${PORT}/api/benchmark"
LIMIT="${1:-1000}"  # 기본값: 1000
PROFILE="${SPRING_PROFILES_ACTIVE:-postgres}"
if [ "${PROFILE}" = "mysql" ]; then
  DB_SERVICE="mysql"
  DB_CONTAINER="mysql-vs-postgres-mysql"
elif [ "${PROFILE}" = "postgres" ]; then
  DB_SERVICE="postgres"
  DB_CONTAINER="mysql-vs-postgres-postgres"
else
  echo -e "${RED}[X] 지원하지 않는 PROFILE: ${PROFILE}${NC}"
  exit 1
fi

echo -e "${BLUE}================================${NC}"
echo -e "${BLUE}  벤치마크 테스트 실행 스크립트${NC}"
echo -e "${BLUE}================================${NC}"
echo ""

# [1/4] Docker DB 시작
echo -e "${YELLOW}[1/4]${NC} Docker ${PROFILE} 시작 중"
docker-compose up -d "${DB_SERVICE}"
if [ $? -ne 0 ]; then
    echo -e "${RED}[X] Docker 시작 실패${NC}"
    exit 1
fi
echo -e "${GREEN}[OK] ${PROFILE} 컨테이너 시작 완료${NC}"

# DB health check
echo -e "${CYAN}[i] ${PROFILE} 준비 상태 확인 중${NC}"
WAIT_COUNT=0
if [ "${PROFILE}" = "postgres" ]; then
  while ! docker exec "${DB_CONTAINER}" pg_isready -U testuser -d testdb --quiet 2>/dev/null; do
      WAIT_COUNT=$((WAIT_COUNT + 1))
      if [ $WAIT_COUNT -ge 60 ]; then
          echo -e "${RED}[X] PostgreSQL 시작 시간 초과 (60초)${NC}"
          exit 1
      fi
      sleep 1
  done
else
  while ! docker exec "${DB_CONTAINER}" mysqladmin ping -uroot -proot --silent 2>/dev/null; do
      WAIT_COUNT=$((WAIT_COUNT + 1))
      if [ $WAIT_COUNT -ge 60 ]; then
          echo -e "${RED}[X] MySQL 시작 시간 초과 (60초)${NC}"
          exit 1
      fi
      sleep 1
  done
fi
echo -e "${GREEN}[OK] ${PROFILE} 준비 완료 (${WAIT_COUNT}초 소요)${NC}"
echo ""

# [2/4] Spring Boot 서버 시작
echo -e "${YELLOW}[2/4]${NC} Spring Boot 서버 시작 중"

# 서버가 이미 실행 중인지 확인
if ! curl -s --connect-timeout 3 "${BASE_URL}/data-stats" > /dev/null 2>&1; then
    echo -e "${CYAN}[i] 서버 시작 필요${NC}"
    SPRING_PROFILES_ACTIVE=${PROFILE} ./gradlew bootRun -x test > /dev/null 2>&1 &

    # 서버 health check
    echo -e "${CYAN}[i] 서버 준비 상태 확인 중${NC}"
    SERVER_WAIT=0
    while ! curl -s --connect-timeout 2 "${BASE_URL}/data-stats" > /dev/null 2>&1; do
        SERVER_WAIT=$((SERVER_WAIT + 1))
        if [ $SERVER_WAIT -ge 120 ]; then
            echo -e "${RED}[X] 서버 시작 시간 초과 (120초)${NC}"
            exit 1
        fi
        sleep 1
    done
    echo -e "${GREEN}[OK] 서버 준비 완료 (${SERVER_WAIT}초 소요)${NC}"
else
    echo -e "${GREEN}[OK] 서버가 이미 실행 중입니다${NC}"
fi
echo ""

# [3/4] 테스트 데이터 확인/생성
echo -e "${YELLOW}[3/4]${NC} 테스트 데이터 확인 중"
DATA_STATS=$(curl -s "${BASE_URL}/data-stats")
USERS=$(echo $DATA_STATS | grep -o '"users":[0-9]*' | cut -d':' -f2)
POSTS=$(echo $DATA_STATS | grep -o '"posts":[0-9]*' | cut -d':' -f2)
COMMENTS=$(echo $DATA_STATS | grep -o '"comments":[0-9]*' | cut -d':' -f2)

echo "   사용자: ${USERS}명, 포스트: ${POSTS}개, 댓글: ${COMMENTS}개"

if [ "$USERS" = "0" ] || [ -z "$USERS" ]; then
    echo -e "${CYAN}[i] 테스트 데이터 생성 중${NC}"
    curl -X POST "${BASE_URL}/generate-data" -o /dev/null -s
    echo -e "${GREEN}[OK] 테스트 데이터 생성 완료 (1000명 사용자, 10000개 포스트, 50000개 댓글)${NC}"
else
    echo -e "${GREEN}[OK] 테스트 데이터 존재${NC}"
fi
echo ""

# [4/4] 벤치마크 실행
echo -e "${YELLOW}[4/4]${NC} 벤치마크 실행 중 (limit=${LIMIT})"
echo ""

RESULT=$(curl -s "${BASE_URL}/run-all-benchmarks?limit=${LIMIT}")

# 결과 파싱 및 출력
echo -e "${BLUE}========================================${NC}"
echo -e "${BLUE}       벤치마크 테스트 결과${NC}"
echo -e "${BLUE}========================================${NC}"
echo ""

# N+1 Problem
METHOD_DATA=$(echo $RESULT | grep -o '"nPlusOne":{[^}]*}')
if [ ! -z "$METHOD_DATA" ]; then
    EXEC_TIME=$(echo $METHOD_DATA | grep -o '"executionTimeMs":[0-9]*' | cut -d':' -f2)
    MEMORY=$(echo $METHOD_DATA | grep -o '"memoryUsedMB":[0-9]*' | cut -d':' -f2)
    QUERY_COUNT=$(echo $METHOD_DATA | grep -o '"queryCount":[0-9]*' | cut -d':' -f2)
    SELECT_COUNT=$(echo $METHOD_DATA | grep -o '"selectCount":[0-9]*' | cut -d':' -f2)
    DATA_SIZE=$(echo $METHOD_DATA | grep -o '"dataSize":[0-9]*' | cut -d':' -f2)

    echo -e "${RED}N+1 Problem:${NC}"
    echo "  실행시간: ${EXEC_TIME}ms | 메모리: ${MEMORY}MB | 쿼리: ${QUERY_COUNT}개 (SELECT: ${SELECT_COUNT}) | 데이터: ${DATA_SIZE}개"
    echo ""
fi

# Fetch Join
METHOD_DATA=$(echo $RESULT | grep -o '"fetchJoin":{[^}]*}')
if [ ! -z "$METHOD_DATA" ]; then
    EXEC_TIME=$(echo $METHOD_DATA | grep -o '"executionTimeMs":[0-9]*' | cut -d':' -f2)
    MEMORY=$(echo $METHOD_DATA | grep -o '"memoryUsedMB":[0-9]*' | cut -d':' -f2)
    QUERY_COUNT=$(echo $METHOD_DATA | grep -o '"queryCount":[0-9]*' | cut -d':' -f2)
    SELECT_COUNT=$(echo $METHOD_DATA | grep -o '"selectCount":[0-9]*' | cut -d':' -f2)
    DATA_SIZE=$(echo $METHOD_DATA | grep -o '"dataSize":[0-9]*' | cut -d':' -f2)

    echo -e "${GREEN}Fetch Join:${NC}"
    echo "  실행시간: ${EXEC_TIME}ms | 메모리: ${MEMORY}MB | 쿼리: ${QUERY_COUNT}개 (SELECT: ${SELECT_COUNT}) | 데이터: ${DATA_SIZE}개"
    echo ""
fi

# Entity Graph
METHOD_DATA=$(echo $RESULT | grep -o '"entityGraph":{[^}]*}')
if [ ! -z "$METHOD_DATA" ]; then
    EXEC_TIME=$(echo $METHOD_DATA | grep -o '"executionTimeMs":[0-9]*' | cut -d':' -f2)
    MEMORY=$(echo $METHOD_DATA | grep -o '"memoryUsedMB":[0-9]*' | cut -d':' -f2)
    QUERY_COUNT=$(echo $METHOD_DATA | grep -o '"queryCount":[0-9]*' | cut -d':' -f2)
    SELECT_COUNT=$(echo $METHOD_DATA | grep -o '"selectCount":[0-9]*' | cut -d':' -f2)
    DATA_SIZE=$(echo $METHOD_DATA | grep -o '"dataSize":[0-9]*' | cut -d':' -f2)

    echo -e "${GREEN}Entity Graph:${NC}"
    echo "  실행시간: ${EXEC_TIME}ms | 메모리: ${MEMORY}MB | 쿼리: ${QUERY_COUNT}개 (SELECT: ${SELECT_COUNT}) | 데이터: ${DATA_SIZE}개"
    echo ""
fi

# Batch Size
METHOD_DATA=$(echo $RESULT | grep -o '"batchSize":{[^}]*}')
if [ ! -z "$METHOD_DATA" ]; then
    EXEC_TIME=$(echo $METHOD_DATA | grep -o '"executionTimeMs":[0-9]*' | cut -d':' -f2)
    MEMORY=$(echo $METHOD_DATA | grep -o '"memoryUsedMB":[0-9]*' | cut -d':' -f2)
    QUERY_COUNT=$(echo $METHOD_DATA | grep -o '"queryCount":[0-9]*' | cut -d':' -f2)
    SELECT_COUNT=$(echo $METHOD_DATA | grep -o '"selectCount":[0-9]*' | cut -d':' -f2)
    DATA_SIZE=$(echo $METHOD_DATA | grep -o '"dataSize":[0-9]*' | cut -d':' -f2)

    echo -e "${YELLOW}Batch Size:${NC}"
    echo "  실행시간: ${EXEC_TIME}ms | 메모리: ${MEMORY}MB | 쿼리: ${QUERY_COUNT}개 (SELECT: ${SELECT_COUNT}) | 데이터: ${DATA_SIZE}개"
    echo ""
fi

echo -e "${BLUE}========================================${NC}"
echo ""

# 리포트
echo -e "${GREEN}[OK] 벤치마크 완료!${NC}"
echo -e "${CYAN}[i] 상세 리포트: benchmark_results 디렉토리${NC}"
echo ""

# 정리 작업
echo -e "${YELLOW}정리 작업${NC}"
echo -e "${CYAN}[i] 서버 종료 중${NC}"
SERVER_PID=$(lsof -ti:${PORT} 2>/dev/null)
if [ ! -z "$SERVER_PID" ]; then
    kill -9 $SERVER_PID 2>/dev/null
    echo -e "${GREEN}[OK] 서버 종료 완료 (PID: $SERVER_PID)${NC}"
else
    echo -e "${CYAN}[i] 실행 중인 서버 없음${NC}"
fi
echo ""

echo -e "${CYAN}[i] Docker 컨테이너는 계속 실행됩니다${NC}"
echo -e "${CYAN}[i] 종료하려면: docker-compose down${NC}"
echo ""
echo -e "${GREEN}[완료] 모든 작업이 완료되었습니다.${NC}"
