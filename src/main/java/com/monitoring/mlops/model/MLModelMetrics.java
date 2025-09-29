package com.monitoring.mlops.model;

import lombok.Builder;
import lombok.Data;
import lombok.NonNull;

import java.time.Instant;
import java.util.Map;

/**
 * Métricas para modelos de Machine Learning
 */
@Data
@Builder
public class MLModelMetrics {
    
    @NonNull
    private final String modelId;
    
    @NonNull
    private final String modelVersion;
    
    @NonNull
    private final Instant timestamp;
    
    // Model Performance
    private final Double accuracy;
    private final Double precision;
    private final Double recall;
    private final Double f1Score;
    private final Double auc; // Area Under Curve
    
    // Model Drift Detection
    private final Double dataDrift; // 0.0 - 1.0
    private final Double conceptDrift; // 0.0 - 1.0
    private final Double featureDrift; // 0.0 - 1.0
    private final Map<String, Double> featureDriftScores;
    
    // Bias and Fairness
    private final Map<String, Double> biasMetrics; // por demographic group
    private final Double fairnessScore; // 0.0 - 1.0
    private final Map<String, Double> demographicParity;
    
    // Operational Metrics
    private final Long predictionsCount;
    private final Double avgResponseTime; // milliseconds
    private final Double throughput; // predictions per second
    private final Integer errorCount;
    private final Double cpuUtilization;
    private final Double memoryUtilization;
    
    // Business Impact
    private final Double businessValue; // $ generated
    private final Double costPerPrediction;
    private final Double roi; // Return on Investment
    private final Map<String, Object> businessMetrics;
    
    /**
     * Verifica si el modelo necesita ser reentrenado
     */
    public boolean needsRetraining() {
        boolean performanceDegraded = accuracy != null && accuracy < 0.8;
        boolean significantDrift = (dataDrift != null && dataDrift > 0.3) ||
                                 (conceptDrift != null && conceptDrift > 0.3);
        boolean biasDetected = fairnessScore != null && fairnessScore < 0.7;
        
        return performanceDegraded || significantDrift || biasDetected;
    }
    
    /**
     * Calcula el health score general del modelo
     */
    public Double getModelHealthScore() {
        double performanceScore = accuracy != null ? accuracy : 0.5;
        double driftScore = dataDrift != null ? (1.0 - dataDrift) : 0.8;
        double fairnessScoreNorm = fairnessScore != null ? fairnessScore : 0.8;
        double operationalScore = cpuUtilization != null ? 
            Math.max(0.0, 1.0 - cpuUtilization / 100.0) : 0.8;
        
        return (performanceScore + driftScore + fairnessScoreNorm + operationalScore) / 4.0;
    }
    
    /**
     * Detecta anomalías en el comportamiento del modelo
     */
    public boolean hasAnomalies() {
        boolean responseTimeAnomaly = avgResponseTime != null && avgResponseTime > 1000; // > 1 second
        boolean errorAnomaly = errorCount != null && predictionsCount != null &&
            (errorCount.doubleValue() / predictionsCount.doubleValue()) > 0.05; // > 5% error rate
        boolean resourceAnomaly = (cpuUtilization != null && cpuUtilization > 90) ||
                                (memoryUtilization != null && memoryUtilization > 90);
        
        return responseTimeAnomaly || errorAnomaly || resourceAnomaly;
    }
}