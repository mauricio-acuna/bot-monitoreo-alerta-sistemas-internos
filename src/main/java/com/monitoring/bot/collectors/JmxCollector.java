package com.monitoring.bot.collectors;

import com.monitoring.bot.core.MetricData;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import javax.management.*;
import javax.management.remote.JMXConnector;
import javax.management.remote.JMXConnectorFactory;
import javax.management.remote.JMXServiceURL;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Collector para monitoreo JMX de aplicaciones Java.
 * 
 * Características:
 * - Monitoreo de JVM (memoria, GC, threads)
 * - MBeans personalizados
 * - Métricas de performance de aplicación
 * - Connection pooling para JMX
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JmxCollector implements DataCollector {
    
    private final MeterRegistry meterRegistry;
    private final Map<String, JMXConnector> connectionCache = new HashMap<>();
    
    @Override
    public String getCollectorType() {
        return "jmx";
    }
    
    @Override
    public Mono<MetricData> collectMetrics(CollectorConfig config) {
        if (!(config instanceof CollectorConfig.JmxCollectorConfig jmxConfig)) {
            return Mono.error(new IllegalArgumentException(
                "Invalid config type for JMX collector: " + config.getClass()));
        }
        
        log.debug("Collecting JMX metrics for: {}:{}", jmxConfig.getHost(), jmxConfig.getPort());
        
        return Mono.fromCallable(() -> collectJmxMetrics(jmxConfig))
            .subscribeOn(Schedulers.boundedElastic())
            .timeout(Duration.ofSeconds(jmxConfig.getTimeoutSeconds()))
            .doOnSuccess(data -> recordMetrics(data, jmxConfig))
            .onErrorResume(throwable -> createErrorMetric(jmxConfig, throwable));
    }
    
    private MetricData collectJmxMetrics(CollectorConfig.JmxCollectorConfig config) throws Exception {
        Instant startTime = Instant.now();
        
        JMXConnector connector = getOrCreateConnection(config);
        MBeanServerConnection mbsc = connector.getMBeanServerConnection();
        
        Map<String, Object> metrics = new HashMap<>();
        
        // Collect metrics from specified MBean patterns
        for (String pattern : config.getMbeanPatterns()) {
            ObjectName objectName = new ObjectName(pattern);
            Set<ObjectInstance> beans = mbsc.queryMBeans(objectName, null);
            
            for (ObjectInstance bean : beans) {
                collectMBeanAttributes(mbsc, bean.getObjectName(), config, metrics);
            }
        }
        
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("host", config.getHost());
        metadata.put("port", config.getPort());
        metadata.put("connection_time_ms", Duration.between(startTime, Instant.now()).toMillis());
        metadata.put("mbean_count", metrics.size());
        metadata.putAll(metrics);
        
        String source = config.getHost() + ":" + config.getPort();
        
        return MetricData.builder()
            .source(source)
            .metricName("jmx_metrics")
            .value(1.0) // 1 = successful collection
            .timestamp(startTime)
            .metadata(metadata)
            .tags(config.getTags())
            .unit("status")
            .type(MetricData.MetricType.GAUGE)
            .build();
    }
    
    private void collectMBeanAttributes(MBeanServerConnection mbsc, 
                                      ObjectName objectName, 
                                      CollectorConfig.JmxCollectorConfig config,
                                      Map<String, Object> metrics) {
        try {
            MBeanInfo info = mbsc.getMBeanInfo(objectName);
            MBeanAttributeInfo[] attributes = info.getAttributes();
            
            for (MBeanAttributeInfo attrInfo : attributes) {
                String attrName = attrInfo.getName();
                
                // Only collect specified attributes or all if none specified
                if (config.getAttributes().isEmpty() || 
                    config.getAttributes().contains(attrName)) {
                    
                    try {
                        Object value = mbsc.getAttribute(objectName, attrName);
                        if (value != null) {
                            String metricKey = objectName.toString() + "." + attrName;
                            metrics.put(metricKey, convertAttributeValue(value));
                        }
                    } catch (Exception e) {
                        log.debug("Failed to get attribute {}: {}", attrName, e.getMessage());
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Failed to collect attributes from {}: {}", objectName, e.getMessage());
        }
    }
    
    private Object convertAttributeValue(Object value) {
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        } else if (value instanceof Boolean) {
            return ((Boolean) value) ? 1.0 : 0.0;
        } else if (value instanceof CompositeData) {
            CompositeData cd = (CompositeData) value;
            Map<String, Object> composite = new HashMap<>();
            for (String key : cd.getCompositeType().keySet()) {
                Object val = cd.get(key);
                if (val instanceof Number) {
                    composite.put(key, ((Number) val).doubleValue());
                }
            }
            return composite;
        } else {
            return value.toString();
        }
    }
    
    private JMXConnector getOrCreateConnection(CollectorConfig.JmxCollectorConfig config) throws Exception {
        String connectionKey = config.getHost() + ":" + config.getPort();
        
        JMXConnector connector = connectionCache.get(connectionKey);
        
        if (connector == null || !isConnectionValid(connector)) {
            if (connector != null) {
                try {
                    connector.close();
                } catch (Exception e) {
                    log.debug("Error closing old JMX connection: {}", e.getMessage());
                }
            }
            
            connector = createNewConnection(config);
            connectionCache.put(connectionKey, connector);
        }
        
        return connector;
    }
    
    private JMXConnector createNewConnection(CollectorConfig.JmxCollectorConfig config) throws Exception {
        String url = String.format("service:jmx:rmi:///jndi/rmi://%s:%d/jmxrmi", 
            config.getHost(), config.getPort());
        
        JMXServiceURL serviceURL = new JMXServiceURL(url);
        
        Map<String, Object> environment = new HashMap<>();
        if (config.getUsername() != null && config.getPassword() != null) {
            environment.put(JMXConnector.CREDENTIALS, 
                new String[]{config.getUsername(), config.getPassword()});
        }
        
        return JMXConnectorFactory.connect(serviceURL, environment);
    }
    
    private boolean isConnectionValid(JMXConnector connector) {
        try {
            connector.getMBeanServerConnection().getMBeanCount();
            return true;
        } catch (Exception e) {
            return false;
        }
    }
    
    private Mono<MetricData> createErrorMetric(CollectorConfig.JmxCollectorConfig config, 
                                             Throwable throwable) {
        log.error("Error collecting JMX metrics for {}:{}: {}", 
            config.getHost(), config.getPort(), throwable.getMessage());
        
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("host", config.getHost());
        metadata.put("port", config.getPort());
        metadata.put("error", throwable.getClass().getSimpleName());
        metadata.put("error_message", throwable.getMessage());
        
        String source = config.getHost() + ":" + config.getPort();
        
        return Mono.just(MetricData.builder()
            .source(source)
            .metricName("jmx_metrics")
            .value(0.0) // 0 = failed collection
            .timestamp(Instant.now())
            .metadata(metadata)
            .tags(config.getTags())
            .unit("status")
            .type(MetricData.MetricType.GAUGE)
            .build());
    }
    
    private void recordMetrics(MetricData data, CollectorConfig.JmxCollectorConfig config) {
        try {
            Long connectionTime = data.getMetadata("connection_time_ms", Long.class);
            Integer mbeanCount = data.getMetadata("mbean_count", Integer.class);
            
            if (connectionTime != null) {
                meterRegistry.timer("jmx_connection_duration_ms",
                    "host", config.getHost(),
                    "port", String.valueOf(config.getPort()))
                    .record(Duration.ofMillis(connectionTime));
            }
            
            meterRegistry.counter("jmx_collections_total",
                "host", config.getHost(),
                "port", String.valueOf(config.getPort()),
                "status", data.getNumericValue() > 0 ? "success" : "error")
                .increment();
                
            if (mbeanCount != null) {
                meterRegistry.gauge("jmx_mbean_count",
                    mbeanCount,
                    "host", config.getHost(),
                    "port", String.valueOf(config.getPort()));
            }
                
        } catch (Exception e) {
            log.warn("Failed to record JMX metrics: {}", e.getMessage());
        }
    }
    
    @Override
    public Duration getDefaultInterval() {
        return Duration.ofMinutes(5);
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
        
        if (!(config instanceof CollectorConfig.JmxCollectorConfig jmxConfig)) {
            return false;
        }
        
        return jmxConfig.getHost() != null &&
               !jmxConfig.getHost().trim().isEmpty() &&
               jmxConfig.getPort() > 0 &&
               jmxConfig.getPort() <= 65535 &&
               jmxConfig.getTimeoutSeconds() > 0 &&
               jmxConfig.getMbeanPatterns() != null &&
               !jmxConfig.getMbeanPatterns().isEmpty();
    }
}