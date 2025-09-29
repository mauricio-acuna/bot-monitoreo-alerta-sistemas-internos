package com.monitoring.bot.api;

import com.monitoring.bot.alerting.RuleEngine;
import com.monitoring.bot.core.AlertEvent;
import com.monitoring.bot.core.MetricData;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Controlador REST para el dashboard principal del sistema de monitoreo.
 * 
 * Proporciona endpoints para:
 * - Vista general del sistema
 * - Alertas activas
 * - Métricas en tiempo real
 * - Estado de salud de los servicios
 * - Tendencias y estadísticas
 */
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Slf4j
public class DashboardController {
    
    private final RuleEngine ruleEngine;
    private final DashboardService dashboardService;
    
    /**
     * Obtiene la vista general del sistema
     */
    @GetMapping("/overview")
    public Mono<SystemOverview> getSystemOverview() {
        log.debug("Getting system overview");
        
        return Mono.zip(
            dashboardService.getSystemHealthSummary(),
            dashboardService.getActiveAlerts(),
            dashboardService.getRecentIncidents(),
            dashboardService.getPerformanceTrends()
        ).map(tuple -> SystemOverview.builder()
            .healthSummary(tuple.getT1())
            .activeAlerts(tuple.getT2())
            .recentIncidents(tuple.getT3())
            .performanceTrends(tuple.getT4())
            .timestamp(Instant.now())
            .build());
    }
    
    /**
     * Obtiene las alertas activas
     */
    @GetMapping("/alerts/active")
    public Mono<List<AlertEvent>> getActiveAlerts(
            @RequestParam(defaultValue = "50") int limit,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String source) {
        
        log.debug("Getting active alerts with limit: {}, severity: {}, source: {}", 
            limit, severity, source);
        
        return dashboardService.getActiveAlerts(limit, severity, source);
    }
    
    /**
     * Obtiene métricas en tiempo real para un sistema específico
     */
    @GetMapping("/metrics/realtime")
    public Mono<List<MetricData>> getRealtimeMetrics(
            @RequestParam String source,
            @RequestParam(defaultValue = "1h") String timeRange) {
        
        log.debug("Getting realtime metrics for source: {}, timeRange: {}", source, timeRange);
        
        return dashboardService.getRealtimeMetrics(source, timeRange);
    }
    
    /**
     * Obtiene el estado de salud de todos los sistemas
     */
    @GetMapping("/health")
    public Mono<Map<String, SystemHealth>> getSystemsHealth() {
        log.debug("Getting systems health status");
        
        return dashboardService.getSystemsHealth();
    }
    
    /**
     * Obtiene estadísticas del motor de reglas
     */
    @GetMapping("/stats/rules")
    public Mono<RuleEngineStats> getRuleEngineStats() {
        log.debug("Getting rule engine statistics");
        
        return Mono.fromCallable(() -> ruleEngine.getStats());
    }
    
    /**
     * Obtiene métricas de rendimiento del sistema
     */
    @GetMapping("/stats/performance")
    public Mono<PerformanceStats> getPerformanceStats() {
        log.debug("Getting performance statistics");
        
        return dashboardService.getPerformanceStats();
    }
    
    /**
     * Obtiene las tendencias históricas
     */
    @GetMapping("/trends")
    public Mono<List<TrendData>> getTrends(
            @RequestParam(defaultValue = "24h") String timeRange,
            @RequestParam(required = false) List<String> sources,
            @RequestParam(required = false) List<String> metrics) {
        
        log.debug("Getting trends for timeRange: {}, sources: {}, metrics: {}", 
            timeRange, sources, metrics);
        
        return dashboardService.getTrends(timeRange, sources, metrics);
    }
    
    /**
     * Vista general del sistema
     */
    @Data
    @Builder
    public static class SystemOverview {
        private HealthSummary healthSummary;
        private List<AlertEvent> activeAlerts;
        private List<IncidentSummary> recentIncidents;
        private Map<String, TrendData> performanceTrends;
        private Instant timestamp;
    }
    
    /**
     * Resumen de salud del sistema
     */
    @Data
    @Builder
    public static class HealthSummary {
        private int totalSystems;
        private int healthySystems;
        private int warningSystems;
        private int criticalSystems;
        private int unknownSystems;
        private double overallHealthPercentage;
    }
    
    /**
     * Resumen de incidente
     */
    @Data
    @Builder
    public static class IncidentSummary {
        private String id;
        private String title;
        private String severity;
        private String status;
        private Instant startTime;
        private Instant endTime;
        private String affectedSystems;
        private String rootCause;
    }
    
    /**
     * Datos de tendencia
     */
    @Data
    @Builder
    public static class TrendData {
        private String metricName;
        private String source;
        private List<DataPoint> dataPoints;
        private String unit;
        private Map<String, Object> metadata;
    }
    
    /**
     * Punto de datos para tendencias
     */
    @Data
    @Builder
    public static class DataPoint {
        private Instant timestamp;
        private double value;
        private Map<String, Object> metadata;
    }
    
    /**
     * Estado de salud del sistema
     */
    @Data
    @Builder
    public static class SystemHealth {
        private String status; // HEALTHY, WARNING, CRITICAL, UNKNOWN
        private String message;
        private Map<String, Object> details;
        private Instant lastChecked;
        private double responseTime;
        private List<String> tags;
    }
    
    /**
     * Estadísticas del motor de reglas
     */
    @Data
    @Builder
    public static class RuleEngineStats {
        private int totalRules;
        private int enabledRules;
        private int activeAlerts;
        private int totalAlertStates;
        private long totalEvaluations;
        private long totalTriggeredAlerts;
        private double averageEvaluationTime;
    }
    
    /**
     * Estadísticas de rendimiento
     */
    @Data
    @Builder
    public static class PerformanceStats {
        private double cpuUsage;
        private double memoryUsage;
        private int activeThreads;
        private long totalRequests;
        private double averageResponseTime;
        private int errorRate;
        private Map<String, Double> customMetrics;
    }
}