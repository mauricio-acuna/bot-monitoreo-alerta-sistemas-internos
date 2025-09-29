package com.monitoring.bot.core;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Servicio para agregación y cálculo de métricas derivadas.
 * 
 * Combina métricas de múltiples fuentes para crear métricas de alto nivel
 * como porcentajes, ratios, y métricas calculadas.
 */
@Service
@Slf4j
public class MetricAggregationService {
    
    @Autowired
    private HealthMetricsService healthMetricsService;
    
    private final ConcurrentHashMap<String, AggregatedMetric> aggregatedMetrics = new ConcurrentHashMap<>();
    private final AtomicReference<Instant> lastAggregation = new AtomicReference<>(Instant.now());
    
    /**
     * Procesa y agrega nuevas métricas
     */
    public Mono<Void> processMetrics(Flux<MetricData> metricsStream) {
        return metricsStream
            .groupBy(MetricData::getName)
            .flatMap(group -> 
                group.collectList()
                    .doOnNext(metrics -> aggregateMetricGroup(group.key(), metrics))
            )
            .then()
            .doOnSuccess(v -> lastAggregation.set(Instant.now()));
    }
    
    /**
     * Agrega un grupo de métricas con el mismo nombre
     */
    private void aggregateMetricGroup(String metricName, java.util.List<MetricData> metrics) {
        if (metrics.isEmpty()) {
            return;
        }
        
        // Calculate basic statistics
        double sum = metrics.stream()
            .mapToDouble(m -> m.getNumericValue() != null ? m.getNumericValue() : 0.0)
            .sum();
        
        double avg = metrics.stream()
            .mapToDouble(m -> m.getNumericValue() != null ? m.getNumericValue() : 0.0)
            .average()
            .orElse(0.0);
        
        double min = metrics.stream()
            .mapToDouble(m -> m.getNumericValue() != null ? m.getNumericValue() : Double.MAX_VALUE)
            .min()
            .orElse(0.0);
        
        double max = metrics.stream()
            .mapToDouble(m -> m.getNumericValue() != null ? m.getNumericValue() : Double.MIN_VALUE)
            .max()
            .orElse(0.0);
        
        long count = metrics.size();
        
        // Create aggregated metric
        AggregatedMetric aggregated = AggregatedMetric.builder()
            .name(metricName)
            .count(count)
            .sum(sum)
            .average(avg)
            .minimum(min)
            .maximum(max)
            .timestamp(Instant.now())
            .build();
        
        aggregatedMetrics.put(metricName, aggregated);
        
        log.debug("Aggregated {} metrics for {}: avg={}, min={}, max={}", 
            count, metricName, avg, min, max);
    }
    
    /**
     * Obtiene una métrica agregada por nombre
     */
    public Mono<AggregatedMetric> getAggregatedMetric(String metricName) {
        return Mono.justOrEmpty(aggregatedMetrics.get(metricName));
    }
    
    /**
     * Obtiene todas las métricas agregadas
     */
    public Mono<ConcurrentHashMap<String, AggregatedMetric>> getAllAggregatedMetrics() {
        return Mono.just(new ConcurrentHashMap<>(aggregatedMetrics));
    }
    
    /**
     * Calcula métricas derivadas basadas en múltiples fuentes
     */
    public Mono<DerivedMetrics> calculateDerivedMetrics() {
        return healthMetricsService.getSystemHealth()
            .map(health -> {
                DerivedMetrics.DerivedMetricsBuilder builder = DerivedMetrics.builder()
                    .timestamp(Instant.now());
                
                // Calculate error rates
                double metricErrorRate = health.getMetricErrors() > 0 ? 
                    (double) health.getMetricErrors() / (health.getMetricsCollected() + health.getMetricErrors()) : 0.0;
                
                double notificationErrorRate = health.getFailedNotifications() > 0 ?
                    (double) health.getFailedNotifications() / (health.getSuccessfulNotifications() + health.getFailedNotifications()) : 0.0;
                
                // Calculate alert distribution
                long totalAlerts = health.getTotalAlerts();
                double criticalAlertPercentage = totalAlerts > 0 ? 
                    (double) health.getCriticalAlerts() / totalAlerts * 100 : 0.0;
                
                double warningAlertPercentage = totalAlerts > 0 ?
                    (double) health.getWarningAlerts() / totalAlerts * 100 : 0.0;
                
                // Calculate throughput metrics
                double metricsPerMinute = calculateMetricsPerMinute(health);
                double alertsPerHour = calculateAlertsPerHour(health);
                
                return builder
                    .metricErrorRate(metricErrorRate)
                    .notificationErrorRate(notificationErrorRate)
                    .criticalAlertPercentage(criticalAlertPercentage)
                    .warningAlertPercentage(warningAlertPercentage)
                    .metricsPerMinute(metricsPerMinute)
                    .alertsPerHour(alertsPerHour)
                    .systemEfficiency(calculateSystemEfficiency(health))
                    .build();
            });
    }
    
    /**
     * Calcula métricas por minuto
     */
    private double calculateMetricsPerMinute(SystemHealthMetrics health) {
        long uptimeMinutes = health.getUptime().toMinutes();
        return uptimeMinutes > 0 ? (double) health.getMetricsCollected() / uptimeMinutes : 0.0;
    }
    
    /**
     * Calcula alertas por hora
     */
    private double calculateAlertsPerHour(SystemHealthMetrics health) {
        long uptimeHours = health.getUptime().toHours();
        return uptimeHours > 0 ? (double) health.getTotalAlerts() / uptimeHours : 0.0;
    }
    
    /**
     * Calcula la eficiencia del sistema
     */
    private double calculateSystemEfficiency(SystemHealthMetrics health) {
        double metricSuccessRate = health.getMetricSuccessRate();
        double notificationSuccessRate = health.getNotificationSuccessRate();
        double healthScore = health.getHealthScore();
        
        // Weighted average of different efficiency factors
        return (metricSuccessRate * 0.4) + (notificationSuccessRate * 0.3) + (healthScore * 0.3);
    }
    
    /**
     * Inicia el proceso de agregación periódica
     */
    public Flux<DerivedMetrics> startPeriodicAggregation(Duration interval) {
        return Flux.interval(interval)
            .flatMap(tick -> calculateDerivedMetrics())
            .doOnNext(metrics -> log.debug("Calculated derived metrics: efficiency={}", 
                metrics.getSystemEfficiency()));
    }
    
    /**
     * Limpia métricas antigas para optimizar memoria
     */
    public void cleanupOldMetrics() {
        Instant cutoff = Instant.now().minus(Duration.ofHours(24));
        
        aggregatedMetrics.entrySet().removeIf(entry -> 
            entry.getValue().getTimestamp().isBefore(cutoff));
        
        log.debug("Cleaned up old aggregated metrics");
    }
}