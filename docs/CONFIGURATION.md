# Guía de Configuración del Sistema

## 📋 Configuraciones por Ambiente

### Development (Desarrollo Local)
```yaml
# application-development.yml
spring:
  profiles:
    active: development
    
  r2dbc:
    url: r2dbc:h2:file:///./dev-database
    
  data:
    redis:
      host: localhost
      port: 6379
      
  kafka:
    bootstrap-servers: localhost:9092

monitoring:
  collectors:
    http:
      default-interval: 5s  # Más frecuente para desarrollo
  alerting:
    evaluation-interval: 5s
  ml:
    anomaly-detection:
      min-data-points: 10  # Menos datos requeridos
```

### Testing (Tests Automatizados)
```yaml
# application-test.yml
spring:
  r2dbc:
    url: r2dbc:h2:mem:///test;DB_CLOSE_DELAY=-1
    
  data:
    redis:
      host: localhost
      port: 6370  # Puerto diferente para tests

monitoring:
  time-series:
    enabled: false  # Deshabilitado en tests
  notifications:
    enabled: false  # No enviar notificaciones reales
```

### Integration Testing (Tests de Integración)
```yaml
# application-integration-test.yml  
spring:
  r2dbc:
    url: r2dbc:postgresql://localhost:5433/integration_test
    
monitoring:
  time-series:
    enabled: true
    url: http://localhost:8087  # InfluxDB de test
  notifications:
    channels:
      webhook:
        enabled: true
        url: http://localhost:3001/test-webhook
```

### Production (Producción)
```yaml
# application-production.yml
spring:
  r2dbc:
    url: r2dbc:postgresql://${DB_HOST:postgres}:5432/${DB_NAME:monitoring}
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
    
  data:
    redis:
      host: ${REDIS_HOST:redis}
      port: ${REDIS_PORT:6379}
      password: ${REDIS_PASSWORD}
      ssl:
        enabled: ${REDIS_SSL_ENABLED:false}
      
  kafka:
    bootstrap-servers: ${KAFKA_BROKERS:kafka:9092}
    security:
      protocol: ${KAFKA_SECURITY_PROTOCOL:PLAINTEXT}

monitoring:
  time-series:
    url: ${INFLUXDB_URL:http://influxdb:8086}
    token: ${INFLUXDB_TOKEN}
    org: ${INFLUXDB_ORG:monitoring}
    bucket: ${INFLUXDB_BUCKET:system-metrics}
    
  notifications:
    channels:
      slack:
        enabled: ${SLACK_ENABLED:true}
        webhook-url: ${SLACK_WEBHOOK_URL}
      teams:
        enabled: ${TEAMS_ENABLED:true}  
        webhook-url: ${TEAMS_WEBHOOK_URL}
      email:
        enabled: ${EMAIL_ENABLED:true}
        smtp:
          host: ${SMTP_HOST}
          port: ${SMTP_PORT:587}
          username: ${SMTP_USERNAME}
          password: ${SMTP_PASSWORD}
```

## 🔧 Configuración de Collectors

### HTTP Endpoints
```yaml
monitoring:
  collectors:
    http:
      endpoints:
        - name: "api-gateway"
          url: "https://api.company.com/health"
          method: "GET"
          interval: "PT1M"
          timeout-seconds: 10
          expected-status-code: 200
          headers:
            Authorization: "Bearer ${API_GATEWAY_TOKEN}"
            User-Agent: "Monitoring-Bot/1.0"
          ssl-verification: true
          follow-redirects: true
          tags: ["critical", "api", "gateway"]
          
        - name: "payment-service"
          url: "https://payments.company.com/api/health"
          method: "GET"
          interval: "PT30S"
          timeout-seconds: 5
          expected-status-code: 200
          content-check:
            type: "json"
            path: "$.status"
            expected-value: "healthy"
          tags: ["critical", "payments"]
```

### Database Monitoring
```yaml
monitoring:
  collectors:
    database:
      connections:
        - name: "main-postgres"
          url: "jdbc:postgresql://db-prod:5432/production"
          username: ${DB_MONITOR_USERNAME}
          password: ${DB_MONITOR_PASSWORD}
          interval: "PT2M"
          queries:
            - name: "active_connections"
              sql: |
                SELECT count(*) as value 
                FROM pg_stat_activity 
                WHERE state = 'active'
              threshold: 80
              
            - name: "slow_queries"
              sql: |
                SELECT count(*) as value 
                FROM pg_stat_statements 
                WHERE mean_time > 1000
              threshold: 5
              
            - name: "database_size"
              sql: |
                SELECT pg_database_size(current_database()) / 1024 / 1024 as value
              threshold: 10000  # 10GB
```

### JMX Monitoring
```yaml
monitoring:
  collectors:
    jmx:
      connections:
        - name: "app-server-1"
          service-url: "service:jmx:rmi:///jndi/rmi://app1:9999/jmxrmi"
          username: ${JMX_USERNAME}
          password: ${JMX_PASSWORD}
          interval: "PT1M"
          beans:
            - name: "heap_memory"
              object-name: "java.lang:type=Memory"
              attribute: "HeapMemoryUsage.used"
              threshold: 2147483648  # 2GB
              
            - name: "thread_count"
              object-name: "java.lang:type=Threading"  
              attribute: "ThreadCount"
              threshold: 200
              
            - name: "gc_time"
              object-name: "java.lang:type=GarbageCollector,name=G1 Young Generation"
              attribute: "CollectionTime"
              threshold: 1000
```

### Log Analysis
```yaml
monitoring:
  collectors:
    log:
      sources:
        - name: "application-errors"
          file-path: "/var/log/app/application.log"
          patterns:
            - name: "error_count"
              regex: "ERROR.*"
              interval: "PT1M"
              threshold: 10
              
            - name: "out_of_memory"
              regex: "OutOfMemoryError"
              interval: "PT1M"
              threshold: 1
              severity: "CRITICAL"
              
        - name: "nginx-errors"
          file-path: "/var/log/nginx/error.log"
          patterns:
            - name: "5xx_errors"
              regex: "HTTP/1.1\" 5[0-9][0-9]"
              interval: "PT30S"
              threshold: 5
```

## 🚨 Configuración de Alertas

### Reglas Básicas
```yaml
monitoring:
  alerting:
    rules:
      - id: "high-response-time"
        name: "High API Response Time"
        description: "API response time is above acceptable threshold"
        metric-name: "http.response.time"
        condition:
          operator: "GREATER_THAN"
          threshold: 3000
          evaluation-window: "PT5M"
          minimum-occurrences: 3
        severity: "WARNING"
        silence-period: "PT15M"
        tags: ["performance", "api"]
        
      - id: "database-connection-high"
        name: "High Database Connections"
        description: "Database connection count is dangerously high"
        metric-name: "database.active.connections"
        condition:
          operator: "GREATER_THAN"
          threshold: 80
          evaluation-window: "PT2M"
        severity: "CRITICAL"
        silence-period: "PT5M"
        escalation:
          - delay: "PT10M"
            channels: ["teams", "sms"]
```

### Reglas Avanzadas con Correlación
```yaml
monitoring:
  alerting:
    correlation-rules:
      - id: "service-degradation"
        name: "Service Degradation Pattern"
        description: "Multiple indicators of service degradation"
        conditions:
          - metric: "http.response.time"
            operator: "GREATER_THAN"
            threshold: 2000
          - metric: "database.query.time"
            operator: "GREATER_THAN"
            threshold: 500
          - metric: "jvm.memory.heap.used"
            operator: "GREATER_THAN_PERCENTAGE"
            threshold: 85
        correlation-window: "PT10M"
        minimum-matches: 2
        severity: "WARNING"
```

## 🔔 Configuración de Notificaciones

### Templates de Mensajes
```yaml
monitoring:
  notifications:
    templates:
      slack:
        warning: |
          :warning: *{{severity}}* - {{alert.name}}
          
          *System:* {{system.name}}
          *Metric:* {{metric.name}} = {{metric.value}} {{metric.unit}}
          *Threshold:* {{condition.threshold}}
          *Duration:* {{alert.duration}}
          
          <{{dashboard.url}}|View Dashboard>
          
        critical: |
          :rotating_light: *CRITICAL ALERT* - {{alert.name}}
          
          <!channel> Immediate attention required!
          
          *System:* {{system.name}}
          *Metric:* {{metric.name}} = {{metric.value}} {{metric.unit}}
          *Threshold:* {{condition.threshold}}
          *Started:* {{alert.started_at}}
          
          *Actions:*
          • Check system logs: `kubectl logs -f {{pod.name}}`
          • Scale if needed: `kubectl scale deployment {{deployment.name}} --replicas=5`
          
          <{{dashboard.url}}|Dashboard> | <{{runbook.url}}|Runbook>
          
      email:
        subject: "[{{severity}}] {{alert.name}} - {{system.name}}"
        html-template: |
          <html>
          <body style="font-family: Arial, sans-serif;">
            <div style="background-color: {{color}}; padding: 20px; border-radius: 5px;">
              <h2>{{severity}} Alert: {{alert.name}}</h2>
              <table>
                <tr><td><strong>System:</strong></td><td>{{system.name}}</td></tr>
                <tr><td><strong>Metric:</strong></td><td>{{metric.name}}</td></tr>
                <tr><td><strong>Current Value:</strong></td><td>{{metric.value}} {{metric.unit}}</td></tr>
                <tr><td><strong>Threshold:</strong></td><td>{{condition.threshold}}</td></tr>
                <tr><td><strong>Duration:</strong></td><td>{{alert.duration}}</td></tr>
              </table>
              <p><a href="{{dashboard.url}}" style="background-color: #007cba; color: white; padding: 10px; text-decoration: none;">View Dashboard</a></p>
            </div>
          </body>
          </html>
```

### Canales y Escalamiento
```yaml
monitoring:
  notifications:
    channels:
      - name: "team-alerts"
        type: "slack"
        webhook-url: ${TEAM_SLACK_WEBHOOK}
        severities: ["WARNING", "CRITICAL"]
        
      - name: "ops-urgent"
        type: "teams"
        webhook-url: ${OPS_TEAMS_WEBHOOK}
        severities: ["CRITICAL"]
        
      - name: "on-call-sms"
        type: "sms" 
        recipients: [${ONCALL_PHONE_1}, ${ONCALL_PHONE_2}]
        severities: ["CRITICAL"]
        quiet-hours:
          enabled: false  # Always send for CRITICAL
          
      - name: "management-email"
        type: "email"
        recipients: ["manager@company.com", "director@company.com"]
        severities: ["CRITICAL"]
        escalation-delay: "PT30M"
```

## 🤖 Configuración de Machine Learning

### Detección de Anomalías
```yaml
monitoring:
  ml:
    anomaly-detection:
      enabled: true
      models:
        - name: "response-time-anomaly"
          metric-pattern: "http.response.time.*"
          algorithm: "isolation-forest"
          training-period: "P7D"  # 7 días
          sensitivity: 0.95
          min-data-points: 100
          retrain-interval: "P1D"
          
        - name: "resource-usage-anomaly"
          metric-pattern: "system.(cpu|memory).*"
          algorithm: "statistical"
          sensitivity: 0.90
          seasonal-period: "P1D"  # Patrón diario
          
    trend-analysis:
      enabled: true
      analysis-window: "P30D"
      alert-on-degradation: true
      degradation-threshold: 0.15  # 15% degradación
```

## 🔒 Configuración de Seguridad

### API Security
```yaml
security:
  api:
    enabled: true
    jwt:
      secret: ${JWT_SECRET}
      expiration: "PT1H"
    endpoints:
      - path: "/api/dashboard/**"
        method: "GET"
        roles: ["VIEWER", "ADMIN"]
      - path: "/api/config/**"
        method: ["POST", "PUT", "DELETE"]
        roles: ["ADMIN"]
        
  cors:
    allowed-origins: ${CORS_ALLOWED_ORIGINS:http://localhost:3000}
    allowed-methods: ["GET", "POST", "PUT", "DELETE"]
    allowed-headers: ["Content-Type", "Authorization"]
    
  ssl:
    enabled: ${SSL_ENABLED:false}
    key-store: ${SSL_KEYSTORE_PATH}
    key-store-password: ${SSL_KEYSTORE_PASSWORD}
```

### Secrets Management
```yaml
# Para HashiCorp Vault
vault:
  enabled: ${VAULT_ENABLED:false}
  host: ${VAULT_HOST:vault}
  port: ${VAULT_PORT:8200}
  scheme: ${VAULT_SCHEME:http}
  authentication: TOKEN
  token: ${VAULT_TOKEN}
  
# Para Azure Key Vault  
azure:
  keyvault:
    enabled: ${AZURE_KEYVAULT_ENABLED:false}
    uri: ${AZURE_KEYVAULT_URI}
    client-id: ${AZURE_CLIENT_ID}
    client-key: ${AZURE_CLIENT_KEY}
    tenant-id: ${AZURE_TENANT_ID}
```

## 📊 Configuración de Métricas

### Custom Metrics
```yaml
management:
  metrics:
    tags:
      application: monitoring-bot
      environment: ${ENVIRONMENT:development}
      version: ${BUILD_VERSION:unknown}
    export:
      prometheus:
        enabled: true
        step: "PT15S"
      influx:
        enabled: true
        uri: ${INFLUXDB_URL:http://influxdb:8086}
        token: ${INFLUXDB_TOKEN}
        org: ${INFLUXDB_ORG:monitoring}
        bucket: ${INFLUXDB_BUCKET:app-metrics}
        step: "PT30S"
```

## 🚀 Configuración de Performance

### Threading y Concurrencia
```yaml
monitoring:
  performance:
    collector-threads: ${COLLECTOR_THREADS:10}
    rule-evaluation-threads: ${RULE_THREADS:5}
    notification-threads: ${NOTIFICATION_THREADS:3}
    
  collectors:
    http:
      connection-pool-size: 20
      max-connections-per-route: 10
      connection-timeout: "PT5S"
      read-timeout: "PT10S"
      
  cache:
    metrics-ttl: "PT5M"
    rules-ttl: "PT1H"
    max-size: 10000
```

### Optimizaciones
```yaml
spring:
  webflux:
    multipart:
      max-in-memory-size: 1MB
      max-disk-usage-per-part: 10MB
      
  r2dbc:
    pool:
      initial-size: 5
      max-size: 20
      max-idle-time: "PT10M"
      validation-query: "SELECT 1"
```