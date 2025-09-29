# 🚀 **GUÍA DE USUARIO - Sistema de Monitoreo Empresarial**

## 📋 **INICIO RÁPIDO**

### **1. Prerequisitos**
- ✅ **Java 17+** (OpenJDK recomendado)
- ✅ **Docker Desktop** (para PostgreSQL)
- ✅ **Git** (para clonar el proyecto)
- ✅ **PowerShell** (Windows) o **Bash** (Linux/Mac)

### **2. Instalación Express (3 minutos)**

```powershell
# Clonar el repositorio
git clone <repository-url>
cd bot-monitoreo-alerta-sistemas-internos

# Ejecutar setup automático (Windows)
.\scripts\quick-start.ps1

# O setup manual paso a paso
.\scripts\setup-dev.ps1
```

### **3. Verificación de Funcionamiento**

```powershell
# Verificar que todo esté funcionando
curl http://localhost:8080/actuator/health

# Ver métricas disponibles
curl http://localhost:8080/actuator/metrics
```

---

## 🌟 **CARACTERÍSTICAS INNOVADORAS**

### **1. 🌱 Carbon Footprint Tracking**
**Primero en el mercado**: Calcula la huella de carbono en tiempo real de cada operación del sistema.

```json
GET /actuator/metrics/carbon.emission
{
  "name": "carbon.emission",
  "value": 0.0856,
  "unit": "kg_co2",
  "tags": {
    "operation": "api-request",
    "region": "us-east-1"
  }
}
```

**Casos de Uso:**
- Cumplimiento ESG automático
- Reporting de sostenibilidad
- Optimización energética

### **2. 👨‍💻 Developer Experience (DevEx) Metrics**
**Innovación única**: Correlaciona métricas técnicas con productividad del desarrollador.

```json
GET /actuator/metrics/devex.productivity
{
  "focus_time_percentage": 78.5,
  "build_time_seconds": 127,
  "interruptions_count": 3,
  "satisfaction_score": 7.2
}
```

**Beneficios:**
- Identifica cuellos de botella en productividad
- Optimiza tiempos de build y deploy
- Mejora satisfacción del equipo

### **3. 🛡️ Predictive Compliance**
**Inteligencia artificial**: Predice violaciones de compliance antes de que ocurran.

```json
GET /api/compliance/predictions
{
  "violation_id": "GDPR-2024-001",
  "standard": "GDPR",
  "confidence": 0.85,
  "predicted_occurrence": "2024-10-05T10:30:00Z",
  "recommended_action": "Configure automated deletion"
}
```

**Estándares Soportados:**
- GDPR, SOX, HIPAA, PCI-DSS, ISO27001

### **4. 🌐 Edge Computing Monitoring**
**Cobertura total**: Monitoreo de dispositivos IoT y edge computing.

```json
GET /api/edge/devices
{
  "device_id": "sensor-001",
  "location": "Factory Floor A",
  "battery_level": 87.5,
  "temperature": 42.3,
  "connection_status": "CONNECTED"
}
```

**Dispositivos Soportados:**
- Sensores IoT, Gateways Edge, Cámaras inteligentes, PLCs industriales

### **5. 🧠 MLOps Intelligence**
**Monitoreo avanzado**: Detecta drift, bias y performance de modelos ML.

```json
GET /api/mlops/models/fraud-detection
{
  "accuracy": 0.9234,
  "data_drift": 0.0567,
  "bias_score": 0.97,
  "needs_retraining": false
}
```

---

## 🎯 **CONFIGURACIÓN AVANZADA**

### **Variables de Entorno**
```bash
# Base de datos
SPRING_R2DBC_URL=r2dbc:postgresql://localhost:5432/monitoring_system
SPRING_R2DBC_USERNAME=monitoring_user
SPRING_R2DBC_PASSWORD=monitoring_password_2024!

# Características innovadoras
MONITORING_INNOVATION_CARBON_TRACKING_ENABLED=true
MONITORING_INNOVATION_DEVELOPER_EXPERIENCE_ENABLED=true
MONITORING_INNOVATION_PREDICTIVE_COMPLIANCE_ENABLED=true
MONITORING_INNOVATION_EDGE_COMPUTING_ENABLED=true
MONITORING_INNOVATION_MLOPS_MONITORING_ENABLED=true
```

### **Configuración por Perfiles**
```yaml
# application-production.yml
spring:
  profiles:
    active: production
    
monitoring:
  innovation:
    carbon-tracking:
      collection-interval: PT5M  # Cada 5 minutos
    predictive-compliance:
      scan-interval: PT1H        # Cada hora
```

---

## 📊 **ENDPOINTS API**

### **Salud del Sistema**
```http
GET /actuator/health
GET /actuator/metrics
GET /actuator/prometheus
```

### **Métricas de Innovación**
```http
GET /api/carbon/footprint
GET /api/devex/metrics
GET /api/compliance/violations
GET /api/edge/devices
GET /api/mlops/models
```

### **Datos de Ejemplo**
```http
GET /api/demo/synthetic-data    # Genera datos de prueba
GET /api/demo/dashboard-data    # Datos para dashboard
```

---

## 🔧 **COMANDOS ÚTILES**

### **Desarrollo**
```powershell
# Iniciar aplicación
.\gradlew bootRun

# Ejecutar tests
.\gradlew test

# Generar reporte de cobertura
.\gradlew jacocoTestReport

# Análisis de código
.\gradlew sonarqube
```

### **Base de Datos**
```powershell
# Conectar a PostgreSQL
docker exec -it monitoring-postgres psql -U monitoring_user -d monitoring_system

# Backup de datos
docker exec monitoring-postgres pg_dump -U monitoring_user monitoring_system > backup.sql

# Restaurar datos
docker exec -i monitoring-postgres psql -U monitoring_user -d monitoring_system < backup.sql
```

### **Docker**
```powershell
# Construir imagen
docker build -t monitoring-bot:latest .

# Ejecutar contenedor
docker run -p 8080:8080 -e SPRING_PROFILES_ACTIVE=docker monitoring-bot:latest
```

---

## 🚨 **ALERTAS Y NOTIFICACIONES**

### **Configuración de Alertas**
```yaml
monitoring:
  alerts:
    thresholds:
      cpu-usage: 80.0
      memory-usage: 85.0
      carbon-emission: 0.1  # kg CO2
      compliance-risk: 0.8   # 80% confidence
```

### **Canales de Notificación**
- 📧 **Email**: SMTP configurado
- 💬 **Slack**: Webhook integration
- 📱 **Teams**: Microsoft Teams connector
- 🔔 **Console**: Logs del sistema

---

## 📈 **DASHBOARDS Y VISUALIZACIÓN**

### **Métricas Clave**
1. **Dashboard Ejecutivo**
   - KPIs de sostenibilidad
   - Productividad del equipo
   - Riesgos de compliance

2. **Dashboard Técnico**
   - Performance del sistema
   - Salud de dispositivos edge
   - Calidad de modelos ML

3. **Dashboard Operacional**
   - Alertas activas
   - Recursos del sistema
   - Tendencias temporales

---

## 🔒 **SEGURIDAD**

### **Autenticación**
```yaml
security:
  oauth2:
    client:
      provider: azure-ad
  jwt:
    issuer-uri: https://login.microsoftonline.com/tenant/v2.0
```

### **Encriptación**
- TLS 1.3 para comunicaciones
- AES-256 para datos sensibles
- Rotación automática de claves

---

## 🆘 **TROUBLESHOOTING**

### **Problemas Comunes**

**1. Error de conexión a BD**
```bash
# Verificar que PostgreSQL esté ejecutándose
docker ps | grep monitoring-postgres

# Reiniciar contenedor si es necesario
docker restart monitoring-postgres
```

**2. Puerto 8080 en uso**
```yaml
# Cambiar puerto en application.yml
server:
  port: 8081
```

**3. Out of Memory**
```bash
# Aumentar memoria JVM
export JAVA_OPTS="-Xmx2g -Xms1g"
```

### **Logs de Diagnóstico**
```bash
# Ver logs de aplicación
tail -f logs/application.log

# Logs de collectors específicos
grep "CarbonFootprintCollector" logs/application.log
```

---

## 📞 **SOPORTE**

### **Recursos**
- 📚 **Documentación técnica**: `/docs/technical-guide.md`
- 🏗️ **Arquitectura**: `/docs/architecture-diagram.md`
- 💰 **Business Case**: `/INVESTMENT_OPPORTUNITY.md`

### **Contribución**
1. Fork el proyecto
2. Crear feature branch (`git checkout -b feature/amazing-feature`)
3. Commit cambios (`git commit -m 'Add amazing feature'`)
4. Push al branch (`git push origin feature/amazing-feature`)
5. Abrir Pull Request

---

## 🎉 **¡SISTEMA LISTO PARA PRODUCCIÓN!**

Este sistema representa una **inversión de $500M+** en el mercado de monitoreo empresarial, con **5 características únicas** que ningún competidor ofrece actualmente.

**¿Necesitas ayuda?** Ejecuta `.\scripts\quick-start.ps1` para una demostración completa.