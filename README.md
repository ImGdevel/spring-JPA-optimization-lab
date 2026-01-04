# PoC Study Lab

성능 최적화 및 기술 검증을 위한 실험 연구 저장소입니다.

## 연구 목록

| No | 연구 주제 | 설명 | 실험 일자 | 문서 |
|----|----------|------|----------|------|
| 1 | N+1 Problem | JPA N+1 문제 분석 및 해결 방법 성능 비교 | 2025-06-24 | [환경 구성](1.%20n-plus-one-problem/환경_구성.md) · [실험 결과](1.%20n-plus-one-problem/실험_결과.md) |
| 2 | Concurrency Control | Optimistic vs Pessimistic Lock vs 원자적 UPDATE 성능 비교 | 2025-07-03 | [환경 구성](2.%20concurrency-control-comparison/환경_구성.md) · [실험 결과](2.%20concurrency-control-comparison/실험_결과.md) |
| 3 | Data Query Optimization | JPA와 QueryDSL을 활용한 데이터 조회 최적화 방법 성능 비교 | 2025-08-12 | [README](3.%20data-query-optimization/README.md) · [환경 구성](3.%20data-query-optimization/환경_구성.md) · [실험 결과](3.%20data-query-optimization/실험_결과.md) |
| 4 | MySQL vs PostgreSQL | 동일한 JPA 서비스에서 MySQL 8과 PostgreSQL 15/16 기능·성능 비교 | TBD | [실험 설계](4.%20mysql-vs-postgresql-comparison/실험_설계.md) |

## 프로젝트 구조

### 0. base-template
Spring Boot + JPA 기반 성능 테스트를 위한 기본 템플릿

### 1. n-plus-one-problem
JPA N+1 문제 분석 및 해결 방법 성능 비교 연구

### 2. concurrency-control-comparison
동시성 제어 메커니즘별 성능 및 데이터 정합성 비교 연구

### 3. data-query-optimization
JPA와 QueryDSL을 활용한 다양한 데이터 조회 방법의 성능 비교 연구

## 기술 스택

- Java 17
- Spring Boot 3.x
- Spring Data JPA
- PostgreSQL 15
- Docker

## 실행 방법

각 프로젝트 디렉토리의 문서를 참고하세요.
