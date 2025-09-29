package com.monitoring.bot.alerting;

import lombok.Data;

/**
 * Configuración del objetivo de notificación para alertas.
 */
@Data
public class NotificationTarget {
    private String channel;
    private String webhook;
    private java.util.List<String> emails;
    private java.util.Map<String, Object> settings;
}