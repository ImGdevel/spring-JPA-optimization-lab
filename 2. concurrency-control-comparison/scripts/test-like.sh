#!/bin/bash

# 좋아요 추가 동시성 테스트 스크립트

if [ -z "$1" ]; then
    POST_ID=1
else
    POST_ID=$1
fi

if [ -z "$2" ]; then
    CONCURRENT_USERS=100
else
    CONCURRENT_USERS=$2
fi

if [ -z "$3" ]; then
    METHOD="atomic"
else
    METHOD=$3
fi

echo "======================================"
echo "좋아요 동시성 테스트"
echo "======================================"
echo "포스트 ID: $POST_ID"
echo "동시 요청 수: $CONCURRENT_USERS"
echo "방법: $METHOD"
echo "======================================"
echo ""

# 초기 좋아요 수 확인
echo "초기 좋아요 수 확인 중..."
INITIAL_COUNT=$(curl -s "http://localhost:8080/api/concurrency/posts/$POST_ID/like-count" | grep -o '"likeCount":[0-9]*' | grep -o '[0-9]*')
echo "초기 좋아요 수: $INITIAL_COUNT"
echo ""

# 동시 요청 실행
echo "동시 요청 $CONCURRENT_USERS개 실행 중..."
START_TIME=$(date +%s%N)

for i in $(seq 1 $CONCURRENT_USERS); do
    USER_ID=$i
    curl -s -X POST "http://localhost:8080/api/concurrency/posts/$POST_ID/like?userId=$USER_ID&method=$METHOD" > /dev/null &
done

# 모든 요청 완료 대기
wait

END_TIME=$(date +%s%N)
DURATION=$(( (END_TIME - START_TIME) / 1000000 ))

echo "완료! 소요 시간: ${DURATION}ms"
echo ""

# 최종 좋아요 수 확인
echo "최종 좋아요 수 확인 중..."
sleep 1
RESPONSE=$(curl -s "http://localhost:8080/api/concurrency/posts/$POST_ID/like-count")
FINAL_COUNT=$(echo $RESPONSE | grep -o '"likeCount":[0-9]*' | grep -o '[0-9]*')
INTEGRITY=$(echo $RESPONSE | grep -o '"dataIntegrity":\(true\|false\)' | grep -o '\(true\|false\)')
ACTUAL_INCREMENT=$((FINAL_COUNT - INITIAL_COUNT))

echo ""
echo "======================================"
echo "테스트 결과"
echo "======================================"
echo "초기 좋아요 수: $INITIAL_COUNT"
echo "최종 좋아요 수: $FINAL_COUNT"
echo "예상 증가: $CONCURRENT_USERS"
echo "실제 증가: $ACTUAL_INCREMENT"

if [ "$ACTUAL_INCREMENT" -eq "$CONCURRENT_USERS" ] && [ "$INTEGRITY" = "true" ]; then
    echo "데이터 정합성: OK"
else
    echo "데이터 정합성: FAIL"
    if [ "$INTEGRITY" = "false" ]; then
        echo "  - likeCount와 실제 PostLike 개수 불일치"
    fi
    if [ "$ACTUAL_INCREMENT" -ne "$CONCURRENT_USERS" ]; then
        echo "  - 예상 증가량과 실제 증가량 불일치 (손실: $((CONCURRENT_USERS - ACTUAL_INCREMENT)))"
    fi
fi

echo "실행 시간: ${DURATION}ms"
echo "처리량: $(echo "scale=2; $CONCURRENT_USERS * 1000 / $DURATION" | bc) req/s"
echo "======================================"
