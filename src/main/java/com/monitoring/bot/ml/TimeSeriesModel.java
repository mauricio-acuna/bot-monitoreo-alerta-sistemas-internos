package com.monitoring.bot.ml;

import com.monitoring.bot.core.MetricData;
import lombok.Data;

import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Modelo de series temporales para almacenar y analizar datos históricos.
 * 
 * Mantiene estadísticas y patrones de las métricas para detección de anomalías.
 */
@Data
public class TimeSeriesModel {
    
    private static final int MAX_DATA_POINTS = 1000; // Limit memory usage
    private static final int SEASONAL_BUCKETS = 24;  // Hours in a day
    
    private final LinkedList<MetricData> dataPoints = new LinkedList<>();
    private final Map<Integer, List<Double>> seasonalData = new HashMap<>();
    
    // Cached statistics
    private Double cachedMean = null;
    private Double cachedStdDev = null;
    private long lastStatsUpdate = 0;
    private static final long STATS_CACHE_DURATION = 60 * 1000; // 1 minute
    
    /**
     * Añade nuevos puntos de datos al modelo
     */
    public void addDataPoints(List<MetricData> newPoints) {
        for (MetricData point : newPoints) {
            addDataPoint(point);
        }
    }
    
    /**
     * Añade un punto de datos individual
     */
    public void addDataPoint(MetricData point) {
        Double value = point.getNumericValue();
        if (value == null) {
            return;
        }
        
        dataPoints.addLast(point);
        
        // Remove old data points to limit memory usage
        while (dataPoints.size() > MAX_DATA_POINTS) {
            dataPoints.removeFirst();
        }
        
        // Add to seasonal data
        int hourOfDay = point.getTimestamp().atZone(ZoneOffset.UTC).getHour();
        seasonalData.computeIfAbsent(hourOfDay, k -> new ArrayList<>()).add(value);
        
        // Invalidate cached statistics
        invalidateCache();
    }
    
    /**
     * Calcula la media de todos los puntos de datos
     */
    public double getMean() {
        if (isCacheValid() && cachedMean != null) {
            return cachedMean;
        }
        
        double sum = dataPoints.stream()
            .mapToDouble(point -> point.getNumericValue())
            .filter(Objects::nonNull)
            .sum();
            
        cachedMean = dataPoints.isEmpty() ? 0 : sum / dataPoints.size();
        return cachedMean;
    }
    
    /**
     * Calcula la desviación estándar
     */
    public double getStandardDeviation() {
        if (isCacheValid() && cachedStdDev != null) {
            return cachedStdDev;
        }
        
        if (dataPoints.size() < 2) {
            cachedStdDev = 0.0;
            return cachedStdDev;
        }
        
        double mean = getMean();
        double variance = dataPoints.stream()
            .mapToDouble(point -> point.getNumericValue())
            .filter(Objects::nonNull)
            .map(value -> Math.pow(value - mean, 2))
            .average()
            .orElse(0.0);
            
        cachedStdDev = Math.sqrt(variance);
        updateCacheTimestamp();
        return cachedStdDev;
    }
    
    /**
     * Calcula la media móvil de los últimos N puntos
     */
    public double getMovingAverage(int windowSize) {
        if (dataPoints.size() < windowSize) {
            return getMean();
        }
        
        return dataPoints.stream()
            .skip(Math.max(0, dataPoints.size() - windowSize))
            .mapToDouble(point -> point.getNumericValue())
            .filter(Objects::nonNull)
            .average()
            .orElse(0.0);
    }
    
    /**
     * Calcula la desviación estándar móvil de los últimos N puntos
     */
    public double getMovingStandardDeviation(int windowSize) {
        if (dataPoints.size() < windowSize || windowSize < 2) {
            return getStandardDeviation();
        }
        
        List<Double> values = dataPoints.stream()
            .skip(Math.max(0, dataPoints.size() - windowSize))
            .map(MetricData::getNumericValue)
            .filter(Objects::nonNull)
            .collect(Collectors.toList());
            
        if (values.size() < 2) {
            return 0.0;
        }
        
        double mean = values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double variance = values.stream()
            .mapToDouble(value -> Math.pow(value - mean, 2))
            .average()
            .orElse(0.0);
            
        return Math.sqrt(variance);
    }
    
    /**
     * Obtiene el valor esperado para una hora específica del día (análisis estacional)
     */
    public double getSeasonalExpectedValue(int hourOfDay) {
        List<Double> hourlyValues = seasonalData.get(hourOfDay);
        
        if (hourlyValues == null || hourlyValues.isEmpty()) {
            return getMean(); // Fallback to overall mean
        }
        
        return hourlyValues.stream()
            .mapToDouble(Double::doubleValue)
            .average()
            .orElse(getMean());
    }
    
    /**
     * Obtiene la desviación estándar para una hora específica del día
     */
    public double getSeasonalStandardDeviation(int hourOfDay) {
        List<Double> hourlyValues = seasonalData.get(hourOfDay);
        
        if (hourlyValues == null || hourlyValues.size() < 2) {
            return getStandardDeviation(); // Fallback to overall std dev
        }
        
        double mean = getSeasonalExpectedValue(hourOfDay);
        double variance = hourlyValues.stream()
            .mapToDouble(value -> Math.pow(value - mean, 2))
            .average()
            .orElse(0.0);
            
        return Math.sqrt(variance);
    }
    
    /**
     * Obtiene el rango esperado (min, max) basado en estadísticas
     */
    public AnomalyAlert.ExpectedRange getExpectedRange() {
        double mean = getMean();
        double stdDev = getStandardDeviation();
        
        return AnomalyAlert.ExpectedRange.builder()
            .min(mean - 2 * stdDev)
            .max(mean + 2 * stdDev)
            .mean(mean)
            .standardDeviation(stdDev)
            .confidence(0.95) // 95% confidence interval
            .build();
    }
    
    /**
     * Calcula el score de anomalía para un punto de datos
     */
    public double calculateAnomalyScore(MetricData point) {
        Double value = point.getNumericValue();
        if (value == null) {
            return 0.0;
        }
        
        double mean = getMean();
        double stdDev = getStandardDeviation();
        
        if (stdDev == 0) {
            return 0.0; // No variation, no anomaly
        }
        
        return Math.abs(value - mean) / stdDev;
    }
    
    /**
     * Detecta cambios de tendencia en los datos recientes
     */
    public boolean hasRecentTrendChange() {
        if (dataPoints.size() < 20) {
            return false;
        }
        
        // Compare recent slope with historical slope
        double recentSlope = calculateSlope(dataPoints.size() - 10, dataPoints.size());
        double historicalSlope = calculateSlope(0, dataPoints.size() - 10);
        
        // Significant trend change if slopes differ by more than threshold
        return Math.abs(recentSlope - historicalSlope) > 0.1;
    }
    
    /**
     * Calcula la pendiente de una sección de los datos
     */
    private double calculateSlope(int start, int end) {
        if (end <= start || start < 0 || end > dataPoints.size()) {
            return 0.0;
        }
        
        List<MetricData> segment = dataPoints.subList(start, end);
        if (segment.size() < 2) {
            return 0.0;
        }
        
        double sumX = 0, sumY = 0, sumXY = 0, sumX2 = 0;
        int n = segment.size();
        
        for (int i = 0; i < n; i++) {
            double x = i;
            Double y = segment.get(i).getNumericValue();
            if (y != null) {
                sumX += x;
                sumY += y;
                sumXY += x * y;
                sumX2 += x * x;
            }
        }
        
        double denominator = n * sumX2 - sumX * sumX;
        if (denominator == 0) {
            return 0.0;
        }
        
        return (n * sumXY - sumX * sumY) / denominator;
    }
    
    private boolean isCacheValid() {
        return System.currentTimeMillis() - lastStatsUpdate < STATS_CACHE_DURATION;
    }
    
    private void invalidateCache() {
        cachedMean = null;
        cachedStdDev = null;
        lastStatsUpdate = 0;
    }
    
    private void updateCacheTimestamp() {
        lastStatsUpdate = System.currentTimeMillis();
    }
    
    /**
     * Limpia datos antiguos para optimizar memoria
     */
    public void cleanup() {
        // Clean seasonal data buckets that have too many values
        seasonalData.values().forEach(values -> {
            while (values.size() > 100) { // Keep last 100 values per hour
                values.remove(0);
            }
        });
    }
}