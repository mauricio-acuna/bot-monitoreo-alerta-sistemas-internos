package com.monitoring.bot.notification;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.Map;

/**
 * Resultado del envío de una notificación.
 */
@Data
@Builder
public class NotificationResult {
    
    private boolean success;
    private String messageId;
    private String errorMessage;
    private Instant sentAt;
    private long responseTimeMs;
    private String channelType;
    private String destination;
    private Map<String, Object> metadata;
    
    public static NotificationResult success(String channelType, String destination, String messageId) {
        return NotificationResult.builder()
            .success(true)
            .channelType(channelType)
            .destination(destination)
            .messageId(messageId)
            .sentAt(Instant.now())
            .build();
    }
    
    public static NotificationResult failure(String channelType, String destination, String errorMessage) {
        return NotificationResult.builder()
            .success(false)
            .channelType(channelType)
            .destination(destination)
            .errorMessage(errorMessage)
            .sentAt(Instant.now())
            .build();
    }
}