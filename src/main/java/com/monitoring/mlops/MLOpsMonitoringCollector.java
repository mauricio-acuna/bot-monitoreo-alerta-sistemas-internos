package com.monitoring.mlops;

import com.monitoring.core.collector.BaseCollector;
import com.monitoring.core.model.Metric;
import com.monitoring.mlops.model.MLModel;
import com.monitoring.mlops.model.ModelPerformance;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.Map;

/**
 * MLOps Monitoring Collector - Next Generation AI Ops
 * 
 * Specialized monitoring for ML models in production,
 * detecting drift, bias, and performance degradation.
 * 
 * Market Gap: No comprehensive ML model monitoring integrated with infrastructure
 * Business Value: Prevent AI failures, ensure model reliability, compliance
 */
@Component
public class MLOpsMonitoringCollector extends BaseCollector {

    private final ModelRegistryService modelRegistry;
    private final ModelPerformanceService performanceService;
    private final DataDriftService driftService;
    private final BiasDetectionService biasService;
    private final ExplainabilityService explainabilityService;
    private final ModelGovernanceService governanceService;

    public MLOpsMonitoringCollector(ModelRegistryService modelRegistry,
                                   ModelPerformanceService performanceService,
                                   DataDriftService driftService,
                                   BiasDetectionService biasService,
                                   ExplainabilityService explainabilityService,
                                   ModelGovernanceService governanceService) {
        this.modelRegistry = modelRegistry;
        this.performanceService = performanceService;
        this.driftService = driftService;
        this.biasService = biasService;
        this.explainabilityService = explainabilityService;
        this.governanceService = governanceService;
    }

    @Override
    public Flux<Metric> collect() {
        return Flux.interval(Duration.ofMinutes(2)) // Models need frequent monitoring
                .flatMap(tick -> collectMLMetrics())
                .doOnNext(metric -> logger.debug("MLOps metric collected: {}", metric));
    }

    private Flux<Metric> collectMLMetrics() {
        return Flux.merge(
            collectModelPerformance(),
            collectDataDrift(),
            collectModelDrift(),
            collectBiasDetection(),
            collectExplainabilityMetrics(),
            collectModelGovernance(),
            collectFeatureImportance(),
            collectPredictionDistribution(),
            collectModelLatency(),
            collectResourceUsage()
        );
    }

    /**
     * Model Performance Monitoring
     */
    private Flux<Metric> collectModelPerformance() {
        return modelRegistry.getActiveModels()
                .flatMapMany(models ->
                    Flux.fromIterable(models)
                        .flatMap(model -> evaluateModelPerformance(model))
                );
    }

    private Flux<Metric> evaluateModelPerformance(MLModel model) {
        return performanceService.getCurrentPerformance(model)
                .flatMapMany(performance -> Flux.just(
                    // Overall Model Accuracy
                    Metric.builder()
                            .name("mlops.model.accuracy")
                            .value(performance.getAccuracy())
                            .unit("accuracy_score")
                            .tag("model_name", model.getName())
                            .tag("model_version", model.getVersion())
                            .tag("model_type", model.getType())
                            .tag("performance_tier", calculatePerformanceTier(performance.getAccuracy()))
                            .metadata(Map.of(
                                "precision", performance.getPrecision(),
                                "recall", performance.getRecall(),
                                "f1_score", performance.getF1Score(),
                                "auc_roc", performance.getAucRoc(),
                                "baseline_accuracy", performance.getBaselineAccuracy(),
                                "performance_delta", performance.getPerformanceDelta(),
                                "confidence_interval", performance.getConfidenceInterval(),
                                "training_data_size", model.getTrainingDataSize()
                            ))
                            .build(),
                    
                    // Prediction Confidence
                    Metric.builder()
                            .name("mlops.model.prediction_confidence")
                            .value(performance.getAveragePredictionConfidence())
                            .unit("confidence_score")
                            .tag("model_name", model.getName())
                            .tag("model_version", model.getVersion())
                            .metadata(Map.of(
                                "confidence_p25", performance.getConfidenceP25(),
                                "confidence_p50", performance.getConfidenceP50(),
                                "confidence_p75", performance.getConfidenceP75(),
                                "confidence_p95", performance.getConfidenceP95(),
                                "low_confidence_predictions_ratio", performance.getLowConfidencePredictionsRatio(),
                                "calibration_score", performance.getCalibrationScore()
                            ))
                            .build(),
                    
                    // Model Throughput
                    Metric.builder()
                            .name("mlops.model.throughput")
                            .value(performance.getPredictionsPerSecond())
                            .unit("predictions_per_second")
                            .tag("model_name", model.getName())
                            .tag("deployment_type", model.getDeploymentType())
                            .metadata(Map.of(
                                "batch_size", performance.getBatchSize(),
                                "concurrent_requests", performance.getConcurrentRequests(),
                                "queue_length", performance.getQueueLength(),
                                "processing_capacity", performance.getProcessingCapacity(),
                                "bottleneck_component", performance.getBottleneckComponent()
                            ))
                            .build()
                ));
    }

    /**
     * Data Drift Detection
     */
    private Flux<Metric> collectDataDrift() {
        return driftService.detectDataDrift()
                .flatMapMany(driftResults ->
                    Flux.fromIterable(driftResults)
                        .map(drift -> Metric.builder()
                                .name("mlops.drift.data_drift_score")
                                .value(drift.getDriftScore())
                                .unit("drift_score")
                                .tag("model_name", drift.getModelName())
                                .tag("feature_name", drift.getFeatureName())
                                .tag("drift_type", drift.getDriftType())
                                .tag("drift_severity", drift.getSeverity())
                                .metadata(Map.of(
                                    "statistical_test", drift.getStatisticalTest(),
                                    "p_value", drift.getPValue(),
                                    "effect_size", drift.getEffectSize(),
                                    "drift_direction", drift.getDriftDirection(),
                                    "drift_magnitude", drift.getDriftMagnitude(),
                                    "reference_period", drift.getReferencePeriod(),
                                    "detection_period", drift.getDetectionPeriod(),
                                    "suggested_action", drift.getSuggestedAction()
                                ))
                                .build())
                );
    }

    /**
     * Model Drift (Concept Drift) Detection
     */
    private Flux<Metric> collectModelDrift() {
        return driftService.detectModelDrift()
                .map(modelDrift -> Metric.builder()
                        .name("mlops.drift.model_drift_score")
                        .value(modelDrift.getDriftScore())
                        .unit("drift_score")
                        .tag("model_name", modelDrift.getModelName())
                        .tag("drift_type", "concept_drift")
                        .tag("detection_method", modelDrift.getDetectionMethod())
                        .metadata(Map.of(
                            "performance_degradation", modelDrift.getPerformanceDegradation(),
                            "prediction_shift", modelDrift.getPredictionShift(),
                            "feature_importance_change", modelDrift.getFeatureImportanceChange(),
                            "retraining_recommended", modelDrift.isRetrainingRecommended(),
                            "estimated_retrain_improvement", modelDrift.getEstimatedRetrainImprovement(),
                            "data_volume_required", modelDrift.getDataVolumeRequired(),
                            "drift_root_cause", modelDrift.getRootCause()
                        ))
                        .build());
    }

    /**
     * Bias Detection and Fairness Monitoring
     */
    private Flux<Metric> collectBiasDetection() {
        return biasService.detectBias()
                .flatMapMany(biasResults ->
                    Flux.fromIterable(biasResults)
                        .map(bias -> Metric.builder()
                                .name("mlops.fairness.bias_score")
                                .value(bias.getBiasScore())
                                .unit("bias_score")
                                .tag("model_name", bias.getModelName())
                                .tag("protected_attribute", bias.getProtectedAttribute())
                                .tag("bias_type", bias.getBiasType())
                                .tag("fairness_metric", bias.getFairnessMetric())
                                .metadata(Map.of(
                                    "demographic_parity", bias.getDemographicParity(),
                                    "equalized_odds", bias.getEqualizedOdds(),
                                    "calibration_fairness", bias.getCalibrationFairness(),
                                    "individual_fairness", bias.getIndividualFairness(),
                                    "bias_magnitude", bias.getBiasMagnitude(),
                                    "affected_groups", bias.getAffectedGroups(),
                                    "mitigation_strategies", bias.getMitigationStrategies(),
                                    "regulatory_risk", bias.getRegulatoryRisk()
                                ))
                                .build())
                );
    }

    /**
     * Model Explainability and Interpretability
     */
    private Flux<Metric> collectExplainabilityMetrics() {
        return explainabilityService.analyzeExplainability()
                .map(explainability -> Metric.builder()
                        .name("mlops.explainability.interpretability_score")
                        .value(explainability.getInterpretabilityScore())
                        .unit("interpretability_score")
                        .tag("model_name", explainability.getModelName())
                        .tag("explanation_method", explainability.getExplanationMethod())
                        .tag("explainability_level", explainability.getExplainabilityLevel())
                        .metadata(Map.of(
                            "feature_importance_stability", explainability.getFeatureImportanceStability(),
                            "explanation_consistency", explainability.getExplanationConsistency(),
                            "local_explanation_quality", explainability.getLocalExplanationQuality(),
                            "global_explanation_quality", explainability.getGlobalExplanationQuality(),
                            "counterfactual_explanations", explainability.getCounterfactualExplanations(),
                            "explanation_coverage", explainability.getExplanationCoverage(),
                            "regulatory_compliance", explainability.getRegulatoryCompliance()
                        ))
                        .build());
    }

    /**
     * Model Governance and Compliance
     */
    private Flux<Metric> collectModelGovernance() {
        return governanceService.assessGovernance()
                .flatMapMany(governance ->
                    Flux.fromIterable(governance.getModelAssessments())
                        .map(assessment -> Metric.builder()
                                .name("mlops.governance.compliance_score")
                                .value(assessment.getComplianceScore())
                                .unit("compliance_score")
                                .tag("model_name", assessment.getModelName())
                                .tag("governance_framework", assessment.getGovernanceFramework())
                                .tag("risk_level", assessment.getRiskLevel())
                                .metadata(Map.of(
                                    "model_documentation_completeness", assessment.getDocumentationCompleteness(),
                                    "testing_coverage", assessment.getTestingCoverage(),
                                    "approval_status", assessment.getApprovalStatus(),
                                    "audit_trail_completeness", assessment.getAuditTrailCompleteness(),
                                    "change_management_compliance", assessment.getChangeManagementCompliance(),
                                    "data_lineage_tracking", assessment.getDataLineageTracking(),
                                    "ethical_review_status", assessment.getEthicalReviewStatus(),
                                    "regulatory_alignment", assessment.getRegulatoryAlignment()
                                ))
                                .build())
                );
    }

    /**
     * Feature Importance Tracking
     */
    private Flux<Metric> collectFeatureImportance() {
        return explainabilityService.getFeatureImportance()
                .flatMapMany(featureImportance ->
                    Flux.fromIterable(featureImportance.getFeatures())
                        .map(feature -> Metric.builder()
                                .name("mlops.features.importance_score")
                                .value(feature.getImportanceScore())
                                .unit("importance_score")
                                .tag("model_name", featureImportance.getModelName())
                                .tag("feature_name", feature.getFeatureName())
                                .tag("feature_type", feature.getFeatureType())
                                .tag("importance_rank", String.valueOf(feature.getRank()))
                                .metadata(Map.of(
                                    "importance_change_rate", feature.getImportanceChangeRate(),
                                    "correlation_with_target", feature.getCorrelationWithTarget(),
                                    "feature_stability", feature.getFeatureStability(),
                                    "data_quality_score", feature.getDataQualityScore(),
                                    "missing_value_rate", feature.getMissingValueRate(),
                                    "outlier_rate", feature.getOutlierRate()
                                ))
                                .build())
                );
    }

    /**
     * Prediction Distribution Analysis
     */
    private Flux<Metric> collectPredictionDistribution() {
        return performanceService.getPredictionDistribution()
                .map(distribution -> Metric.builder()
                        .name("mlops.predictions.distribution_health")
                        .value(distribution.getDistributionHealthScore())
                        .unit("health_score")
                        .tag("model_name", distribution.getModelName())
                        .tag("prediction_type", distribution.getPredictionType())
                        .metadata(Map.of(
                            "prediction_mean", distribution.getMean(),
                            "prediction_variance", distribution.getVariance(),
                            "prediction_skewness", distribution.getSkewness(),
                            "prediction_kurtosis", distribution.getKurtosis(),
                            "distribution_shift", distribution.getDistributionShift(),
                            "outlier_predictions_ratio", distribution.getOutlierPredictionsRatio(),
                            "prediction_concentration", distribution.getPredictionConcentration()
                        ))
                        .build());
    }

    /**
     * Model Inference Latency
     */
    private Flux<Metric> collectModelLatency() {
        return performanceService.getLatencyMetrics()
                .flatMapMany(latencyData ->
                    Flux.fromIterable(latencyData.getModelLatencies())
                        .map(latency -> Metric.builder()
                                .name("mlops.performance.inference_latency")
                                .value(latency.getP95LatencyMs())
                                .unit("milliseconds")
                                .tag("model_name", latency.getModelName())
                                .tag("deployment_type", latency.getDeploymentType())
                                .tag("hardware_type", latency.getHardwareType())
                                .metadata(Map.of(
                                    "p50_latency_ms", latency.getP50LatencyMs(),
                                    "p90_latency_ms", latency.getP90LatencyMs(),
                                    "p99_latency_ms", latency.getP99LatencyMs(),
                                    "max_latency_ms", latency.getMaxLatencyMs(),
                                    "preprocessing_time_ms", latency.getPreprocessingTimeMs(),
                                    "inference_time_ms", latency.getInferenceTimeMs(),
                                    "postprocessing_time_ms", latency.getPostprocessingTimeMs()
                                ))
                                .build())
                );
    }

    /**
     * Model Resource Usage
     */
    private Flux<Metric> collectResourceUsage() {
        return performanceService.getResourceUsage()
                .flatMapMany(resourceData ->
                    Flux.fromIterable(resourceData.getModelResources())
                        .map(resource -> Metric.builder()
                                .name("mlops.resources.efficiency_score")
                                .value(resource.getEfficiencyScore())
                                .unit("efficiency_score")
                                .tag("model_name", resource.getModelName())
                                .tag("resource_type", resource.getResourceType())
                                .tag("deployment_platform", resource.getDeploymentPlatform())
                                .metadata(Map.of(
                                    "cpu_utilization_percentage", resource.getCpuUtilizationPercentage(),
                                    "memory_usage_mb", resource.getMemoryUsageMb(),
                                    "gpu_utilization_percentage", resource.getGpuUtilizationPercentage(),
                                    "predictions_per_cpu_hour", resource.getPredictionsPerCpuHour(),
                                    "cost_per_prediction", resource.getCostPerPrediction(),
                                    "energy_efficiency", resource.getEnergyEfficiency(),
                                    "scaling_efficiency", resource.getScalingEfficiency()
                                ))
                                .build())
                );
    }

    private String calculatePerformanceTier(double accuracy) {
        if (accuracy >= 0.95) return "EXCELLENT";
        if (accuracy >= 0.90) return "GOOD";
        if (accuracy >= 0.80) return "FAIR";
        if (accuracy >= 0.70) return "POOR";
        return "CRITICAL";
    }

    @Override
    public String getCollectorType() {
        return "mlops-monitoring";
    }

    @Override
    public boolean isHealthy() {
        return modelRegistry.isHealthy() && 
               performanceService.isHealthy() && 
               driftService.isHealthy() &&
               biasService.isHealthy() &&
               explainabilityService.isHealthy() &&
               governanceService.isHealthy();
    }
}