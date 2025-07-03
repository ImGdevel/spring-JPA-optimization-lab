package com.study.concurrency.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.opencsv.CSVWriter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 벤치마크 결과를 여러 형식으로 내보내는 범용 서비스
 * 연구 주제에 맞게 리포트 생성 로직을 커스터마이징할 수 있습니다
 */
@Service
@Slf4j
public class ResultExportService {

    private static final String RESULTS_DIR = "benchmark_results";
    private static final ObjectMapper objectMapper = new ObjectMapper()
        .enable(SerializationFeature.INDENT_OUTPUT);

    /**
     * 벤치마크 결과를 여러 형식으로 저장
     * @param results 벤치마크 데이터 (메서드명이 키)
     * @param reportTitle 마크다운 리포트 제목 (예: "N+1 문제", "캐싱 전략")
     */
    public static void saveBenchmarkResults(Map<String, Object> results, String reportTitle) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));

        // benchmark_results/날짜_시간/ 형식의 디렉토리 생성
        File baseDir = new File(RESULTS_DIR);
        File resultDir = new File(baseDir, timestamp);
        if (!resultDir.exists()) {
            resultDir.mkdirs();
        }

        saveAsJson(results, resultDir);
        saveAsCsv(results, resultDir);
        generatePerformanceReport(results, resultDir, reportTitle);

        log.info("벤치마크 결과 저장 완료: {}", resultDir.getAbsolutePath());
    }

    /**
     * 기본 제목으로 결과 저장
     */
    public static void saveBenchmarkResults(Map<String, Object> results) {
        saveBenchmarkResults(results, "성능 벤치마크 리포트");
    }

    /**
     * 동시성 제어 벤치마크 결과 저장
     */
    public static void saveConcurrencyBenchmarkResults(Map<String, Object> results) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));

        File baseDir = new File(RESULTS_DIR);
        File resultDir = new File(baseDir, timestamp);
        if (!resultDir.exists()) {
            resultDir.mkdirs();
        }

        saveAsJson(results, resultDir);
        saveConcurrencyAsCsv(results, resultDir);
        generateConcurrencyReport(results, resultDir);

        log.info("동시성 벤치마크 결과 저장 완료: {}", resultDir.getAbsolutePath());
    }

    private static void saveAsJson(Map<String, Object> results, File resultDir) {
        try {
            File jsonFile = new File(resultDir, "benchmark.json");
            objectMapper.writeValue(jsonFile, results);
            log.info("JSON 결과 저장: {}", jsonFile.getAbsolutePath());
        } catch (IOException e) {
            log.error("JSON 저장 실패", e);
        }
    }

    private static void saveAsCsv(Map<String, Object> results, File resultDir) {
        try {
            File csvFile = new File(resultDir, "benchmark.csv");
            try (FileWriter fileWriter = new FileWriter(csvFile);
                 CSVWriter csvWriter = new CSVWriter(fileWriter)) {

                String[] header = {
                    "Method", "ExecutionTime(ms)", "MemoryUsed(MB)", "HeapBefore(MB)", "HeapAfter(MB)",
                    "HeapMax(MB)", "GC_Count", "GC_Time(ms)", "Threads", "QueryCount", "SELECT", "INSERT",
                    "UPDATE", "DELETE", "DataSize", "Timestamp"
                };
                csvWriter.writeNext(header);
                for (Map.Entry<String, Object> entry : results.entrySet()) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> benchmark = (Map<String, Object>) entry.getValue();

                    String[] row = {
                        benchmark.get("method").toString(),
                        benchmark.get("executionTimeMs").toString(),
                        benchmark.get("memoryUsedMB").toString(),
                        getOrDefault(benchmark, "heapUsedBefore", "0"),
                        getOrDefault(benchmark, "heapUsedAfter", "0"),
                        getOrDefault(benchmark, "heapMax", "0"),
                        getOrDefault(benchmark, "gcCount", "0"),
                        getOrDefault(benchmark, "gcTime", "0"),
                        getOrDefault(benchmark, "threadCount", "0"),
                        getOrDefault(benchmark, "queryCount", "0"),
                        getOrDefault(benchmark, "selectCount", "0"),
                        getOrDefault(benchmark, "insertCount", "0"),
                        getOrDefault(benchmark, "updateCount", "0"),
                        getOrDefault(benchmark, "deleteCount", "0"),
                        benchmark.get("dataSize").toString(),
                        benchmark.get("timestamp").toString()
                    };
                    csvWriter.writeNext(row);
                }
            }
            log.info("CSV 결과 저장: {}", csvFile.getAbsolutePath());
        } catch (IOException e) {
            log.error("CSV 저장 실패", e);
        }
    }

    private static String getOrDefault(Map<String, Object> map, String key, String defaultValue) {
        Object value = map.get(key);
        return value != null ? value.toString() : defaultValue;
    }

    private static void generatePerformanceReport(Map<String, Object> results, File resultDir, String reportTitle) {
        try {
            File reportFile = new File(resultDir, "performance_report.md");
            try (FileWriter writer = new FileWriter(reportFile)) {

                writer.write("# " + reportTitle + "\n\n");
                writer.write("**생성 시간:** " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + "\n\n");

                writer.write("## 성능 비교 결과\n\n");
                writer.write("| 방법 | 실행시간(ms) | 메모리(MB) | Heap전/후(MB) | GC | 쿼리수 | SELECT | 데이터 | 성능지수 |\n");
                writer.write("|------|-------------|-----------|---------------|-----|-------|--------|--------|----------|\n");

                List<BenchmarkData> benchmarkList = new ArrayList<>();

                for (Map.Entry<String, Object> entry : results.entrySet()) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> benchmark = (Map<String, Object>) entry.getValue();

                    String method = benchmark.get("method").toString();
                    long executionTime = ((Number) benchmark.get("executionTimeMs")).longValue();
                    long memoryUsed = ((Number) benchmark.get("memoryUsedMB")).longValue();
                    int dataSize = ((Number) benchmark.get("dataSize")).intValue();

                    long heapBefore = getLongOrDefault(benchmark, "heapUsedBefore", 0);
                    long heapAfter = getLongOrDefault(benchmark, "heapUsedAfter", 0);
                    long gcCount = getLongOrDefault(benchmark, "gcCount", 0);
                    long gcTime = getLongOrDefault(benchmark, "gcTime", 0);
                    int threadCount = getIntOrDefault(benchmark, "threadCount", 0);
                    int queryCount = getIntOrDefault(benchmark, "queryCount", 0);
                    int selectCount = getIntOrDefault(benchmark, "selectCount", 0);

                    // N+1 문제 페널티 추가 (쿼리 수가 데이터 크기보다 많으면 비효율)
                    double queryPenalty = dataSize > 0 && queryCount > dataSize ? (queryCount - dataSize) * 5.0 : 0;
                    double performanceIndex = (double) executionTime + (memoryUsed * 10) + (gcTime * 2) + queryPenalty;

                    benchmarkList.add(new BenchmarkData(method, executionTime, memoryUsed, dataSize, performanceIndex,
                        heapBefore, heapAfter, gcCount, gcTime, threadCount, queryCount, selectCount));
                }

                benchmarkList.sort((a, b) -> Double.compare(a.performanceIndex, b.performanceIndex));

                for (BenchmarkData data : benchmarkList) {
                    String gcInfo = String.format("%d회/%dms", data.gcCount, data.gcTime);
                    writer.write(String.format("| %s | %d | %d | %d/%d | %s | %d | %d | %d | %.2f |\n",
                        data.method, data.executionTime, data.memoryUsed, data.heapBefore, data.heapAfter,
                        gcInfo, data.queryCount, data.selectCount, data.dataSize, data.performanceIndex));
                }

                writer.write("\n## 성능 분석\n\n");

                if (!benchmarkList.isEmpty()) {
                    BenchmarkData best = benchmarkList.get(0);
                    BenchmarkData worst = benchmarkList.get(benchmarkList.size() - 1);

                    writer.write("### 최고 성능\n");
                    writer.write(String.format("- **방법:** %s\n", best.method));
                    writer.write(String.format("- **실행시간:** %d ms\n", best.executionTime));
                    writer.write(String.format("- **메모리 사용량:** %d MB\n", best.memoryUsed));
                    writer.write("\n");

                    writer.write("### 최저 성능\n");
                    writer.write(String.format("- **방법:** %s\n", worst.method));
                    writer.write(String.format("- **실행시간:** %d ms\n", worst.executionTime));
                    writer.write(String.format("- **메모리 사용량:** %d MB\n", worst.memoryUsed));
                    writer.write("\n");

                    if (worst.performanceIndex > 0) {
                        double performanceImprovement = (worst.performanceIndex - best.performanceIndex) / worst.performanceIndex * 100;
                        writer.write("### 성능 개선 효과\n");
                        writer.write(String.format("최적화를 통해 **%.2f%%**의 성능 개선을 달성했습니다.\n\n", performanceImprovement));
                    }
                }

                writer.write("## 상세 메트릭 설명\n\n");
                writer.write("### 기본 메트릭\n");
                writer.write("- **실행시간**: 작업 완료에 걸린 시간 (밀리초)\n");
                writer.write("- **메모리 사용**: 작업 중 증가한 힙 메모리 (메가바이트)\n");
                writer.write("- **데이터 개수**: 처리된 엔티티 수\n\n");

                writer.write("### JVM 메트릭\n");
                writer.write("- **Heap 사용 전/후**: 작업 전후의 힙 메모리 사용량\n");
                writer.write("- **GC 횟수**: 작업 중 발생한 가비지 컬렉션 실행 횟수\n");
                writer.write("- **GC 시간**: 가비지 컬렉션에 소요된 총 시간\n");
                writer.write("- **스레드**: 작업 중 활성 스레드 수\n\n");

                writer.write("### 성능 지수\n");
                writer.write("- 계산식: `실행시간 + (메모리 사용량 × 10) + (GC 시간 × 2)`\n");
                writer.write("- 성능 지수가 낮을수록 더 좋은 성능\n");
                writer.write("- 연구 주제에 맞게 이 리포트 템플릿을 커스터마이징하세요\n");
            }
            log.info("성능 리포트 생성: {}", reportFile.getAbsolutePath());
        } catch (IOException e) {
            log.error("성능 리포트 생성 실패", e);
        }
    }

    private static long getLongOrDefault(Map<String, Object> map, String key, long defaultValue) {
        Object value = map.get(key);
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        return defaultValue;
    }

    private static int getIntOrDefault(Map<String, Object> map, String key, int defaultValue) {
        Object value = map.get(key);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return defaultValue;
    }

    private static class BenchmarkData {
        final String method;
        final long executionTime;
        final long memoryUsed;
        final int dataSize;
        final double performanceIndex;
        final long heapBefore;
        final long heapAfter;
        final long gcCount;
        final long gcTime;
        final int threadCount;
        final int queryCount;
        final int selectCount;

        BenchmarkData(String method, long executionTime, long memoryUsed, int dataSize, double performanceIndex,
                      long heapBefore, long heapAfter, long gcCount, long gcTime, int threadCount,
                      int queryCount, int selectCount) {
            this.method = method;
            this.executionTime = executionTime;
            this.memoryUsed = memoryUsed;
            this.dataSize = dataSize;
            this.performanceIndex = performanceIndex;
            this.heapBefore = heapBefore;
            this.heapAfter = heapAfter;
            this.gcCount = gcCount;
            this.gcTime = gcTime;
            this.threadCount = threadCount;
            this.queryCount = queryCount;
            this.selectCount = selectCount;
        }
    }

    /**
     * 동시성 테스트 결과를 CSV로 저장
     */
    private static void saveConcurrencyAsCsv(Map<String, Object> results, File resultDir) {
        try {
            File csvFile = new File(resultDir, "concurrency_benchmark.csv");
            try (FileWriter fileWriter = new FileWriter(csvFile);
                 CSVWriter csvWriter = new CSVWriter(fileWriter)) {

                String[] header = {
                    "TestType", "Method", "ConcurrentUsers", "ExecutionTime(ms)", "Throughput(req/s)",
                    "SuccessRate(%)", "DataIntegrity", "ExpectedIncrement", "ActualIncrement", "PerformanceScore"
                };
                csvWriter.writeNext(header);

                // viewCount 테스트
                @SuppressWarnings("unchecked")
                Map<String, Object> viewCountResults = (Map<String, Object>) results.get("viewCount");
                if (viewCountResults != null) {
                    for (Map.Entry<String, Object> entry : viewCountResults.entrySet()) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> testResult = (Map<String, Object>) entry.getValue();
                        csvWriter.writeNext(buildConcurrencyCsvRow("ViewCount", testResult));
                    }
                }

                // like 테스트
                @SuppressWarnings("unchecked")
                Map<String, Object> likeResults = (Map<String, Object>) results.get("like");
                if (likeResults != null) {
                    for (Map.Entry<String, Object> entry : likeResults.entrySet()) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> testResult = (Map<String, Object>) entry.getValue();
                        csvWriter.writeNext(buildConcurrencyCsvRow("Like", testResult));
                    }
                }
            }
            log.info("CSV 결과 저장: {}", csvFile.getAbsolutePath());
        } catch (IOException e) {
            log.error("CSV 저장 실패", e);
        }
    }

    private static String[] buildConcurrencyCsvRow(String testType, Map<String, Object> testResult) {
        return new String[] {
            testType,
            getOrDefault(testResult, "method", ""),
            getOrDefault(testResult, "concurrentUsers", "0"),
            getOrDefault(testResult, "executionTimeMs", "0"),
            getOrDefault(testResult, "throughput", "0"),
            getOrDefault(testResult, "successRate", "0"),
            getOrDefault(testResult, "dataIntegrity", ""),
            getOrDefault(testResult, "expectedIncrement", "0"),
            getOrDefault(testResult, "actualIncrement", "0"),
            getOrDefault(testResult, "performanceScore", "0")
        };
    }

    /**
     * 동시성 테스트 결과 마크다운 리포트 생성
     */
    private static void generateConcurrencyReport(Map<String, Object> results, File resultDir) {
        try {
            File reportFile = new File(resultDir, "concurrency_report.md");
            try (FileWriter writer = new FileWriter(reportFile)) {

                writer.write("# 동시성 제어 성능 비교 벤치마크 결과\n\n");
                writer.write("**생성 시간:** " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + "\n\n");

                // ViewCount 테스트 결과
                @SuppressWarnings("unchecked")
                Map<String, Object> viewCountResults = (Map<String, Object>) results.get("viewCount");
                if (viewCountResults != null) {
                    writer.write("## 시나리오 1: 조회수 증가 테스트\n\n");
                    writer.write("| 방법 | 실행시간(ms) | 처리량(req/s) | 성공률 | 데이터 정합성 | 예상 증가 | 실제 증가 | 성능 점수 |\n");
                    writer.write("|------|-------------|--------------|-------|-------------|---------|----------|----------|\n");

                    List<ConcurrencyData> viewCountList = extractConcurrencyDataWithScore(viewCountResults);
                    for (ConcurrencyData data : viewCountList) {
                        writer.write(String.format("| %s | %d | %.2f | %s | %s | %d | %d | %.2f |\n",
                            data.method, data.executionTime, data.throughput, data.successRate,
                            data.dataIntegrity, data.expectedIncrement, data.actualIncrement, data.performanceScore));
                    }
                    writer.write("\n");

                    // 최고/최저 성능
                    if (!viewCountList.isEmpty()) {
                        ConcurrencyData best = viewCountList.stream()
                            .min((a, b) -> Long.compare(a.executionTime, b.executionTime))
                            .orElse(viewCountList.get(0));
                        ConcurrencyData worst = viewCountList.stream()
                            .max((a, b) -> Long.compare(a.executionTime, b.executionTime))
                            .orElse(viewCountList.get(viewCountList.size() - 1));

                        writer.write("### 분석\n");
                        writer.write(String.format("- **최고 성능**: %s (%dms, %.2f req/s)\n", best.method, best.executionTime, best.throughput));
                        writer.write(String.format("- **최저 성능**: %s (%dms, %.2f req/s)\n", worst.method, worst.executionTime, worst.throughput));
                        if (worst.executionTime > 0) {
                            double improvement = ((double)(worst.executionTime - best.executionTime) / worst.executionTime) * 100;
                            writer.write(String.format("- **성능 차이**: %.2f%%\n", improvement));
                        }
                        writer.write("\n");
                    }
                }

                // Like 테스트 결과
                @SuppressWarnings("unchecked")
                Map<String, Object> likeResults = (Map<String, Object>) results.get("like");
                if (likeResults != null) {
                    writer.write("## 시나리오 2: 좋아요 추가 테스트\n\n");
                    writer.write("| 방법 | 실행시간(ms) | 처리량(req/s) | 성공률 | 데이터 정합성 | 예상 증가 | 실제 증가 | 성능 점수 |\n");
                    writer.write("|------|-------------|--------------|-------|-------------|---------|----------|----------|\n");

                    List<ConcurrencyData> likeList = extractConcurrencyDataWithScore(likeResults);
                    for (ConcurrencyData data : likeList) {
                        writer.write(String.format("| %s | %d | %.2f | %s | %s | %d | %d | %.2f |\n",
                            data.method, data.executionTime, data.throughput, data.successRate,
                            data.dataIntegrity, data.expectedIncrement, data.actualIncrement, data.performanceScore));
                    }
                    writer.write("\n");

                    // 최고/최저 성능
                    if (!likeList.isEmpty()) {
                        ConcurrencyData best = likeList.stream()
                            .min((a, b) -> Long.compare(a.executionTime, b.executionTime))
                            .orElse(likeList.get(0));
                        ConcurrencyData worst = likeList.stream()
                            .max((a, b) -> Long.compare(a.executionTime, b.executionTime))
                            .orElse(likeList.get(likeList.size() - 1));

                        writer.write("### 분석\n");
                        writer.write(String.format("- **최고 성능**: %s (%dms, %.2f req/s)\n", best.method, best.executionTime, best.throughput));
                        writer.write(String.format("- **최저 성능**: %s (%dms, %.2f req/s)\n", worst.method, worst.executionTime, worst.throughput));
                        if (worst.executionTime > 0) {
                            double improvement = ((double)(worst.executionTime - best.executionTime) / worst.executionTime) * 100;
                            writer.write(String.format("- **성능 차이**: %.2f%%\n", improvement));
                        }
                        writer.write("\n");
                    }
                }

                writer.write("## 결론\n\n");
                writer.write("- 동시성 제어 방법에 따라 성능과 데이터 정합성이 크게 달라집니다\n");
                writer.write("- Atomic Update: 단순 카운터에 최적, 가장 빠른 성능\n");
                writer.write("- Pessimistic Lock: 복합 작업에 적합, 100% 정합성 보장\n");
                writer.write("- Optimistic Lock: 충돌 빈도에 따라 성능 변동, 재시도 로직 필요\n");
            }
            log.info("동시성 리포트 생성: {}", reportFile.getAbsolutePath());
        } catch (IOException e) {
            log.error("동시성 리포트 생성 실패", e);
        }
    }

    private static List<ConcurrencyData> extractConcurrencyData(Map<String, Object> results) {
        List<ConcurrencyData> dataList = new ArrayList<>();
        for (Map.Entry<String, Object> entry : results.entrySet()) {
            @SuppressWarnings("unchecked")
            Map<String, Object> testResult = (Map<String, Object>) entry.getValue();

            String method = getOrDefault(testResult, "method", "");
            long executionTime = getLongOrDefault(testResult, "executionTimeMs", 0);
            String throughputStr = getOrDefault(testResult, "throughput", "0 req/s");
            double throughput = 0.0;
            try {
                throughput = Double.parseDouble(throughputStr.replaceAll("[^0-9.]", ""));
            } catch (NumberFormatException e) {
                // ignore
            }
            String successRate = getOrDefault(testResult, "successRate", "0%");
            String dataIntegrity = getOrDefault(testResult, "dataIntegrity", "");
            int expectedIncrement = getIntOrDefault(testResult, "expectedIncrement", 0);
            int actualIncrement = getIntOrDefault(testResult, "actualIncrement", 0);

            dataList.add(new ConcurrencyData(method, executionTime, throughput, successRate,
                dataIntegrity, expectedIncrement, actualIncrement, 0.0));
        }
        return dataList;
    }

    private static List<ConcurrencyData> extractConcurrencyDataWithScore(Map<String, Object> results) {
        List<ConcurrencyData> dataList = new ArrayList<>();
        double maxThroughput = 0.0;
        double minResponseTime = Double.MAX_VALUE;

        // 첫 번째 패스: 최대/최소 값 계산
        for (Map.Entry<String, Object> entry : results.entrySet()) {
            @SuppressWarnings("unchecked")
            Map<String, Object> testResult = (Map<String, Object>) entry.getValue();

            String throughputStr = getOrDefault(testResult, "throughput", "0 req/s");
            double throughput = 0.0;
            try {
                throughput = Double.parseDouble(throughputStr.replaceAll("[^0-9.]", ""));
            } catch (NumberFormatException e) {
                // ignore
            }
            maxThroughput = Math.max(maxThroughput, throughput);

            long executionTime = getLongOrDefault(testResult, "executionTimeMs", 0);
            int concurrentUsers = getIntOrDefault(testResult, "concurrentUsers", 1);
            double avgResponseTime = concurrentUsers > 0 ? (double) executionTime / concurrentUsers : executionTime;
            minResponseTime = Math.min(minResponseTime, avgResponseTime);
        }

        // 두 번째 패스: 데이터 수집 및 점수 계산
        for (Map.Entry<String, Object> entry : results.entrySet()) {
            @SuppressWarnings("unchecked")
            Map<String, Object> testResult = (Map<String, Object>) entry.getValue();

            String method = getOrDefault(testResult, "method", "");
            long executionTime = getLongOrDefault(testResult, "executionTimeMs", 0);
            String throughputStr = getOrDefault(testResult, "throughput", "0 req/s");
            double throughput = 0.0;
            try {
                throughput = Double.parseDouble(throughputStr.replaceAll("[^0-9.]", ""));
            } catch (NumberFormatException e) {
                // ignore
            }
            String successRate = getOrDefault(testResult, "successRate", "0%");
            String dataIntegrity = getOrDefault(testResult, "dataIntegrity", "");
            int expectedIncrement = getIntOrDefault(testResult, "expectedIncrement", 0);
            int actualIncrement = getIntOrDefault(testResult, "actualIncrement", 0);
            int concurrentUsers = getIntOrDefault(testResult, "concurrentUsers", 1);

            // 성능 점수 계산
            double avgResponseTime = concurrentUsers > 0 ? (double) executionTime / concurrentUsers : executionTime;

            double throughputScore = maxThroughput > 0 ? (throughput / maxThroughput * 100) : 0;
            double responseTimeScore = avgResponseTime > 0 ? ((1 - (avgResponseTime - minResponseTime) / avgResponseTime) * 100) : 100;
            responseTimeScore = Math.max(0, Math.min(100, responseTimeScore));

            double successRateValue = 0.0;
            try {
                successRateValue = Double.parseDouble(successRate.replaceAll("[^0-9.]", ""));
            } catch (NumberFormatException e) {
                // ignore
            }

            double performanceScore = (throughputScore * 0.50) + (responseTimeScore * 0.30) + (successRateValue * 0.20);

            if (!"OK".equals(dataIntegrity)) {
                performanceScore *= 0.5;
            }

            dataList.add(new ConcurrencyData(method, executionTime, throughput, successRate,
                dataIntegrity, expectedIncrement, actualIncrement, performanceScore));
        }

        // 성능 점수로 정렬
        dataList.sort((a, b) -> Double.compare(b.performanceScore, a.performanceScore));
        return dataList;
    }

    private static class ConcurrencyData {
        final String method;
        final long executionTime;
        final double throughput;
        final String successRate;
        final String dataIntegrity;
        final int expectedIncrement;
        final int actualIncrement;
        final double performanceScore;

        ConcurrencyData(String method, long executionTime, double throughput, String successRate,
                        String dataIntegrity, int expectedIncrement, int actualIncrement,
                        double performanceScore) {
            this.method = method;
            this.executionTime = executionTime;
            this.throughput = throughput;
            this.successRate = successRate;
            this.dataIntegrity = dataIntegrity;
            this.expectedIncrement = expectedIncrement;
            this.actualIncrement = actualIncrement;
            this.performanceScore = performanceScore;
        }
    }
}
