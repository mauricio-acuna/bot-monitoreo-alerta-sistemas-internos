# Documentación de APIs REST

## 📋 Overview de la API

El sistema expone una API REST completa para gestión, configuración y monitoreo. Todas las rutas están bajo `/api` y requieren autenticación JWT (excepto health checks).

**Base URL**: `http://localhost:8080/api`  
**Content-Type**: `application/json`  
**Authentication**: `Bearer {jwt-token}` (header Authorization)

## 🔐 Autenticación

### Obtener Token
```http
POST /api/auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "<local-secret>"
}
```

**Response:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "expires_in": 3600,
  "user": {
    "username": "admin",
    "roles": ["ADMIN"]
  }
}
```

## 📊 Dashboard APIs

### Vista General del Sistema
```http
GET /api/dashboard/overview
Authorization: Bearer {token}
```

**Response:**
```json
{
  "status": "HEALTHY",
  "collectors": {
    "total": 15,
    "active": 14,
    "failed": 1
  },
  "alerts": {
    "active": 3,
    "warning": 2,
    "critical": 1
  },
  "metrics": {
    "collected_last_hour": 1250,
    "average_response_time": 145
  },
  "uptime": "P2DT14H30M"
}
```

### Alertas Activas
```http
GET /api/dashboard/alerts/active
GET /api/dashboard/alerts/active?severity=CRITICAL
GET /api/dashboard/alerts/active?system=payment-api
```

**Response:**
```json
{
  "alerts": [
    {
      "id": "alert-123",
      "name": "High Response Time",
      "severity": "WARNING",
      "system": "payment-api",
      "metric": {
        "name": "http.response.time",
        "current_value": 3500,
        "threshold": 3000,
        "unit": "ms"
      },
      "started_at": "2025-09-28T10:15:00Z",
      "duration": "PT25M",
      "status": "ACTIVE",
      "notifications_sent": 2
    }
  ],
  "total": 3,
  "by_severity": {
    "CRITICAL": 1,
    "WARNING": 2,
    "INFO": 0
  }
}
```

### Métricas en Tiempo Real
```http
GET /api/dashboard/metrics/realtime
GET /api/dashboard/metrics/realtime?systems=payment-api,user-service
GET /api/dashboard/metrics/realtime?metrics=http.response.time,database.connections
```

**Response:**
```json
{
  "timestamp": "2025-09-28T10:30:00Z",
  "metrics": [
    {
      "system": "payment-api",
      "name": "http.response.time",
      "value": 245,
      "unit": "ms",
      "tags": ["api", "critical"],
      "trend": "STABLE"
    },
    {
      "system": "main-database",
      "name": "active_connections",
      "value": 42,
      "unit": "count",
      "tags": ["database"],
      "trend": "INCREASING"
    }
  ]
}
```

### Estado de Salud de Sistemas
```http
GET /api/dashboard/health
GET /api/dashboard/health/{system-name}
```

**Response:**
```json
{
  "systems": [
    {
      "name": "payment-api",
      "status": "HEALTHY",
      "last_check": "2025-09-28T10:29:30Z",
      "response_time": 156,
      "uptime_percentage": 99.95,
      "checks": {
        "connectivity": "PASS",
        "response_time": "PASS",
        "ssl_certificate": "PASS",
        "content_validation": "PASS"
      }
    }
  ]
}
```

## ⚙️ Configuración de Collectors

### Listar Collectors
```http
GET /api/config/collectors
GET /api/config/collectors?type=http
GET /api/config/collectors?enabled=true
```

**Response:**
```json
{
  "collectors": [
    {
      "id": "collector-123",
      "name": "payment-api-health",
      "type": "http",
      "enabled": true,
      "interval": "PT1M",
      "configuration": {
        "url": "https://api.payments.com/health",
        "method": "GET",
        "timeout": 5000,
        "expected_status": 200
      },
      "tags": ["critical", "payments"],
      "created_at": "2025-09-20T09:00:00Z",
      "last_run": "2025-09-28T10:29:00Z",
      "status": "ACTIVE"
    }
  ],
  "total": 15,
  "by_type": {
    "http": 8,
    "database": 4,
    "jmx": 2,
    "log": 1
  }
}
```

### Crear Collector
```http
POST /api/config/collectors
Content-Type: application/json
Authorization: Bearer {token}

{
  "name": "new-api-monitor",
  "type": "http",
  "enabled": true,
  "interval": "PT30S",
  "configuration": {
    "url": "https://api.newservice.com/health",
    "method": "GET",
    "timeout": 10000,
    "expected_status": 200,
    "headers": {
      "Authorization": "Bearer api-token-here",
      "User-Agent": "Monitoring-Bot/1.0"
    },
    "ssl_verification": true,
    "follow_redirects": true,
    "content_check": {
      "type": "json",
      "path": "$.status",
      "expected": "ok"
    }
  },
  "tags": ["api", "new-service"],
  "metadata": {
    "owner": "backend-team",
    "environment": "production",
    "criticality": "medium"
  }
}
```

**Response:**
```json
{
  "id": "collector-456",
  "message": "Collector created successfully",
  "status": "CREATED"
}
```

### Actualizar Collector
```http
PUT /api/config/collectors/{collector-id}
Content-Type: application/json

{
  "name": "updated-api-monitor",
  "interval": "PT2M",
  "configuration": {
    "url": "https://api.newservice.com/v2/health",
    "timeout": 15000
  }
}
```

### Eliminar Collector
```http
DELETE /api/config/collectors/{collector-id}
```

## 🚨 Gestión de Reglas de Alertas

### Listar Reglas
```http
GET /api/config/alert-rules
GET /api/config/alert-rules?severity=CRITICAL
GET /api/config/alert-rules?enabled=true
```

**Response:**
```json
{
  "rules": [
    {
      "id": "rule-789",
      "name": "High Response Time Alert",
      "description": "Alert when API response time exceeds threshold",
      "enabled": true,
      "metric_name": "http.response.time",
      "condition": {
        "operator": "GREATER_THAN",
        "threshold": 3000,
        "evaluation_window": "PT5M",
        "minimum_occurrences": 3
      },
      "severity": "WARNING",
      "silence_period": "PT15M",
      "tags": ["performance", "api"],
      "notifications": {
        "channels": ["slack", "email"],
        "escalation": [
          {
            "delay": "PT10M",
            "channels": ["teams", "sms"]
          }
        ]
      },
      "created_at": "2025-09-20T10:00:00Z",
      "last_triggered": "2025-09-28T09:45:00Z",
      "trigger_count": 12
    }
  ]
}
```

### Crear Regla de Alerta
```http
POST /api/config/alert-rules
Content-Type: application/json

{
  "name": "Database Connection Alert",
  "description": "Alert when database connections are too high",
  "enabled": true,
  "metric_name": "database.active_connections",
  "condition": {
    "operator": "GREATER_THAN",
    "threshold": 80,
    "evaluation_window": "PT2M",
    "minimum_occurrences": 2
  },
  "severity": "CRITICAL",
  "silence_period": "PT5M",
  "tags": ["database", "critical"],
  "notifications": {
    "channels": ["slack", "teams", "sms"],
    "template": "database-alert-template"
  },
  "correlation": {
    "group_by": ["system", "database"],
    "suppress_similar": true,
    "suppress_window": "PT10M"
  }
}
```

## 📱 Gestión de Notificaciones

### Canales de Notificación
```http
GET /api/config/notification-channels
```

**Response:**
```json
{
  "channels": [
    {
      "id": "slack-team-alerts",
      "type": "slack",
      "name": "Team Alerts",
      "enabled": true,
      "configuration": {
        "webhook_url": "https://hooks.slack.com/...",
        "default_channel": "#monitoring",
        "username": "MonitoringBot"
      },
      "severities": ["WARNING", "CRITICAL"],
      "quiet_hours": {
        "enabled": true,
        "start": "22:00",
        "end": "08:00",
        "timezone": "UTC"
      }
    }
  ]
}
```

### Historial de Notificaciones
```http
GET /api/dashboard/notifications/recent
GET /api/dashboard/notifications/recent?limit=50
GET /api/dashboard/notifications/recent?channel=slack
GET /api/dashboard/notifications/recent?status=failed
```

**Response:**
```json
{
  "notifications": [
    {
      "id": "notif-123",
      "alert_id": "alert-456",
      "channel": "slack",
      "recipient": "#monitoring",
      "status": "SENT",
      "sent_at": "2025-09-28T10:15:30Z",
      "message_preview": "WARNING: High Response Time - payment-api",
      "retry_count": 0,
      "delivery_time_ms": 245
    }
  ],
  "total": 156,
  "stats": {
    "sent": 150,
    "failed": 6,
    "success_rate": 96.15
  }
}
```

### Enviar Notificación de Prueba
```http
POST /api/config/notification-channels/{channel-id}/test
Content-Type: application/json

{
  "message": "Test notification from monitoring system",
  "severity": "INFO"
}
```

## 📈 APIs de Métricas y Analytics

### Métricas Históricas
```http
GET /api/metrics/historical
GET /api/metrics/historical?system=payment-api&metric=response_time&from=2025-09-27T00:00:00Z&to=2025-09-28T00:00:00Z
GET /api/metrics/historical?aggregation=avg&interval=5m
```

**Response:**
```json
{
  "query": {
    "system": "payment-api",
    "metric": "response_time",
    "from": "2025-09-27T00:00:00Z",
    "to": "2025-09-28T00:00:00Z",
    "interval": "5m"
  },
  "data": [
    {
      "timestamp": "2025-09-27T00:00:00Z",
      "value": 156.5,
      "unit": "ms"
    },
    {
      "timestamp": "2025-09-27T00:05:00Z", 
      "value": 162.1,
      "unit": "ms"
    }
  ],
  "summary": {
    "min": 134.2,
    "max": 245.8,
    "avg": 167.3,
    "count": 288
  }
}
```

### Estadísticas del Sistema
```http
GET /api/dashboard/stats/collectors
GET /api/dashboard/stats/rules
GET /api/dashboard/stats/notifications
```

**Response:**
```json
{
  "period": "P7D",
  "collectors": {
    "total_runs": 15840,
    "successful_runs": 15782,
    "failed_runs": 58,
    "success_rate": 99.63,
    "average_collection_time": 145,
    "top_slowest": [
      {
        "name": "external-api-check",
        "average_time": 2340
      }
    ]
  },
  "by_type": {
    "http": {
      "count": 8,
      "success_rate": 99.8
    },
    "database": {
      "count": 4,
      "success_rate": 99.2
    }
  }
}
```

## 🤖 Machine Learning APIs

### Estado de Modelos
```http
GET /api/ml/models/status
```

**Response:**
```json
{
  "models": [
    {
      "id": "response-time-anomaly",
      "name": "Response Time Anomaly Detection",
      "algorithm": "isolation_forest",
      "status": "ACTIVE",
      "last_trained": "2025-09-28T02:00:00Z",
      "next_training": "2025-09-29T02:00:00Z",
      "training_data_points": 10080,
      "accuracy": 94.5,
      "false_positive_rate": 3.2
    }
  ]
}
```

### Detección de Anomalías Manual
```http
POST /api/ml/detect-anomalies
Content-Type: application/json

{
  "system": "payment-api",
  "metric": "response_time", 
  "time_range": {
    "from": "2025-09-28T09:00:00Z",
    "to": "2025-09-28T10:00:00Z"
  }
}
```

**Response:**
```json
{
  "anomalies": [
    {
      "timestamp": "2025-09-28T09:23:15Z",
      "value": 4560,
      "expected_range": [120, 180],
      "severity": "HIGH",
      "confidence": 0.87,
      "context": "Response time spike during peak hours"
    }
  ],
  "summary": {
    "total_points": 360,
    "anomalies_found": 3,
    "anomaly_rate": 0.83
  }
}
```

## 🔄 APIs de Configuración Avanzada

### Exportar Configuración
```http
GET /api/config/export
GET /api/config/export?format=yaml
```

### Importar Configuración
```http
POST /api/config/import
Content-Type: application/json

{
  "collectors": [...],
  "alert_rules": [...],
  "notification_channels": [...]
}
```

### Validar Configuración
```http
POST /api/config/validate
Content-Type: application/json

{
  "type": "collector",
  "configuration": {
    "url": "https://invalid-url",
    "method": "GET"
  }
}
```

**Response:**
```json
{
  "valid": false,
  "errors": [
    {
      "field": "url",
      "message": "Invalid URL format",
      "code": "INVALID_URL"
    }
  ]
}
```

## 🔧 APIs de Mantenimiento

### Health Check Detallado
```http
GET /actuator/health
```

### Métricas del Sistema
```http
GET /actuator/metrics
GET /actuator/metrics/jvm.memory.used
GET /actuator/metrics/monitoring.alerts.active
```

### Reiniciar Componentes
```http
POST /api/admin/restart/collectors
POST /api/admin/restart/rule-engine
POST /api/admin/restart/notification-service
```

**Requiere role ADMIN**

## 📊 Server-Sent Events (Streaming)

### Stream de Alertas en Tiempo Real
```javascript
const eventSource = new EventSource('/api/stream/alerts');

eventSource.onmessage = function(event) {
  const alert = JSON.parse(event.data);
  console.log('New alert:', alert);
};
```

### Stream de Métricas
```javascript
const metricsStream = new EventSource('/api/stream/metrics?systems=payment-api');

metricsStream.onmessage = function(event) {
  const metrics = JSON.parse(event.data);
  updateDashboard(metrics);
};
```

## ❌ Códigos de Error

| Código | Descripción |
|--------|-------------|
| 400 | Bad Request - Parámetros inválidos |
| 401 | Unauthorized - Token inválido o faltante |
| 403 | Forbidden - Sin permisos suficientes |
| 404 | Not Found - Recurso no encontrado |
| 409 | Conflict - Recurso ya existe |
| 422 | Unprocessable Entity - Validación falló |
| 500 | Internal Server Error - Error del servidor |
| 503 | Service Unavailable - Sistema en mantenimiento |

**Formato de Error:**
```json
{
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Invalid collector configuration",
    "details": [
      {
        "field": "url",
        "message": "URL is required"
      }
    ],
    "timestamp": "2025-09-28T10:30:00Z",
    "path": "/api/config/collectors"
  }
}
```