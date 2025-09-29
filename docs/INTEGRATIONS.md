# Documentación de Integraciones Externas

## 🔗 Sistemas Externos con los que Interactúa el Bot

### 1. 📊 Bases de Datos y Almacenamiento

#### InfluxDB - Series Temporales
```yaml
# Configuración en application.yml
monitoring:
  time-series:
    url: http://influxdb:8086
    token: ${INFLUXDB_TOKEN}
    org: monitoring
    bucket: system-metrics
    retention-policy: "30d"
```

**Endpoints utilizados:**
- `POST /api/v2/write` - Envío de métricas
- `POST /api/v2/query` - Consulta de datos históricos
- `GET /api/v2/health` - Health check

**Datos enviados:**
- Métricas de endpoints HTTP (response time, status code)
- Métricas de bases de datos (connections, query time)
- Métricas JMX (memoria, threads, GC)
- Alertas generadas y resueltas

#### PostgreSQL - Configuración del Sistema
```yaml
spring:
  r2dbc:
    url: r2dbc:postgresql://postgres:5432/monitoring
    username: ${DB_USERNAME:monitoring}
    password: ${DB_PASSWORD}
```

**Tablas utilizadas:**
- `collectors` - Configuración de recolectores
- `alert_rules` - Reglas de alertas
- `notifications` - Historial de notificaciones
- `ml_models` - Modelos de machine learning

#### Redis - Cache y Estado
```yaml
spring:
  data:
    redis:
      host: redis
      port: 6379
      password: ${REDIS_PASSWORD}
```

**Uso:**
- Cache de métricas recientes (TTL: 5 minutos)
- Estado de alertas activas
- Supresión temporal de alertas (silence periods)
- Correlación de eventos

### 2. 📨 Servicios de Mensajería

#### Apache Kafka - Streaming de Eventos
```yaml
spring:
  kafka:
    bootstrap-servers: kafka:9092
    producer:
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.springframework.kafka.support.serializer.JsonSerializer
```

**Topics utilizados:**
- `monitoring.metrics` - Stream de métricas recolectadas
- `monitoring.alerts` - Stream de alertas generadas
- `monitoring.notifications` - Stream de notificaciones enviadas

### 3. 🔔 Servicios de Notificación

#### Slack - Notificaciones en Canales
```yaml
notifications:
  slack:
    webhook-url: ${SLACK_WEBHOOK_URL}
    default-channel: "#monitoring-alerts"
    username: "Monitoring Bot"
    icon-emoji: ":warning:"
```

**API utilizada:**
- `POST {webhook-url}` - Envío de mensajes

**Formato de mensaje:**
```json
{
  "channel": "#monitoring-alerts",
  "username": "Monitoring Bot",
  "text": "Alert: High Response Time",
  "attachments": [{
    "color": "danger",
    "fields": [{
      "title": "Severity",
      "value": "WARNING",
      "short": true
    }]
  }]
}
```

#### Microsoft Teams - Notificaciones Corporativas
```yaml
notifications:
  teams:
    webhook-url: ${TEAMS_WEBHOOK_URL}
    card-title: "System Alert"
    theme-color: "FF0000"
```

**API utilizada:**
- `POST {webhook-url}` - Envío de Adaptive Cards

**Formato de mensaje:**
```json
{
  "@type": "MessageCard",
  "@context": "https://schema.org/extensions",
  "themeColor": "FF0000",
  "summary": "System Alert",
  "sections": [{
    "activityTitle": "High Response Time Detected",
    "facts": [{
      "name": "System",
      "value": "API Gateway"
    }]
  }]
}
```

#### SMTP - Email Notifications
```yaml
notifications:
  email:
    smtp:
      host: ${SMTP_HOST:smtp.gmail.com}
      port: ${SMTP_PORT:587}
      username: ${SMTP_USERNAME}
      password: ${SMTP_PASSWORD}
      auth: true
      starttls-enable: true
```

**Funcionalidad:**
- Templates HTML personalizables
- Attachments con gráficos de métricas
- Escalamiento por severidad

#### SMS - Twilio Integration
```yaml
notifications:
  sms:
    twilio:
      account-sid: ${TWILIO_ACCOUNT_SID}
      auth-token: ${TWILIO_AUTH_TOKEN}
      from-number: ${TWILIO_FROM_NUMBER}
```

**API utilizada:**
- `POST /2010-04-01/Accounts/{AccountSid}/Messages.json`

### 4. 🌐 Sistemas Monitoreados

#### HTTP/REST APIs
```yaml
collectors:
  http:
    endpoints:
      - name: "payment-api"
        url: "https://api.payment.company.com/health"
        method: "GET"
        headers:
          Authorization: "Bearer ${PAYMENT_API_TOKEN}"
        timeout: 5s
        interval: 30s
```

**Verificaciones realizadas:**
- Status HTTP (200, 404, 500, etc.)
- Response time
- Content validation (JSON schema, text patterns)
- SSL certificate expiration
- DNS resolution time

#### Bases de Datos Monitoreadas
```yaml
collectors:
  database:
    connections:
      - name: "main-database"
        url: "jdbc:postgresql://db:5432/production"
        username: ${DB_MONITOR_USER}
        password: ${DB_MONITOR_PASS}
        queries:
          - name: "active_connections"
            sql: "SELECT count(*) FROM pg_stat_activity WHERE state = 'active'"
          - name: "slow_queries"
            sql: "SELECT count(*) FROM pg_stat_statements WHERE mean_time > 1000"
```

#### JMX - Aplicaciones Java
```yaml
collectors:
  jmx:
    connections:
      - name: "app-server"
        service-url: "service:jmx:rmi:///jndi/rmi://app-server:9999/jmxrmi"
        username: ${JMX_USERNAME}
        password: ${JMX_PASSWORD}
        beans:
          - "java.lang:type=Memory"
          - "java.lang:type=GarbageCollector,name=*"
          - "java.lang:type=Threading"
```

#### SNMP - Dispositivos de Red
```yaml
collectors:
  snmp:
    devices:
      - name: "router-main"
        host: "192.168.1.1"
        port: 161
        community: ${SNMP_COMMUNITY}
        version: "v2c"
        oids:
          - name: "cpu_usage"
            oid: "1.3.6.1.4.1.9.9.109.1.1.1.1.7"
          - name: "memory_usage"
            oid: "1.3.6.1.4.1.9.9.48.1.1.1.5"
```

### 5. 📊 Herramientas de Observabilidad

#### Prometheus - Métricas
```yaml
management:
  endpoint:
    prometheus:
      enabled: true
  endpoints:
    web:
      exposure:
        include: prometheus,health,info,metrics
```

**Métricas expuestas:**
- `monitoring_alerts_total` - Total de alertas generadas
- `monitoring_collection_duration_seconds` - Tiempo de recolección
- `monitoring_notification_success_total` - Notificaciones exitosas

#### Jaeger - Trazabilidad Distribuida
```yaml
opentracing:
  jaeger:
    service-name: monitoring-bot
    sampler:
      type: const
      param: 1
    sender:
      endpoint: http://jaeger:14268/api/traces
```

#### Grafana - Dashboards
```yaml
grafana:
  datasources:
    - name: InfluxDB
      url: http://influxdb:8086
    - name: Prometheus
      url: http://prometheus:9090
```

## 🔒 Autenticación y Seguridad

### API Keys y Tokens
```bash
# Variables de entorno requeridas
export INFLUXDB_TOKEN=your-influxdb-token
export SLACK_WEBHOOK_URL=your-slack-webhook
export TEAMS_WEBHOOK_URL=your-teams-webhook
export TWILIO_ACCOUNT_SID=your-twilio-sid
export TWILIO_AUTH_TOKEN=your-twilio-token
export SMTP_PASSWORD=your-email-password
export DB_PASSWORD=your-database-password
export REDIS_PASSWORD=your-redis-password
```

### Configuración de Secretos
```yaml
# Para Kubernetes
apiVersion: v1
kind: Secret
metadata:
  name: monitoring-secrets
type: Opaque
data:
  influxdb-token: <base64-encoded>
  slack-webhook: <base64-encoded>
  db-password: <base64-encoded>
```

## 🚨 Manejo de Errores de Integración

### Estrategias de Resilencia
- **Retry Policy**: 3 reintentos con backoff exponencial
- **Circuit Breaker**: Protección contra servicios no disponibles
- **Fallback**: Almacenamiento local cuando servicios externos fallan
- **Health Checks**: Monitoreo continuo de conectividad

### Logs de Integración
```json
{
  "timestamp": "2025-09-28T10:30:00Z",
  "level": "ERROR",
  "logger": "com.monitoring.integration.SlackNotifier",
  "message": "Failed to send notification to Slack",
  "integration": "slack",
  "webhook_url": "https://hooks.slack.com/...",
  "http_status": 429,
  "retry_count": 2,
  "trace_id": "abc123"
}
```

## 📋 Checklist de Configuración

### Antes del Despliegue
- [ ] InfluxDB configurado y accesible
- [ ] PostgreSQL con esquema inicializado
- [ ] Redis disponible y configurado
- [ ] Kafka topics creados
- [ ] Webhooks de Slack/Teams configurados
- [ ] SMTP credentials válidas
- [ ] Twilio account configurado (si SMS está habilitado)
- [ ] Sistemas target accesibles desde el bot
- [ ] Certificados SSL válidos
- [ ] Secrets management configurado

### Testing de Integraciones
```bash
# Test InfluxDB
curl -H "Authorization: Token ${INFLUXDB_TOKEN}" \
     http://localhost:8086/api/v2/health

# Test Slack webhook
curl -X POST -H 'Content-type: application/json' \
     --data '{"text":"Test message"}' \
     ${SLACK_WEBHOOK_URL}

# Test database connection  
curl http://localhost:8080/actuator/health/db
```