package com.monitoring.bot.alerting;

import com.monitoring.bot.core.AlertEvent;
import com.monitoring.bot.core.MetricData;
import lombok.Builder;
import lombok.Data;
import lombok.NonNull;

import java.time.Duration;
import java.util.List;

/**
 * Define una regla de alerta que evalúa métricas y genera eventos de alerta.
 * 
 * Las reglas soportan diferentes tipos de condiciones:
 * - Threshold-based (valor > umbral)
 * - Pattern matching (logs)
 * - Anomaly detection (ML)
 * - Composite conditions (múltiples métricas)
 */
@Data
@Builder
public class AlertRule {
    
    @NonNull
    private final String name;
    
    @NonNull
    private final String description;
    
    @NonNull
    private final AlertEvent.Severity severity;
    
    @NonNull
    private final RuleCondition condition;
    
    private final Duration evaluationWindow;
    
    private final Duration silencePeriod;
    
    private final List<String> tags;
    
    private final NotificationTarget target;
    
    private final Boolean enabled;
    
    /**
     * Evalúa si la regla coincide con los datos de métrica proporcionados
     */
    public boolean matches(List<MetricData> dataPoints) {
        if (!isEnabled()) {
            return false;
        }
        
        if (dataPoints == null || dataPoints.isEmpty()) {
            return false;
        }
        
        return condition.evaluate(dataPoints);
    }
    
    /**
     * Crea un evento de alerta basado en esta regla
     */
    public AlertEvent createAlertEvent(List<MetricData> triggerData) {
        MetricData primaryMetric = triggerData.get(0);
        
        return AlertEvent.builder()
            .id(generateAlertId(primaryMetric))
            .ruleName(this.name)
            .source(primaryMetric.getSource())
            .severity(this.severity)
            .message(generateAlertMessage(triggerData))
            .triggeredAt(primaryMetric.getTimestamp())
            .description(this.description)
            .triggerMetric(primaryMetric)
            .evaluationWindow(this.evaluationWindow)
            .tags(this.tags)
            .build();
    }
    
    private String generateAlertId(MetricData metric) {
        return String.format("%s_%s_%d", 
            this.name.replaceAll("\\s+", "_").toLowerCase(),
            metric.getSource().replaceAll("[^a-zA-Z0-9]", "_"),
            metric.getTimestamp().toEpochMilli());
    }
    
    private String generateAlertMessage(List<MetricData> data) {
        MetricData primaryMetric = data.get(0);
        
        return String.format("Alerta: %s en %s. Valor actual: %s", 
            this.name,
            primaryMetric.getSource(),
            primaryMetric.getValue());
    }
    
    public boolean isEnabled() {
        return enabled == null || enabled;
    }
    
    // Factory methods para reglas comunes
    public static AlertRule httpResponseTimeHigh() {
        return AlertRule.builder()
            .name("HTTP Response Time High")
            .description("El tiempo de respuesta HTTP excede el umbral aceptable")
            .severity(AlertEvent.Severity.WARNING)
            .condition(RuleCondition.builder()
                .metric("http_response_time_ms")
                .operator(RuleCondition.Operator.GREATER_THAN)
                .threshold(3000.0) // 3 seconds
                .evaluationWindow(Duration.ofMinutes(5))
                .minimumOccurrences(3)
                .build())
            .evaluationWindow(Duration.ofMinutes(5))
            .silencePeriod(Duration.ofMinutes(15))
            .enabled(true)
            .build();
    }
    
    public static AlertRule serviceDown() {
        return AlertRule.builder()
            .name("Service Down")
            .description("El servicio no está respondiendo o devuelve errores")
            .severity(AlertEvent.Severity.CRITICAL)
            .condition(RuleCondition.builder()
                .metric("http_health_check")
                .operator(RuleCondition.Operator.EQUALS)
                .threshold(0.0) // 0 = down, 1 = up
                .evaluationWindow(Duration.ofMinutes(1))
                .minimumOccurrences(1)
                .build())
            .evaluationWindow(Duration.ofMinutes(1))
            .silencePeriod(Duration.ofMinutes(5))
            .enabled(true)
            .build();
    }
    
    public static AlertRule databaseConnectionFailure() {
        return AlertRule.builder()
            .name("Database Connection Failure")
            .description("Fallo en la conexión a la base de datos")
            .severity(AlertEvent.Severity.CRITICAL)
            .condition(RuleCondition.builder()
                .metric("db_connection_status")
                .operator(RuleCondition.Operator.EQUALS)
                .value("FAILED")
                .evaluationWindow(Duration.ofMinutes(1))
                .minimumOccurrences(1)
                .build())
            .evaluationWindow(Duration.ofMinutes(1))
            .silencePeriod(Duration.ofMinutes(10))
            .enabled(true)
            .build();
    }
    
    public static AlertRule highErrorRate() {
        return AlertRule.builder()
            .name("High Error Rate")
            .description("Tasa de errores elevada detectada")
            .severity(AlertEvent.Severity.ERROR)
            .condition(RuleCondition.builder()
                .metric("error_rate_percent")
                .operator(RuleCondition.Operator.GREATER_THAN)
                .threshold(5.0) // 5% error rate
                .evaluationWindow(Duration.ofMinutes(10))
                .minimumOccurrences(2)
                .build())
            .evaluationWindow(Duration.ofMinutes(10))
            .silencePeriod(Duration.ofMinutes(30))
            .enabled(true)
            .build();
    }
}