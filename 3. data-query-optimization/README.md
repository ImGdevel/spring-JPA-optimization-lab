# 데이터 조회 최적화 연구

> JPA와 QueryDSL을 활용한 다양한 데이터 조회 방법의 성능 비교 분석

## 프로젝트 개요

본 프로젝트는 Spring Boot + JPA + QueryDSL 환경에서 다양한 데이터 조회 방법의 성능을 비교 분석한 실험입니다. 실제 운영 환경에서 발생할 수 있는 N+1 문제, 메모리 사용량, 쿼리 최적화 등의 이슈를 다루며, 각 방법의 장단점과 적절한 사용 사례를 제시합니다.

**실험 일시**: 2025년 8월 12일

## 주요 실험 결과

### Pagination 사용 시 (1,000개 조회)

| 순위 | 방법 | 실행시간 | 메모리 | 성능지수 | 특징 |
|-----|------|---------|-------|---------|------|
| 1위 | **InMemoryJoin** | 70ms | 8MB | 150 | 최고 성능, 최소 메모리 |
| 2위 | **DTO Projection** | 78ms | 19MB | 289 | 단일 쿼리, 메모리 효율적 |
| 3위 | Entity Graph | 188ms | 32MB | 508 | 안정적 성능 |

### 전체 조회 시 (10,000개)

| 순위 | 방법 | 실행시간 | 메모리 | 성능지수 |
|-----|------|---------|-------|---------|
| 1위 | **QueryDSL DTO** | 342ms | 100MB | 1,356 |
| 2위 | InMemoryJoin | 396ms | 88MB | 1,276 |
| 3위 | Fetch Join | 1,442ms | 273MB | 4,190 |

### 핵심 인사이트

1. **InMemoryJoin + Pagination**: 중소규모 데이터 조회 시 최고 성능
   - 단순한 2개의 쿼리로 최소 메모리 사용
   - GC 부담 없음, 확장성 우수

2. **DTO Projection**: API 응답 최적화에 최적
   - 단일 쿼리로 필요한 컬럼만 조회
   - 네트워크 트래픽 최소화

3. **Pagination의 중요성**:
   - 전체 조회 대비 **70~90% 성능 향상**
   - 메모리 사용량 **75~85% 절감**

## 기술 스택

- **Backend**: Spring Boot 3.2.2, Spring Data JPA, Hibernate, QueryDSL 5.0.0
- **Database**: PostgreSQL 15 (Docker)
- **Language**: Java 17
- **Build**: Gradle 8.x

## 테스트 데이터

- User: 1,000명
- Post: 10,000개
- Comment: 50,000개
- PostFile: 20,000개
- CommentFile: 25,000개

## 문서

### 📊 [실험 결과](./실험_결과.md)
실험의 상세한 결과와 각 방법에 대한 성능 분석, 권장 사용 사례를 확인할 수 있습니다.

**주요 내용**:
- 9가지 조회 방법 성능 비교 (Pagination 사용/미사용)
- 각 방법의 작동 방식 및 쿼리 분석
- 메모리 사용량, GC 영향도, 쿼리 수 측정
- 실무 적용 가이드 및 Best Practices
- 시나리오별 권장 방법

### ⚙️ [환경 구성](./환경_구성.md)
실험 환경 구축 방법과 프로젝트 구조, 실행 방법을 안내합니다.

**주요 내용**:
- Docker 기반 PostgreSQL 설정
- 엔티티 구조 및 관계 설명
- 벤치마크 시스템 구조
- 프로젝트 실행 방법
- 커스텀 성능 모니터링 구현

## 실험 결과 데이터

실제 벤치마크 실행 결과는 [benchmark_results](./benchmark_results/) 디렉토리에서 확인할 수 있습니다.

각 실행 결과는 다음을 포함합니다:
- `benchmark.csv`: 원시 데이터
- `benchmark.json`: 상세 메트릭
- `performance_report.md`: 성능 분석 리포트

## 실무 적용 가이드

### 중소규모 데이터 조회 (< 10,000건)
```
✅ InMemoryJoin + Pagination (최고 성능)
✅ DTO Projection (단순함)
```

### 대용량 리스트 조회
```
✅ QueryDSL DTO (전체 조회)
✅ Batch Fetch Size 조정
```

### API 응답 최적화
```
✅ DTO Projection (필요한 컬럼만)
✅ 페이징 필수 적용
```

### 복잡한 조인 & 집계
```
✅ Native Query
✅ QueryDSL Subquery
```

## 주요 발견 사항

1. **Pagination은 필수**: 성능 70~90% 향상, 메모리 75~85% 절감
2. **InMemoryJoin의 우수성**: 중소규모 데이터에서 최고 성능 (70ms)
3. **DTO Projection의 효율성**: 단일 쿼리로 안정적 성능 (78ms)
4. **Fetch Join의 함정**: Pagination 미적용 시 심각한 성능 저하
5. **Entity Graph의 안정성**: 중간 규모 데이터에 적합 (188ms)

## 라이선스

This project is for educational and research purposes.
