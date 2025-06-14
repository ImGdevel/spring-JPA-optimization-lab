package com.example.demo.service;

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

@Service
@Slf4j
public class BenchmarkResultService {
    
    private static final String RESULTS_DIR = "benchmark_results";
    private static final ObjectMapper objectMapper = new ObjectMapper()
        .enable(SerializationFeature.INDENT_OUTPUT);
    
    public static void saveBenchmarkResults(Map<String, Object> results) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
        
        File dir = new File(RESULTS_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        
        saveAsJson(results, timestamp);
        saveAsCsv(results, timestamp);
        generatePerformanceReport(results, timestamp);
        
        log.info("벤치마크 결과 저장 완료: {}", timestamp);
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
    
    private static void generatePerformanceReport(Map<String, Object> results, String timestamp) {
        try {
            File reportFile = new File(RESULTS_DIR, "performance_report_" + timestamp + ".md");
            try (FileWriter writer = new FileWriter(reportFile)) {
                
                writer.write("# N+1 문제 성능 벤치마크 보고서\n\n");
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
                
                BenchmarkData best = benchmarkList.get(0);
                BenchmarkData worst = benchmarkList.get(benchmarkList.size() - 1);
                
                writer.write("### 최고 성능\n");
                writer.write(String.format("- **방법:** %s\n", best.method));
                writer.write(String.format("- **실행시간:** %dms\n", best.executionTime));
                writer.write(String.format("- **메모리 사용량:** %dMB\n", best.memoryUsed));
                writer.write("\n");
                
                writer.write("### 최저 성능\n");
                writer.write(String.format("- **방법:** %s\n", worst.method));
                writer.write(String.format("- **실행시간:** %dms\n", worst.executionTime));
                writer.write(String.format("- **메모리 사용량:** %dMB\n", worst.memoryUsed));
                writer.write("\n");
                
                double performanceImprovement = (worst.performanceIndex - best.performanceIndex) / worst.performanceIndex * 100;
                writer.write("### 성능 개선 효과\n");
                writer.write(String.format("최적화를 통해 **%.2f%%**의 성능 개선을 달성했습니다.\n\n", performanceImprovement));
                
                writer.write("## 권장사항\n\n");
                writer.write("1. **N+1 문제 방지**: 항상 연관 데이터를 미리 로딩하는 방법을 고려하세요.\n");
                writer.write("2. **Fetch Join 활용**: 복잡한 연관 관계에서는 Fetch Join을 사용하세요.\n");
                writer.write("3. **Entity Graph 적용**: 동적인 로딩 전략이 필요한 경우 Entity Graph를 활용하세요.\n");
                writer.write("4. **Batch Size 설정**: 불가피하게 지연 로딩을 사용해야 할 때는 Batch Size를 설정하세요.\n");
                writer.write("5. **모니터링 도구**: 프로덕션 환경에서는 쿼리 모니터링 도구를 활용하여 성능을 지속적으로 관찰하세요.\n");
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