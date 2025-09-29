package com.monitoring.bot.core;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;
import lombok.NonNull;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Representa un punto de datos de métrica recolectado por el sistema de monitoreo.
 * 
 * Esta clase es el núcleo del sistema de datos, conteniendo toda la información
 * necesaria para procesamiento de alertas y análisis de tendencias.
 */
@Data
@Builder
public class MetricData {
    
    @NonNull
    private final String source;
    
    @NonNull
    private final String metricName;
    
    @NonNull
    private final Object value;
    
    @NonNull
    private final Instant timestamp;
    
    @Builder.Default
    private final Map<String, Object> metadata = new HashMap<>();
    
    @Builder.Default
    private final List<String> tags = List.of();
    
    private final String unit;
    
    private final MetricType type;
    
    @JsonCreator
    public MetricData(
            @JsonProperty("source") String source,
            @JsonProperty("metricName") String metricName,
            @JsonProperty("value") Object value,
            @JsonProperty("timestamp") Instant timestamp,
            @JsonProperty("metadata") Map<String, Object> metadata,
            @JsonProperty("tags") List<String> tags,
            @JsonProperty("unit") String unit,
            @JsonProperty("type") MetricType type) {
        
        this.source = source;
        this.metricName = metricName;
        this.value = value;
        this.timestamp = timestamp;
        this.metadata = metadata != null ? new HashMap<>(metadata) : new HashMap<>();
        this.tags = tags != null ? List.copyOf(tags) : List.of();
        this.unit = unit;
        this.type = type != null ? type : MetricType.GAUGE;
    }
    
    /**
     * Obtiene un valor de metadatos de forma segura
     */
    public <T> T getMetadata(String key, Class<T> type) {
        Object value = metadata.get(key);
        if (value != null && type.isInstance(value)) {
            return type.cast(value);
        }
        return null;
    }
    
    /**
     * Obtiene el valor numérico de la métrica
     */
    public Double getNumericValue() {
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        if (value instanceof String) {
            try {
                return Double.parseDouble((String) value);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }
    
    /**
     * Verifica si la métrica tiene un tag específico
     */
    public boolean hasTag(String tag) {
        return tags.contains(tag);
    }
    
    /**
     * Crea una copia de la métrica con nuevos metadatos
     */
    public MetricData withMetadata(String key, Object value) {
        Map<String, Object> newMetadata = new HashMap<>(this.metadata);
        newMetadata.put(key, value);
        
        return MetricData.builder()
                .source(this.source)
                .metricName(this.metricName)
                .value(this.value)
                .timestamp(this.timestamp)
                .metadata(newMetadata)
                .tags(this.tags)
                .unit(this.unit)
                .type(this.type)
                .build();
    }
    
    /**
     * Tipos de métricas soportados
     */
    public enum MetricType {
        GAUGE,      // Valor instantáneo (CPU usage, memory usage)
        COUNTER,    // Valor acumulativo (requests total, errors total)
        HISTOGRAM,  // Distribución de valores (response times)
        SUMMARY,    // Resumen estadístico (quantiles)
        TIMER       // Medición de duración
    }
}