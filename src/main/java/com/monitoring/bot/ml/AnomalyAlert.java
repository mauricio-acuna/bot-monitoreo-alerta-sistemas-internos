package com.monitoring.bot.ml;

import com.monitoring.bot.core.MetricData;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.Map;

/**
 * Representa una anomalía detectada por el sistema de ML.
 */
@Data
@Builder
public class AnomalyAlert {
    
    private String id;
    private String source;
    private String metric;
    private double value;
    private double expectedValue;
    private ExpectedRange expectedRange;
    private double anomalyScore;
    private Instant timestamp;
    private AnomalyType type;
    private String description;
    private Map<String, Object> context;
    
    /**
     * Rango esperado de valores para la métrica
     */
    @Data
    @Builder
    public static class ExpectedRange {
        private double min;
        private double max;
        private double mean;
        private double standardDeviation;
        private double confidence;
    }
    
    /**
     * Tipos de anomalías detectadas
     */
    public enum AnomalyType {
        STATISTICAL_OUTLIER,    // Outlier estadístico (z-score)
        SEASONAL_DEVIATION,     // Desviación del patrón estacional
        TREND_BREAK,           // Ruptura de tendencia
        ISOLATION_FOREST,      // Anomalía multi-dimensional
        CHANGE_POINT,          // Punto de cambio detectado
        VOLUME_SPIKE,          // Pico de volumen
        PATTERN_ANOMALY        // Anomalía de patrón
    }
    
    /**
     * Verifica si la anomalía es severa basada en el score
     */
    public boolean isSevere() {
        return anomalyScore > 3.0; // 3 standard deviations
    }
    
    /**
     * Verifica si la anomalía es moderada
     */
    public boolean isModerate() {
        return anomalyScore > 2.0 && anomalyScore <= 3.0;
    }
    
    /**
     * Genera un ID único para la anomalía
     */
    public static String generateId(MetricData data, AnomalyType type) {
        return String.format("anomaly_%s_%s_%s_%d",
            type.name().toLowerCase(),
            data.getSource().replaceAll("[^a-zA-Z0-9]", "_"),
            data.getMetricName().replaceAll("[^a-zA-Z0-9]", "_"),
            data.getTimestamp().toEpochMilli());
    }
}