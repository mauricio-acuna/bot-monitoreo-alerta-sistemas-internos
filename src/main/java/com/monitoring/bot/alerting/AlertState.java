package com.monitoring.bot.alerting;

import lombok.Builder;
import lombok.Data;

/**
 * Representa el estado de una alerta para el seguimiento y supresión.
 */
@Data
@Builder
public class AlertState {
    private String alertKey;
    private com.monitoring.bot.core.AlertEvent lastAlert;
    private java.time.Instant lastTriggeredAt;
    private boolean isActive;
    
    public boolean isWithinSilencePeriod(java.time.Duration silencePeriod) {
        if (lastTriggeredAt == null || silencePeriod == null) {
            return false;
        }
        
        java.time.Instant silenceEnd = lastTriggeredAt.plus(silencePeriod);
        return java.time.Instant.now().isBefore(silenceEnd);
    }
}