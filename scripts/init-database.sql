-- Script de inicialización completa de la base de datos
-- Ejecutar este script para configurar el sistema desde cero

-- Crear base de datos si no existe
CREATE DATABASE IF NOT EXISTS monitoring_system;

-- Conectar a la base de datos
\c monitoring_system;

-- Crear usuario para la aplicación
CREATE USER monitoring_user WITH PASSWORD 'monitoring_password_2024!';
GRANT ALL PRIVILEGES ON DATABASE monitoring_system TO monitoring_user;

-- Ejecutar esquema
\i ../src/main/resources/schema.sql

-- Ejecutar datos de ejemplo
\i ../src/main/resources/data.sql

-- Otorgar permisos específicos
GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO monitoring_user;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO monitoring_user;

-- Crear índices adicionales para performance
CREATE INDEX IF NOT EXISTS idx_metrics_composite ON metrics(source, name, timestamp DESC);
CREATE INDEX IF NOT EXISTS idx_edge_devices_location ON edge_devices(location);
CREATE INDEX IF NOT EXISTS idx_compliance_violations_severity ON compliance_violations(severity, status);
CREATE INDEX IF NOT EXISTS idx_developer_metrics_dev_timestamp ON developer_metrics(developer_id, timestamp DESC);
CREATE INDEX IF NOT EXISTS idx_ml_metrics_model_timestamp ON ml_model_metrics(model_id, timestamp DESC);

-- Configurar políticas de retención de datos
CREATE OR REPLACE FUNCTION cleanup_old_metrics()
RETURNS void AS $$
BEGIN
    -- Eliminar métricas más antiguas que 90 días
    DELETE FROM metrics WHERE timestamp < NOW() - INTERVAL '90 days';
    
    -- Eliminar métricas de desarrollador más antiguas que 30 días
    DELETE FROM developer_metrics WHERE timestamp < NOW() - INTERVAL '30 days';
    
    -- Limpiar violaciones resueltas más antiguas que 1 año
    DELETE FROM compliance_violations 
    WHERE resolved_at IS NOT NULL 
    AND resolved_at < NOW() - INTERVAL '1 year';
END;
$$ LANGUAGE plpgsql;

-- Crear job de limpieza automática (requiere pg_cron)
-- SELECT cron.schedule('cleanup-old-data', '0 2 * * *', 'SELECT cleanup_old_metrics();');

PRINT 'Base de datos inicializada correctamente!';
PRINT 'Usuario: monitoring_user';
PRINT 'Password: monitoring_password_2024!';
PRINT 'Puerto por defecto: 5432';