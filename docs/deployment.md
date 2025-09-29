# Guía de Despliegue

## 🚀 Opciones de Despliegue

### 1. Docker Compose (Desarrollo/Testing)

#### Prerequisitos
- Docker 20.10+
- Docker Compose 2.0+
- 4GB RAM mínimo

#### Configuración Rápida
```bash
# Clonar repositorio
git clone <repository-url>
cd bot-monitoreo-alerta-sistemas-internos

# Configurar variables de entorno
cp .env.example .env
# Editar .env con tus configuraciones

# Iniciar toda la infraestructura
docker-compose up -d

# Verificar que todos los servicios estén ejecutándose
docker-compose ps
```

#### docker-compose.yml
```yaml
version: '3.8'

services:
  monitoring-bot:
    build: .
    ports:
      - "8080:8080"
    environment:
      - SPRING_PROFILES_ACTIVE=production
      - INFLUXDB_URL=http://influxdb:8086
      - INFLUXDB_TOKEN=${INFLUXDB_TOKEN}
      - DB_HOST=postgres
      - DB_USERNAME=monitoring
      - DB_PASSWORD=${DB_PASSWORD}
      - REDIS_HOST=redis
      - KAFKA_BROKERS=kafka:9092
      - SLACK_WEBHOOK_URL=${SLACK_WEBHOOK_URL}
      - TEAMS_WEBHOOK_URL=${TEAMS_WEBHOOK_URL}
    depends_on:
      - postgres
      - redis
      - influxdb
      - kafka
    volumes:
      - ./logs:/app/logs
    restart: unless-stopped
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:8080/actuator/health"]
      interval: 30s
      timeout: 10s
      retries: 3

  postgres:
    image: postgres:15-alpine
    environment:
      POSTGRES_DB: monitoring
      POSTGRES_USER: monitoring
      POSTGRES_PASSWORD: ${DB_PASSWORD}
    volumes:
      - postgres_data:/var/lib/postgresql/data
      - ./sql/init.sql:/docker-entrypoint-initdb.d/init.sql
    ports:
      - "5432:5432"
    restart: unless-stopped

  redis:
    image: redis:7-alpine
    command: redis-server --requirepass ${REDIS_PASSWORD}
    volumes:
      - redis_data:/data
    ports:
      - "6379:6379"
    restart: unless-stopped

  influxdb:
    image: influxdb:2.7-alpine
    environment:
      DOCKER_INFLUXDB_INIT_MODE: setup
      DOCKER_INFLUXDB_INIT_USERNAME: admin
      DOCKER_INFLUXDB_INIT_PASSWORD: ${INFLUXDB_PASSWORD}
      DOCKER_INFLUXDB_INIT_ORG: monitoring
      DOCKER_INFLUXDB_INIT_BUCKET: system-metrics
      DOCKER_INFLUXDB_INIT_ADMIN_TOKEN: ${INFLUXDB_TOKEN}
    volumes:
      - influxdb_data:/var/lib/influxdb2
    ports:
      - "8086:8086"
    restart: unless-stopped

  kafka:
    image: confluentinc/cp-kafka:7.4.0
    environment:
      KAFKA_BROKER_ID: 1
      KAFKA_ZOOKEEPER_CONNECT: zookeeper:2181
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://kafka:9092
      KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1
      KAFKA_AUTO_CREATE_TOPICS_ENABLE: true
    depends_on:
      - zookeeper
    volumes:
      - kafka_data:/var/lib/kafka/data
    restart: unless-stopped

  zookeeper:
    image: confluentinc/cp-zookeeper:7.4.0
    environment:
      ZOOKEEPER_CLIENT_PORT: 2181
      ZOOKEEPER_TICK_TIME: 2000
    volumes:
      - zookeeper_data:/var/lib/zookeeper/data
      - zookeeper_logs:/var/lib/zookeeper/log
    restart: unless-stopped

  grafana:
    image: grafana/grafana:10.1.0
    environment:
      GF_SECURITY_ADMIN_PASSWORD: ${GRAFANA_PASSWORD}
      GF_INSTALL_PLUGINS: grafana-clock-panel,grafana-simple-json-datasource
    volumes:
      - grafana_data:/var/lib/grafana
      - ./grafana/dashboards:/etc/grafana/provisioning/dashboards
      - ./grafana/datasources:/etc/grafana/provisioning/datasources
    ports:
      - "3000:3000"
    depends_on:
      - influxdb
    restart: unless-stopped

volumes:
  postgres_data:
  redis_data:
  influxdb_data:
  kafka_data:
  zookeeper_data:
  zookeeper_logs:
  grafana_data:
```

### 2. Kubernetes (Producción)

#### Prerequisitos
- Kubernetes 1.25+
- kubectl configurado
- Helm 3.0+ (opcional)
- Storage class configurado
- LoadBalancer o Ingress Controller

#### Namespace y Recursos Base
```bash
# Crear namespace
kubectl create namespace monitoring-system

# Aplicar todos los manifiestos
kubectl apply -f k8s/ -n monitoring-system
```

#### ConfigMaps y Secrets
```yaml
# k8s/configmap.yaml
apiVersion: v1
kind: ConfigMap
metadata:
  name: monitoring-bot-config
  namespace: monitoring-system
data:
  application.yml: |
    spring:
      profiles:
        active: production
    monitoring:
      collectors:
        http:
          default-interval: PT1M
      alerting:
        evaluation-interval: PT30S
      notifications:
        enabled: true
    logging:
      level:
        com.monitoring.bot: INFO
    management:
      endpoints:
        web:
          exposure:
            include: health,metrics,prometheus

---
apiVersion: v1
kind: Secret
metadata:
  name: monitoring-bot-secrets
  namespace: monitoring-system
type: Opaque
data:
  # Base64 encoded values
  influxdb-token: <base64-encoded-token>
  db-password: <base64-encoded-password>
  redis-password: <base64-encoded-password>
  slack-webhook: <base64-encoded-webhook-url>
  teams-webhook: <base64-encoded-webhook-url>
  smtp-password: <base64-encoded-smtp-password>
  twilio-auth-token: <base64-encoded-twilio-token>
```

#### Deployment Principal
```yaml
# k8s/deployment.yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: monitoring-bot
  namespace: monitoring-system
  labels:
    app: monitoring-bot
    version: v1.0.0
spec:
  replicas: 2
  selector:
    matchLabels:
      app: monitoring-bot
  template:
    metadata:
      labels:
        app: monitoring-bot
    spec:
      containers:
      - name: monitoring-bot
        image: monitoring-bot:1.0.0
        ports:
        - containerPort: 8080
          name: http
        env:
        - name: SPRING_PROFILES_ACTIVE
          value: "production"
        - name: INFLUXDB_URL
          value: "http://influxdb:8086"
        - name: INFLUXDB_TOKEN
          valueFrom:
            secretKeyRef:
              name: monitoring-bot-secrets
              key: influxdb-token
        - name: DB_HOST
          value: "postgresql"
        - name: DB_USERNAME
          value: "monitoring"
        - name: DB_PASSWORD
          valueFrom:
            secretKeyRef:
              name: monitoring-bot-secrets
              key: db-password
        - name: REDIS_HOST
          value: "redis"
        - name: REDIS_PASSWORD
          valueFrom:
            secretKeyRef:
              name: monitoring-bot-secrets
              key: redis-password
        - name: KAFKA_BROKERS
          value: "kafka:9092"
        - name: SLACK_WEBHOOK_URL
          valueFrom:
            secretKeyRef:
              name: monitoring-bot-secrets
              key: slack-webhook
        - name: TEAMS_WEBHOOK_URL
          valueFrom:
            secretKeyRef:
              name: monitoring-bot-secrets
              key: teams-webhook
        resources:
          limits:
            memory: "1Gi"
            cpu: "500m"
          requests:
            memory: "512Mi"
            cpu: "250m"
        livenessProbe:
          httpGet:
            path: /actuator/health
            port: 8080
          initialDelaySeconds: 60
          periodSeconds: 30
          timeoutSeconds: 10
        readinessProbe:
          httpGet:
            path: /actuator/health/readiness
            port: 8080
          initialDelaySeconds: 30
          periodSeconds: 10
          timeoutSeconds: 5
        volumeMounts:
        - name: config-volume
          mountPath: /app/config
        - name: logs-volume
          mountPath: /app/logs
      volumes:
      - name: config-volume
        configMap:
          name: monitoring-bot-config
      - name: logs-volume
        emptyDir: {}
      imagePullSecrets:
      - name: registry-secret
```

#### Servicios y Networking
```yaml
# k8s/service.yaml
apiVersion: v1
kind: Service
metadata:
  name: monitoring-bot-service
  namespace: monitoring-system
  labels:
    app: monitoring-bot
spec:
  type: LoadBalancer
  ports:
  - port: 80
    targetPort: 8080
    name: http
  selector:
    app: monitoring-bot

---
# k8s/ingress.yaml
apiVersion: networking.k8s.io/v1
kind: Ingress
metadata:
  name: monitoring-bot-ingress
  namespace: monitoring-system
  annotations:
    kubernetes.io/ingress.class: nginx
    cert-manager.io/cluster-issuer: letsencrypt-prod
    nginx.ingress.kubernetes.io/rewrite-target: /
    nginx.ingress.kubernetes.io/ssl-redirect: "true"
spec:
  tls:
  - hosts:
    - monitoring.company.com
    secretName: monitoring-bot-tls
  rules:
  - host: monitoring.company.com
    http:
      paths:
      - path: /
        pathType: Prefix
        backend:
          service:
            name: monitoring-bot-service
            port:
              number: 80
```

#### Base de Datos PostgreSQL
```yaml
# k8s/postgres.yaml
apiVersion: apps/v1
kind: StatefulSet
metadata:
  name: postgresql
  namespace: monitoring-system
spec:
  serviceName: postgresql
  replicas: 1
  selector:
    matchLabels:
      app: postgresql
  template:
    metadata:
      labels:
        app: postgresql
    spec:
      containers:
      - name: postgresql
        image: postgres:15-alpine
        ports:
        - containerPort: 5432
        env:
        - name: POSTGRES_DB
          value: monitoring
        - name: POSTGRES_USER
          value: monitoring
        - name: POSTGRES_PASSWORD
          valueFrom:
            secretKeyRef:
              name: monitoring-bot-secrets
              key: db-password
        volumeMounts:
        - name: postgresql-storage
          mountPath: /var/lib/postgresql/data
        resources:
          limits:
            memory: "2Gi"
            cpu: "1"
          requests:
            memory: "1Gi"
            cpu: "500m"
  volumeClaimTemplates:
  - metadata:
      name: postgresql-storage
    spec:
      accessModes: ["ReadWriteOnce"]
      resources:
        requests:
          storage: 20Gi
```

### 3. Docker Standalone

#### Construcción de Imagen
```bash
# Construir imagen optimizada
docker build -t monitoring-bot:1.0.0 .

# Construir imagen nativa (GraalVM)
docker build -f Dockerfile.native -t monitoring-bot:1.0.0-native .
```

#### Dockerfile Optimizado
```dockerfile
# Build stage
FROM gradle:8.7-jdk17-alpine AS builder
WORKDIR /app
COPY build.gradle settings.gradle ./
COPY src src
RUN gradle clean build -x test --no-daemon

# Runtime stage
FROM openjdk:17-jre-alpine
WORKDIR /app

# Add non-root user
RUN addgroup -g 1000 monitoring && \
    adduser -D -s /bin/sh -u 1000 -G monitoring monitoring

# Install curl for health checks
RUN apk add --no-cache curl

# Copy artifact
COPY --from=builder /app/build/libs/bot-monitoreo-alerta-sistemas-1.0.0.jar app.jar

# Create directories and set permissions
RUN mkdir -p /app/logs /app/config && \
    chown -R monitoring:monitoring /app

USER monitoring

# Health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
  CMD curl -f http://localhost:8080/actuator/health || exit 1

EXPOSE 8080

ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
```

#### Ejecución Manual
```bash
# Crear red personalizada
docker network create monitoring-network

# Ejecutar PostgreSQL
docker run -d \
  --name postgres \
  --network monitoring-network \
  -e POSTGRES_DB=monitoring \
  -e POSTGRES_USER=monitoring \
  -e POSTGRES_PASSWORD=your-password \
  -v postgres_data:/var/lib/postgresql/data \
  postgres:15-alpine

# Ejecutar Redis
docker run -d \
  --name redis \
  --network monitoring-network \
  -v redis_data:/data \
  redis:7-alpine redis-server --requirepass your-redis-password

# Ejecutar InfluxDB
docker run -d \
  --name influxdb \
  --network monitoring-network \
  -e DOCKER_INFLUXDB_INIT_MODE=setup \
  -e DOCKER_INFLUXDB_INIT_USERNAME=admin \
  -e DOCKER_INFLUXDB_INIT_PASSWORD=your-influx-password \
  -e DOCKER_INFLUXDB_INIT_ORG=monitoring \
  -e DOCKER_INFLUXDB_INIT_BUCKET=system-metrics \
  -e DOCKER_INFLUXDB_INIT_ADMIN_TOKEN=your-influx-token \
  -v influxdb_data:/var/lib/influxdb2 \
  influxdb:2.7-alpine

# Ejecutar el Bot de Monitoreo
docker run -d \
  --name monitoring-bot \
  --network monitoring-network \
  -p 8080:8080 \
  -e SPRING_PROFILES_ACTIVE=production \
  -e INFLUXDB_URL=http://influxdb:8086 \
  -e INFLUXDB_TOKEN=your-influx-token \
  -e DB_HOST=postgres \
  -e DB_PASSWORD=your-password \
  -e REDIS_HOST=redis \
  -e REDIS_PASSWORD=your-redis-password \
  -e SLACK_WEBHOOK_URL=your-slack-webhook \
  -v ./logs:/app/logs \
  monitoring-bot:1.0.0
```

## 🔧 Configuraciones de Producción

### Variables de Entorno Requeridas
```bash
# Base de datos
DB_HOST=your-postgres-host
DB_USERNAME=monitoring
DB_PASSWORD=secure-password

# InfluxDB
INFLUXDB_URL=http://your-influxdb:8086
INFLUXDB_TOKEN=your-secure-token
INFLUXDB_ORG=monitoring
INFLUXDB_BUCKET=system-metrics

# Redis
REDIS_HOST=your-redis-host
REDIS_PASSWORD=secure-redis-password
REDIS_SSL_ENABLED=false

# Kafka
KAFKA_BROKERS=your-kafka:9092
KAFKA_SECURITY_PROTOCOL=PLAINTEXT

# Notificaciones
SLACK_WEBHOOK_URL=https://hooks.slack.com/your-webhook
TEAMS_WEBHOOK_URL=https://your-teams-webhook
SMTP_HOST=smtp.company.com
SMTP_USERNAME=monitoring@company.com
SMTP_PASSWORD=secure-email-password
TWILIO_ACCOUNT_SID=your-twilio-sid
TWILIO_AUTH_TOKEN=your-twilio-token
TWILIO_FROM_NUMBER=+1234567890

# Seguridad
JWT_SECRET=very-secure-jwt-secret-key-change-this
SSL_ENABLED=true
SSL_KEYSTORE_PATH=/app/config/keystore.p12
SSL_KEYSTORE_PASSWORD=keystore-password

# Configuraciones adicionales
ENVIRONMENT=production
BUILD_VERSION=1.0.0
CORS_ALLOWED_ORIGINS=https://dashboard.company.com
```

### Optimizaciones JVM
```bash
# Variables para contenedores
JAVA_OPTS="-XX:+UseContainerSupport \
           -XX:MaxRAMPercentage=75.0 \
           -XX:+UseG1GC \
           -XX:+UseStringDeduplication \
           -XX:+OptimizeStringConcat \
           -Djava.security.egd=file:/dev/./urandom"

# Para máquinas virtuales dedicadas
JAVA_OPTS="-Xms2g -Xmx4g \
           -XX:+UseG1GC \
           -XX:MaxGCPauseMillis=200 \
           -XX:+UnlockExperimentalVMOptions \
           -XX:+UseJVMCICompiler"
```

## 📊 Monitoreo del Despliegue

### Health Checks
```bash
# Verificar salud general
curl http://localhost:8080/actuator/health

# Verificar componentes específicos
curl http://localhost:8080/actuator/health/db
curl http://localhost:8080/actuator/health/redis
curl http://localhost:8080/actuator/health/influxdb

# Métricas de la aplicación
curl http://localhost:8080/actuator/metrics
curl http://localhost:8080/actuator/prometheus
```

### Logs y Troubleshooting
```bash
# Docker Compose
docker-compose logs -f monitoring-bot
docker-compose logs --tail=100 monitoring-bot

# Kubernetes
kubectl logs -f deployment/monitoring-bot -n monitoring-system
kubectl logs --previous deployment/monitoring-bot -n monitoring-system

# Docker standalone
docker logs -f monitoring-bot
```

### Métricas de Performance
```bash
# CPU y memoria
curl http://localhost:8080/actuator/metrics/system.cpu.usage
curl http://localhost:8080/actuator/metrics/jvm.memory.used

# Métricas específicas del bot
curl http://localhost:8080/actuator/metrics/monitoring.alerts.active
curl http://localhost:8080/actuator/metrics/monitoring.collectors.success.rate
```

## 🔄 Procedimientos de Mantenimiento

### Backup de Datos
```bash
# PostgreSQL backup
docker exec postgres pg_dump -U monitoring monitoring > backup_$(date +%Y%m%d).sql

# InfluxDB backup
docker exec influxdb influx backup /tmp/backup
docker cp influxdb:/tmp/backup ./influxdb_backup_$(date +%Y%m%d)

# Redis backup
docker exec redis redis-cli --rdb /data/dump.rdb
```

### Actualizaciones
```bash
# Docker Compose - Rolling update
docker-compose pull monitoring-bot
docker-compose up -d monitoring-bot

# Kubernetes - Rolling update
kubectl set image deployment/monitoring-bot monitoring-bot=monitoring-bot:1.1.0 -n monitoring-system
kubectl rollout status deployment/monitoring-bot -n monitoring-system

# Rollback si hay problemas
kubectl rollout undo deployment/monitoring-bot -n monitoring-system
```

### Scaling
```bash
# Docker Compose (horizontal scaling)
docker-compose up -d --scale monitoring-bot=3

# Kubernetes
kubectl scale deployment monitoring-bot --replicas=5 -n monitoring-system

# Auto-scaling en Kubernetes
kubectl autoscale deployment monitoring-bot --cpu-percent=70 --min=2 --max=10 -n monitoring-system
```

## 🚨 Alertas y Monitoring del Sistema

### Configurar Alertas del Propio Sistema
```yaml
# Configuración para monitorear el bot mismo
monitoring:
  self-monitoring:
    enabled: true
    collectors:
      - name: "bot-health-check"
        url: "http://localhost:8080/actuator/health"
        interval: "PT1M"
      - name: "bot-metrics-check"
        url: "http://localhost:8080/actuator/metrics"
        interval: "PT2M"
    alert-rules:
      - name: "Bot Memory Usage High"
        metric: "jvm.memory.used"
        threshold: 1073741824  # 1GB
        severity: "WARNING"
      - name: "Bot CPU Usage High"
        metric: "system.cpu.usage"
        threshold: 0.8  # 80%
        severity: "WARNING"
```

Este despliegue está diseñado para ser robusto, escalable y fácil de mantener en producción. Cada opción incluye health checks, logging apropiado y configuraciones de seguridad.