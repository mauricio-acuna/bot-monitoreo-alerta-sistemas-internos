package com.monitoring.bot.alerting;

import com.monitoring.bot.core.AlertEvent;
import com.monitoring.bot.core.MetricData;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Motor de procesamiento de reglas que evalúa métricas contra reglas de alerta
 * y genera eventos de alerta cuando se cumplen las condiciones.
 * 
 * Características:
 * - Evaluación reactiva de reglas
 * - Correlación de alertas relacionadas
 * - Supresión de alertas duplicadas
 * - Ventanas de evaluación deslizantes
 * - Procesamiento paralelo de reglas
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RuleEngine {
    
    private final List<AlertRule> alertRules;
    private final AlertCorrelationService correlationService;
    private final AlertSuppressionService suppressionService;
    
    // Cache de estados de alerta para supresión
    private final ConcurrentMap<String, AlertState> alertStates = new ConcurrentHashMap<>();
    
    /**
     * Procesa un flujo de métricas y genera eventos de alerta
     */
    public Flux<AlertEvent> processMetrics(Flux<MetricData> metrics) {
        return metrics
            .groupBy(MetricData::getSource)
            .flatMap(groupedMetrics -> 
                groupedMetrics
                    .window(Duration.ofMinutes(1))
                    .flatMap(this::evaluateRulesForWindow)
            )
            .transform(correlationService::correlateAlerts)
            .transform(suppressionService::suppressDuplicateAlerts)
            .filter(AlertEvent::shouldTrigger)
            .doOnNext(this::updateAlertState);
    }
    
    /**
     * Evalúa todas las reglas contra una ventana de datos de métricas
     */
    private Flux<AlertEvent> evaluateRulesForWindow(Flux<MetricData> windowData) {
        return windowData
            .collectList()
            .flatMapMany(dataPoints -> {
                if (dataPoints.isEmpty()) {
                    return Flux.empty();
                }
                
                log.debug("Evaluating {} rules against {} data points", 
                    alertRules.size(), dataPoints.size());
                
                return Flux.fromIterable(alertRules)
                    .parallel()
                    .filter(AlertRule::isEnabled)
                    .flatMap(rule -> evaluateRule(rule, dataPoints))
                    .sequential();
            });
    }
    
    /**
     * Evalúa una regla específica contra los datos
     */
    private Mono<AlertEvent> evaluateRule(AlertRule rule, List<MetricData> dataPoints) {
        try {
            if (rule.matches(dataPoints)) {
                AlertEvent alertEvent = rule.createAlertEvent(dataPoints);
                
                // Verificar si debemos suprimir esta alerta por período de silencio
                if (shouldSuppressAlert(alertEvent, rule)) {
                    log.debug("Alert suppressed due to silence period: {}", alertEvent.getId());
                    return Mono.empty();
                }
                
                log.info("Alert triggered: {} for source: {}", 
                    rule.getName(), alertEvent.getSource());
                
                return Mono.just(alertEvent);
            }
            
            // Verificar si hay una alerta activa que debe resolverse
            return checkForResolution(rule, dataPoints);
            
        } catch (Exception e) {
            log.error("Error evaluating rule {}: {}", rule.getName(), e.getMessage(), e);
            return Mono.empty();
        }
    }
    
    /**
     * Verifica si una alerta activa debe resolverse
     */
    private Mono<AlertEvent> checkForResolution(AlertRule rule, List<MetricData> dataPoints) {
        if (dataPoints.isEmpty()) {
            return Mono.empty();
        }
        
        String source = dataPoints.get(0).getSource();
        String alertKey = generateAlertKey(rule.getName(), source);
        
        AlertState state = alertStates.get(alertKey);
        if (state != null && state.isActive()) {
            // La condición ya no se cumple, resolver la alerta
            AlertEvent resolvedAlert = state.getLastAlert().resolve();
            
            log.info("Alert resolved: {} for source: {}", rule.getName(), source);
            return Mono.just(resolvedAlert);
        }
        
        return Mono.empty();
    }
    
    /**
     * Verifica si una alerta debe suprimirse por período de silencio
     */
    private boolean shouldSuppressAlert(AlertEvent alert, AlertRule rule) {
        if (rule.getSilencePeriod() == null) {
            return false;
        }
        
        String alertKey = generateAlertKey(alert.getRuleName(), alert.getSource());
        AlertState state = alertStates.get(alertKey);
        
        if (state == null) {
            return false;
        }
        
        return state.isWithinSilencePeriod(rule.getSilencePeriod());
    }
    
    /**
     * Actualiza el estado de la alerta
     */
    private void updateAlertState(AlertEvent alert) {
        String alertKey = generateAlertKey(alert.getRuleName(), alert.getSource());
        
        AlertState newState = AlertState.builder()
            .alertKey(alertKey)
            .lastAlert(alert)
            .lastTriggeredAt(alert.getTriggeredAt())
            .isActive(alert.isActive())
            .build();
            
        alertStates.put(alertKey, newState);
        
        // Limpiar estados antiguos (older than 24 hours)
        cleanupOldAlertStates();
    }
    
    /**
     * Limpia estados de alerta antiguos para evitar memory leaks
     */
    private void cleanupOldAlertStates() {
        long cutoffTime = System.currentTimeMillis() - Duration.ofHours(24).toMillis();
        
        alertStates.entrySet().removeIf(entry -> {
            AlertState state = entry.getValue();
            return state.getLastTriggeredAt().toEpochMilli() < cutoffTime;
        });
    }
    
    /**
     * Genera una clave única para identificar alertas
     */
    private String generateAlertKey(String ruleName, String source) {
        return String.format("%s_%s", 
            ruleName.replaceAll("\\s+", "_").toLowerCase(),
            source.replaceAll("[^a-zA-Z0-9]", "_"));
    }
    
    /**
     * Obtiene el estado actual de las alertas
     */
    public List<AlertState> getActiveAlertStates() {
        return alertStates.values().stream()
            .filter(AlertState::isActive)
            .toList();
    }
    
    /**
     * Obtiene estadísticas del motor de reglas
     */
    public RuleEngineStats getStats() {
        long activeAlerts = alertStates.values().stream()
            .filter(AlertState::isActive)
            .count();
            
        return RuleEngineStats.builder()
            .totalRules(alertRules.size())
            .enabledRules(alertRules.stream().mapToInt(rule -> rule.isEnabled() ? 1 : 0).sum())
            .activeAlerts((int) activeAlerts)
            .totalAlertStates(alertStates.size())
            .build();
    }
}