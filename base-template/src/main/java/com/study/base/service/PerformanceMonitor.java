package com.study.base.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.lang.management.*;
import java.util.List;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.function.Supplier;

/**
 * 성능 측정 유틸리티
 * - 실행 시간
 * - 힙 메모리 사용량 (used, max, committed)
 * - GC 실행 횟수 및 시간
 * - ThreadPool 상태 (선택적)
 */
@Component
@Slf4j
public class PerformanceMonitor {

    private final MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();
    private final List<GarbageCollectorMXBean> gcBeans = ManagementFactory.getGarbageCollectorMXBeans();
    private final ThreadMXBean threadBean = ManagementFactory.getThreadMXBean();

    public <T> PerformanceResult measurePerformance(Supplier<T> operation) {
        return measurePerformance(operation, null);
    }

    public <T> PerformanceResult measurePerformance(Supplier<T> operation, ThreadPoolExecutor threadPool) {
        // GC 실행으로 초기 상태 정리
        System.gc();

        // 측정 시작 전 메트릭 수집
        long startTime = System.currentTimeMillis();
        MemoryUsage heapBefore = memoryBean.getHeapMemoryUsage();
        GcMetrics gcBefore = collectGcMetrics();
        ThreadMetrics threadBefore = collectThreadMetrics(threadPool);

        // 작업 실행
        T result = operation.get();

        // 측정 종료 후 메트릭 수집
        long endTime = System.currentTimeMillis();
        MemoryUsage heapAfter = memoryBean.getHeapMemoryUsage();
        GcMetrics gcAfter = collectGcMetrics();
        ThreadMetrics threadAfter = collectThreadMetrics(threadPool);

        // 결과 계산
        long executionTime = endTime - startTime;
        int dataSize = getDataSize(result);

        // 힙 메모리 계산 (MB 단위)
        long heapUsedBefore = heapBefore.getUsed() / (1024 * 1024);
        long heapUsedAfter = heapAfter.getUsed() / (1024 * 1024);
        long heapUsedDelta = heapUsedAfter - heapUsedBefore;
        long heapMax = heapAfter.getMax() / (1024 * 1024);
        long heapCommitted = heapAfter.getCommitted() / (1024 * 1024);

        // GC 메트릭 계산
        long gcCount = gcAfter.totalCount - gcBefore.totalCount;
        long gcTime = gcAfter.totalTime - gcBefore.totalTime;

        return PerformanceResult.builder()
            .executionTime(executionTime)
            .memoryUsed(Math.max(0, heapUsedDelta))
            .heapUsedBefore(heapUsedBefore)
            .heapUsedAfter(heapUsedAfter)
            .heapMax(heapMax)
            .heapCommitted(heapCommitted)
            .gcCount(gcCount)
            .gcTime(gcTime)
            .threadCount(threadAfter.activeThreadCount)
            .peakThreadCount(threadBean.getPeakThreadCount())
            .poolSize(threadAfter.poolSize)
            .activePoolThreads(threadAfter.activePoolThreads)
            .queuedTasks(threadAfter.queuedTasks)
            .dataSize(dataSize)
            .result(result)
            .build();
    }

    private GcMetrics collectGcMetrics() {
        long totalCount = 0;
        long totalTime = 0;

        for (GarbageCollectorMXBean gcBean : gcBeans) {
            long count = gcBean.getCollectionCount();
            long time = gcBean.getCollectionTime();

            if (count > 0) {
                totalCount += count;
            }
            if (time > 0) {
                totalTime += time;
            }
        }

        return new GcMetrics(totalCount, totalTime);
    }

    private ThreadMetrics collectThreadMetrics(ThreadPoolExecutor threadPool) {
        int activeThreadCount = threadBean.getThreadCount();

        if (threadPool != null) {
            return new ThreadMetrics(
                activeThreadCount,
                threadPool.getPoolSize(),
                threadPool.getActiveCount(),
                threadPool.getQueue().size()
            );
        }

        return new ThreadMetrics(activeThreadCount, 0, 0, 0);
    }

    private int getDataSize(Object result) {
        if (result instanceof List) {
            return ((List<?>) result).size();
        }
        return 1;
    }

    private static class GcMetrics {
        final long totalCount;
        final long totalTime;

        GcMetrics(long totalCount, long totalTime) {
            this.totalCount = totalCount;
            this.totalTime = totalTime;
        }
    }

    private static class ThreadMetrics {
        final int activeThreadCount;
        final int poolSize;
        final int activePoolThreads;
        final int queuedTasks;

        ThreadMetrics(int activeThreadCount, int poolSize, int activePoolThreads, int queuedTasks) {
            this.activeThreadCount = activeThreadCount;
            this.poolSize = poolSize;
            this.activePoolThreads = activePoolThreads;
            this.queuedTasks = queuedTasks;
        }
    }
}