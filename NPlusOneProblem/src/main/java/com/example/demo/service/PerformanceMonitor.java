package com.example.demo.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.util.List;
import java.util.function.Supplier;

@Component
@Slf4j
public class PerformanceMonitor {
    
    private final MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();
    
    public <T> PerformanceResult measurePerformance(Supplier<T> operation) {
        System.gc();
        
        long memoryBefore = getUsedMemory();
        long startTime = System.currentTimeMillis();
        
        T result = operation.get();
        
        long endTime = System.currentTimeMillis();
        long memoryAfter = getUsedMemory();
        
        long executionTime = endTime - startTime;
        long memoryUsed = Math.max(0, memoryAfter - memoryBefore);
        int dataSize = getDataSize(result);
        
        return PerformanceResult.builder()
            .executionTime(executionTime)
            .memoryUsed(memoryUsed / (1024 * 1024))
            .dataSize(dataSize)
            .result(result)
            .build();
    }
    
    private long getUsedMemory() {
        return memoryBean.getHeapMemoryUsage().getUsed();
    }
    
    private int getDataSize(Object result) {
        if (result instanceof List) {
            return ((List<?>) result).size();
        }
        return 1;
    }
}