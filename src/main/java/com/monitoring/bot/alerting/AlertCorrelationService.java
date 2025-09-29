package com.monitoring.bot.alerting;

import com.monitoring.bot.core.AlertEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

/**
 * Servicio para correlacionar alertas relacionadas y reducir el ruido.
 */
@Service
@Slf4j
public class AlertCorrelationService {
    
    public Flux<AlertEvent> correlateAlerts(Flux<AlertEvent> alerts) {
        return alerts
            .doOnNext(alert -> log.debug("Processing alert for correlation: {}", alert.getId()))
            .map(this::addCorrelationId);
    }
    
    private AlertEvent addCorrelationId(AlertEvent alert) {
        // Lógica de correlación simplificada - implementar correlación real más adelante
        String correlationId = generateCorrelationId(alert);
        
        return AlertEvent.builder()
            .id(alert.getId())
            .ruleName(alert.getRuleName())
            .source(alert.getSource())
            .severity(alert.getSeverity())
            .message(alert.getMessage())
            .triggeredAt(alert.getTriggeredAt())
            .description(alert.getDescription())
            .context(alert.getContext())
            .tags(alert.getTags())
            .triggerMetric(alert.getTriggerMetric())
            .status(alert.getStatus())
            .resolvedAt(alert.getResolvedAt())
            .acknowledgedAt(alert.getAcknowledgedAt())
            .acknowledgedBy(alert.getAcknowledgedBy())
            .evaluationWindow(alert.getEvaluationWindow())
            .correlationId(correlationId)
            .build();
    }
    
    private String generateCorrelationId(AlertEvent alert) {
        return String.format("corr_%s_%s", 
            alert.getSource().replaceAll("[^a-zA-Z0-9]", "_"),
            alert.getSeverity().name());
    }
}