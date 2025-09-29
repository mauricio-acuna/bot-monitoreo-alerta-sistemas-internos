package com.monitoring.devex;

import com.monitoring.core.collector.BaseCollector;
import com.monitoring.core.model.Metric;
import com.monitoring.devex.model.DoraMetrics;
import com.monitoring.devex.model.DeveloperProductivity;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.Map;

/**
 * Developer Experience Intelligence Collector - Innovación de Mercado
 * 
 * Conecta métricas de sistema con productividad del desarrollador,
 * implementando DORA metrics con correlación de incidentes.
 * 
 * Market Gap: No existe correlación entre salud del sistema y developer experience
 * Business Value: Optimize developer productivity, reduce burnout, improve delivery
 */
@Component
public class DeveloperExperienceCollector extends BaseCollector {

    private final DoraMetricsService doraService;
    private final DeveloperProductivityService productivityService;
    private final IncidentCorrelationService incidentService;
    private final CodeQualityService codeQualityService;

    public DeveloperExperienceCollector(DoraMetricsService doraService,
                                       DeveloperProductivityService productivityService,
                                       IncidentCorrelationService incidentService,
                                       CodeQualityService codeQualityService) {
        this.doraService = doraService;
        this.productivityService = productivityService;
        this.incidentService = incidentService;
        this.codeQualityService = codeQualityService;
    }

    @Override
    public Flux<Metric> collect() {
        return Flux.interval(Duration.ofMinutes(5))
                .flatMap(tick -> collectDeveloperMetrics())
                .doOnNext(metric -> logger.debug("Developer Experience metric: {}", metric));
    }

    private Flux<Metric> collectDeveloperMetrics() {
        return Flux.merge(
            collectDoraMetrics(),
            collectProductivityMetrics(),
            collectIncidentImpact(),
            collectDeveloperWellbeing(),
            collectCodeQualityTrends(),
            collectDeploymentExperience()
        );
    }

    /**
     * DORA Metrics: Deployment Frequency, Lead Time, MTTR, Change Failure Rate
     */
    private Flux<Metric> collectDoraMetrics() {
        return doraService.getCurrentMetrics()
                .flatMapMany(dora -> Flux.just(
                    // Deployment Frequency
                    Metric.builder()
                            .name("devex.dora.deployment_frequency")
                            .value(dora.getDeploymentFrequency())
                            .unit("deployments_per_day")
                            .tag("team", dora.getTeam())
                            .tag("performance_tier", calculateDoraPerformanceTier(dora))
                            .metadata(Map.of(
                                "trend", dora.getDeploymentTrend(),
                                "target", "3+ per day for elite performers",
                                "bottlenecks", dora.getDeploymentBottlenecks()
                            ))
                            .build(),
                    
                    // Lead Time for Changes
                    Metric.builder()
                            .name("devex.dora.lead_time")
                            .value(dora.getLeadTimeHours())
                            .unit("hours")
                            .tag("team", dora.getTeam())
                            .tag("complexity", dora.getAverageChangeComplexity())
                            .metadata(Map.of(
                                "code_review_time", dora.getCodeReviewTimeHours(),
                                "ci_cd_time", dora.getCiCdTimeHours(),
                                "deployment_time", dora.getDeploymentTimeHours(),
                                "optimization_opportunities", dora.getOptimizationOpportunities()
                            ))
                            .build(),
                    
                    // Mean Time to Recovery
                    Metric.builder()
                            .name("devex.dora.mttr")
                            .value(dora.getMeanTimeToRecoveryHours())
                            .unit("hours")
                            .tag("team", dora.getTeam())
                            .tag("severity_weighted", "true")
                            .metadata(Map.of(
                                "detection_time", dora.getMeanDetectionTime(),
                                "resolution_time", dora.getMeanResolutionTime(),
                                "escalation_patterns", dora.getEscalationPatterns()
                            ))
                            .build(),
                    
                    // Change Failure Rate
                    Metric.builder()
                            .name("devex.dora.change_failure_rate")
                            .value(dora.getChangeFailureRate())
                            .unit("percentage")
                            .tag("team", dora.getTeam())
                            .tag("risk_category", dora.getRiskCategory())
                            .metadata(Map.of(
                                "root_causes", dora.getTopFailureCauses(),
                                "prevention_opportunities", dora.getPreventionOpportunities(),
                                "quality_gates_effectiveness", dora.getQualityGatesEffectiveness()
                            ))
                            .build()
                ));
    }

    /**
     * Developer Productivity Intelligence
     */
    private Flux<Metric> collectProductivityMetrics() {
        return productivityService.getTeamProductivity()
                .flatMapMany(productivity -> Flux.just(
                    // Flow State Metrics
                    Metric.builder()
                            .name("devex.productivity.flow_state")
                            .value(productivity.getFlowStatePercentage())
                            .unit("percentage")
                            .tag("team", productivity.getTeam())
                            .tag("interruption_level", productivity.getInterruptionLevel())
                            .metadata(Map.of(
                                "context_switches_per_day", productivity.getContextSwitches(),
                                "focused_time_blocks", productivity.getFocusedTimeBlocks(),
                                "meeting_overload_score", productivity.getMeetingOverload(),
                                "notification_burden", productivity.getNotificationBurden()
                            ))
                            .build(),
                    
                    // Code Quality Velocity
                    Metric.builder()
                            .name("devex.productivity.quality_velocity")
                            .value(productivity.getQualityVelocity())
                            .unit("story_points_per_sprint")
                            .tag("team", productivity.getTeam())
                            .tag("technical_debt_ratio", productivity.getTechnicalDebtRatio())
                            .metadata(Map.of(
                                "bug_creation_rate", productivity.getBugCreationRate(),
                                "refactoring_ratio", productivity.getRefactoringRatio(),
                                "test_coverage_trend", productivity.getTestCoverageTrend(),
                                "code_review_efficiency", productivity.getCodeReviewEfficiency()
                            ))
                            .build(),
                    
                    // Learning and Growth
                    Metric.builder()
                            .name("devex.productivity.learning_velocity")
                            .value(productivity.getLearningVelocity())
                            .unit("skill_points_per_month")
                            .tag("team", productivity.getTeam())
                            .tag("technology_stack", productivity.getTechnologyStack())
                            .metadata(Map.of(
                                "new_technologies_adopted", productivity.getNewTechnologies(),
                                "mentoring_hours", productivity.getMentoringHours(),
                                "knowledge_sharing_score", productivity.getKnowledgeSharing(),
                                "certification_progress", productivity.getCertificationProgress()
                            ))
                            .build()
                ));
    }

    /**
     * Incident Impact on Developer Experience
     */
    private Flux<Metric> collectIncidentImpact() {
        return incidentService.getIncidentImpactOnDevelopers()
                .map(impact -> Metric.builder()
                        .name("devex.incident.productivity_impact")
                        .value(impact.getProductivityLossPercentage())
                        .unit("percentage")
                        .tag("incident_type", impact.getIncidentType())
                        .tag("team_affected", impact.getTeamAffected())
                        .tag("recovery_pattern", impact.getRecoveryPattern())
                        .metadata(Map.of(
                            "context_switching_cost", impact.getContextSwitchingCost(),
                            "stress_level_increase", impact.getStressLevelIncrease(),
                            "after_hours_work", impact.getAfterHoursWork(),
                            "burnout_risk_score", impact.getBurnoutRiskScore(),
                            "team_morale_impact", impact.getTeamMoraleImpact()
                        ))
                        .build());
    }

    /**
     * Developer Wellbeing and Satisfaction
     */
    private Flux<Metric> collectDeveloperWellbeing() {
        return productivityService.getWellbeingMetrics()
                .map(wellbeing -> Metric.builder()
                        .name("devex.wellbeing.satisfaction_score")
                        .value(wellbeing.getSatisfactionScore())
                        .unit("score_1_to_10")
                        .tag("team", wellbeing.getTeam())
                        .tag("wellbeing_trend", wellbeing.getTrend())
                        .tag("risk_level", wellbeing.getBurnoutRiskLevel())
                        .metadata(Map.of(
                            "work_life_balance", wellbeing.getWorkLifeBalance(),
                            "technical_challenges", wellbeing.getTechnicalChallenges(),
                            "career_growth", wellbeing.getCareerGrowth(),
                            "team_collaboration", wellbeing.getTeamCollaboration(),
                            "tool_satisfaction", wellbeing.getToolSatisfaction(),
                            "autonomy_level", wellbeing.getAutonomyLevel()
                        ))
                        .build());
    }

    /**
     * Code Quality Trends and Developer Impact
     */
    private Flux<Metric> collectCodeQualityTrends() {
        return codeQualityService.getQualityTrends()
                .map(quality -> Metric.builder()
                        .name("devex.code_quality.developer_impact")
                        .value(quality.getDeveloperImpactScore())
                        .unit("impact_score")
                        .tag("repository", quality.getRepository())
                        .tag("quality_gate_status", quality.getQualityGateStatus())
                        .metadata(Map.of(
                            "technical_debt_hours", quality.getTechnicalDebtHours(),
                            "code_smells_trend", quality.getCodeSmellsTrend(),
                            "test_maintenance_burden", quality.getTestMaintenanceBurden(),
                            "documentation_completeness", quality.getDocumentationCompleteness(),
                            "api_design_quality", quality.getApiDesignQuality()
                        ))
                        .build());
    }

    /**
     * Deployment Experience and Developer Friction
     */
    private Flux<Metric> collectDeploymentExperience() {
        return doraService.getDeploymentExperience()
                .map(deployment -> Metric.builder()
                        .name("devex.deployment.friction_score")
                        .value(deployment.getFrictionScore())
                        .unit("friction_points")
                        .tag("pipeline", deployment.getPipelineName())
                        .tag("deployment_complexity", deployment.getComplexity())
                        .metadata(Map.of(
                            "manual_steps_required", deployment.getManualSteps(),
                            "environment_inconsistencies", deployment.getEnvironmentInconsistencies(),
                            "rollback_complexity", deployment.getRollbackComplexity(),
                            "observability_gaps", deployment.getObservabilityGaps(),
                            "developer_confidence", deployment.getDeveloperConfidence()
                        ))
                        .build());
    }

    private String calculateDoraPerformanceTier(DoraMetrics dora) {
        // Elite: Deploy multiple times per day, <1 hour lead time, <1 hour MTTR, 0-15% CFR
        // High: Deploy between once per day and once per week, <1 day lead time, <1 day MTTR, 0-15% CFR
        // Medium: Deploy between once per week and once per month, 1-6 months lead time, 1 day-1 week MTTR, 0-15% CFR
        // Low: Deploy between once per month and once every 6 months, >6 months lead time, >1 week MTTR, >15% CFR
        
        if (dora.getDeploymentFrequency() >= 3 && 
            dora.getLeadTimeHours() < 1 && 
            dora.getMeanTimeToRecoveryHours() < 1 && 
            dora.getChangeFailureRate() <= 15) {
            return "ELITE";
        } else if (dora.getDeploymentFrequency() >= 0.2 && 
                   dora.getLeadTimeHours() < 24 && 
                   dora.getMeanTimeToRecoveryHours() < 24 && 
                   dora.getChangeFailureRate() <= 15) {
            return "HIGH";
        } else if (dora.getDeploymentFrequency() >= 0.033 && 
                   dora.getLeadTimeHours() < 4320 && 
                   dora.getMeanTimeToRecoveryHours() < 168 && 
                   dora.getChangeFailureRate() <= 15) {
            return "MEDIUM";
        } else {
            return "LOW";
        }
    }

    @Override
    public String getCollectorType() {
        return "developer-experience";
    }

    @Override
    public boolean isHealthy() {
        return doraService.isHealthy() && 
               productivityService.isHealthy() && 
               incidentService.isHealthy() &&
               codeQualityService.isHealthy();
    }
}