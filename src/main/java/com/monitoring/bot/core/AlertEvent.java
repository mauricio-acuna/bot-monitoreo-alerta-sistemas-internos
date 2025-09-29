package com.monitoring.bot.core;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;
import lombok.NonNull;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Representa un evento de alerta generado por el sistema de monitoreo.
 * 
 * Contiene toda la información necesaria para el procesamiento, 
 * correlación y notificación de alertas.
 */
@Data
@Builder
public class AlertEvent {
    
    @NonNull
    private final String id;
    
    @NonNull
    private final String ruleName;
    
    @NonNull
    private final String source;
    
    @NonNull
    private final Severity severity;
    
    @NonNull
    private final String message;
    
    @NonNull
    private final Instant triggeredAt;
    
    private final String description;
    
    private final Map<String, Object> context;
    
    private final List<String> tags;
    
    private final MetricData triggerMetric;
    
    private final AlertStatus status;
    
    private final Instant resolvedAt;
    
    private final Instant acknowledgedAt;
    
    private final String acknowledgedBy;
    
    private final Duration evaluationWindow;
    
    private final String correlationId;
    
    @JsonCreator
    public AlertEvent(
            @JsonProperty("id") String id,
            @JsonProperty("ruleName") String ruleName,
            @JsonProperty("source") String source,
            @JsonProperty("severity") Severity severity,
            @JsonProperty("message") String message,
            @JsonProperty("triggeredAt") Instant triggeredAt,
            @JsonProperty("description") String description,
            @JsonProperty("context") Map<String, Object> context,
            @JsonProperty("tags") List<String> tags,
            @JsonProperty("triggerMetric") MetricData triggerMetric,
            @JsonProperty("status") AlertStatus status,
            @JsonProperty("resolvedAt") Instant resolvedAt,
            @JsonProperty("acknowledgedAt") Instant acknowledgedAt,
            @JsonProperty("acknowledgedBy") String acknowledgedBy,
            @JsonProperty("evaluationWindow") Duration evaluationWindow,
            @JsonProperty("correlationId") String correlationId) {
        
        this.id = id;
        this.ruleName = ruleName;
        this.source = source;
        this.severity = severity;
        this.message = message;
        this.triggeredAt = triggeredAt;
        this.description = description;
        this.context = context;
        this.tags = tags;
        this.triggerMetric = triggerMetric;
        this.status = status != null ? status : AlertStatus.ACTIVE;
        this.resolvedAt = resolvedAt;
        this.acknowledgedAt = acknowledgedAt;
        this.acknowledgedBy = acknowledgedBy;
        this.evaluationWindow = evaluationWindow;
        this.correlationId = correlationId;
    }
    
    /**
     * Determina si la alerta debe ser disparada
     */
    public boolean shouldTrigger() {
        return status == AlertStatus.ACTIVE && 
               severity != null && 
               triggeredAt != null;
    }
    
    /**
     * Verifica si la alerta está activa
     */
    public boolean isActive() {
        return status == AlertStatus.ACTIVE;
    }
    
    /**
     * Verifica si la alerta está resuelta
     */
    public boolean isResolved() {
        return status == AlertStatus.RESOLVED && resolvedAt != null;
    }
    
    /**
     * Verifica si la alerta está reconocida
     */
    public boolean isAcknowledged() {
        return acknowledgedAt != null;
    }
    
    /**
     * Crea una copia de la alerta marcada como resuelta
     */
    public AlertEvent resolve() {
        return AlertEvent.builder()
                .id(this.id)
                .ruleName(this.ruleName)
                .source(this.source)
                .severity(this.severity)
                .message(this.message)
                .triggeredAt(this.triggeredAt)
                .description(this.description)
                .context(this.context)
                .tags(this.tags)
                .triggerMetric(this.triggerMetric)
                .status(AlertStatus.RESOLVED)
                .resolvedAt(Instant.now())
                .acknowledgedAt(this.acknowledgedAt)
                .acknowledgedBy(this.acknowledgedBy)
                .evaluationWindow(this.evaluationWindow)
                .correlationId(this.correlationId)
                .build();
    }
    
    /**
     * Crea una copia de la alerta marcada como reconocida
     */
    public AlertEvent acknowledge(String acknowledgedBy) {
        return AlertEvent.builder()
                .id(this.id)
                .ruleName(this.ruleName)
                .source(this.source)
                .severity(this.severity)
                .message(this.message)
                .triggeredAt(this.triggeredAt)
                .description(this.description)
                .context(this.context)
                .tags(this.tags)
                .triggerMetric(this.triggerMetric)
                .status(this.status)
                .resolvedAt(this.resolvedAt)
                .acknowledgedAt(Instant.now())
                .acknowledgedBy(acknowledgedBy)
                .evaluationWindow(this.evaluationWindow)
                .correlationId(this.correlationId)
                .build();
    }
    
    /**
     * Niveles de severidad de alertas
     */
    public enum Severity {
        INFO(0),
        WARNING(1), 
        ERROR(2),
        CRITICAL(3);
        
        private final int level;
        
        Severity(int level) {
            this.level = level;
        }
        
        public int getLevel() {
            return level;
        }
        
        public boolean isHigherThan(Severity other) {
            return this.level > other.level;
        }
    }
    
    /**
     * Estados de una alerta
     */
    public enum AlertStatus {
        ACTIVE,      // Alerta activa
        RESOLVED,    // Alerta resuelta automáticamente
        ACKNOWLEDGED, // Alerta reconocida por un usuario
        SUPPRESSED   // Alerta suprimida por reglas
    }
}