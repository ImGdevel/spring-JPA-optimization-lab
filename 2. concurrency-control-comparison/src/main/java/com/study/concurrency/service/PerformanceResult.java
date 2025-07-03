package com.study.concurrency.service;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 성능 측정 결과
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PerformanceResult {
    // 기본 메트릭
    private long executionTime;       // 실행 시간 (ms)
    private long memoryUsed;          // 메모리 사용량 증가분 (MB)
    private int dataSize;             // 처리된 데이터 크기

    // 힙 메모리 상세 정보
    private long heapUsedBefore;      // 실행 전 힙 사용량 (MB)
    private long heapUsedAfter;       // 실행 후 힙 사용량 (MB)
    private long heapMax;             // 최대 힙 크기 (MB)
    private long heapCommitted;       // 커밋된 힙 크기 (MB)

    // GC 메트릭
    private long gcCount;             // GC 실행 횟수
    private long gcTime;              // GC 실행 시간 (ms)

    // 스레드 메트릭
    private int threadCount;          // 활성 스레드 수
    private int peakThreadCount;      // 최대 스레드 수
    private int poolSize;             // ThreadPool 크기 (사용 시)
    private int activePoolThreads;    // ThreadPool 활성 스레드 (사용 시)
    private int queuedTasks;          // ThreadPool 대기 작업 (사용 시)

    // 데이터베이스 쿼리 메트릭
    private int queryCount;           // 총 쿼리 실행 수
    private int selectCount;          // SELECT 쿼리 수
    private int insertCount;          // INSERT 쿼리 수
    private int updateCount;          // UPDATE 쿼리 수
    private int deleteCount;          // DELETE 쿼리 수

    // 실행 결과
    private Object result;
}