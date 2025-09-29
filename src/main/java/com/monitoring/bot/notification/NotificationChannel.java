package com.monitoring.bot.notification;

import com.monitoring.bot.core.AlertEvent;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Interfaz base para todos los canales de notificación.
 * 
 * Define el contrato para envío de alertas a través de diferentes canales:
 * - Slack
 * - Microsoft Teams  
 * - Email
 * - Webhook
 * - SMS
 * - Push notifications
 */
public interface NotificationChannel {
    
    /**
     * Obtiene el tipo de canal de notificación
     * 
     * @return tipo de canal (slack, teams, email, webhook, sms)
     */
    String getChannelType();
    
    /**
     * Envía una notificación de alerta a través de este canal
     * 
     * @param alert evento de alerta a notificar
     * @param config configuración específica del canal
     * @return Mono que completa cuando la notificación se envía
     */
    Mono<NotificationResult> sendAlert(AlertEvent alert, NotificationChannelConfig config);
    
    /**
     * Valida si la configuración es válida para este canal
     * 
     * @param config configuración a validar
     * @return true si la configuración es válida
     */
    boolean validateConfig(NotificationChannelConfig config);
    
    /**
     * Indica si este canal está habilitado
     * 
     * @return true si está habilitado
     */
    default boolean isEnabled() {
        return true;
    }
    
    /**
     * Obtiene las configuraciones por defecto para este canal
     * 
     * @return configuraciones por defecto
     */
    default Map<String, Object> getDefaultSettings() {
        return Map.of();
    }
    
    /**
     * Indica si este canal soporta reintentos automáticos
     * 
     * @return true si soporta reintentos
     */
    default boolean supportsRetry() {
        return true;
    }
    
    /**
     * Obtiene el número máximo de reintentos para este canal
     * 
     * @return número máximo de reintentos
     */
    default int getMaxRetries() {
        return 3;
    }
}