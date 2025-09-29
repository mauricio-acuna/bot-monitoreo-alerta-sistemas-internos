package com.monitoring.bot.collectors;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Configuración base para todos los tipos de collectors.
 * 
 * Utiliza polimorfismo con Jackson para deserializar configuraciones
 * específicas de cada tipo de collector.
 */
@Data
@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.PROPERTY,
    property = "type"
)
@JsonSubTypes({
    @JsonSubTypes.Type(value = HttpCollectorConfig.class, name = "http"),
    @JsonSubTypes.Type(value = DatabaseCollectorConfig.class, name = "database"),
    @JsonSubTypes.Type(value = JmxCollectorConfig.class, name = "jmx"),
    @JsonSubTypes.Type(value = LogCollectorConfig.class, name = "log"),
    @JsonSubTypes.Type(value = SnmpCollectorConfig.class, name = "snmp")
})
public abstract class CollectorConfig {
    
    private String name;
    private String type;
    private Duration interval;
    private List<String> tags;
    private Boolean enabled = true;
    private Map<String, Object> metadata;
    
    /**
     * Configuración específica para HTTP collectors
     */
    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class HttpCollectorConfig extends CollectorConfig {
        private String url;
        private String method = "GET";
        private Map<String, String> headers;
        private String body;
        private Integer timeoutSeconds = 30;
        private Integer expectedStatusCode = 200;
        private String responseContains;
        private Boolean sslCheck = true;
        private Boolean followRedirects = true;
        private String userAgent = "MonitoringBot/1.0";
        
        public HttpCollectorConfig() {
            setType("http");
        }
    }
    
    /**
     * Configuración específica para Database collectors
     */
    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class DatabaseCollectorConfig extends CollectorConfig {
        private String connectionString;
        private String username;
        private String password;
        private String query;
        private Integer timeoutSeconds = 15;
        private String metricName;
        private String driverClassName;
        private Integer maxConnections = 5;
        
        public DatabaseCollectorConfig() {
            setType("database");
        }
    }
    
    /**
     * Configuración específica para JMX collectors
     */
    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class JmxCollectorConfig extends CollectorConfig {
        private String host;
        private Integer port;
        private String username;
        private String password;
        private List<String> mbeanPatterns;
        private List<String> attributes;
        private Integer timeoutSeconds = 10;
        private Boolean ssl = false;
        
        public JmxCollectorConfig() {
            setType("jmx");
        }
    }
    
    /**
     * Configuración específica para Log collectors
     */
    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class LogCollectorConfig extends CollectorConfig {
        private String logFilePath;
        private String pattern;
        private String logLevel = "ERROR";
        private Boolean tailMode = true;
        private Integer maxLines = 1000;
        private String encoding = "UTF-8";
        private List<String> includePatterns;
        private List<String> excludePatterns;
        
        public LogCollectorConfig() {
            setType("log");
        }
    }
    
    /**
     * Configuración específica para SNMP collectors
     */
    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class SnmpCollectorConfig extends CollectorConfig {
        private String host;
        private Integer port = 161;
        private String community = "public";
        private String version = "2c";
        private List<String> oids;
        private Integer timeoutSeconds = 10;
        private Integer retries = 3;
        
        public SnmpCollectorConfig() {
            setType("snmp");
        }
    }
}