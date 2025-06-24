# 성능 연구용 Base Template

성능 벤치마크 연구 프로젝트를 위한 재사용 가능한 Spring Boot 템플릿입니다. 다양한 연구 주제에 맞게 쉽게 복사하고 커스터마이징할 수 있습니다.

## 개요

이 템플릿은 다음을 포함합니다:
- **Spring Boot 3.2.2** with JPA and MySQL
- **Docker Compose**를 통한 간편한 환경 구성
- **성능 모니터링 유틸리티** (실행 시간, 메모리 사용량)
- **결과 내보내기 서비스** (JSON, CSV, Markdown 리포트)
- **벤치마크 자동화 스크립트**

## 프로젝트 구조

```
base-template/
├── src/main/java/com/study/base/
│   ├── BaseApplication.java          # 메인 애플리케이션
│   ├── controller/
│   │   └── BenchmarkController.java  # 벤치마크 REST API
│   ├── entity/                        # 샘플 엔티티 (연구 주제에 맞게 수정)
│   │   ├── User.java
│   │   ├── Post.java
│   │   └── Comment.java
│   ├── dto/                           # DTO
│   ├── repository/                    # JPA Repository
│   └── service/
│       ├── BenchmarkService.java      # 벤치마크 로직
│       ├── PerformanceMonitor.java    # 성능 측정 유틸
│       ├── ResultExportService.java   # 결과 파일 저장
│       └── DataGenerationService.java # 테스트 데이터 생성
├── docker-compose.yml                 # MySQL 컨테이너 설정
├── run_benchmark.sh                   # 벤치마크 자동 실행 (Linux/Mac)
└── run_benchmark.bat                  # 벤치마크 자동 실행 (Windows)
```

## 빠른 시작

### 1. 사전 요구사항

- Java 17+
- Docker & Docker Compose
- MySQL 8.0 (Docker 사용)

### 2. 복사 및 커스터마이징

```bash
# 템플릿을 새 연구 프로젝트로 복사
cp -r base-template my-research-topic

# 프로젝트로 이동
cd my-research-topic

# settings.gradle에서 프로젝트 이름 변경
# rootProject.name = 'my-research-topic'
```

### 3. 연구 주제에 맞게 수정

#### 도메인 엔티티 수정
`src/main/java/com/study/base/entity/`의 샘플 엔티티를 수정하거나 교체:
- `User.java`, `Post.java`, `Comment.java`는 예시입니다
- 연구 주제에 맞는 엔티티를 작성하세요

#### 벤치마크 로직 구현
`BenchmarkService.java`에서 테스트 시나리오 구현:

```java
@Service
@RequiredArgsConstructor
public class BenchmarkService {

    public Map<String, Object> benchmarkApproachA(int dataSize) {
        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            // 접근 방식 A 구현
            return yourRepository.findWithApproachA();
        });

        return buildBenchmarkResult("방식 A", result);
    }

    public Map<String, Object> benchmarkApproachB(int dataSize) {
        // 접근 방식 B 구현
    }
}
```

#### 데이터 생성 로직 수정
`DataGenerationService.java`에서 적절한 테스트 데이터 생성:

```java
public void generateLargeDataSet() {
    // 도메인 모델에 맞는 데이터 생성
    // 예: 사용자, 게시글, 댓글 등 생성
}
```

### 4. 벤치마크 실행

#### 방법 A: 자동화 스크립트 (권장)

**Linux/Mac:**
```bash
chmod +x run_benchmark.sh
./run_benchmark.sh
```

**Windows:**
```cmd
run_benchmark.bat
```

#### 방법 B: 수동 실행

1. MySQL 컨테이너 시작:
```bash
docker-compose up -d mysql
```

2. 애플리케이션 실행:
```bash
./gradlew bootRun
```

3. 테스트 데이터 생성:
```bash
curl -X POST http://localhost:8080/api/benchmark/generate-data
```

4. 벤치마크 실행:
```bash
curl "http://localhost:8080/api/benchmark/run-all-benchmarks?limit=100"
```

## API 엔드포인트

| Method | Endpoint | 설명 |
|--------|----------|------|
| POST | `/api/benchmark/generate-data` | 테스트 데이터 생성 |
| DELETE | `/api/benchmark/clear-data` | 모든 테스트 데이터 삭제 |
| GET | `/api/benchmark/run-all-benchmarks?limit=100` | 모든 벤치마크 실행 |
| GET | `/api/benchmark/data-stats` | 데이터 통계 조회 |

## 설정

### 데이터베이스 설정

`src/main/resources/application.properties` 수정:

```properties
# 데이터베이스 설정
spring.datasource.url=jdbc:mysql://localhost:3306/testdb
spring.datasource.username=root
spring.datasource.password=1234

# JPA 설정
spring.jpa.hibernate.ddl-auto=create-drop
spring.jpa.show-sql=true
```

### Docker 설정

`docker-compose.yml`에서 MySQL 설정 커스터마이징:

```yaml
services:
  mysql:
    container_name: my-project-mysql  # 변경
    environment:
      MYSQL_DATABASE: testdb          # 필요시 변경
```

## 벤치마크 결과

결과는 `benchmark_results/` 디렉토리에 3가지 형식으로 저장됩니다:

1. **JSON** (`benchmark_YYYY-MM-DD_HH-mm-ss.json`)
   - 추가 분석을 위한 기계 판독 가능 형식

2. **CSV** (`benchmark_YYYY-MM-DD_HH-mm-ss.csv`)
   - 스프레드시트 호환 형식

3. **Markdown 리포트** (`performance_report_YYYY-MM-DD_HH-mm-ss.md`)
   - 분석이 포함된 사람이 읽기 쉬운 리포트

## 커스터마이징 체크리스트

새 연구 프로젝트 시작 시 다음을 수정하세요:

- [ ] `settings.gradle`에서 프로젝트 이름
- [ ] `docker-compose.yml`에서 컨테이너 이름
- [ ] `entity/` 패키지의 엔티티
- [ ] Repository 인터페이스
- [ ] DTO 클래스
- [ ] `BenchmarkService.java` - 테스트 방식 구현
- [ ] `DataGenerationService.java` - 테스트 데이터 생성
- [ ] `BenchmarkController.java` - 필요시 엔드포인트 추가/삭제
- [ ] 연구 주제에 맞게 README 수정

## 성능 메트릭

### 기본 메트릭
- **실행 시간**: 작업 완료에 걸린 시간 (밀리초)
- **메모리 사용량**: 작업 중 증가한 힙 메모리 (메가바이트)
- **데이터 크기**: 처리된 엔티티 개수

### JVM 상세 메트릭
- **힙 메모리 상세**
  - Heap Used Before/After: 작업 전후 힙 사용량
  - Heap Max: 최대 힙 크기
  - Heap Committed: 커밋된 힙 크기
- **GC (Garbage Collection) 메트릭**
  - GC Count: 작업 중 발생한 GC 실행 횟수
  - GC Time: GC에 소요된 총 시간 (밀리초)
- **스레드 메트릭**
  - Active Thread Count: 활성 스레드 수
  - Peak Thread Count: 최대 스레드 수
  - ThreadPool (사용 시): 풀 크기, 활성 스레드, 대기 작업 수

### 데이터베이스 쿼리 메트릭 ⭐
- **Query Count**: 총 실행된 쿼리 수
- **SELECT Count**: SELECT 쿼리 수
- **INSERT Count**: INSERT 쿼리 수
- **UPDATE Count**: UPDATE 쿼리 수
- **DELETE Count**: DELETE 쿼리 수

**N+1 문제 자동 감지**: 쿼리 수가 데이터 개수보다 많으면 성능 지수에 페널티 부여

### 성능 지수
- 계산식: `실행시간 + (메모리사용량 × 10) + (GC시간 × 2) + N+1 페널티`
- N+1 페널티: `(쿼리수 - 데이터수) × 5` (쿼리수 > 데이터수인 경우)
- 성능 지수가 낮을수록 더 좋은 성능

### Warmup 지원
JIT 컴파일 효과를 배제하고 정확한 측정을 위한 사전 실행:

```java
// Warmup 3회 후 측정
PerformanceResult result = performanceMonitor.measurePerformance(() -> {
    return repository.findAll();
}, null, 3);  // 3번 warmup 실행
```

### ThreadPool 모니터링 (선택적)
ThreadPool을 사용하는 경우:

```java
ThreadPoolExecutor executor = (ThreadPoolExecutor) Executors.newFixedThreadPool(10);

PerformanceResult result = performanceMonitor.measurePerformance(() -> {
    return repository.findAll();
}, executor, 2);  // executor 포함, warmup 2회

// 결과에 poolSize, activePoolThreads, queuedTasks 포함됨
```

## 연구 팁

1. **Warm-up 실행**: 실제 측정 전 워밍업 반복 고려
2. **여러 번 실행**: 벤치마크를 여러 번 실행하고 평균 계산
3. **데이터 볼륨**: 다양한 데이터 크기로 테스트 (100, 1000, 10000개)
4. **JVM 튜닝**: 일관된 결과를 위해 필요시 JVM 파라미터 조정
5. **격리**: 간섭을 최소화하기 위해 격리된 환경에서 실행

## 문제 해결

### 포트 충돌
포트 3306 또는 8080이 이미 사용 중인 경우:
- `docker-compose.yml`과 `application.properties`에서 MySQL 포트 변경
- `application.properties`에서 애플리케이션 포트 변경: `server.port=8081`

### 데이터베이스 연결 문제
```bash
# MySQL 컨테이너 실행 확인
docker ps

# MySQL 로그 확인
docker-compose logs mysql

# 컨테이너 재시작
docker-compose down && docker-compose up -d
```

### 빌드 문제
```bash
# 클린 빌드
./gradlew clean build

# 의존성 새로고침
./gradlew --refresh-dependencies build
```

## 사용 기술

- **Spring Boot 3.2.2** - 애플리케이션 프레임워크
- **Spring Data JPA** - 데이터 영속성
- **MySQL 8.0** - 데이터베이스
- **H2 Database** - 테스트용 인메모리 DB
- **Lombok** - 보일러플레이트 코드 감소
- **OpenCSV** - CSV 파일 생성
- **Jackson** - JSON 직렬화
- **Docker** - 컨테이너화

## 라이선스

연구 목적을 위한 템플릿입니다. 자유롭게 커스터마이징하고 사용하세요.

## 기여

이 템플릿은 PoC-Study-Lab 프로젝트를 위해 만들어졌습니다. 연구 필요에 따라 자유롭게 확장하고 개선하세요.
