package com.monitoring.bot.collectors;

import com.monitoring.bot.core.MetricData;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Collector para monitoreo de bases de datos.
 * 
 * Características:
 * - Monitoreo de conectividad
 * - Tiempo de respuesta de queries
 * - Estado de conexiones activas
 * - Validación de integridad de datos
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DatabaseCollector implements DataCollector {
    
    private final DatabaseClient databaseClient;
    private final MeterRegistry meterRegistry;
    
    @Override
    public String getCollectorType() {
        return "database";
    }
    
    @Override
    public Mono<MetricData> collectMetrics(CollectorConfig config) {
        if (!(config instanceof CollectorConfig.DatabaseCollectorConfig dbConfig)) {
            return Mono.error(new IllegalArgumentException(
                "Invalid config type for Database collector: " + config.getClass()));
        }
        
        log.debug("Collecting database metrics for: {}", dbConfig.getConnectionString());
        
        Instant startTime = Instant.now();
        
        return executeQuery(dbConfig)
            .map(result -> createDatabaseMetric(dbConfig, result, startTime))
            .timeout(Duration.ofSeconds(dbConfig.getTimeoutSeconds()))
            .doOnSuccess(data -> recordMetrics(data, dbConfig))
            .onErrorResume(throwable -> createErrorMetric(dbConfig, startTime, throwable));
    }
    
    private Mono<QueryResult> executeQuery(CollectorConfig.DatabaseCollectorConfig config) {
        return databaseClient
            .sql(config.getQuery())
            .fetch()
            .first()
            .map(row -> QueryResult.builder()
                .success(true)
                .resultCount(row.size())
                .executionTime(Duration.between(Instant.now(), Instant.now()))
                .data(row)
                .build())
            .cast(QueryResult.class);
    }
    
    private MetricData createDatabaseMetric(CollectorConfig.DatabaseCollectorConfig config,
                                          QueryResult result,
                                          Instant startTime) {
        
        Duration executionTime = Duration.between(startTime, Instant.now());
        
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("connection_string", maskPassword(config.getConnectionString()));
        metadata.put("query", config.getQuery());
        metadata.put("execution_time_ms", executionTime.toMillis());
        metadata.put("result_count", result.getResultCount());
        metadata.put("connection_valid", result.isSuccess());
        
        String metricName = config.getMetricName() != null ? 
            config.getMetricName() : "db_connection_check";
        
        return MetricData.builder()
            .source(extractHostFromConnectionString(config.getConnectionString()))
            .metricName(metricName)
            .value(result.isSuccess() ? 1.0 : 0.0)
            .timestamp(startTime)
            .metadata(metadata)
            .tags(config.getTags())
            .unit("status")
            .type(MetricData.MetricType.GAUGE)
            .build();
    }
    
    private MetricData createErrorMetric(CollectorConfig.DatabaseCollectorConfig config,
                                       Instant startTime,
                                       Throwable throwable) {
        
        log.error("Error collecting database metrics for {}: {}", 
            config.getConnectionString(), throwable.getMessage());
        
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("connection_string", maskPassword(config.getConnectionString()));
        metadata.put("query", config.getQuery());
        metadata.put("error", throwable.getClass().getSimpleName());
        metadata.put("error_message", throwable.getMessage());
        metadata.put("connection_valid", false);
        
        return MetricData.builder()
            .source(extractHostFromConnectionString(config.getConnectionString()))
            .metricName("db_connection_check")
            .value(0.0)
            .timestamp(startTime)
            .metadata(metadata)
            .tags(config.getTags())
            .unit("status")
            .type(MetricData.MetricType.GAUGE)
            .build();
    }
    
    private void recordMetrics(MetricData data, CollectorConfig.DatabaseCollectorConfig config) {
        try {
            Long executionTime = data.getMetadata("execution_time_ms", Long.class);
            Boolean connectionValid = data.getMetadata("connection_valid", Boolean.class);
            
            if (executionTime != null) {
                meterRegistry.timer("database_query_duration_ms",
                    "host", extractHostFromConnectionString(config.getConnectionString()),
                    "query_type", determineQueryType(config.getQuery()))
                    .record(Duration.ofMillis(executionTime));
            }
            
            meterRegistry.counter("database_queries_total",
                "host", extractHostFromConnectionString(config.getConnectionString()),
                "status", connectionValid ? "success" : "error")
                .increment();
                
        } catch (Exception e) {
            log.warn("Failed to record database metrics: {}", e.getMessage());
        }
    }
    
    private String maskPassword(String connectionString) {
        return connectionString.replaceAll("password=[^;\\s]+", "password=***");
    }
    
    private String extractHostFromConnectionString(String connectionString) {
        // Simple extraction - should be more robust in production
        try {
            return connectionString.split("//")[1].split("/")[0].split(":")[0];
        } catch (Exception e) {
            return "unknown_host";
        }
    }
    
    private String determineQueryType(String query) {
        String upperQuery = query.trim().toUpperCase();
        if (upperQuery.startsWith("SELECT")) return "SELECT";
        if (upperQuery.startsWith("INSERT")) return "INSERT";
        if (upperQuery.startsWith("UPDATE")) return "UPDATE";
        if (upperQuery.startsWith("DELETE")) return "DELETE";
        return "OTHER";
    }
    
    @Override
    public Duration getDefaultInterval() {
        return Duration.ofMinutes(2);
    }
    
    @Override
    public boolean supportsRealTime() {
        return false;
    }
    
    @Override
    public boolean validateConfig(CollectorConfig config) {
        if (!DataCollector.super.validateConfig(config)) {
            return false;
        }
        
        if (!(config instanceof CollectorConfig.DatabaseCollectorConfig dbConfig)) {
            return false;
        }
        
        return dbConfig.getConnectionString() != null &&
               !dbConfig.getConnectionString().trim().isEmpty() &&
               dbConfig.getQuery() != null &&
               !dbConfig.getQuery().trim().isEmpty() &&
               dbConfig.getTimeoutSeconds() > 0;
    }
    
    @lombok.Data
    @lombok.Builder
    private static class QueryResult {
        private boolean success;
        private int resultCount;
        private Duration executionTime;
        private Map<String, Object> data;
    }
}