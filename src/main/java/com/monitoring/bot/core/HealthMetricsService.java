package com.monitoring.bot.core;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Servicio de métricas de salud del sistema de monitoreo.
 * 
 * Proporciona estadísticas sobre el rendimiento y salud del bot de monitoreo,
 * incluyendo métricas recolectadas, alertas generadas, y estado de los colectores.
 */
@Component
@Slf4j
public class HealthMetricsService {
    
    private final ConcurrentHashMap<String, MetricCounter> metricCounters = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, HealthStatus> collectorHealth = new ConcurrentHashMap<>();
    private final AtomicLong startupTime = new AtomicLong(System.currentTimeMillis());
    
    @Value("${monitoring.health.check-interval:30s}")
    private Duration healthCheckInterval;
    
    /**
     * Registra una métrica recolectada
     */
    public void recordMetricCollected(String collectorType, String metricName, boolean success) {
        String key = collectorType + "." + metricName;
        MetricCounter counter = metricCounters.computeIfAbsent(key, k -> new MetricCounter());
        
        if (success) {
            counter.incrementSuccess();
        } else {
            counter.incrementError();
        }
        
        // Update collector health
        updateCollectorHealth(collectorType, success);
    }
    
    /**
     * Registra una alerta generada
     */
    public void recordAlertGenerated(String ruleId, AlertEvent.Severity severity) {
        String key = "alerts." + severity.toString().toLowerCase();
        MetricCounter counter = metricCounters.computeIfAbsent(key, k -> new MetricCounter());
        counter.incrementSuccess();
        
        log.debug("Alert generated for rule {} with severity {}", ruleId, severity);
    }
    
    /**
     * Registra una notificación enviada
     */
    public void recordNotificationSent(String channel, boolean success) {
        String key = "notifications." + channel;
        MetricCounter counter = metricCounters.computeIfAbsent(key, k -> new MetricCounter());
        
        if (success) {
            counter.incrementSuccess();
        } else {
            counter.incrementError();
        }
    }
    
    /**
     * Actualiza el estado de salud de un colector
     */
    private void updateCollectorHealth(String collectorType, boolean success) {
        HealthStatus status = collectorHealth.computeIfAbsent(collectorType, k -> new HealthStatus());
        status.updateStatus(success);
    }
    
    /**
     * Obtiene las métricas de salud del sistema
     */
    public Mono<SystemHealthMetrics> getSystemHealth() {
        return Mono.fromCallable(() -> {
            SystemHealthMetrics.SystemHealthMetricsBuilder builder = SystemHealthMetrics.builder()
                .uptime(Duration.ofMillis(System.currentTimeMillis() - startupTime.get()))
                .timestamp(Instant.now());
            
            // Add metric collection statistics
            long totalMetricsCollected = metricCounters.entrySet().stream()
                .filter(entry -> !entry.getKey().startsWith("alerts.") && !entry.getKey().startsWith("notifications."))
                .mapToLong(entry -> entry.getValue().getSuccessCount())
                .sum();
            
            long totalMetricErrors = metricCounters.entrySet().stream()
                .filter(entry -> !entry.getKey().startsWith("alerts.") && !entry.getKey().startsWith("notifications."))
                .mapToLong(entry -> entry.getValue().getErrorCount())
                .sum();
            
            builder.metricsCollected(totalMetricsCollected)
                   .metricErrors(totalMetricErrors);
            
            // Add alert statistics
            long criticalAlerts = getAlertCount(AlertEvent.Severity.CRITICAL);
            long warningAlerts = getAlertCount(AlertEvent.Severity.WARNING);
            long infoAlerts = getAlertCount(AlertEvent.Severity.INFO);
            
            builder.criticalAlerts(criticalAlerts)
                   .warningAlerts(warningAlerts)
                   .infoAlerts(infoAlerts);
            
            // Add notification statistics
            long successfulNotifications = metricCounters.entrySet().stream()
                .filter(entry -> entry.getKey().startsWith("notifications."))
                .mapToLong(entry -> entry.getValue().getSuccessCount())
                .sum();
            
            long failedNotifications = metricCounters.entrySet().stream()
                .filter(entry -> entry.getKey().startsWith("notifications."))
                .mapToLong(entry -> entry.getValue().getErrorCount())
                .sum();
            
            builder.successfulNotifications(successfulNotifications)
                   .failedNotifications(failedNotifications);
            
            // Calculate overall health score
            double healthScore = calculateHealthScore();
            builder.healthScore(healthScore);
            
            return builder.build();
        });
    }
    
    /**
     * Obtiene el conteo de alertas por severidad
     */
    private long getAlertCount(AlertEvent.Severity severity) {
        String key = "alerts." + severity.toString().toLowerCase();
        MetricCounter counter = metricCounters.get(key);
        return counter != null ? counter.getSuccessCount() : 0;
    }
    
    /**
     * Calcula un puntaje de salud del sistema (0.0 a 1.0)
     */
    private double calculateHealthScore() {
        if (metricCounters.isEmpty()) {
            return 1.0; // No data yet, assume healthy
        }
        
        // Calculate error rate
        long totalOperations = metricCounters.values().stream()
            .mapToLong(counter -> counter.getSuccessCount() + counter.getErrorCount())
            .sum();
        
        if (totalOperations == 0) {
            return 1.0;
        }
        
        long totalErrors = metricCounters.values().stream()
            .mapToLong(MetricCounter::getErrorCount)
            .sum();
        
        double errorRate = (double) totalErrors / totalOperations;
        
        // Calculate collector health
        double collectorHealthScore = collectorHealth.values().stream()
            .mapToDouble(HealthStatus::getHealthScore)
            .average()
            .orElse(1.0);
        
        // Combine error rate and collector health
        double operationalHealth = 1.0 - errorRate;
        return (operationalHealth * 0.7) + (collectorHealthScore * 0.3);
    }
    
    /**
     * Obtiene el estado de salud de los colectores
     */
    public Mono<ConcurrentHashMap<String, HealthStatus>> getCollectorHealth() {
        return Mono.just(new ConcurrentHashMap<>(collectorHealth));
    }
    
    /**
     * Inicia el monitoreo de salud periódico
     */
    public Flux<SystemHealthMetrics> startHealthMonitoring() {
        return Flux.interval(healthCheckInterval)
            .flatMap(tick -> getSystemHealth())
            .doOnNext(health -> {
                if (health.getHealthScore() < 0.5) {
                    log.warn("System health degraded: score={}, uptime={}", 
                        health.getHealthScore(), health.getUptime());
                }
            });
    }
    
    /**
     * Reinicia las métricas (útil para testing)
     */
    public void reset() {
        metricCounters.clear();
        collectorHealth.clear();
        startupTime.set(System.currentTimeMillis());
    }
    
    // Clases internas para estructurar los datos
    
    public static class MetricCounter {
        private final AtomicLong successCount = new AtomicLong(0);
        private final AtomicLong errorCount = new AtomicLong(0);
        private volatile long lastUpdateTime = System.currentTimeMillis();
        
        public void incrementSuccess() {
            successCount.incrementAndGet();
            lastUpdateTime = System.currentTimeMillis();
        }
        
        public void incrementError() {
            errorCount.incrementAndGet();
            lastUpdateTime = System.currentTimeMillis();
        }
        
        public long getSuccessCount() { return successCount.get(); }
        public long getErrorCount() { return errorCount.get(); }
        public long getLastUpdateTime() { return lastUpdateTime; }
    }
    
    public static class HealthStatus {
        private final AtomicLong consecutiveSuccesses = new AtomicLong(0);
        private final AtomicLong consecutiveErrors = new AtomicLong(0);
        private volatile boolean isHealthy = true;
        private volatile long lastSuccessTime = System.currentTimeMillis();
        private volatile long lastErrorTime = 0;
        
        public void updateStatus(boolean success) {
            if (success) {
                consecutiveSuccesses.incrementAndGet();
                consecutiveErrors.set(0);
                lastSuccessTime = System.currentTimeMillis();
                isHealthy = true;
            } else {
                consecutiveErrors.incrementAndGet();
                consecutiveSuccesses.set(0);
                lastErrorTime = System.currentTimeMillis();
                
                // Mark as unhealthy after 3 consecutive errors
                if (consecutiveErrors.get() >= 3) {
                    isHealthy = false;
                }
            }
        }
        
        public double getHealthScore() {
            // Recently successful
            if (System.currentTimeMillis() - lastSuccessTime < 60000) { // 1 minute
                return 1.0;
            }
            
            // Has recent errors
            if (System.currentTimeMillis() - lastErrorTime < 60000) {
                return Math.max(0.1, 1.0 - (consecutiveErrors.get() * 0.2));
            }
            
            // No recent activity
            return 0.5;
        }
        
        public boolean isHealthy() { return isHealthy; }
        public long getConsecutiveSuccesses() { return consecutiveSuccesses.get(); }
        public long getConsecutiveErrors() { return consecutiveErrors.get(); }
        public long getLastSuccessTime() { return lastSuccessTime; }
        public long getLastErrorTime() { return lastErrorTime; }
    }
}