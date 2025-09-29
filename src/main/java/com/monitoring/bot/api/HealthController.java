package com.monitoring.bot.api;

import com.monitoring.bot.core.HealthMetricsService;
import com.monitoring.bot.core.SystemHealthMetrics;
import com.monitoring.bot.ml.AnomalyDetectionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;

/**
 * Controlador REST para endpoints de salud y monitoreo del sistema.
 * 
 * Proporciona información sobre el estado de salud, métricas de rendimiento,
 * y estadísticas de los componentes del sistema de monitoreo.
 */
@RestController
@RequestMapping("/api/health")
@Slf4j
public class HealthController {
    
    @Autowired
    private HealthMetricsService healthMetricsService;
    
    @Autowired
    private AnomalyDetectionService anomalyDetectionService;
    
    /**
     * Endpoint básico de health check
     */
    @GetMapping
    public Mono<Map<String, Object>> healthCheck() {
        return Mono.just(Map.of(
            "status", "UP",
            "timestamp", System.currentTimeMillis(),
            "service", "Monitoring Bot"
        ));
    }
    
    /**
     * Obtiene las métricas completas de salud del sistema
     */
    @GetMapping("/metrics")
    public Mono<SystemHealthMetrics> getSystemHealthMetrics() {
        log.debug("Fetching system health metrics");
        return healthMetricsService.getSystemHealth();
    }
    
    /**
     * Obtiene el estado de salud de los colectores
     */
    @GetMapping("/collectors")
    public Mono<Map<String, HealthMetricsService.HealthStatus>> getCollectorHealth() {
        log.debug("Fetching collector health status");
        return healthMetricsService.getCollectorHealth()
            .cast(Map.class);
    }
    
    /**
     * Obtiene estadísticas de los modelos de machine learning
     */
    @GetMapping("/ml-models")
    public Mono<Map<String, Object>> getMlModelStats() {
        log.debug("Fetching ML model statistics");
        return anomalyDetectionService.getModelStatistics();
    }
    
    /**
     * Stream de métricas de salud en tiempo real
     */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public reactor.core.publisher.Flux<SystemHealthMetrics> streamHealthMetrics() {
        log.debug("Starting health metrics stream");
        return healthMetricsService.startHealthMonitoring();
    }
    
    /**
     * Endpoint para reiniciar las métricas de salud (solo para desarrollo/testing)
     */
    @PostMapping("/reset")
    public Mono<Map<String, String>> resetHealthMetrics() {
        log.warn("Resetting health metrics - this should only be used in development");
        healthMetricsService.reset();
        return Mono.just(Map.of("status", "reset", "message", "Health metrics have been reset"));
    }
    
    /**
     * Obtiene un resumen de salud del sistema en formato legible
     */
    @GetMapping("/summary")
    public Mono<Map<String, Object>> getHealthSummary() {
        return healthMetricsService.getSystemHealth()
            .map(metrics -> Map.of(
                "level", metrics.getHealthLevel().toString(),
                "score", metrics.getHealthScore(),
                "summary", metrics.getHealthSummary(),
                "uptime", metrics.getUptime().toString(),
                "timestamp", metrics.getTimestamp()
            ));
    }
}