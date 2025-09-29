package com.monitoring.bot.config;

import com.monitoring.bot.collectors.CollectorConfig;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Configuración principal del sistema de monitoreo.
 * 
 * Centraliza toda la configuración del sistema incluyendo:
 * - Collectors de datos
 * - Reglas de alerta
 * - Configuración de notificaciones
 * - Configuración de la base de datos de series temporales
 * - Configuración de cache y message queues
 */
@Component
@ConfigurationProperties(prefix = "monitoring")
@Data
public class MonitoringConfiguration {
    
    /**
     * Lista de collectors de datos configurados
     */
    private List<CollectorConfig> collectors = new ArrayList<>();
    
    /**
     * Configuración del sistema de alertas
     */
    private AlertConfiguration alerting = new AlertConfiguration();
    
    /**
     * Configuración del sistema de notificaciones
     */
    private NotificationConfiguration notifications = new NotificationConfiguration();
    
    /**
     * Configuración de la base de datos de series temporales
     */
    private TimeSeriesConfiguration timeSeries = new TimeSeriesConfiguration();
    
    /**
     * Configuración de cache
     */
    private CacheConfiguration cache = new CacheConfiguration();
    
    /**
     * Configuración del message queue
     */
    private MessageQueueConfiguration messageQueue = new MessageQueueConfiguration();
    
    /**
     * Configuración de observabilidad
     */
    private ObservabilityConfiguration observability = new ObservabilityConfiguration();
    
    /**
     * Configuración específica de alertas
     */
    @Data
    public static class AlertConfiguration {
        private boolean enabled = true;
        private int maxConcurrentEvaluations = 100;
        private int alertHistoryRetentionDays = 30;
        private boolean enableCorrelation = true;
        private boolean enableSuppression = true;
        private int suppressionCacheSize = 10000;
        private String defaultSeverity = "WARNING";
    }
    
    /**
     * Configuración del sistema de notificaciones
     */
    @Data
    public static class NotificationConfiguration {
        private boolean enabled = true;
        private int maxRetries = 3;
        private int retryDelaySeconds = 30;
        private int batchSize = 10;
        private int rateLimitPerMinute = 60;
        private Map<String, Object> channels = new HashMap<>();
    }
    
    /**
     * Configuración de la base de datos de series temporales
     */
    @Data
    public static class TimeSeriesConfiguration {
        private String type = "influxdb";
        private String url = "http://localhost:8086";
        private String database = "monitoring";
        private String username;
        private String password;
        private String token;
        private String organization = "monitoring-org";
        private String bucket = "system_metrics";
        private int retentionDays = 90;
        private int batchSize = 1000;
        private int flushIntervalSeconds = 10;
    }
    
    /**
     * Configuración de cache
     */
    @Data
    public static class CacheConfiguration {
        private boolean enabled = true;
        private String type = "redis";
        private String host = "localhost";
        private int port = 6379;
        private String password;
        private int database = 0;
        private int connectionPoolSize = 10;
        private int ttlMinutes = 60;
    }
    
    /**
     * Configuración del message queue
     */
    @Data
    public static class MessageQueueConfiguration {
        private boolean enabled = true;
        private String type = "kafka";
        private List<String> bootstrapServers = List.of("localhost:9092");
        private String topicPrefix = "monitoring";
        private int partitions = 3;
        private int replicationFactor = 1;
        private Map<String, Object> producerConfig = new HashMap<>();
        private Map<String, Object> consumerConfig = new HashMap<>();
    }
    
    /**
     * Configuración de observabilidad
     */
    @Data
    public static class ObservabilityConfiguration {
        private boolean enabled = true;
        private boolean enableTracing = true;
        private boolean enableMetrics = true;
        private boolean enableLogging = true;
        private String tracingEndpoint = "http://localhost:14268/api/traces";
        private String metricsEndpoint = "http://localhost:9090";
        private double samplingRate = 0.1;
    }
    
    /**
     * Valida la configuración completa
     */
    public List<String> validate() {
        List<String> errors = new ArrayList<>();
        
        // Validar collectors
        if (collectors.isEmpty()) {
            errors.add("No collectors configured");
        }
        
        for (CollectorConfig collector : collectors) {
            if (collector.getName() == null || collector.getName().trim().isEmpty()) {
                errors.add("Collector name cannot be empty");
            }
            if (collector.getType() == null || collector.getType().trim().isEmpty()) {
                errors.add("Collector type cannot be empty for collector: " + collector.getName());
            }
        }
        
        // Validar configuración de series temporales
        if (timeSeries.getUrl() == null || timeSeries.getUrl().trim().isEmpty()) {
            errors.add("Time series database URL cannot be empty");
        }
        
        if (timeSeries.getBucket() == null || timeSeries.getBucket().trim().isEmpty()) {
            errors.add("Time series bucket name cannot be empty");
        }
        
        // Validar configuración de cache si está habilitado
        if (cache.isEnabled()) {
            if (cache.getHost() == null || cache.getHost().trim().isEmpty()) {
                errors.add("Cache host cannot be empty when cache is enabled");
            }
            if (cache.getPort() <= 0 || cache.getPort() > 65535) {
                errors.add("Cache port must be between 1 and 65535");
            }
        }
        
        // Validar configuración de message queue si está habilitado
        if (messageQueue.isEnabled()) {
            if (messageQueue.getBootstrapServers().isEmpty()) {
                errors.add("Message queue bootstrap servers cannot be empty when message queue is enabled");
            }
        }
        
        return errors;
    }
    
    /**
     * Obtiene un collector por nombre
     */
    public CollectorConfig getCollectorByName(String name) {
        return collectors.stream()
            .filter(collector -> name.equals(collector.getName()))
            .findFirst()
            .orElse(null);
    }
    
    /**
     * Obtiene collectors por tipo
     */
    public List<CollectorConfig> getCollectorsByType(String type) {
        return collectors.stream()
            .filter(collector -> type.equals(collector.getType()))
            .toList();
    }
    
    /**
     * Obtiene collectors habilitados
     */
    public List<CollectorConfig> getEnabledCollectors() {
        return collectors.stream()
            .filter(collector -> collector.getEnabled() == null || collector.getEnabled())
            .toList();
    }
}