package com.monitoring.bot.collectors;

import com.monitoring.bot.core.MetricData;
import reactor.core.publisher.Mono;

import java.time.Duration;

/**
 * Interfaz base para todos los collectors de datos del sistema de monitoreo.
 * 
 * Define el contrato para la recolección de métricas de diferentes fuentes:
 * - HTTP endpoints
 * - Bases de datos 
 * - Aplicaciones JVM (JMX)
 * - Logs
 * - SNMP devices
 * - Custom integrations
 */
public interface DataCollector {
    
    /**
     * Obtiene el tipo de collector para identificación
     * 
     * @return tipo de collector (http, database, jmx, log, snmp, etc.)
     */
    String getCollectorType();
    
    /**
     * Recolecta métricas basado en la configuración proporcionada
     * 
     * @param config configuración específica del collector
     * @return Mono que emite los datos de métrica recolectados
     */
    Mono<MetricData> collectMetrics(CollectorConfig config);
    
    /**
     * Obtiene el intervalo por defecto para este tipo de collector
     * 
     * @return duración del intervalo por defecto
     */
    Duration getDefaultInterval();
    
    /**
     * Indica si este collector soporta monitoreo en tiempo real
     * 
     * @return true si soporta tiempo real, false si es batch/polling
     */
    boolean supportsRealTime();
    
    /**
     * Valida si la configuración es válida para este collector
     * 
     * @param config configuración a validar
     * @return true si la configuración es válida
     */
    default boolean validateConfig(CollectorConfig config) {
        return config != null && 
               config.getName() != null && 
               !config.getName().trim().isEmpty() &&
               getCollectorType().equals(config.getType());
    }
    
    /**
     * Obtiene el timeout por defecto para las operaciones de este collector
     * 
     * @return duración del timeout por defecto
     */
    default Duration getDefaultTimeout() {
        return Duration.ofSeconds(30);
    }
    
    /**
     * Indica si este collector está habilitado
     * 
     * @return true si está habilitado
     */
    default boolean isEnabled() {
        return true;
    }
}