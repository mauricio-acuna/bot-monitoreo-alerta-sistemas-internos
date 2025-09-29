package com.monitoring.devex.model;

import lombok.Builder;
import lombok.Data;
import lombok.NonNull;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/**
 * Métricas de experiencia del desarrollador (DevEx)
 */
@Data
@Builder
public class DevExMetrics {
    
    @NonNull
    private final String developerId;
    
    @NonNull
    private final Instant timestamp;
    
    // Build and Deploy Times
    private final Duration buildTime;
    private final Duration testTime;
    private final Duration deployTime;
    
    // Developer Flow Metrics
    private final Duration timeToFirstBuild;
    private final Duration codeReviewTime;
    private final Integer interruptionsCount;
    private final Double focusTimePercentage;
    
    // Productivity Indicators
    private final Integer commitsCount;
    private final Integer linesOfCodeChanged;
    private final Integer bugsIntroduced;
    private final Integer featuresCompleted;
    
    // Tool Performance
    private final Map<String, Duration> toolResponseTimes;
    private final Double overallSatisfactionScore; // 1-10
    private final Map<String, String> frustrationPoints;
    
    /**
     * Calcula el índice de productividad del desarrollador
     */
    public Double getProductivityIndex() {
        double baseScore = focusTimePercentage != null ? focusTimePercentage : 50.0;
        double interruptionPenalty = interruptionsCount != null ? interruptionsCount * 5.0 : 0.0;
        return Math.max(0.0, baseScore - interruptionPenalty);
    }
    
    /**
     * Verifica si el desarrollador está en "flow state"
     */
    public boolean isInFlowState() {
        return focusTimePercentage != null && 
               focusTimePercentage > 70.0 && 
               (interruptionsCount == null || interruptionsCount < 2);
    }
}