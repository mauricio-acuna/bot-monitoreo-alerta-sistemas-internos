-- Datos de ejemplo para el sistema de monitoreo
-- PostgreSQL data examples

-- Insertar métricas de ejemplo del sistema
INSERT INTO metrics (name, value, timestamp, source, tags, metadata, unit, type) VALUES
('cpu.usage', '75.5', NOW() - INTERVAL '5 minutes', 'SystemCollector', '{"host": "web-01", "environment": "production"}', '{"collector_version": "1.0"}', 'percent', 'GAUGE'),
('memory.usage', '68.2', NOW() - INTERVAL '5 minutes', 'SystemCollector', '{"host": "web-01", "environment": "production"}', '{}', 'percent', 'GAUGE'),
('disk.usage', '82.1', NOW() - INTERVAL '5 minutes', 'SystemCollector', '{"host": "web-01", "device": "/dev/sda1"}', '{}', 'percent', 'GAUGE'),
('network.bytes_in', '1048576', NOW() - INTERVAL '5 minutes', 'NetworkCollector', '{"interface": "eth0", "host": "web-01"}', '{}', 'bytes', 'COUNTER'),
('network.bytes_out', '2097152', NOW() - INTERVAL '5 minutes', 'NetworkCollector', '{"interface": "eth0", "host": "web-01"}', '{}', 'bytes', 'COUNTER'),

-- Métricas de aplicación
('http.requests_total', '15420', NOW() - INTERVAL '3 minutes', 'ApplicationCollector', '{"service": "api-gateway", "status": "200"}', '{}', 'count', 'COUNTER'),
('http.request_duration', '0.245', NOW() - INTERVAL '3 minutes', 'ApplicationCollector', '{"service": "api-gateway", "endpoint": "/api/users"}', '{}', 'seconds', 'HISTOGRAM'),
('database.connections_active', '12', NOW() - INTERVAL '2 minutes', 'DatabaseCollector', '{"database": "main_db", "host": "db-01"}', '{}', 'count', 'GAUGE'),
('jvm.heap_used', '512000000', NOW() - INTERVAL '2 minutes', 'JVMCollector', '{"service": "user-service", "instance": "instance-1"}', '{}', 'bytes', 'GAUGE'),

-- Métricas de sostenibilidad (innovación)
('carbon.emission', '0.0856', NOW() - INTERVAL '1 minute', 'CarbonFootprintCollector', '{"operation": "api-request", "region": "us-east-1"}', '{"power_source": "MIXED", "efficiency": "0.85"}', 'kg_co2', 'GAUGE'),
('power.consumption', '145.7', NOW() - INTERVAL '1 minute', 'CarbonFootprintCollector', '{"component": "CPU", "server": "web-01"}', '{}', 'watts', 'GAUGE'),

-- Métricas DevEx (innovación)
('devex.build_time', '127', NOW() - INTERVAL '10 minutes', 'DeveloperExperienceCollector', '{"developer": "john.doe", "project": "main-app"}', '{}', 'seconds', 'TIMER'),
('devex.focus_time', '78.5', NOW() - INTERVAL '1 hour', 'DeveloperExperienceCollector', '{"developer": "jane.smith", "team": "backend"}', '{}', 'percent', 'GAUGE'),

-- Métricas Edge Computing (innovación)
('edge.device_temperature', '42.3', NOW() - INTERVAL '2 minutes', 'EdgeComputingCollector', '{"device_id": "sensor-001", "location": "factory-floor"}', '{}', 'celsius', 'GAUGE'),
('edge.battery_level', '87.5', NOW() - INTERVAL '2 minutes', 'EdgeComputingCollector', '{"device_id": "sensor-001", "type": "IOT_SENSOR"}', '{}', 'percent', 'GAUGE'),

-- Métricas MLOps (innovación)
('ml.model_accuracy', '0.9234', NOW() - INTERVAL '15 minutes', 'MLOpsMonitoringCollector', '{"model": "fraud-detection", "version": "v2.1"}', '{}', 'ratio', 'GAUGE'),
('ml.data_drift', '0.0567', NOW() - INTERVAL '15 minutes', 'MLOpsMonitoringCollector', '{"model": "fraud-detection", "feature": "transaction_amount"}', '{}', 'ratio', 'GAUGE'),

-- Métricas de compliance (innovación)
('compliance.risk_score', '0.23', NOW() - INTERVAL '30 minutes', 'PredictiveComplianceCollector', '{"standard": "GDPR", "system": "user-data-api"}', '{}', 'ratio', 'GAUGE');

-- Insertar dispositivos Edge de ejemplo
INSERT INTO edge_devices VALUES
('sensor-001', 'Factory Floor A - Section 1', 'IOT_SENSOR', 'v1.2.3', NOW() - INTERVAL '2 minutes', 87.5, -45, 42.3, 23.1, 45.2, 'CONNECTED', '{"temperature": 42.3, "humidity": 65.2, "pressure": 1013.25}', 'Verizon', 12.5),
('gateway-001', 'Factory Floor A - Main Gateway', 'EDGE_GATEWAY', 'v2.1.0', NOW() - INTERVAL '1 minute', 95.2, -35, 38.7, 45.8, 62.1, 'CONNECTED', '{"connected_devices": 15, "data_processed_mb": 2.5}', 'AT&T', 45.2),
('camera-001', 'Warehouse Entry Point', 'SMART_CAMERA', 'v1.8.5', NOW() - INTERVAL '3 minutes', 78.3, -42, 35.1, 67.2, 71.4, 'CONNECTED', '{"fps": 30, "resolution": "1080p", "objects_detected": 5}', 'T-Mobile', 25.8),
('plc-001', 'Production Line 1', 'INDUSTRIAL_PLC', 'v3.0.1', NOW() - INTERVAL '1 minute', NULL, -38, 45.6, 12.3, 28.7, 'CONNECTED', '{"cycle_time": 45.2, "units_produced": 1250, "efficiency": 92.3}', 'Ethernet', 100.0),
('env-monitor-001', 'Server Room A', 'ENVIRONMENTAL_MONITOR', 'v1.5.2', NOW() - INTERVAL '5 minutes', 42.1, -50, 22.8, 8.9, 15.3, 'INTERMITTENT', '{"co2_ppm": 420, "air_quality": "GOOD", "noise_db": 35.2}', 'WiFi', 5.2);

-- Insertar violaciones de compliance de ejemplo
INSERT INTO compliance_violations VALUES
('GDPR-2024-001', 'GDPR', 'DATA_RETENTION', 0.85, NOW() + INTERVAL '7 days', 'user-data-api', 'Personal Data', ARRAY['Automated deletion policy not configured', 'Data retention period exceeded'], '{"affected_records": 15420, "data_age_days": 1095}', 'Configure automated deletion for data older than 3 years', 'HIGH', 50000.00, NOW() - INTERVAL '2 hours', NULL, 'ACTIVE'),
('SOX-2024-001', 'SOX', 'AUDIT_TRAIL_GAP', 0.72, NOW() + INTERVAL '3 days', 'financial-reporting', 'Financial Records', ARRAY['Incomplete audit logging', 'Access control gaps'], '{"missing_logs_count": 23, "affected_transactions": 890}', 'Enable comprehensive audit logging and access monitoring', 'CRITICAL', 125000.00, NOW() - INTERVAL '1 day', NULL, 'ACTIVE'),
('PCI-2024-001', 'PCI_DSS', 'ENCRYPTION_FAILURE', 0.91, NOW() + INTERVAL '2 days', 'payment-processor', 'Payment Data', ARRAY['Weak encryption algorithm', 'Key rotation overdue'], '{"encryption_strength": "AES-128", "key_age_days": 365}', 'Upgrade to AES-256 and implement key rotation', 'CRITICAL', 200000.00, NOW() - INTERVAL '4 hours', NULL, 'ACTIVE');

-- Insertar métricas de desarrollador de ejemplo
INSERT INTO developer_metrics VALUES
(1, 'john.doe', NOW() - INTERVAL '1 hour', 127, 45, 89, 3, 78.5, 8, 245, 1, 2, 7.2, '{"ide_startup": 12.5, "git_operations": 2.3, "build_tool": 8.7}', '{"slow_tests": "Unit tests taking too long", "build_failures": "Flaky integration tests"}'),
(2, 'jane.smith', NOW() - INTERVAL '2 hours', 95, 32, 67, 1, 89.2, 12, 567, 0, 3, 8.5, '{"ide_startup": 8.2, "git_operations": 1.9, "build_tool": 5.4}', '{}'),
(3, 'bob.wilson', NOW() - INTERVAL '3 hours', 156, 78, 123, 5, 65.1, 6, 189, 2, 1, 6.8, '{"ide_startup": 15.3, "git_operations": 3.1, "build_tool": 12.8}', '{"environment_setup": "Docker containers slow to start", "documentation": "API docs outdated"}'),
(4, 'alice.brown', NOW() - INTERVAL '4 hours', 89, 28, 52, 2, 82.7, 10, 423, 1, 4, 8.1, '{"ide_startup": 9.1, "git_operations": 2.0, "build_tool": 6.7}', '{"dependency_management": "Conflicting library versions"}');

-- Insertar métricas DORA de ejemplo
INSERT INTO dora_metrics VALUES
(1, 'backend-team', NOW() - INTERVAL '1 day', 3, 4.5, 2.1, 8.5, 12, 1, 'FEATURE', 'HIGH'),
(2, 'frontend-team', NOW() - INTERVAL '1 day', 5, 2.8, 1.5, 5.2, 18, 1, 'FEATURE', 'ELITE'),
(3, 'platform-team', NOW() - INTERVAL '1 day', 2, 6.2, 4.8, 12.1, 8, 1, 'PATCH', 'MEDIUM'),
(4, 'mobile-team', NOW() - INTERVAL '1 day', 1, 8.5, 6.2, 15.3, 4, 1, 'HOTFIX', 'LOW');

-- Insertar métricas de ML de ejemplo
INSERT INTO ml_model_metrics VALUES
(1, 'fraud-detection', 'v2.1', NOW() - INTERVAL '15 minutes', 0.9234, 0.8956, 0.9123, 0.9038, 0.9567, 0.0567, 0.0234, 0.0423, '{"age_bias": 0.03, "gender_bias": 0.02}', 0.97, 15420, 45.2, 342.5, 12, 23.4, 67.8, 125000.50, 0.0234, 8.7),
(2, 'recommendation-engine', 'v1.8', NOW() - INTERVAL '10 minutes', 0.8567, 0.8234, 0.8789, 0.8501, 0.9123, 0.1234, 0.0567, 0.0789, '{"location_bias": 0.05, "device_bias": 0.03}', 0.92, 89560, 23.7, 1205.3, 45, 45.6, 72.1, 89500.75, 0.0156, 12.3),
(3, 'churn-prediction', 'v3.0', NOW() - INTERVAL '20 minutes', 0.9123, 0.8967, 0.9234, 0.9099, 0.9456, 0.0345, 0.0123, 0.0234, '{"tenure_bias": 0.02}', 0.98, 5670, 78.9, 72.1, 8, 34.2, 58.9, 67800.25, 0.0289, 15.6);

-- Insertar datos de huella de carbono de ejemplo
INSERT INTO carbon_footprints VALUES
(1, 'api-request-001', 0.000856, 145.7, 250, NOW() - INTERVAL '5 minutes', 'us-east-1', 'aws-datacenter-1', '{"grid_factor": 0.4, "renewable_percentage": 0.6}', 0.85, 'MIXED'),
(2, 'batch-job-001', 0.0234, 892.5, 3600, NOW() - INTERVAL '1 hour', 'eu-west-1', 'aws-datacenter-2', '{"grid_factor": 0.2, "renewable_percentage": 0.8}', 0.92, 'RENEWABLE'),
(3, 'ml-training-001', 0.567, 2340.8, 7200, NOW() - INTERVAL '2 hours', 'us-west-2', 'gcp-datacenter-1', '{"grid_factor": 0.3, "renewable_percentage": 0.7}', 0.78, 'MIXED'),
(4, 'database-query-001', 0.000234, 67.3, 150, NOW() - INTERVAL '3 minutes', 'ap-southeast-1', 'azure-datacenter-1', '{"grid_factor": 0.6, "renewable_percentage": 0.4}', 0.71, 'FOSSIL');

-- Insertar configuraciones del sistema de ejemplo
INSERT INTO system_config VALUES
('monitoring.collection_interval', '60', 'Intervalo de recolección de métricas en segundos', 'collection', FALSE),
('alerts.notification_channel', 'slack', 'Canal principal de notificaciones', 'alerting', FALSE),
('database.connection_pool_size', '20', 'Tamaño del pool de conexiones de base de datos', 'database', FALSE),
('security.api_key', '***ENCRYPTED***', 'API key para servicios externos', 'security', TRUE),
('ml.model_refresh_interval', '3600', 'Intervalo de actualización de modelos ML en segundos', 'ml', FALSE),
('carbon.tracking_enabled', 'true', 'Habilitar tracking de huella de carbono', 'sustainability', FALSE),
('devex.metrics_enabled', 'true', 'Habilitar métricas de experiencia de desarrollador', 'devex', FALSE),
('compliance.scan_interval', '86400', 'Intervalo de escaneo de compliance en segundos', 'compliance', FALSE),
('edge.device_timeout', '300', 'Timeout para dispositivos edge en segundos', 'edge', FALSE),
('alerts.critical_threshold', '0.9', 'Umbral para alertas críticas (0.0-1.0)', 'alerting', FALSE);

-- Crear vistas para consultas comunes
CREATE OR REPLACE VIEW v_latest_metrics AS
SELECT DISTINCT ON (name, source) 
    name, value, timestamp, source, tags, unit
FROM metrics 
ORDER BY name, source, timestamp DESC;

CREATE OR REPLACE VIEW v_system_health AS
SELECT 
    'CPU' as component,
    (value::numeric) as current_value,
    CASE 
        WHEN value::numeric > 90 THEN 'CRITICAL'
        WHEN value::numeric > 75 THEN 'WARNING'
        ELSE 'OK'
    END as status
FROM metrics 
WHERE name = 'cpu.usage' 
ORDER BY timestamp DESC 
LIMIT 1

UNION ALL

SELECT 
    'Memory' as component,
    (value::numeric) as current_value,
    CASE 
        WHEN value::numeric > 90 THEN 'CRITICAL'
        WHEN value::numeric > 80 THEN 'WARNING'
        ELSE 'OK'
    END as status
FROM metrics 
WHERE name = 'memory.usage' 
ORDER BY timestamp DESC 
LIMIT 1;

CREATE OR REPLACE VIEW v_innovation_metrics_summary AS
SELECT 
    'Carbon Footprint' as feature,
    COUNT(*) as metrics_count,
    AVG(value::numeric) as avg_value,
    'kg_co2' as unit
FROM metrics 
WHERE source = 'CarbonFootprintCollector'

UNION ALL

SELECT 
    'Developer Experience' as feature,
    COUNT(*) as metrics_count,
    AVG(value::numeric) as avg_value,
    'various' as unit
FROM metrics 
WHERE source = 'DeveloperExperienceCollector'

UNION ALL

SELECT 
    'ML Operations' as feature,
    COUNT(*) as metrics_count,
    AVG(value::numeric) as avg_value,
    'ratio' as unit
FROM metrics 
WHERE source = 'MLOpsMonitoringCollector';

-- Comentarios finales
COMMENT ON TABLE metrics IS 'Tabla principal para almacenar todas las métricas del sistema';
COMMENT ON TABLE edge_devices IS 'Registro de dispositivos de edge computing monitoreados';
COMMENT ON TABLE compliance_violations IS 'Violaciones de compliance predichas por IA';
COMMENT ON TABLE carbon_footprints IS 'Tracking de huella de carbono por operación';
COMMENT ON VIEW v_innovation_metrics_summary IS 'Resumen de métricas de las 5 características innovadoras';