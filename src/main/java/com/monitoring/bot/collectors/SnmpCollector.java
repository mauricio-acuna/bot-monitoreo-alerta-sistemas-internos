package com.monitoring.bot.collectors;

import com.monitoring.bot.core.MetricData;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.snmp4j.*;
import org.snmp4j.event.ResponseEvent;
import org.snmp4j.mp.SnmpConstants;
import org.snmp4j.security.*;
import org.snmp4j.smi.*;
import org.snmp4j.transport.DefaultUdpTransportMapping;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Collector para monitoreo SNMP de dispositivos de red.
 * 
 * Características:
 * - Monitoreo de dispositivos de red (switches, routers)
 * - Soporte SNMP v1, v2c, v3
 * - Métricas de ancho de banda y utilización
 * - Estado de interfaces de red
 * - Connection pooling para SNMP
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SnmpCollector implements DataCollector {
    
    private final MeterRegistry meterRegistry;
    private final Map<String, Snmp> snmpSessions = new ConcurrentHashMap<>();
    
    @Override
    public String getCollectorType() {
        return "snmp";
    }
    
    @Override
    public Mono<MetricData> collectMetrics(CollectorConfig config) {
        if (!(config instanceof CollectorConfig.SnmpCollectorConfig snmpConfig)) {
            return Mono.error(new IllegalArgumentException(
                "Invalid config type for SNMP collector: " + config.getClass()));
        }
        
        log.debug("Collecting SNMP metrics for: {}:{}", snmpConfig.getHost(), snmpConfig.getPort());
        
        return Mono.fromCallable(() -> collectSnmpMetrics(snmpConfig))
            .subscribeOn(Schedulers.boundedElastic())
            .timeout(Duration.ofSeconds(snmpConfig.getTimeoutSeconds()))
            .doOnSuccess(data -> recordMetrics(data, snmpConfig))
            .onErrorResume(throwable -> createErrorMetric(snmpConfig, throwable));
    }
    
    private MetricData collectSnmpMetrics(CollectorConfig.SnmpCollectorConfig config) throws Exception {
        Instant startTime = Instant.now();
        
        Snmp snmp = getOrCreateSnmpSession(config);
        Target target = createTarget(config);
        
        Map<String, Object> metrics = new HashMap<>();
        int successfulOids = 0;
        int totalOids = config.getOids().size();
        
        // Collect metrics for each OID
        for (String oidString : config.getOids()) {
            try {
                OID oid = new OID(oidString);
                PDU pdu = createPDU(config);
                pdu.add(new VariableBinding(oid));
                
                ResponseEvent response = snmp.send(pdu, target);
                if (response != null && response.getResponse() != null) {
                    PDU responsePDU = response.getResponse();
                    
                    if (responsePDU.getErrorStatus() == 0) {
                        VariableBinding vb = responsePDU.get(0);
                        Object value = convertSnmpValue(vb.getVariable());
                        metrics.put(oidString, value);
                        successfulOids++;
                    } else {
                        log.debug("SNMP error for OID {}: {}", oidString, responsePDU.getErrorStatusText());
                    }
                }
            } catch (Exception e) {
                log.debug("Failed to collect SNMP OID {}: {}", oidString, e.getMessage());
            }
        }
        
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("host", config.getHost());
        metadata.put("port", config.getPort());
        metadata.put("community", config.getCommunity());
        metadata.put("version", config.getVersion());
        metadata.put("collection_time_ms", Duration.between(startTime, Instant.now()).toMillis());
        metadata.put("successful_oids", successfulOids);
        metadata.put("total_oids", totalOids);
        metadata.put("success_rate", totalOids > 0 ? (double) successfulOids / totalOids : 0.0);
        metadata.putAll(metrics);
        
        String source = config.getHost() + ":" + config.getPort();
        
        return MetricData.builder()
            .source(source)
            .metricName("snmp_metrics")
            .value(totalOids > 0 ? (double) successfulOids / totalOids : 0.0)
            .timestamp(startTime)
            .metadata(metadata)
            .tags(config.getTags())
            .unit("ratio")
            .type(MetricData.MetricType.GAUGE)
            .build();
    }
    
    private Snmp getOrCreateSnmpSession(CollectorConfig.SnmpCollectorConfig config) throws IOException {
        String sessionKey = config.getHost() + ":" + config.getPort() + ":" + config.getVersion();
        
        return snmpSessions.computeIfAbsent(sessionKey, k -> {
            try {
                return createSnmpSession(config);
            } catch (IOException e) {
                log.error("Failed to create SNMP session: {}", e.getMessage());
                throw new RuntimeException(e);
            }
        });
    }
    
    private Snmp createSnmpSession(CollectorConfig.SnmpCollectorConfig config) throws IOException {
        TransportMapping<? extends Address> transport = new DefaultUdpTransportMapping();
        Snmp snmp = new Snmp(transport);
        
        if ("3".equals(config.getVersion())) {
            USM usm = new USM(SecurityProtocols.getInstance(), new OctetString(), 0);
            SecurityModels.getInstance().addSecurityModel(usm);
            
            // Add user for SNMPv3 if credentials are provided
            if (config.getUsername() != null && config.getPassword() != null) {
                UsmUser user = new UsmUser(
                    new OctetString(config.getUsername()),
                    AuthMD5.ID, new OctetString(config.getPassword()),
                    PrivDES.ID, new OctetString(config.getPassword())
                );
                snmp.getUSM().addUser(new OctetString(config.getUsername()), user);
            }
        }
        
        transport.listen();
        return snmp;
    }
    
    private Target createTarget(CollectorConfig.SnmpCollectorConfig config) {
        Address address = GenericAddress.parse(
            String.format("udp:%s/%d", config.getHost(), config.getPort())
        );
        
        if ("3".equals(config.getVersion())) {
            UserTarget target = new UserTarget();
            target.setAddress(address);
            target.setVersion(SnmpConstants.version3);
            target.setSecurityLevel(SecurityLevel.AUTH_PRIV);
            target.setSecurityName(new OctetString(config.getUsername()));
            target.setRetries(config.getRetries());
            target.setTimeout(config.getTimeoutSeconds() * 1000L);
            return target;
        } else {
            CommunityTarget target = new CommunityTarget();
            target.setCommunity(new OctetString(config.getCommunity()));
            target.setAddress(address);
            target.setVersion("2c".equals(config.getVersion()) ? 
                SnmpConstants.version2c : SnmpConstants.version1);
            target.setRetries(config.getRetries());
            target.setTimeout(config.getTimeoutSeconds() * 1000L);
            return target;
        }
    }
    
    private PDU createPDU(CollectorConfig.SnmpCollectorConfig config) {
        if ("3".equals(config.getVersion())) {
            return new ScopedPDU();
        } else {
            return new PDU();
        }
    }
    
    private Object convertSnmpValue(Variable variable) {
        if (variable instanceof Integer32) {
            return ((Integer32) variable).toInt();
        } else if (variable instanceof Counter32) {
            return ((Counter32) variable).toLong();
        } else if (variable instanceof Counter64) {
            return ((Counter64) variable).toLong();
        } else if (variable instanceof Gauge32) {
            return ((Gauge32) variable).toLong();
        } else if (variable instanceof TimeTicks) {
            return ((TimeTicks) variable).toLong();
        } else if (variable instanceof OctetString) {
            return variable.toString();
        } else if (variable instanceof IpAddress) {
            return variable.toString();
        } else if (variable instanceof OID) {
            return variable.toString();
        } else {
            return variable.toString();
        }
    }
    
    private Mono<MetricData> createErrorMetric(CollectorConfig.SnmpCollectorConfig config, 
                                             Throwable throwable) {
        log.error("Error collecting SNMP metrics for {}:{}: {}", 
            config.getHost(), config.getPort(), throwable.getMessage());
        
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("host", config.getHost());
        metadata.put("port", config.getPort());
        metadata.put("error", throwable.getClass().getSimpleName());
        metadata.put("error_message", throwable.getMessage());
        
        String source = config.getHost() + ":" + config.getPort();
        
        return Mono.just(MetricData.builder()
            .source(source)
            .metricName("snmp_metrics")
            .value(0.0) // 0 = failed collection
            .timestamp(Instant.now())
            .metadata(metadata)
            .tags(config.getTags())
            .unit("ratio")
            .type(MetricData.MetricType.GAUGE)
            .build());
    }
    
    private void recordMetrics(MetricData data, CollectorConfig.SnmpCollectorConfig config) {
        try {
            Long collectionTime = data.getMetadata("collection_time_ms", Long.class);
            Integer successfulOids = data.getMetadata("successful_oids", Integer.class);
            Integer totalOids = data.getMetadata("total_oids", Integer.class);
            
            if (collectionTime != null) {
                meterRegistry.timer("snmp_collection_duration_ms",
                    "host", config.getHost(),
                    "port", String.valueOf(config.getPort()),
                    "version", config.getVersion())
                    .record(Duration.ofMillis(collectionTime));
            }
            
            meterRegistry.counter("snmp_collections_total",
                "host", config.getHost(),
                "port", String.valueOf(config.getPort()),
                "version", config.getVersion(),
                "status", data.getNumericValue() > 0 ? "success" : "error")
                .increment();
            
            if (successfulOids != null && totalOids != null) {
                meterRegistry.gauge("snmp_oid_success_rate",
                    totalOids > 0 ? (double) successfulOids / totalOids : 0.0,
                    "host", config.getHost(),
                    "port", String.valueOf(config.getPort()));
            }
                
        } catch (Exception e) {
            log.warn("Failed to record SNMP metrics: {}", e.getMessage());
        }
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
        
        if (!(config instanceof CollectorConfig.SnmpCollectorConfig snmpConfig)) {
            return false;
        }
        
        return snmpConfig.getHost() != null &&
               !snmpConfig.getHost().trim().isEmpty() &&
               snmpConfig.getPort() > 0 &&
               snmpConfig.getPort() <= 65535 &&
               snmpConfig.getOids() != null &&
               !snmpConfig.getOids().isEmpty() &&
               snmpConfig.getTimeoutSeconds() > 0 &&
               snmpConfig.getRetries() >= 0;
    }
}