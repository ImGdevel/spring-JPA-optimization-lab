package com.study.base.service;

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

        File dir = new File(RESULTS_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        saveAsJson(results, timestamp);
        saveAsCsv(results, timestamp);
        generatePerformanceReport(results, timestamp, reportTitle);

        log.info("벤치마크 결과 저장 완료: {}", timestamp);
    }

    /**
     * 기본 제목으로 결과 저장
     */
    public static void saveBenchmarkResults(Map<String, Object> results) {
        saveBenchmarkResults(results, "성능 벤치마크 리포트");
    }

    private static void saveAsJson(Map<String, Object> results, String timestamp) {
        try {
            File jsonFile = new File(RESULTS_DIR, "benchmark_" + timestamp + ".json");
            objectMapper.writeValue(jsonFile, results);
            log.info("JSON 결과 저장: {}", jsonFile.getAbsolutePath());
        } catch (IOException e) {
            log.error("JSON 저장 실패", e);
        }
    }

    private static void saveAsCsv(Map<String, Object> results, String timestamp) {
        try {
            File csvFile = new File(RESULTS_DIR, "benchmark_" + timestamp + ".csv");
            try (FileWriter fileWriter = new FileWriter(csvFile);
                 CSVWriter csvWriter = new CSVWriter(fileWriter)) {

                String[] header = {"Method", "ExecutionTime(ms)", "MemoryUsed(MB)", "DataSize", "Timestamp"};
                csvWriter.writeNext(header);
                for (Map.Entry<String, Object> entry : results.entrySet()) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> benchmark = (Map<String, Object>) entry.getValue();

                    String[] row = {
                        benchmark.get("method").toString(),
                        benchmark.get("executionTimeMs").toString(),
                        benchmark.get("memoryUsedMB").toString(),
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

    private static void generatePerformanceReport(Map<String, Object> results, String timestamp, String reportTitle) {
        try {
            File reportFile = new File(RESULTS_DIR, "performance_report_" + timestamp + ".md");
            try (FileWriter writer = new FileWriter(reportFile)) {

                writer.write("# " + reportTitle + "\n\n");
                writer.write("**생성 시간:** " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + "\n\n");

                writer.write("## 성능 비교 결과\n\n");
                writer.write("| 방법 | 실행시간(ms) | 메모리 사용량(MB) | 데이터 개수 | 성능 지수 |\n");
                writer.write("|------|-------------|------------------|------------|----------|\n");

                List<BenchmarkData> benchmarkList = new ArrayList<>();

                for (Map.Entry<String, Object> entry : results.entrySet()) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> benchmark = (Map<String, Object>) entry.getValue();

                    String method = benchmark.get("method").toString();
                    long executionTime = ((Number) benchmark.get("executionTimeMs")).longValue();
                    long memoryUsed = ((Number) benchmark.get("memoryUsedMB")).longValue();
                    int dataSize = ((Number) benchmark.get("dataSize")).intValue();

                    double performanceIndex = (double) executionTime + (memoryUsed * 10);

                    benchmarkList.add(new BenchmarkData(method, executionTime, memoryUsed, dataSize, performanceIndex));
                }

                benchmarkList.sort((a, b) -> Double.compare(a.performanceIndex, b.performanceIndex));

                for (BenchmarkData data : benchmarkList) {
                    writer.write(String.format("| %s | %d | %d | %d | %.2f |\n",
                        data.method, data.executionTime, data.memoryUsed, data.dataSize, data.performanceIndex));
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

                writer.write("## 참고사항\n\n");
                writer.write("- 성능 지수 = 실행시간 + (메모리 사용량 × 10)\n");
                writer.write("- 성능 지수가 낮을수록 더 좋은 성능\n");
                writer.write("- 연구 주제에 맞게 이 리포트 템플릿을 커스터마이징하세요\n");
            }
            log.info("성능 리포트 생성: {}", reportFile.getAbsolutePath());
        } catch (IOException e) {
            log.error("성능 리포트 생성 실패", e);
        }
    }

    private static class BenchmarkData {
        final String method;
        final long executionTime;
        final long memoryUsed;
        final int dataSize;
        final double performanceIndex;

        BenchmarkData(String method, long executionTime, long memoryUsed, int dataSize, double performanceIndex) {
            this.method = method;
            this.executionTime = executionTime;
            this.memoryUsed = memoryUsed;
            this.dataSize = dataSize;
            this.performanceIndex = performanceIndex;
        }
    }
}
