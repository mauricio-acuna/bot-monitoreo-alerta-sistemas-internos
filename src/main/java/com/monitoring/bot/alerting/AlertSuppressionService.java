package com.monitoring.bot.alerting;

import com.monitoring.bot.core.AlertEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Servicio para suprimir alertas duplicadas y reducir el spam.
 */
@Service
@Slf4j
public class AlertSuppressionService {
    
    private final ConcurrentMap<String, Long> suppressionCache = new ConcurrentHashMap<>();
    private static final long SUPPRESSION_WINDOW_MS = 5 * 60 * 1000; // 5 minutos
    
    public Flux<AlertEvent> suppressDuplicateAlerts(Flux<AlertEvent> alerts) {
        return alerts
            .filter(this::shouldAllowAlert)
            .doOnNext(this::recordAlert);
    }
    
    private boolean shouldAllowAlert(AlertEvent alert) {
        String alertKey = generateSuppressionKey(alert);
        Long lastSeen = suppressionCache.get(alertKey);
        
        if (lastSeen == null) {
            return true;
        }
        
        long timeSinceLastAlert = System.currentTimeMillis() - lastSeen;
        boolean shouldSuppress = timeSinceLastAlert < SUPPRESSION_WINDOW_MS;
        
        if (shouldSuppress) {
            log.debug("Suppressing duplicate alert: {}", alert.getId());
        }
        
        return !shouldSuppress;
    }
    
    private void recordAlert(AlertEvent alert) {
        String alertKey = generateSuppressionKey(alert);
        suppressionCache.put(alertKey, System.currentTimeMillis());
        
        // Limpiar entradas antiguas periódicamente
        cleanupOldEntries();
    }
    
    private String generateSuppressionKey(AlertEvent alert) {
        return String.format("%s_%s_%s", 
            alert.getRuleName(),
            alert.getSource(),
            alert.getSeverity().name());
    }
    
    private void cleanupOldEntries() {
        long cutoffTime = System.currentTimeMillis() - (SUPPRESSION_WINDOW_MS * 2);
        suppressionCache.entrySet().removeIf(entry -> entry.getValue() < cutoffTime);
    }
}