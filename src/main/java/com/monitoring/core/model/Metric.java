package com.monitoring.core.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;
import lombok.NonNull;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.Map;
import java.util.HashMap;

/**
 * Modelo base para todas las métricas del sistema.
 * Representa un punto de datos recolectado con su contexto completo.
 */
@Data
@Builder
@Table("metrics")
public class Metric {
    
    @Id
    private Long id;
    
    @NonNull
    private final String name;
    
    @NonNull
    private final Object value;
    
    @NonNull
    private final Instant timestamp;
    
    @NonNull
    private final String source;
    
    @Builder.Default
    private final Map<String, String> tags = new HashMap<>();
    
    @Builder.Default
    private final Map<String, Object> metadata = new HashMap<>();
    
    private final String unit;
    
    private final MetricType type;
    
    @JsonCreator
    public Metric(
        @JsonProperty("id") Long id,
        @JsonProperty("name") String name,
        @JsonProperty("value") Object value,
        @JsonProperty("timestamp") Instant timestamp,
        @JsonProperty("source") String source,
        @JsonProperty("tags") Map<String, String> tags,
        @JsonProperty("metadata") Map<String, Object> metadata,
        @JsonProperty("unit") String unit,
        @JsonProperty("type") MetricType type
    ) {
        this.id = id;
        this.name = name;
        this.value = value;
        this.timestamp = timestamp;
        this.source = source;
        this.tags = tags != null ? tags : new HashMap<>();
        this.metadata = metadata != null ? metadata : new HashMap<>();
        this.unit = unit;
        this.type = type != null ? MetricType.GAUGE : type;
    }
    
    /**
     * Obtiene el valor como double (para métricas numéricas)
     */
    public double getDoubleValue() {
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        throw new IllegalStateException("El valor no es numérico: " + value);
    }
    
    /**
     * Obtiene el valor como string
     */
    public String getStringValue() {
        return value != null ? value.toString() : null;
    }
    
    /**
     * Verifica si la métrica tiene un tag específico
     */
    public boolean hasTag(String tagKey) {
        return tags.containsKey(tagKey);
    }
    
    /**
     * Obtiene el valor de un tag
     */
    public String getTag(String tagKey) {
        return tags.get(tagKey);
    }
    
    /**
     * Añade un tag a la métrica
     */
    public void addTag(String key, String value) {
        this.tags.put(key, value);
    }
    
    /**
     * Añade metadata a la métrica
     */
    public void addMetadata(String key, Object value) {
        this.metadata.put(key, value);
    }
    
    /**
     * Verifica si la métrica es numérica
     */
    public boolean isNumeric() {
        return value instanceof Number;
    }
    
    /**
     * Crea una copia de la métrica con nuevo valor
     */
    public Metric withValue(Object newValue) {
        return Metric.builder()
            .id(this.id)
            .name(this.name)
            .value(newValue)
            .timestamp(this.timestamp)
            .source(this.source)
            .tags(new HashMap<>(this.tags))
            .metadata(new HashMap<>(this.metadata))
            .unit(this.unit)
            .type(this.type)
            .build();
    }
    
    public enum MetricType {
        GAUGE,      // Valor instantáneo
        COUNTER,    // Contador incremental
        HISTOGRAM,  // Distribución de valores
        SUMMARY,    // Resumen estadístico
        TIMER       // Medición de tiempo
    }
}