#!/bin/bash

echo "N+1 문제 연구 벤치마크 실행 스크립트"
echo "================================"

echo
echo "1. Docker 환경 시작..."
docker-compose up -d mysql
sleep 10

echo
echo "2. 애플리케이션 빌드 및 시작..."
./gradlew bootRun &
APP_PID=$!

echo
echo "3. 애플리케이션 시작 대기 (30초)..."
sleep 30

echo
echo "4. 테스트 데이터 생성..."
curl -X POST http://localhost:8080/api/benchmark/generate-data

echo
echo "5. 전체 벤치마크 실행..."
curl "http://localhost:8080/api/benchmark/run-all-benchmarks?limit=100"

echo
echo "6. 결과 확인..."
echo "결과 파일은 benchmark_results 디렉토리에 저장됩니다."
ls -la benchmark_results/

echo
echo "벤치마크 실행 완료!"
echo "Swagger UI: http://localhost:8080/swagger-ui/index.html"

read -p "애플리케이션을 종료하시겠습니까? (y/n): " -n 1 -r
echo
if [[ $REPLY =~ ^[Yy]$ ]]
then
    kill $APP_PID
    docker-compose down
fi