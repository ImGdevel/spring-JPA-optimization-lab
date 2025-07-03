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
}
