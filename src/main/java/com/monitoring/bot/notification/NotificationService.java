package com.monitoring.bot.notification;

import com.monitoring.bot.core.AlertEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Servicio principal para el envío de notificaciones multi-canal.
 * 
 * Características:
 * - Envío paralelo a múltiples canales
 * - Reintentos automáticos
 * - Rate limiting
 * - Filtrado por severidad y fuente
 * - Escalamiento de alertas
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {
    
    private final List<NotificationChannel> channels;
    private final NotificationConfiguration config;
    private final Map<String, Long> rateLimitCache = new ConcurrentHashMap<>();
    
    /**
     * Envía una alerta a todos los canales configurados
     */
    public Flux<NotificationResult> sendAlert(AlertEvent alert) {
        log.debug("Processing alert notification: {}", alert.getId());
        
        return Flux.fromIterable(config.getChannels())
            .filter(channelConfig -> shouldSendToChannel(alert, channelConfig))
            .flatMap(channelConfig -> sendToChannel(alert, channelConfig))
            .doOnNext(result -> logNotificationResult(result, alert))
            .doOnComplete(() -> log.debug("Completed notification processing for alert: {}", alert.getId()));
    }
    
    /**
     * Envía notificación a un canal específico con reintentos
     */
    private Mono<NotificationResult> sendToChannel(AlertEvent alert, NotificationChannelConfig channelConfig) {
        NotificationChannel channel = findChannelByType(channelConfig.getType());
        
        if (channel == null) {
            log.warn("No channel implementation found for type: {}", channelConfig.getType());
            return Mono.just(NotificationResult.failure(
                channelConfig.getType(), "unknown", "Channel implementation not found"));
        }
        
        if (!isRateLimitAllowed(channelConfig)) {
            log.debug("Rate limit exceeded for channel: {}", channelConfig.getName());
            return Mono.just(NotificationResult.failure(
                channelConfig.getType(), "rate-limited", "Rate limit exceeded"));
        }
        
        return channel.sendAlert(alert, channelConfig)
            .retryWhen(Retry.backoff(
                channel.getMaxRetries(), 
                Duration.ofSeconds(config.getRetryDelaySeconds())
            ).filter(throwable -> channel.supportsRetry()))
            .doOnSuccess(result -> updateRateLimit(channelConfig))
            .onErrorResume(error -> {
                log.error("Failed to send notification to channel {}: {}", 
                    channelConfig.getName(), error.getMessage());
                return Mono.just(NotificationResult.failure(
                    channelConfig.getType(), channelConfig.getName(), error.getMessage()));
            });
    }
    
    /**
     * Verifica si la alerta debe enviarse a un canal específico
     */
    private boolean shouldSendToChannel(AlertEvent alert, NotificationChannelConfig channelConfig) {
        if (!channelConfig.getEnabled()) {
            return false;
        }
        
        // Filter by severity
        if (channelConfig.getSeverityFilter() != null && 
            !channelConfig.getSeverityFilter().isEmpty()) {
            
            boolean severityMatch = channelConfig.getSeverityFilter().stream()
                .anyMatch(severity -> severity.equalsIgnoreCase(alert.getSeverity().name()));
                
            if (!severityMatch) {
                log.debug("Alert severity {} not in filter for channel {}", 
                    alert.getSeverity(), channelConfig.getName());
                return false;
            }
        }
        
        // Filter by source
        if (channelConfig.getSourceFilter() != null && 
            !channelConfig.getSourceFilter().isEmpty()) {
            
            boolean sourceMatch = channelConfig.getSourceFilter().stream()
                .anyMatch(source -> alert.getSource().contains(source));
                
            if (!sourceMatch) {
                log.debug("Alert source {} not in filter for channel {}", 
                    alert.getSource(), channelConfig.getName());
                return false;
            }
        }
        
        return true;
    }
    
    /**
     * Encuentra el canal por tipo
     */
    private NotificationChannel findChannelByType(String type) {
        return channels.stream()
            .filter(channel -> channel.getChannelType().equals(type))
            .findFirst()
            .orElse(null);
    }
    
    /**
     * Verifica si el rate limit permite el envío
     */
    private boolean isRateLimitAllowed(NotificationChannelConfig channelConfig) {
        String key = channelConfig.getType() + ":" + channelConfig.getName();
        long now = System.currentTimeMillis();
        long windowStart = now - (60 * 1000); // 1 minute window
        
        Long lastSent = rateLimitCache.get(key);
        if (lastSent == null || lastSent < windowStart) {
            return true;
        }
        
        // Simple rate limiting - in production use a more sophisticated algorithm
        return (now - lastSent) > (60 * 1000 / config.getRateLimitPerMinute());
    }
    
    /**
     * Actualiza el rate limit para el canal
     */
    private void updateRateLimit(NotificationChannelConfig channelConfig) {
        String key = channelConfig.getType() + ":" + channelConfig.getName();
        rateLimitCache.put(key, System.currentTimeMillis());
        
        // Clean old entries
        cleanupRateLimitCache();
    }
    
    /**
     * Limpia entradas antiguas del cache de rate limit
     */
    private void cleanupRateLimitCache() {
        long cutoff = System.currentTimeMillis() - (10 * 60 * 1000); // 10 minutes
        rateLimitCache.entrySet().removeIf(entry -> entry.getValue() < cutoff);
    }
    
    /**
     * Registra el resultado de la notificación
     */
    private void logNotificationResult(NotificationResult result, AlertEvent alert) {
        if (result.isSuccess()) {
            log.info("Successfully sent {} notification for alert {} to {} in {}ms", 
                result.getChannelType(), alert.getId(), result.getDestination(), 
                result.getResponseTimeMs());
        } else {
            log.warn("Failed to send {} notification for alert {} to {}: {}", 
                result.getChannelType(), alert.getId(), result.getDestination(), 
                result.getErrorMessage());
        }
    }
    
    /**
     * Obtiene estadísticas de notificaciones
     */
    public NotificationStats getStats() {
        return NotificationStats.builder()
            .totalChannels(channels.size())
            .enabledChannels((int) config.getChannels().stream()
                .filter(NotificationChannelConfig::getEnabled)
                .count())
            .rateLimitCacheSize(rateLimitCache.size())
            .build();
    }
    
    @lombok.Data
    @lombok.Builder
    public static class NotificationStats {
        private int totalChannels;
        private int enabledChannels;
        private int rateLimitCacheSize;
    }
    
    // Configuration class
    @lombok.Data
    @org.springframework.boot.context.properties.ConfigurationProperties(prefix = "monitoring.notifications")
    @org.springframework.stereotype.Component
    public static class NotificationConfiguration {
        private boolean enabled = true;
        private int maxRetries = 3;
        private int retryDelaySeconds = 30;
        private int batchSize = 10;
        private int rateLimitPerMinute = 60;
        private List<NotificationChannelConfig> channels = List.of();
    }
}