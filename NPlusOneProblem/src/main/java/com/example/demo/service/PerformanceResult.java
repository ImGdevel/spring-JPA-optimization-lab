package com.example.demo.service;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PerformanceResult {
    private long executionTime;
    private long memoryUsed;
    private int dataSize;
    private Object result;
}