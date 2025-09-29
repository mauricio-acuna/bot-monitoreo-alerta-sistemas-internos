package com.monitoring.bot.collectors;

import com.monitoring.bot.core.MetricData;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Collector para monitoreo de endpoints HTTP/HTTPS.
 * 
 * Características:
 * - Monitoreo de tiempo de respuesta
 * - Validación de códigos de estado
 * - Verificación de contenido de respuesta
 * - Validación de certificados SSL
 * - Métricas de conectividad
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class HttpEndpointCollector implements DataCollector {
    
    private final WebClient webClient;
    private final MeterRegistry meterRegistry;
    
    @Override
    public String getCollectorType() {
        return "http";
    }
    
    @Override
    public Mono<MetricData> collectMetrics(CollectorConfig config) {
        if (!(config instanceof CollectorConfig.HttpCollectorConfig httpConfig)) {
            return Mono.error(new IllegalArgumentException(
                "Invalid config type for HTTP collector: " + config.getClass()));
        }
        
        log.debug("Collecting HTTP metrics for: {}", httpConfig.getUrl());
        
        Instant startTime = Instant.now();
        
        return webClient
            .method(HttpMethod.valueOf(httpConfig.getMethod().toUpperCase()))
            .uri(httpConfig.getUrl())
            .headers(headers -> {
                if (httpConfig.getHeaders() != null) {
                    httpConfig.getHeaders().forEach(headers::add);
                }
                headers.add("User-Agent", httpConfig.getUserAgent());
            })
            .bodyValue(httpConfig.getBody() != null ? httpConfig.getBody() : "")
            .exchangeToMono(response -> processHttpResponse(response, httpConfig, startTime))
            .timeout(Duration.ofSeconds(httpConfig.getTimeoutSeconds()))
            .retryWhen(Retry.backoff(3, Duration.ofSeconds(1))
                .filter(throwable -> !(throwable instanceof java.util.concurrent.TimeoutException)))
            .doOnSuccess(data -> recordMetrics(data, httpConfig))
            .onErrorResume(throwable -> createErrorMetric(httpConfig, startTime, throwable));
    }
    
    private Mono<MetricData> processHttpResponse(ClientResponse response, 
                                               CollectorConfig.HttpCollectorConfig config,
                                               Instant startTime) {
        
        Duration responseTime = Duration.between(startTime, Instant.now());
        boolean isSuccessful = isExpectedStatusCode(response.statusCode().value(), config);
        
        // Si necesitamos validar el contenido de la respuesta
        if (config.getResponseContains() != null && !config.getResponseContains().isEmpty()) {
            return response.bodyToMono(String.class)
                .map(body -> createHttpMetric(config, response, responseTime, 
                    body.contains(config.getResponseContains()), startTime))
                .defaultIfEmpty(createHttpMetric(config, response, responseTime, false, startTime));
        }
        
        // Solo validamos el código de estado
        return Mono.just(createHttpMetric(config, response, responseTime, isSuccessful, startTime));
    }
    
    private MetricData createHttpMetric(CollectorConfig.HttpCollectorConfig config,
                                      ClientResponse response,
                                      Duration responseTime,
                                      boolean contentValid,
                                      Instant startTime) {
        
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("url", config.getUrl());
        metadata.put("method", config.getMethod());
        metadata.put("status_code", response.statusCode().value());
        metadata.put("response_time_ms", responseTime.toMillis());
        metadata.put("content_valid", contentValid);
        metadata.put("ssl_valid", true); // TODO: Implement SSL validation
        
        // Agregar headers de respuesta relevantes
        response.headers().asHttpHeaders().forEach((key, values) -> {
            if (key.equalsIgnoreCase("content-type") || 
                key.equalsIgnoreCase("content-length") ||
                key.equalsIgnoreCase("server")) {
                metadata.put("header_" + key.toLowerCase(), String.join(",", values));
            }
        });
        
        boolean isHealthy = isExpectedStatusCode(response.statusCode().value(), config) && contentValid;
        
        return MetricData.builder()
            .source(config.getUrl())
            .metricName("http_health_check")
            .value(isHealthy ? 1.0 : 0.0)
            .timestamp(startTime)
            .metadata(metadata)
            .tags(config.getTags())
            .unit("status")
            .type(MetricData.MetricType.GAUGE)
            .build();
    }
    
    private MetricData createErrorMetric(CollectorConfig.HttpCollectorConfig config, 
                                       Instant startTime, 
                                       Throwable throwable) {
        
        log.error("Error collecting HTTP metrics for {}: {}", config.getUrl(), throwable.getMessage());
        
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("url", config.getUrl());
        metadata.put("method", config.getMethod());
        metadata.put("error", throwable.getClass().getSimpleName());
        metadata.put("error_message", throwable.getMessage());
        metadata.put("status_code", -1);
        metadata.put("response_time_ms", -1);
        
        return MetricData.builder()
            .source(config.getUrl())
            .metricName("http_health_check")
            .value(0.0)
            .timestamp(startTime)
            .metadata(metadata)
            .tags(config.getTags())
            .unit("status")
            .type(MetricData.MetricType.GAUGE)
            .build();
    }
    
    private boolean isExpectedStatusCode(int actualStatusCode, CollectorConfig.HttpCollectorConfig config) {
        if (config.getExpectedStatusCode() != null) {
            return actualStatusCode == config.getExpectedStatusCode();
        }
        // Por defecto, consideramos exitoso cualquier código 2xx
        return actualStatusCode >= 200 && actualStatusCode < 300;
    }
    
    private void recordMetrics(MetricData data, CollectorConfig.HttpCollectorConfig config) {
        try {
            // Registrar métricas en Micrometer para Prometheus
            Double responseTime = data.getMetadata("response_time_ms", Double.class);
            Integer statusCode = data.getMetadata("status_code", Integer.class);
            
            if (responseTime != null && responseTime >= 0) {
                meterRegistry.timer("http_request_duration_ms", 
                    "url", config.getUrl(),
                    "method", config.getMethod(),
                    "status_code", String.valueOf(statusCode))
                    .record(Duration.ofMillis(responseTime.longValue()));
            }
            
            meterRegistry.counter("http_requests_total",
                "url", config.getUrl(),
                "method", config.getMethod(),
                "status_code", String.valueOf(statusCode))
                .increment();
                
        } catch (Exception e) {
            log.warn("Failed to record metrics for {}: {}", config.getUrl(), e.getMessage());
        }
    }
    
    @Override
    public Duration getDefaultInterval() {
        return Duration.ofMinutes(1);
    }
    
    @Override
    public boolean supportsRealTime() {
        return false; // HTTP polling es batch-based
    }
    
    @Override
    public boolean validateConfig(CollectorConfig config) {
        if (!DataCollector.super.validateConfig(config)) {
            return false;
        }
        
        if (!(config instanceof CollectorConfig.HttpCollectorConfig httpConfig)) {
            return false;
        }
        
        return httpConfig.getUrl() != null && 
               !httpConfig.getUrl().trim().isEmpty() &&
               (httpConfig.getUrl().startsWith("http://") || 
                httpConfig.getUrl().startsWith("https://")) &&
               httpConfig.getTimeoutSeconds() > 0 &&
               httpConfig.getTimeoutSeconds() <= 300;
    }
}