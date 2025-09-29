package com.monitoring.bot.core;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

/**
 * Modelo que representa métricas derivadas calculadas a partir de múltiples fuentes.
 * 
 * Estas métricas proporcionan insights de alto nivel sobre el rendimiento
 * y eficiencia del sistema de monitoreo.
 */
@Data
@Builder
public class DerivedMetrics {
    
    /**
     * Timestamp de cuando se calcularon estas métricas
     */
    private final Instant timestamp;
    
    /**
     * Tasa de error en la recolección de métricas (0.0 a 1.0)
     */
    private final double metricErrorRate;
    
    /**
     * Tasa de error en las notificaciones (0.0 a 1.0)
     */
    private final double notificationErrorRate;
    
    /**
     * Porcentaje de alertas críticas del total de alertas
     */
    private final double criticalAlertPercentage;
    
    /**
     * Porcentaje de alertas de warning del total de alertas
     */
    private final double warningAlertPercentage;
    
    /**
     * Número de métricas recolectadas por minuto
     */
    private final double metricsPerMinute;
    
    /**
     * Número de alertas generadas por hora
     */
    private final double alertsPerHour;
    
    /**
     * Eficiencia general del sistema (0.0 a 1.0)
     */
    private final double systemEfficiency;
    
    /**
     * Calcula el porcentaje de alertas informativas
     */
    public double getInfoAlertPercentage() {
        return 100.0 - criticalAlertPercentage - warningAlertPercentage;
    }
    
    /**
     * Determina si el sistema tiene alta carga de trabajo
     */
    public boolean isHighWorkload() {
        return metricsPerMinute > 100.0 || alertsPerHour > 10.0;
    }
    
    /**
     * Determina si el sistema está funcionando de manera eficiente
     */
    public boolean isEfficient() {
        return systemEfficiency > 0.8 && 
               metricErrorRate < 0.05 && 
               notificationErrorRate < 0.1;
    }
    
    /**
     * Calcula un puntaje de calidad de alertas basado en la distribución
     */
    public double getAlertQualityScore() {
        // Penalize too many critical alerts or too few warnings
        if (criticalAlertPercentage > 50.0) {
            return 0.3; // Too many critical alerts might indicate poor thresholds
        }
        
        if (criticalAlertPercentage < 5.0 && warningAlertPercentage < 10.0) {
            return 0.6; // Might be missing important alerts
        }
        
        // Ideal distribution: some critical, moderate warnings, mostly info
        double ideal = Math.abs(criticalAlertPercentage - 10.0) + 
                      Math.abs(warningAlertPercentage - 30.0) + 
                      Math.abs(getInfoAlertPercentage() - 60.0);
        
        return Math.max(0.0, 1.0 - (ideal / 100.0));
    }
    
    /**
     * Genera un resumen textual de las métricas derivadas
     */
    public String getSummary() {
        StringBuilder summary = new StringBuilder();
        summary.append(String.format("System Efficiency: %.1f%%\n", systemEfficiency * 100));
        summary.append(String.format("Metric Error Rate: %.2f%%\n", metricErrorRate * 100));
        summary.append(String.format("Notification Error Rate: %.2f%%\n", notificationErrorRate * 100));
        summary.append(String.format("Throughput: %.1f metrics/min, %.1f alerts/hour\n", 
            metricsPerMinute, alertsPerHour));
        summary.append(String.format("Alert Distribution: %.1f%% critical, %.1f%% warning, %.1f%% info\n",
            criticalAlertPercentage, warningAlertPercentage, getInfoAlertPercentage()));
        summary.append(String.format("Alert Quality Score: %.1f%%", getAlertQualityScore() * 100));
        
        return summary.toString();
    }
    
    /**
     * Identifica áreas que necesitan atención basadas en las métricas
     */
    public java.util.List<String> getRecommendations() {
        java.util.List<String> recommendations = new java.util.ArrayList<>();
        
        if (metricErrorRate > 0.1) {
            recommendations.add("High metric collection error rate - check collector configurations");
        }
        
        if (notificationErrorRate > 0.2) {
            recommendations.add("High notification failure rate - verify notification channels");
        }
        
        if (criticalAlertPercentage > 40.0) {
            recommendations.add("Too many critical alerts - consider adjusting alert thresholds");
        }
        
        if (alertsPerHour > 50.0) {
            recommendations.add("High alert volume - consider implementing alert suppression rules");
        }
        
        if (systemEfficiency < 0.6) {
            recommendations.add("Low system efficiency - review system configuration and resource allocation");
        }
        
        if (metricsPerMinute < 1.0) {
            recommendations.add("Low metric collection rate - verify data sources are active");
        }
        
        if (getAlertQualityScore() < 0.5) {
            recommendations.add("Poor alert quality distribution - review alert rule configurations");
        }
        
        if (recommendations.isEmpty()) {
            recommendations.add("System is performing well - no immediate actions required");
        }
        
        return recommendations;
    }
    
    /**
     * Calcula un puntaje general de salud del sistema basado en todas las métricas
     */
    public double getOverallHealthScore() {
        double efficiencyWeight = 0.3;
        double errorRateWeight = 0.3;
        double throughputWeight = 0.2;
        double alertQualityWeight = 0.2;
        
        double errorRateScore = 1.0 - ((metricErrorRate + notificationErrorRate) / 2.0);
        double throughputScore = Math.min(1.0, (metricsPerMinute + alertsPerHour) / 100.0);
        double alertQualityScore = getAlertQualityScore();
        
        return (systemEfficiency * efficiencyWeight) +
               (errorRateScore * errorRateWeight) +
               (throughputScore * throughputWeight) +
               (alertQualityScore * alertQualityWeight);
    }
}