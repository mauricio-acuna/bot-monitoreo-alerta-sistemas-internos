package com.monitoring.bot.core;

import lombok.Builder;
import lombok.Data;

import java.time.Duration;
import java.time.Instant;

/**
 * Modelo que representa las métricas de salud del sistema de monitoreo.
 * 
 * Contiene estadísticas sobre el rendimiento, uptime, alertas generadas,
 * notificaciones enviadas y un puntaje general de salud del sistema.
 */
@Data
@Builder
public class SystemHealthMetrics {
    
    /**
     * Timestamp de cuando se generaron estas métricas
     */
    private final Instant timestamp;
    
    /**
     * Tiempo que el sistema ha estado funcionando
     */
    private final Duration uptime;
    
    /**
     * Puntaje de salud del sistema (0.0 a 1.0)
     * - 1.0 = Completamente saludable
     * - 0.8-0.99 = Saludable con advertencias menores
     * - 0.5-0.79 = Degradado
     * - 0.0-0.49 = Crítico
     */
    private final double healthScore;
    
    /**
     * Total de métricas recolectadas exitosamente
     */
    private final long metricsCollected;
    
    /**
     * Total de errores al recolectar métricas
     */
    private final long metricErrors;
    
    /**
     * Número de alertas críticas generadas
     */
    private final long criticalAlerts;
    
    /**
     * Número de alertas de advertencia generadas
     */
    private final long warningAlerts;
    
    /**
     * Número de alertas informativas generadas
     */
    private final long infoAlerts;
    
    /**
     * Número de notificaciones enviadas exitosamente
     */
    private final long successfulNotifications;
    
    /**
     * Número de notificaciones que fallaron al enviarse
     */
    private final long failedNotifications;
    
    /**
     * Calcula la tasa de éxito en la recolección de métricas
     */
    public double getMetricSuccessRate() {
        long total = metricsCollected + metricErrors;
        return total == 0 ? 0.0 : (double) metricsCollected / total;
    }
    
    /**
     * Calcula la tasa de éxito en las notificaciones
     */
    public double getNotificationSuccessRate() {
        long total = successfulNotifications + failedNotifications;
        return total == 0 ? 0.0 : (double) successfulNotifications / total;
    }
    
    /**
     * Obtiene el total de alertas generadas
     */
    public long getTotalAlerts() {
        return criticalAlerts + warningAlerts + infoAlerts;
    }
    
    /**
     * Determina el estado de salud basado en el puntaje
     */
    public HealthLevel getHealthLevel() {
        if (healthScore >= 0.9) {
            return HealthLevel.EXCELLENT;
        } else if (healthScore >= 0.8) {
            return HealthLevel.GOOD;
        } else if (healthScore >= 0.6) {
            return HealthLevel.WARNING;
        } else if (healthScore >= 0.4) {
            return HealthLevel.DEGRADED;
        } else {
            return HealthLevel.CRITICAL;
        }
    }
    
    /**
     * Genera un resumen textual del estado de salud
     */
    public String getHealthSummary() {
        StringBuilder summary = new StringBuilder();
        summary.append(String.format("System Health: %s (%.1f%%)", 
            getHealthLevel(), healthScore * 100));
        summary.append(String.format("\nUptime: %s", formatDuration(uptime)));
        summary.append(String.format("\nMetrics: %,d collected, %,d errors (%.1f%% success)", 
            metricsCollected, metricErrors, getMetricSuccessRate() * 100));
        summary.append(String.format("\nAlerts: %,d total (%,d critical, %,d warning, %,d info)", 
            getTotalAlerts(), criticalAlerts, warningAlerts, infoAlerts));
        summary.append(String.format("\nNotifications: %,d sent, %,d failed (%.1f%% success)", 
            successfulNotifications, failedNotifications, getNotificationSuccessRate() * 100));
        
        return summary.toString();
    }
    
    /**
     * Formatea una duración de manera legible
     */
    private String formatDuration(Duration duration) {
        long days = duration.toDays();
        long hours = duration.toHoursPart();
        long minutes = duration.toMinutesPart();
        
        if (days > 0) {
            return String.format("%dd %dh %dm", days, hours, minutes);
        } else if (hours > 0) {
            return String.format("%dh %dm", hours, minutes);
        } else {
            return String.format("%dm", minutes);
        }
    }
    
    /**
     * Enumeration para los niveles de salud del sistema
     */
    public enum HealthLevel {
        EXCELLENT("Excellent", "🟢"),
        GOOD("Good", "🟡"),
        WARNING("Warning", "🟠"),
        DEGRADED("Degraded", "🔴"),
        CRITICAL("Critical", "💀");
        
        private final String description;
        private final String emoji;
        
        HealthLevel(String description, String emoji) {
            this.description = description;
            this.emoji = emoji;
        }
        
        public String getDescription() { return description; }
        public String getEmoji() { return emoji; }
        
        @Override
        public String toString() {
            return emoji + " " + description;
        }
    }
}