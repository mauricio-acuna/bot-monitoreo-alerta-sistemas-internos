package com.monitoring.devex.model;

import lombok.Builder;
import lombok.Data;
import lombok.NonNull;

import java.time.Duration;
import java.time.Instant;

/**
 * Métricas DORA (DevOps Research and Assessment)
 */
@Data
@Builder
public class DoraMetrics {
    
    @NonNull
    private final String teamId;
    
    @NonNull
    private final Instant timestamp;
    
    // Deployment Frequency
    private final Integer deploymentsPerDay;
    private final Duration averageDeploymentFrequency;
    
    // Lead Time for Changes
    private final Duration leadTimeForChanges; // Commit to production
    private final Duration codeReviewTime;
    private final Duration buildAndTestTime;
    
    // Mean Time to Recovery (MTTR)
    private final Duration meanTimeToRecovery;
    private final Integer incidentsCount;
    
    // Change Failure Rate
    private final Double changeFailureRate; // Percentage
    private final Integer totalDeployments;
    private final Integer failedDeployments;
    
    // Additional Context
    private final String releaseType; // HOTFIX, FEATURE, PATCH
    private final DoraPerformanceLevel performanceLevel;
    
    /**
     * Calcula el nivel de performance DORA
     */
    public DoraPerformanceLevel calculatePerformanceLevel() {
        int score = 0;
        
        // Deployment Frequency
        if (deploymentsPerDay != null && deploymentsPerDay > 1) score++;
        
        // Lead Time
        if (leadTimeForChanges != null && leadTimeForChanges.toDays() < 7) score++;
        
        // MTTR
        if (meanTimeToRecovery != null && meanTimeToRecovery.toHours() < 24) score++;
        
        // Change Failure Rate
        if (changeFailureRate != null && changeFailureRate < 15.0) score++;
        
        return switch (score) {
            case 4 -> DoraPerformanceLevel.ELITE;
            case 3 -> DoraPerformanceLevel.HIGH;
            case 2 -> DoraPerformanceLevel.MEDIUM;
            default -> DoraPerformanceLevel.LOW;
        };
    }
    
    public enum DoraPerformanceLevel {
        ELITE, HIGH, MEDIUM, LOW
    }
}