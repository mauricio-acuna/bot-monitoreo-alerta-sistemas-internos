-- Esquema de base de datos para el sistema de monitoreo
-- PostgreSQL schema con datos de ejemplo

-- Tabla principal de métricas
DROP TABLE IF EXISTS metrics CASCADE;
CREATE TABLE metrics (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    value TEXT NOT NULL, -- JSON para flexibilidad
    timestamp TIMESTAMP WITH TIME ZONE NOT NULL,
    source VARCHAR(255) NOT NULL,
    tags JSONB DEFAULT '{}',
    metadata JSONB DEFAULT '{}',
    unit VARCHAR(50),
    type VARCHAR(20) DEFAULT 'GAUGE',
    
    CONSTRAINT check_metric_type CHECK (type IN ('GAUGE', 'COUNTER', 'HISTOGRAM', 'SUMMARY', 'TIMER'))
);

-- Índices para optimización de consultas
CREATE INDEX idx_metrics_name_timestamp ON metrics(name, timestamp DESC);
CREATE INDEX idx_metrics_source_timestamp ON metrics(source, timestamp DESC);
CREATE INDEX idx_metrics_timestamp ON metrics(timestamp DESC);
CREATE INDEX idx_metrics_tags ON metrics USING GIN(tags);

-- Tabla de dispositivos Edge
DROP TABLE IF EXISTS edge_devices CASCADE;
CREATE TABLE edge_devices (
    device_id VARCHAR(255) PRIMARY KEY,
    location VARCHAR(255) NOT NULL,
    type VARCHAR(50) NOT NULL,
    firmware_version VARCHAR(50),
    last_seen TIMESTAMP WITH TIME ZONE NOT NULL,
    battery_level DECIMAL(5,2),
    signal_strength INTEGER,
    temperature DECIMAL(5,2),
    cpu_usage DECIMAL(5,2),
    memory_usage DECIMAL(5,2),
    connection_status VARCHAR(20) DEFAULT 'UNKNOWN',
    sensor_data JSONB DEFAULT '{}',
    network_provider VARCHAR(100),
    data_transfer_rate DECIMAL(10,2),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Tabla de violaciones de compliance
DROP TABLE IF EXISTS compliance_violations CASCADE;
CREATE TABLE compliance_violations (
    violation_id VARCHAR(255) PRIMARY KEY,
    standard VARCHAR(50) NOT NULL,
    type VARCHAR(50) NOT NULL,
    prediction_confidence DECIMAL(3,2) NOT NULL,
    predicted_occurrence TIMESTAMP WITH TIME ZONE NOT NULL,
    affected_system VARCHAR(255),
    data_category VARCHAR(100),
    root_causes TEXT[],
    evidence_data JSONB DEFAULT '{}',
    recommended_action TEXT,
    severity VARCHAR(20),
    financial_impact DECIMAL(12,2),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    resolved_at TIMESTAMP WITH TIME ZONE,
    status VARCHAR(20) DEFAULT 'ACTIVE'
);

-- Tabla de métricas de desarrollador
DROP TABLE IF EXISTS developer_metrics CASCADE;
CREATE TABLE developer_metrics (
    id BIGSERIAL PRIMARY KEY,
    developer_id VARCHAR(255) NOT NULL,
    timestamp TIMESTAMP WITH TIME ZONE NOT NULL,
    build_time_seconds INTEGER,
    test_time_seconds INTEGER,
    deploy_time_seconds INTEGER,
    interruptions_count INTEGER,
    focus_time_percentage DECIMAL(5,2),
    commits_count INTEGER,
    lines_changed INTEGER,
    bugs_introduced INTEGER,
    features_completed INTEGER,
    satisfaction_score DECIMAL(3,1),
    tool_response_times JSONB DEFAULT '{}',
    frustration_points JSONB DEFAULT '{}'
);

-- Tabla de métricas DORA
DROP TABLE IF EXISTS dora_metrics CASCADE;
CREATE TABLE dora_metrics (
    id BIGSERIAL PRIMARY KEY,
    team_id VARCHAR(255) NOT NULL,
    timestamp TIMESTAMP WITH TIME ZONE NOT NULL,
    deployments_per_day INTEGER,
    lead_time_hours DECIMAL(8,2),
    mttr_hours DECIMAL(8,2),
    change_failure_rate DECIMAL(5,2),
    total_deployments INTEGER,
    failed_deployments INTEGER,
    release_type VARCHAR(20),
    performance_level VARCHAR(20)
);

-- Tabla de métricas de ML
DROP TABLE IF EXISTS ml_model_metrics CASCADE;
CREATE TABLE ml_model_metrics (
    id BIGSERIAL PRIMARY KEY,
    model_id VARCHAR(255) NOT NULL,
    model_version VARCHAR(50) NOT NULL,
    timestamp TIMESTAMP WITH TIME ZONE NOT NULL,
    accuracy DECIMAL(5,4),
    precision_score DECIMAL(5,4),
    recall_score DECIMAL(5,4),
    f1_score DECIMAL(5,4),
    auc DECIMAL(5,4),
    data_drift DECIMAL(5,4),
    concept_drift DECIMAL(5,4),
    feature_drift DECIMAL(5,4),
    bias_metrics JSONB DEFAULT '{}',
    fairness_score DECIMAL(5,4),
    predictions_count BIGINT,
    avg_response_time DECIMAL(8,2),
    throughput DECIMAL(10,2),
    error_count INTEGER,
    cpu_utilization DECIMAL(5,2),
    memory_utilization DECIMAL(5,2),
    business_value DECIMAL(12,2),
    cost_per_prediction DECIMAL(8,4),
    roi DECIMAL(8,4)
);

-- Tabla de huella de carbono
DROP TABLE IF EXISTS carbon_footprints CASCADE;
CREATE TABLE carbon_footprints (
    id BIGSERIAL PRIMARY KEY,
    operation_id VARCHAR(255) NOT NULL,
    carbon_emission_kg DECIMAL(10,6) NOT NULL,
    power_consumption_watts DECIMAL(8,2),
    duration_seconds INTEGER,
    timestamp TIMESTAMP WITH TIME ZONE NOT NULL,
    region VARCHAR(100),
    datacenter VARCHAR(100),
    emission_factors JSONB DEFAULT '{}',
    energy_efficiency_rating DECIMAL(3,2),
    carbon_source VARCHAR(20) -- RENEWABLE, FOSSIL, MIXED
);

-- Tabla de configuraciones del sistema
DROP TABLE IF EXISTS system_config CASCADE;
CREATE TABLE system_config (
    config_key VARCHAR(255) PRIMARY KEY,
    config_value TEXT NOT NULL,
    description TEXT,
    category VARCHAR(100),
    is_sensitive BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);