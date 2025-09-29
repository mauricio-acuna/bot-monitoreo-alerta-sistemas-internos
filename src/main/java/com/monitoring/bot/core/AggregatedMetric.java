package com.monitoring.bot.core;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

/**
 * Modelo que representa una métrica agregada.
 * 
 * Contiene estadísticas calculadas a partir de múltiples puntos de datos
 * de la misma métrica, como promedio, mínimo, máximo, suma y conteo.
 */
@Data
@Builder
public class AggregatedMetric {
    
    /**
     * Nombre de la métrica
     */
    private final String name;
    
    /**
     * Número de puntos de datos agregados
     */
    private final long count;
    
    /**
     * Suma de todos los valores
     */
    private final double sum;
    
    /**
     * Valor promedio
     */
    private final double average;
    
    /**
     * Valor mínimo
     */
    private final double minimum;
    
    /**
     * Valor máximo
     */
    private final double maximum;
    
    /**
     * Timestamp de cuando se calculó la agregación
     */
    private final Instant timestamp;
    
    /**
     * Calcula la varianza de los datos (si se tienen suficientes datos)
     */
    public double getVariance() {
        if (count <= 1) {
            return 0.0;
        }
        
        // Para una agregación, no tenemos los valores individuales,
        // así que solo podemos estimar basándonos en min/max
        double range = maximum - minimum;
        return Math.pow(range / 4.0, 2); // Rough estimation
    }
    
    /**
     * Calcula la desviación estándar estimada
     */
    public double getStandardDeviation() {
        return Math.sqrt(getVariance());
    }
    
    /**
     * Calcula el rango de los datos
     */
    public double getRange() {
        return maximum - minimum;
    }
    
    /**
     * Determina si esta métrica tiene una distribución uniforme
     */
    public boolean isUniformDistribution() {
        if (count < 3) {
            return true; // Not enough data to determine
        }
        
        // Check if average is roughly in the middle of min/max
        double expectedAverage = (minimum + maximum) / 2.0;
        double tolerance = getRange() * 0.2; // 20% tolerance
        
        return Math.abs(average - expectedAverage) <= tolerance;
    }
    
    /**
     * Genera un resumen textual de la métrica agregada
     */
    public String getSummary() {
        return String.format(
            "%s: %,d samples, avg=%.2f, min=%.2f, max=%.2f, range=%.2f", 
            name, count, average, minimum, maximum, getRange()
        );
    }
    
    /**
     * Compara esta métrica con otra para detectar cambios significativos
     */
    public MetricComparison compareWith(AggregatedMetric other) {
        if (other == null || !this.name.equals(other.name)) {
            return null;
        }
        
        double avgChange = ((this.average - other.average) / other.average) * 100;
        double minChange = ((this.minimum - other.minimum) / other.minimum) * 100;
        double maxChange = ((this.maximum - other.maximum) / other.maximum) * 100;
        
        return MetricComparison.builder()
            .metricName(name)
            .currentMetric(this)
            .previousMetric(other)
            .averageChangePercent(avgChange)
            .minimumChangePercent(minChange)
            .maximumChangePercent(maxChange)
            .isSignificantChange(Math.abs(avgChange) > 10.0) // 10% threshold
            .build();
    }
    
    @Data
    @Builder
    public static class MetricComparison {
        private final String metricName;
        private final AggregatedMetric currentMetric;
        private final AggregatedMetric previousMetric;
        private final double averageChangePercent;
        private final double minimumChangePercent;
        private final double maximumChangePercent;
        private final boolean isSignificantChange;
        
        public String getChangeSummary() {
            String direction = averageChangePercent > 0 ? "increased" : "decreased";
            return String.format(
                "%s %s by %.1f%% (avg: %.2f → %.2f)",
                metricName, direction, Math.abs(averageChangePercent),
                previousMetric.getAverage(), currentMetric.getAverage()
            );
        }
    }
}