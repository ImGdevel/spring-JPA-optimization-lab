# Spring JPA MySQL vs PostgreSQL 비교 실험

동일한 Spring Boot JPA 애플리케이션에서 MySQL 8과 PostgreSQL 15/16을 대상으로 기능/성능 차이를 정량적으로 비교하는 연구입니다. 설계 문서는 `실험_설계.md`에서 상세히 다룹니다.

## 문서
- [실험 설계](실험_설계.md)

## 진행 요약
- base-template를 복사해 MySQL·PostgreSQL 두 프로파일(`mysql`, `postgres`)로 실행하도록 설정
- Flyway로 공통 스키마 적용, 동일 데이터 세트(10만/100만 레벨) 주입
- Testcontainers 기반 통합 테스트로 기능/락 시나리오 검증, k6/JMeter로 부하 테스트 수행
- 결과는 `build/reports/db-comparison/` 및 `results/` 디렉토리에 JSON/CSV로 저장

## 환경 준비
- 데이터베이스 컨테이너 기동: `docker-compose up -d mysql postgres`
- 기본 실행 프로파일: `mysql` (로컬 MySQL 접속), PostgreSQL 사용 시 `SPRING_PROFILES_ACTIVE=postgres`
- 실행 예시
  - MySQL: `SPRING_PROFILES_ACTIVE=mysql ./gradlew bootRun`
  - PostgreSQL: `SPRING_PROFILES_ACTIVE=postgres ./gradlew bootRun`
- 설정 파일: `src/main/resources/application.yml`(공통) · `application-mysql.yml` · `application-postgres.yml`
- 마이그레이션 위치: `src/main/resources/db/migration/common|mysql|postgres`
- 데이터베이스 기동: `docker-compose up -d mysql postgres` (또는 프로파일별 단독 기동)
