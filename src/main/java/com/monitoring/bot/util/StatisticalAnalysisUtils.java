package com.monitoring.bot.util;

import com.monitoring.bot.core.MetricData;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * Utilidades para análisis estadístico de métricas.
 * 
 * Proporciona funciones para calcular estadísticas descriptivas,
 * detección de outliers y análisis de tendencias.
 */
@Slf4j
public class StatisticalAnalysisUtils {
    
    private static final Map<String, CachedStatistics> statisticsCache = new ConcurrentHashMap<>();
    private static final long CACHE_DURATION_MS = 60000; // 1 minute
    
    /**
     * Calcula estadísticas descriptivas básicas
     */
    public static DescriptiveStatistics calculateDescriptiveStatistics(List<MetricData> metrics) {
        if (metrics == null || metrics.isEmpty()) {
            return DescriptiveStatistics.empty();
        }
        
        List<Double> values = metrics.stream()
            .map(MetricData::getNumericValue)
            .filter(Objects::nonNull)
            .collect(Collectors.toList());
        
        if (values.isEmpty()) {
            return DescriptiveStatistics.empty();
        }
        
        return calculateDescriptiveStatistics(values);
    }
    
    /**
     * Calcula estadísticas descriptivas de una lista de valores
     */
    public static DescriptiveStatistics calculateDescriptiveStatistics(List<Double> values) {
        if (values == null || values.isEmpty()) {
            return DescriptiveStatistics.empty();
        }
        
        Collections.sort(values);
        int n = values.size();
        
        double sum = values.stream().mapToDouble(Double::doubleValue).sum();
        double mean = sum / n;
        
        double variance = values.stream()
            .mapToDouble(value -> Math.pow(value - mean, 2))
            .sum() / n;
        
        double stdDev = Math.sqrt(variance);
        
        double min = values.get(0);
        double max = values.get(n - 1);
        double median = calculateMedian(values);
        double q1 = calculatePercentile(values, 25);
        double q3 = calculatePercentile(values, 75);
        double iqr = q3 - q1;
        
        return DescriptiveStatistics.builder()
            .count(n)
            .sum(sum)
            .mean(mean)
            .median(median)
            .standardDeviation(stdDev)
            .variance(variance)
            .minimum(min)
            .maximum(max)
            .range(max - min)
            .q1(q1)
            .q3(q3)
            .iqr(iqr)
            .skewness(calculateSkewness(values, mean, stdDev))
            .kurtosis(calculateKurtosis(values, mean, stdDev))
            .build();
    }
    
    /**
     * Calcula la mediana de una lista ordenada
     */
    private static double calculateMedian(List<Double> sortedValues) {
        int n = sortedValues.size();
        if (n % 2 == 0) {
            return (sortedValues.get(n / 2 - 1) + sortedValues.get(n / 2)) / 2.0;
        } else {
            return sortedValues.get(n / 2);
        }
    }
    
    /**
     * Calcula un percentil específico
     */
    private static double calculatePercentile(List<Double> sortedValues, double percentile) {
        if (sortedValues.isEmpty()) return 0.0;
        
        double index = (percentile / 100.0) * (sortedValues.size() - 1);
        int lowerIndex = (int) Math.floor(index);
        int upperIndex = (int) Math.ceil(index);
        
        if (lowerIndex == upperIndex) {
            return sortedValues.get(lowerIndex);
        }
        
        double weight = index - lowerIndex;
        return sortedValues.get(lowerIndex) * (1 - weight) + sortedValues.get(upperIndex) * weight;
    }
    
    /**
     * Calcula la asimetría (skewness)
     */
    private static double calculateSkewness(List<Double> values, double mean, double stdDev) {
        if (stdDev == 0 || values.size() < 3) return 0.0;
        
        double sum = values.stream()
            .mapToDouble(value -> Math.pow((value - mean) / stdDev, 3))
            .sum();
        
        int n = values.size();
        return (n * sum) / ((n - 1) * (n - 2));
    }
    
    /**
     * Calcula la curtosis
     */
    private static double calculateKurtosis(List<Double> values, double mean, double stdDev) {
        if (stdDev == 0 || values.size() < 4) return 0.0;
        
        double sum = values.stream()
            .mapToDouble(value -> Math.pow((value - mean) / stdDev, 4))
            .sum();
        
        int n = values.size();
        double kurtosis = (n * (n + 1) * sum) / ((n - 1) * (n - 2) * (n - 3));
        return kurtosis - 3.0; // Excess kurtosis
    }
    
    /**
     * Detecta outliers usando el método IQR
     */
    public static OutlierDetectionResult detectOutliers(List<MetricData> metrics) {
        return detectOutliers(metrics, 1.5);
    }
    
    /**
     * Detecta outliers usando el método IQR con factor personalizable
     */
    public static OutlierDetectionResult detectOutliers(List<MetricData> metrics, double iqrMultiplier) {
        if (metrics == null || metrics.size() < 4) {
            return OutlierDetectionResult.builder()
                .outliers(new ArrayList<>())
                .outlierCount(0)
                .outlierPercentage(0.0)
                .method("IQR")
                .build();
        }
        
        List<Double> values = metrics.stream()
            .map(MetricData::getNumericValue)
            .filter(Objects::nonNull)
            .sorted()
            .collect(Collectors.toList());
        
        if (values.size() < 4) {
            return OutlierDetectionResult.builder()
                .outliers(new ArrayList<>())
                .outlierCount(0)
                .outlierPercentage(0.0)
                .method("IQR")
                .build();
        }
        
        double q1 = calculatePercentile(values, 25);
        double q3 = calculatePercentile(values, 75);
        double iqr = q3 - q1;
        double lowerBound = q1 - iqrMultiplier * iqr;
        double upperBound = q3 + iqrMultiplier * iqr;
        
        List<MetricData> outliers = metrics.stream()
            .filter(metric -> {
                Double value = metric.getNumericValue();
                return value != null && (value < lowerBound || value > upperBound);
            })
            .collect(Collectors.toList());
        
        return OutlierDetectionResult.builder()
            .outliers(outliers)
            .outlierCount(outliers.size())
            .outlierPercentage((double) outliers.size() / metrics.size() * 100)
            .method("IQR")
            .lowerBound(lowerBound)
            .upperBound(upperBound)
            .q1(q1)
            .q3(q3)
            .iqr(iqr)
            .build();
    }
    
    /**
     * Detecta outliers usando Z-Score
     */
    public static OutlierDetectionResult detectOutliersZScore(List<MetricData> metrics, double threshold) {
        if (metrics == null || metrics.size() < 3) {
            return OutlierDetectionResult.builder()
                .outliers(new ArrayList<>())
                .outlierCount(0)
                .outlierPercentage(0.0)
                .method("Z-Score")
                .build();
        }
        
        DescriptiveStatistics stats = calculateDescriptiveStatistics(metrics);
        
        List<MetricData> outliers = metrics.stream()
            .filter(metric -> {
                Double value = metric.getNumericValue();
                if (value == null || stats.getStandardDeviation() == 0) {
                    return false;
                }
                double zScore = Math.abs(value - stats.getMean()) / stats.getStandardDeviation();
                return zScore > threshold;
            })
            .collect(Collectors.toList());
        
        return OutlierDetectionResult.builder()
            .outliers(outliers)
            .outlierCount(outliers.size())
            .outlierPercentage((double) outliers.size() / metrics.size() * 100)
            .method("Z-Score")
            .threshold(threshold)
            .mean(stats.getMean())
            .standardDeviation(stats.getStandardDeviation())
            .build();
    }
    
    /**
     * Analiza tendencias en una serie temporal
     */
    public static TrendAnalysisResult analyzeTrend(List<MetricData> metrics) {
        if (metrics == null || metrics.size() < 2) {
            return TrendAnalysisResult.builder()
                .trend(TrendDirection.STABLE)
                .slope(0.0)
                .rSquared(0.0)
                .confidence(0.0)
                .build();
        }
        
        // Sort by timestamp
        List<MetricData> sortedMetrics = metrics.stream()
            .filter(m -> m.getNumericValue() != null)
            .sorted(Comparator.comparing(MetricData::getTimestamp))
            .collect(Collectors.toList());
        
        if (sortedMetrics.size() < 2) {
            return TrendAnalysisResult.builder()
                .trend(TrendDirection.STABLE)
                .slope(0.0)
                .rSquared(0.0)
                .confidence(0.0)
                .build();
        }
        
        // Convert to x,y pairs (time as seconds from first point, value as y)
        Instant firstTime = sortedMetrics.get(0).getTimestamp();
        List<double[]> points = sortedMetrics.stream()
            .map(metric -> new double[]{
                Duration.between(firstTime, metric.getTimestamp()).toSeconds(),
                metric.getNumericValue()
            })
            .collect(Collectors.toList());
        
        LinearRegressionResult regression = calculateLinearRegression(points);
        
        TrendDirection direction = TrendDirection.STABLE;
        if (regression.getSlope() > 0.01) {
            direction = TrendDirection.INCREASING;
        } else if (regression.getSlope() < -0.01) {
            direction = TrendDirection.DECREASING;
        }
        
        return TrendAnalysisResult.builder()
            .trend(direction)
            .slope(regression.getSlope())
            .rSquared(regression.getrSquared())
            .confidence(regression.getrSquared()) // Use R² as confidence measure
            .sampleSize(sortedMetrics.size())
            .timeSpan(Duration.between(firstTime, sortedMetrics.get(sortedMetrics.size() - 1).getTimestamp()))
            .build();
    }
    
    /**
     * Calcula regresión lineal simple
     */
    private static LinearRegressionResult calculateLinearRegression(List<double[]> points) {
        int n = points.size();
        if (n < 2) {
            return LinearRegressionResult.builder()
                .slope(0.0)
                .intercept(0.0)
                .rSquared(0.0)
                .build();
        }
        
        double sumX = points.stream().mapToDouble(p -> p[0]).sum();
        double sumY = points.stream().mapToDouble(p -> p[1]).sum();
        double sumXY = points.stream().mapToDouble(p -> p[0] * p[1]).sum();
        double sumX2 = points.stream().mapToDouble(p -> p[0] * p[0]).sum();
        double sumY2 = points.stream().mapToDouble(p -> p[1] * p[1]).sum();
        
        double slope = (n * sumXY - sumX * sumY) / (n * sumX2 - sumX * sumX);
        double intercept = (sumY - slope * sumX) / n;
        
        // Calculate R²
        double meanY = sumY / n;
        double ssTotal = points.stream().mapToDouble(p -> Math.pow(p[1] - meanY, 2)).sum();
        double ssRes = points.stream().mapToDouble(p -> Math.pow(p[1] - (slope * p[0] + intercept), 2)).sum();
        double rSquared = ssTotal > 0 ? 1 - (ssRes / ssTotal) : 0.0;
        
        return LinearRegressionResult.builder()
            .slope(slope)
            .intercept(intercept)
            .rSquared(Math.max(0.0, Math.min(1.0, rSquared)))
            .build();
    }
    
    /**
     * Detecta cambios bruscos en la serie temporal
     */
    public static List<ChangePoint> detectChangePoints(List<MetricData> metrics, double sensitivityThreshold) {
        if (metrics == null || metrics.size() < 10) {
            return new ArrayList<>();
        }
        
        List<MetricData> sortedMetrics = metrics.stream()
            .filter(m -> m.getNumericValue() != null)
            .sorted(Comparator.comparing(MetricData::getTimestamp))
            .collect(Collectors.toList());
        
        List<ChangePoint> changePoints = new ArrayList<>();
        int windowSize = Math.min(10, sortedMetrics.size() / 4);
        
        for (int i = windowSize; i < sortedMetrics.size() - windowSize; i++) {
            List<Double> beforeWindow = sortedMetrics.subList(i - windowSize, i).stream()
                .map(MetricData::getNumericValue)
                .collect(Collectors.toList());
            
            List<Double> afterWindow = sortedMetrics.subList(i, i + windowSize).stream()
                .map(MetricData::getNumericValue)
                .collect(Collectors.toList());
            
            double beforeMean = beforeWindow.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
            double afterMean = afterWindow.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
            
            double beforeStd = calculateStandardDeviation(beforeWindow);
            double afterStd = calculateStandardDeviation(afterWindow);
            double pooledStd = Math.sqrt((beforeStd * beforeStd + afterStd * afterStd) / 2);
            
            if (pooledStd > 0) {
                double tScore = Math.abs(beforeMean - afterMean) / (pooledStd * Math.sqrt(2.0 / windowSize));
                
                if (tScore > sensitivityThreshold) {
                    changePoints.add(ChangePoint.builder()
                        .timestamp(sortedMetrics.get(i).getTimestamp())
                        .beforeMean(beforeMean)
                        .afterMean(afterMean)
                        .changeScore(tScore)
                        .changeType(afterMean > beforeMean ? ChangeType.INCREASE : ChangeType.DECREASE)
                        .build());
                }
            }
        }
        
        return changePoints;
    }
    
    /**
     * Calcula la desviación estándar de una lista de valores
     */
    private static double calculateStandardDeviation(List<Double> values) {
        if (values.size() < 2) return 0.0;
        
        double mean = values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double variance = values.stream()
            .mapToDouble(value -> Math.pow(value - mean, 2))
            .average().orElse(0.0);
        
        return Math.sqrt(variance);
    }
    
    // Clases de datos para los resultados
    
    @lombok.Data
    @lombok.Builder
    public static class DescriptiveStatistics {
        private final int count;
        private final double sum;
        private final double mean;
        private final double median;
        private final double standardDeviation;
        private final double variance;
        private final double minimum;
        private final double maximum;
        private final double range;
        private final double q1;
        private final double q3;
        private final double iqr;
        private final double skewness;
        private final double kurtosis;
        
        public static DescriptiveStatistics empty() {
            return DescriptiveStatistics.builder()
                .count(0)
                .sum(0.0)
                .mean(0.0)
                .median(0.0)
                .standardDeviation(0.0)
                .variance(0.0)
                .minimum(0.0)
                .maximum(0.0)
                .range(0.0)
                .q1(0.0)
                .q3(0.0)
                .iqr(0.0)
                .skewness(0.0)
                .kurtosis(0.0)
                .build();
        }
    }
    
    @lombok.Data
    @lombok.Builder
    public static class OutlierDetectionResult {
        private final List<MetricData> outliers;
        private final int outlierCount;
        private final double outlierPercentage;
        private final String method;
        private final Double lowerBound;
        private final Double upperBound;
        private final Double q1;
        private final Double q3;
        private final Double iqr;
        private final Double threshold;
        private final Double mean;
        private final Double standardDeviation;
    }
    
    public enum TrendDirection {
        INCREASING, DECREASING, STABLE
    }
    
    @lombok.Data
    @lombok.Builder
    public static class TrendAnalysisResult {
        private final TrendDirection trend;
        private final double slope;
        private final double rSquared;
        private final double confidence;
        private final Integer sampleSize;
        private final Duration timeSpan;
    }
    
    @lombok.Data
    @lombok.Builder
    public static class LinearRegressionResult {
        private final double slope;
        private final double intercept;
        private final double rSquared;
    }
    
    public enum ChangeType {
        INCREASE, DECREASE
    }
    
    @lombok.Data
    @lombok.Builder
    public static class ChangePoint {
        private final Instant timestamp;
        private final double beforeMean;
        private final double afterMean;
        private final double changeScore;
        private final ChangeType changeType;
    }
    
    private static class CachedStatistics {
        private final DescriptiveStatistics statistics;
        private final long timestamp;
        
        CachedStatistics(DescriptiveStatistics statistics) {
            this.statistics = statistics;
            this.timestamp = System.currentTimeMillis();
        }
        
        boolean isExpired() {
            return System.currentTimeMillis() - timestamp > CACHE_DURATION_MS;
        }
    }
}