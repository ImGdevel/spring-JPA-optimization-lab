# Spring JPA MySQL vs PostgreSQL 비교 실험

동일한 Spring Boot JPA 애플리케이션에서 MySQL 8과 PostgreSQL 15/16을 대상으로 기능/성능 차이를 정량적으로 비교하는 연구입니다. 설계 문서는 `실험_설계.md`에서 상세히 다룹니다.

## 문서
- [실험 설계](실험_설계.md)

## 진행 요약
- 도메인 확장: 주문(Order)·결제(Payment)·주문항목(OrderItem) + 사용자(User)로 JSON/UUID/금액/시계열/락 시나리오 커버
- MySQL·PostgreSQL 프로파일(`mysql`, `postgres`)로 실행, Flyway 공통 스키마 적용
- Testcontainers 기반 호환성 테스트 및 벤치 엔드포인트 `/api/benchmark/*`
- 결과는 `build/reports/db-comparison/` 및 `results/` 디렉토리에 JSON/CSV로 저장 예정

## 환경 준비
- 데이터베이스 컨테이너 기동: `docker-compose up -d mysql postgres`
- 기본 실행 프로파일: `mysql` (로컬 MySQL 접속), PostgreSQL 사용 시 `SPRING_PROFILES_ACTIVE=postgres`
- 실행 예시
  - MySQL: `SPRING_PROFILES_ACTIVE=mysql ./gradlew bootRun`
  - PostgreSQL: `SPRING_PROFILES_ACTIVE=postgres ./gradlew bootRun`
- 설정 파일: `src/main/resources/application.yml`(공통) · `application-mysql.yml` · `application-postgres.yml`
- 마이그레이션 위치: `src/main/resources/db/migration/common|mysql|postgres`
- 데이터베이스 기동: `docker-compose up -d mysql postgres` (또는 프로파일별 단독 기동)

## 주요 REST 엔드포인트
- 데이터 생성/삭제: `POST /api/benchmark/generate-data`, `DELETE /api/benchmark/clear-data`
- 데이터 통계: `GET /api/benchmark/data-stats` (users/orders/payments)
- 벤치마크:
  - 주문 페이징: `GET /api/benchmark/orders/paging?limit=100`
  - 최근 주문(7일) 조회: `GET /api/benchmark/orders/hot-window?limit=100`
  - 결제 메타데이터 검색: `GET /api/benchmark/payments/metadata-search?keyword=00`
  - 전체 실행: `GET /api/benchmark/run-all?limit=100&keyword=00`
  - 락 시나리오: `GET /api/benchmark/locks/optimistic`, `GET /api/benchmark/locks/pessimistic` (결과는 `build/reports/db-comparison/lock-{profile}.json` 저장)

## k6 부하 스크립트
- 위치: `benchmarks/k6/read-heavy.js`, `benchmarks/k6/write-heavy.js`
- 실행 예시
  - READ-heavy: `BASE_URL=http://localhost:8080 VUS=50 DURATION=2m k6 run benchmarks/k6/read-heavy.js`
  - WRITE-heavy(락 시나리오 호출): `BASE_URL=http://localhost:8080 VUS=20 DURATION=1m k6 run benchmarks/k6/write-heavy.js`
