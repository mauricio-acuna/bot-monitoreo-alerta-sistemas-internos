package com.monitoring.core.collector;

import com.monitoring.core.model.Metric;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import javax.annotation.PostConstruct;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Clase base abstracta para todos los collectors del sistema.
 * Proporciona funcionalidad común para recolección de métricas.
 */
@Slf4j
public abstract class BaseCollector {
    
    @Autowired
    protected MetricRepository metricRepository;
    
    protected final Map<String, Object> collectorState = new ConcurrentHashMap<>();
    
    /**
     * Nombre único del collector
     */
    public abstract String getCollectorName();
    
    /**
     * Intervalo de recolección
     */
    public abstract Duration getCollectionInterval();
    
    /**
     * Lógica principal de recolección de métricas
     */
    protected abstract Flux<Metric> collectMetrics();
    
    /**
     * Inicialización del collector
     */
    @PostConstruct
    public void initialize() {
        log.info("Iniciando collector: {}", getCollectorName());
        startCollection();
    }
    
    /**
     * Inicia la recolección periódica de métricas
     */
    protected void startCollection() {
        Flux.interval(getCollectionInterval())
            .flatMap(tick -> collectMetrics())
            .doOnNext(metric -> log.debug("Métrica recolectada: {}", metric))
            .flatMap(this::saveMetric)
            .doOnError(error -> log.error("Error en collector {}: {}", 
                getCollectorName(), error.getMessage(), error))
            .retry()
            .subscribe();
    }
    
    /**
     * Guarda una métrica en el repositorio
     */
    protected Mono<Metric> saveMetric(Metric metric) {
        return metricRepository.save(metric)
            .doOnSuccess(saved -> log.debug("Métrica guardada: {}", saved.getName()));
    }
    
    /**
     * Crea una métrica básica con información común
     */
    protected Metric createMetric(String name, Object value, Map<String, String> tags) {
        return Metric.builder()
            .name(name)
            .value(value)
            .timestamp(Instant.now())
            .source(getCollectorName())
            .tags(tags != null ? tags : Map.of())
            .build();
    }
    
    /**
     * Obtiene el estado actual del collector
     */
    public Map<String, Object> getCollectorState() {
        return Map.copyOf(collectorState);
    }
    
    /**
     * Verifica si el collector está saludable
     */
    public boolean isHealthy() {
        return true; // Implementación base, puede ser sobrescrita
    }
}