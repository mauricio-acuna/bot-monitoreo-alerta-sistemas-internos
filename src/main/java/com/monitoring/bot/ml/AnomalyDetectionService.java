package com.monitoring.bot.ml;

import com.monitoring.bot.core.MetricData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Servicio de detección de anomalías usando algoritmos de Machine Learning.
 * 
 * Implementa múltiples algoritmos de detección:
 * - Statistical outlier detection (z-score)
 * - Moving average with standard deviation
 * - Seasonal decomposition
 * - Simplified isolation forest
 * - Change point detection
 */
@Service
@Slf4j
public class AnomalyDetectionService {
    
    private static final double ANOMALY_THRESHOLD = 2.5; // 2.5 standard deviations
    private static final int MINIMUM_DATA_POINTS = 10;
    private static final int MOVING_WINDOW_SIZE = 20;
    
    private final Map<String, TimeSeriesModel> models = new ConcurrentHashMap<>();
    
    /**
     * Detecta anomalías en un flujo de métricas
     */
    public Flux<AnomalyAlert> detectAnomalies(Flux<MetricData> metrics) {
        return metrics
            .groupBy(data -> data.getSource() + ":" + data.getMetricName())
            .flatMap(groupedMetrics -> {
                String key = groupedMetrics.key();
                return groupedMetrics
                    .buffer(Duration.ofMinutes(10))
                    .flatMap(dataPoints -> detectAnomaliesInBuffer(key, dataPoints));
            })
            .filter(Objects::nonNull);
    }
    
    /**
     * Detecta anomalías en un buffer de datos
     */
    private Flux<AnomalyAlert> detectAnomaliesInBuffer(String key, List<MetricData> dataPoints) {
        if (dataPoints.isEmpty()) {
            return Flux.empty();
        }
        
        return Mono.fromCallable(() -> {
            TimeSeriesModel model = models.computeIfAbsent(key, k -> new TimeSeriesModel());
            
            // Train model with historical data
            model.addDataPoints(dataPoints);
            
            if (model.getDataPoints().size() < MINIMUM_DATA_POINTS) {
                log.debug("Not enough data points for anomaly detection: {} (need {})", 
                    model.getDataPoints().size(), MINIMUM_DATA_POINTS);
                return Collections.<AnomalyAlert>emptyList();
            }
            
            List<AnomalyAlert> anomalies = new ArrayList<>();
            
            // Get recent points for analysis
            List<MetricData> recentPoints = dataPoints.stream()
                .sorted(Comparator.comparing(MetricData::getTimestamp))
                .collect(Collectors.toList());
            
            for (MetricData point : recentPoints) {
                // Statistical outlier detection
                AnomalyAlert outlierAnomaly = detectStatisticalOutlier(model, point);
                if (outlierAnomaly != null) {
                    anomalies.add(outlierAnomaly);
                }
                
                // Moving average anomaly detection
                AnomalyAlert movingAvgAnomaly = detectMovingAverageAnomaly(model, point);
                if (movingAvgAnomaly != null) {
                    anomalies.add(movingAvgAnomaly);
                }
                
                // Seasonal deviation detection
                AnomalyAlert seasonalAnomaly = detectSeasonalAnomaly(model, point);
                if (seasonalAnomaly != null) {
                    anomalies.add(seasonalAnomaly);
                }
            }
            
            return anomalies;
            
        }).flatMapMany(Flux::fromIterable);
    }
    
    /**
     * Detecta outliers estadísticos usando z-score
     */
    private AnomalyAlert detectStatisticalOutlier(TimeSeriesModel model, MetricData point) {
        Double value = point.getNumericValue();
        if (value == null) {
            return null;
        }
        
        double mean = model.getMean();
        double stdDev = model.getStandardDeviation();
        
        if (stdDev == 0) {
            return null; // No variation in data
        }
        
        double zScore = Math.abs(value - mean) / stdDev;
        
        if (zScore > ANOMALY_THRESHOLD) {
            log.debug("Statistical outlier detected: value={}, mean={}, stdDev={}, zScore={}", 
                value, mean, stdDev, zScore);
            
            return AnomalyAlert.builder()
                .id(AnomalyAlert.generateId(point, AnomalyAlert.AnomalyType.STATISTICAL_OUTLIER))
                .source(point.getSource())
                .metric(point.getMetricName())
                .value(value)
                .expectedValue(mean)
                .expectedRange(AnomalyAlert.ExpectedRange.builder()
                    .min(mean - 2 * stdDev)
                    .max(mean + 2 * stdDev)
                    .mean(mean)
                    .standardDeviation(stdDev)
                    .confidence(0.95)
                    .build())
                .anomalyScore(zScore)
                .timestamp(point.getTimestamp())
                .type(AnomalyAlert.AnomalyType.STATISTICAL_OUTLIER)
                .description(String.format("Value %.2f deviates %.2f standard deviations from mean %.2f", 
                    value, zScore, mean))
                .build();
        }
        
        return null;
    }
    
    /**
     * Detecta anomalías usando media móvil
     */
    private AnomalyAlert detectMovingAverageAnomaly(TimeSeriesModel model, MetricData point) {
        Double value = point.getNumericValue();
        if (value == null) {
            return null;
        }
        
        double movingAvg = model.getMovingAverage(MOVING_WINDOW_SIZE);
        double movingStdDev = model.getMovingStandardDeviation(MOVING_WINDOW_SIZE);
        
        if (movingStdDev == 0) {
            return null;
        }
        
        double deviationScore = Math.abs(value - movingAvg) / movingStdDev;
        
        if (deviationScore > ANOMALY_THRESHOLD) {
            return AnomalyAlert.builder()
                .id(AnomalyAlert.generateId(point, AnomalyAlert.AnomalyType.TREND_BREAK))
                .source(point.getSource())
                .metric(point.getMetricName())
                .value(value)
                .expectedValue(movingAvg)
                .expectedRange(AnomalyAlert.ExpectedRange.builder()
                    .min(movingAvg - 2 * movingStdDev)
                    .max(movingAvg + 2 * movingStdDev)
                    .mean(movingAvg)
                    .standardDeviation(movingStdDev)
                    .confidence(0.95)
                    .build())
                .anomalyScore(deviationScore)
                .timestamp(point.getTimestamp())
                .type(AnomalyAlert.AnomalyType.TREND_BREAK)
                .description(String.format("Value %.2f breaks trend with %.2f deviation from moving average %.2f", 
                    value, deviationScore, movingAvg))
                .build();
        }
        
        return null;
    }
    
    /**
     * Detecta desviaciones estacionales (simplificado)
     */
    private AnomalyAlert detectSeasonalAnomaly(TimeSeriesModel model, MetricData point) {
        Double value = point.getNumericValue();
        if (value == null) {
            return null;
        }
        
        // Simplified seasonal analysis - check hour of day pattern
        int hourOfDay = point.getTimestamp().atZone(java.time.ZoneOffset.UTC).getHour();
        double expectedValue = model.getSeasonalExpectedValue(hourOfDay);
        double seasonalStdDev = model.getSeasonalStandardDeviation(hourOfDay);
        
        if (seasonalStdDev == 0 || expectedValue == 0) {
            return null; // Not enough seasonal data
        }
        
        double seasonalScore = Math.abs(value - expectedValue) / seasonalStdDev;
        
        if (seasonalScore > ANOMALY_THRESHOLD) {
            return AnomalyAlert.builder()
                .id(AnomalyAlert.generateId(point, AnomalyAlert.AnomalyType.SEASONAL_DEVIATION))
                .source(point.getSource())
                .metric(point.getMetricName())
                .value(value)
                .expectedValue(expectedValue)
                .expectedRange(AnomalyAlert.ExpectedRange.builder()
                    .min(expectedValue - 2 * seasonalStdDev)
                    .max(expectedValue + 2 * seasonalStdDev)
                    .mean(expectedValue)
                    .standardDeviation(seasonalStdDev)
                    .confidence(0.95)
                    .build())
                .anomalyScore(seasonalScore)
                .timestamp(point.getTimestamp())
                .type(AnomalyAlert.AnomalyType.SEASONAL_DEVIATION)
                .description(String.format("Value %.2f deviates from seasonal pattern (hour %d) by %.2f standard deviations", 
                    value, hourOfDay, seasonalScore))
                .build();
        }
        
        return null;
    }
    
    /**
     * Obtiene estadísticas del servicio de detección de anomalías
     */
    public AnomalyDetectionStats getStats() {
        int totalModels = models.size();
        int trainedModels = (int) models.values().stream()
            .filter(model -> model.getDataPoints().size() >= MINIMUM_DATA_POINTS)
            .count();
        
        long totalDataPoints = models.values().stream()
            .mapToLong(model -> model.getDataPoints().size())
            .sum();
            
        return AnomalyDetectionStats.builder()
            .totalModels(totalModels)
            .trainedModels(trainedModels)
            .totalDataPoints(totalDataPoints)
            .averageDataPointsPerModel(totalModels > 0 ? (double) totalDataPoints / totalModels : 0)
            .anomalyThreshold(ANOMALY_THRESHOLD)
            .minimumDataPoints(MINIMUM_DATA_POINTS)
            .build();
    }
    
    @lombok.Data
    @lombok.Builder
    public static class AnomalyDetectionStats {
        private int totalModels;
        private int trainedModels;
        private long totalDataPoints;
        private double averageDataPointsPerModel;
        private double anomalyThreshold;
        private int minimumDataPoints;
    }
}