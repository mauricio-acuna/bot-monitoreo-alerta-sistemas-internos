package com.monitoring.innovation.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration for Innovation Features
 * 
 * Enables/disables cutting-edge monitoring capabilities:
 * - Carbon Footprint Tracking
 * - Developer Experience Intelligence
 * - Predictive Compliance
 * - Edge Computing Monitoring
 * - MLOps Intelligence
 */
@Configuration
@ConfigurationProperties(prefix = "monitoring.innovation")
public class InnovationFeatureConfig {

    /**
     * Sustainability & Carbon Footprint Monitoring
     */
    private SustainabilityConfig sustainability = new SustainabilityConfig();
    
    /**
     * Developer Experience & DORA Metrics
     */
    private DeveloperExperienceConfig devex = new DeveloperExperienceConfig();
    
    /**
     * Predictive Compliance & Regulatory
     */
    private ComplianceConfig compliance = new ComplianceConfig();
    
    /**
     * Edge Computing & IoT Monitoring
     */
    private EdgeConfig edge = new EdgeConfig();
    
    /**
     * MLOps & AI Model Monitoring
     */
    private MLOpsConfig mlops = new MLOpsConfig();

    public static class SustainabilityConfig {
        private boolean enabled = false;
        private String carbonIntensityApi = "https://api.carbonintensity.org.uk";
        private double defaultCarbonFactor = 0.42; // kg CO2 per kWh (global average)
        private String[] supportedRegions = {"US", "EU", "APAC"};
        private int collectionIntervalSeconds = 30;
        private boolean enableOptimizationRecommendations = true;
        private boolean enableCostTracking = true;
        
        // Getters and Setters
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getCarbonIntensityApi() { return carbonIntensityApi; }
        public void setCarbonIntensityApi(String carbonIntensityApi) { this.carbonIntensityApi = carbonIntensityApi; }
        public double getDefaultCarbonFactor() { return defaultCarbonFactor; }
        public void setDefaultCarbonFactor(double defaultCarbonFactor) { this.defaultCarbonFactor = defaultCarbonFactor; }
        public String[] getSupportedRegions() { return supportedRegions; }
        public void setSupportedRegions(String[] supportedRegions) { this.supportedRegions = supportedRegions; }
        public int getCollectionIntervalSeconds() { return collectionIntervalSeconds; }
        public void setCollectionIntervalSeconds(int collectionIntervalSeconds) { this.collectionIntervalSeconds = collectionIntervalSeconds; }
        public boolean isEnableOptimizationRecommendations() { return enableOptimizationRecommendations; }
        public void setEnableOptimizationRecommendations(boolean enableOptimizationRecommendations) { this.enableOptimizationRecommendations = enableOptimizationRecommendations; }
        public boolean isEnableCostTracking() { return enableCostTracking; }
        public void setEnableCostTracking(boolean enableCostTracking) { this.enableCostTracking = enableCostTracking; }
    }

    public static class DeveloperExperienceConfig {
        private boolean enabled = false;
        private String[] gitProviders = {"github", "gitlab", "bitbucket"};
        private String[] issueTrackers = {"jira", "github-issues", "gitlab-issues"};
        private int doraMetricsIntervalMinutes = 5;
        private boolean enableProductivityTracking = true;
        private boolean enableWellbeingMetrics = true;
        private boolean enableIncidentCorrelation = true;
        private double elitePerformerThreshold = 0.95; // DORA metrics threshold
        
        // Getters and Setters
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String[] getGitProviders() { return gitProviders; }
        public void setGitProviders(String[] gitProviders) { this.gitProviders = gitProviders; }
        public String[] getIssueTrackers() { return issueTrackers; }
        public void setIssueTrackers(String[] issueTrackers) { this.issueTrackers = issueTrackers; }
        public int getDoraMetricsIntervalMinutes() { return doraMetricsIntervalMinutes; }
        public void setDoraMetricsIntervalMinutes(int doraMetricsIntervalMinutes) { this.doraMetricsIntervalMinutes = doraMetricsIntervalMinutes; }
        public boolean isEnableProductivityTracking() { return enableProductivityTracking; }
        public void setEnableProductivityTracking(boolean enableProductivityTracking) { this.enableProductivityTracking = enableProductivityTracking; }
        public boolean isEnableWellbeingMetrics() { return enableWellbeingMetrics; }
        public void setEnableWellbeingMetrics(boolean enableWellbeingMetrics) { this.enableWellbeingMetrics = enableWellbeingMetrics; }
        public boolean isEnableIncidentCorrelation() { return enableIncidentCorrelation; }
        public void setEnableIncidentCorrelation(boolean enableIncidentCorrelation) { this.enableIncidentCorrelation = enableIncidentCorrelation; }
        public double getElitePerformerThreshold() { return elitePerformerThreshold; }
        public void setElitePerformerThreshold(double elitePerformerThreshold) { this.elitePerformerThreshold = elitePerformerThreshold; }
    }

    public static class ComplianceConfig {
        private boolean enabled = false;
        private String[] frameworks = {"SOX", "GDPR", "HIPAA", "SOC2", "PCI-DSS", "ISO27001"};
        private int predictionIntervalMinutes = 10;
        private boolean enableAuditTrails = true;
        private boolean enableRiskAssessment = true;
        private boolean enablePredictiveAlerts = true;
        private double riskThreshold = 0.7; // Risk score threshold for alerts
        private String auditLogRetentionPeriod = "P7Y"; // 7 years
        
        // Getters and Setters
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String[] getFrameworks() { return frameworks; }
        public void setFrameworks(String[] frameworks) { this.frameworks = frameworks; }
        public int getPredictionIntervalMinutes() { return predictionIntervalMinutes; }
        public void setPredictionIntervalMinutes(int predictionIntervalMinutes) { this.predictionIntervalMinutes = predictionIntervalMinutes; }
        public boolean isEnableAuditTrails() { return enableAuditTrails; }
        public void setEnableAuditTrails(boolean enableAuditTrails) { this.enableAuditTrails = enableAuditTrails; }
        public boolean isEnableRiskAssessment() { return enableRiskAssessment; }
        public void setEnableRiskAssessment(boolean enableRiskAssessment) { this.enableRiskAssessment = enableRiskAssessment; }
        public boolean isEnablePredictiveAlerts() { return enablePredictiveAlerts; }
        public void setEnablePredictiveAlerts(boolean enablePredictiveAlerts) { this.enablePredictiveAlerts = enablePredictiveAlerts; }
        public double getRiskThreshold() { return riskThreshold; }
        public void setRiskThreshold(double riskThreshold) { this.riskThreshold = riskThreshold; }
        public String getAuditLogRetentionPeriod() { return auditLogRetentionPeriod; }
        public void setAuditLogRetentionPeriod(String auditLogRetentionPeriod) { this.auditLogRetentionPeriod = auditLogRetentionPeriod; }
    }

    public static class EdgeConfig {
        private boolean enabled = false;
        private int collectionIntervalSeconds = 15; // High frequency for edge
        private String[] supportedProtocols = {"MQTT", "CoAP", "LoRaWAN", "HTTP", "WebSocket"};
        private boolean enableIoTDeviceTracking = true;
        private boolean enableNetworkLatencyMonitoring = true;
        private boolean enableResourceConstraintAwareness = true;
        private int maxEdgeNodes = 10000;
        private double latencyThresholdMs = 100.0; // Edge requires low latency
        
        // Getters and Setters
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public int getCollectionIntervalSeconds() { return collectionIntervalSeconds; }
        public void setCollectionIntervalSeconds(int collectionIntervalSeconds) { this.collectionIntervalSeconds = collectionIntervalSeconds; }
        public String[] getSupportedProtocols() { return supportedProtocols; }
        public void setSupportedProtocols(String[] supportedProtocols) { this.supportedProtocols = supportedProtocols; }
        public boolean isEnableIoTDeviceTracking() { return enableIoTDeviceTracking; }
        public void setEnableIoTDeviceTracking(boolean enableIoTDeviceTracking) { this.enableIoTDeviceTracking = enableIoTDeviceTracking; }
        public boolean isEnableNetworkLatencyMonitoring() { return enableNetworkLatencyMonitoring; }
        public void setEnableNetworkLatencyMonitoring(boolean enableNetworkLatencyMonitoring) { this.enableNetworkLatencyMonitoring = enableNetworkLatencyMonitoring; }
        public boolean isEnableResourceConstraintAwareness() { return enableResourceConstraintAwareness; }
        public void setEnableResourceConstraintAwareness(boolean enableResourceConstraintAwareness) { this.enableResourceConstraintAwareness = enableResourceConstraintAwareness; }
        public int getMaxEdgeNodes() { return maxEdgeNodes; }
        public void setMaxEdgeNodes(int maxEdgeNodes) { this.maxEdgeNodes = maxEdgeNodes; }
        public double getLatencyThresholdMs() { return latencyThresholdMs; }
        public void setLatencyThresholdMs(double latencyThresholdMs) { this.latencyThresholdMs = latencyThresholdMs; }
    }

    public static class MLOpsConfig {
        private boolean enabled = false;
        private String[] supportedFrameworks = {"tensorflow", "pytorch", "scikit-learn", "xgboost", "lightgbm"};
        private int modelMonitoringIntervalMinutes = 2;
        private boolean enableDriftDetection = true;
        private boolean enableBiasDetection = true;
        private boolean enableExplainabilityTracking = true;
        private boolean enableGovernanceCompliance = true;
        private double driftThreshold = 0.1; // Statistical significance threshold
        private double biasThreshold = 0.05; // Fairness threshold
        private int minimumDataPointsForAnalysis = 100;
        
        // Getters and Setters
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String[] getSupportedFrameworks() { return supportedFrameworks; }
        public void setSupportedFrameworks(String[] supportedFrameworks) { this.supportedFrameworks = supportedFrameworks; }
        public int getModelMonitoringIntervalMinutes() { return modelMonitoringIntervalMinutes; }
        public void setModelMonitoringIntervalMinutes(int modelMonitoringIntervalMinutes) { this.modelMonitoringIntervalMinutes = modelMonitoringIntervalMinutes; }
        public boolean isEnableDriftDetection() { return enableDriftDetection; }
        public void setEnableDriftDetection(boolean enableDriftDetection) { this.enableDriftDetection = enableDriftDetection; }
        public boolean isEnableBiasDetection() { return enableBiasDetection; }
        public void setEnableBiasDetection(boolean enableBiasDetection) { this.enableBiasDetection = enableBiasDetection; }
        public boolean isEnableExplainabilityTracking() { return enableExplainabilityTracking; }
        public void setEnableExplainabilityTracking(boolean enableExplainabilityTracking) { this.enableExplainabilityTracking = enableExplainabilityTracking; }
        public boolean isEnableGovernanceCompliance() { return enableGovernanceCompliance; }
        public void setEnableGovernanceCompliance(boolean enableGovernanceCompliance) { this.enableGovernanceCompliance = enableGovernanceCompliance; }
        public double getDriftThreshold() { return driftThreshold; }
        public void setDriftThreshold(double driftThreshold) { this.driftThreshold = driftThreshold; }
        public double getBiasThreshold() { return biasThreshold; }
        public void setBiasThreshold(double biasThreshold) { this.biasThreshold = biasThreshold; }
        public int getMinimumDataPointsForAnalysis() { return minimumDataPointsForAnalysis; }
        public void setMinimumDataPointsForAnalysis(int minimumDataPointsForAnalysis) { this.minimumDataPointsForAnalysis = minimumDataPointsForAnalysis; }
    }

    // Main class getters and setters
    public SustainabilityConfig getSustainability() { return sustainability; }
    public void setSustainability(SustainabilityConfig sustainability) { this.sustainability = sustainability; }
    public DeveloperExperienceConfig getDevex() { return devex; }
    public void setDevex(DeveloperExperienceConfig devex) { this.devex = devex; }
    public ComplianceConfig getCompliance() { return compliance; }
    public void setCompliance(ComplianceConfig compliance) { this.compliance = compliance; }
    public EdgeConfig getEdge() { return edge; }
    public void setEdge(EdgeConfig edge) { this.edge = edge; }
    public MLOpsConfig getMlops() { return mlops; }
    public void setMlops(MLOpsConfig mlops) { this.mlops = mlops; }
}