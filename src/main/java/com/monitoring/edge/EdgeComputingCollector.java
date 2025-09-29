package com.monitoring.edge;

import com.monitoring.core.collector.BaseCollector;
import com.monitoring.core.model.Metric;
import com.monitoring.edge.model.EdgeNode;
import com.monitoring.edge.model.EdgePerformance;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.Map;

/**
 * Edge Computing Observability Collector - Market First
 * 
 * Ultra-lightweight monitoring for edge computing environments,
 * IoT devices, and distributed computing scenarios.
 * 
 * Market Gap: Traditional monitoring tools are too heavy for edge deployments
 * Business Value: Enable monitoring at the edge with minimal resource impact
 */
@Component
public class EdgeComputingCollector extends BaseCollector {

    private final EdgeNodeService nodeService;
    private final EdgeNetworkService networkService;
    private final EdgeResourceService resourceService;
    private final EdgeSecurityService securityService;

    public EdgeComputingCollector(EdgeNodeService nodeService,
                                 EdgeNetworkService networkService,
                                 EdgeResourceService resourceService,
                                 EdgeSecurityService securityService) {
        this.nodeService = nodeService;
        this.networkService = networkService;
        this.resourceService = resourceService;
        this.securityService = securityService;
    }

    @Override
    public Flux<Metric> collect() {
        return Flux.interval(Duration.ofSeconds(15)) // High frequency for edge
                .flatMap(tick -> collectEdgeMetrics())
                .doOnNext(metric -> logger.debug("Edge metric collected: {}", metric));
    }

    private Flux<Metric> collectEdgeMetrics() {
        return Flux.merge(
            collectEdgeNodeHealth(),
            collectNetworkLatency(),
            collectResourceUtilization(),
            collectEdgeToCloudConnectivity(),
            collectSecurityPosture(),
            collectIoTDeviceMetrics(),
            collectEdgeApplicationPerformance()
        );
    }

    /**
     * Edge Node Health and Status
     */
    private Flux<Metric> collectEdgeNodeHealth() {
        return nodeService.getActiveNodes()
                .flatMapMany(nodes ->
                    Flux.fromIterable(nodes)
                        .flatMap(node -> evaluateNodeHealth(node))
                );
    }

    private Flux<Metric> evaluateNodeHealth(EdgeNode node) {
        return nodeService.getNodeHealth(node)
                .map(health -> Metric.builder()
                        .name("edge.node.health_score")
                        .value(health.getHealthScore())
                        .unit("health_percentage")
                        .tag("node_id", node.getNodeId())
                        .tag("node_type", node.getType())
                        .tag("location", node.getLocation())
                        .tag("connectivity_status", health.getConnectivityStatus())
                        .metadata(Map.of(
                            "uptime_hours", health.getUptimeHours(),
                            "last_heartbeat", health.getLastHeartbeat(),
                            "cpu_temperature", health.getCpuTemperature(),
                            "power_consumption", health.getPowerConsumption(),
                            "storage_health", health.getStorageHealth(),
                            "network_quality", health.getNetworkQuality(),
                            "edge_functions_active", health.getActiveFunctions(),
                            "error_rate_5min", health.getRecentErrorRate()
                        ))
                        .build());
    }

    /**
     * Network Latency and Quality Monitoring
     */
    private Flux<Metric> collectNetworkLatency() {
        return networkService.measureNetworkPerformance()
                .flatMapMany(performance ->
                    Flux.fromIterable(performance.getConnections())
                        .map(connection -> Metric.builder()
                                .name("edge.network.latency")
                                .value(connection.getLatencyMs())
                                .unit("milliseconds")
                                .tag("source_node", connection.getSourceNode())
                                .tag("destination", connection.getDestination())
                                .tag("connection_type", connection.getType())
                                .tag("network_path", connection.getNetworkPath())
                                .metadata(Map.of(
                                    "jitter_ms", connection.getJitterMs(),
                                    "packet_loss_percentage", connection.getPacketLossPercentage(),
                                    "bandwidth_utilization", connection.getBandwidthUtilization(),
                                    "quality_score", connection.getQualityScore(),
                                    "route_hops", connection.getRouteHops(),
                                    "failover_available", connection.isFailoverAvailable()
                                ))
                                .build())
                );
    }

    /**
     * Edge Resource Utilization (CPU, Memory, Storage with constraints)
     */
    private Flux<Metric> collectResourceUtilization() {
        return resourceService.getResourceUsage()
                .flatMapMany(usage ->
                    Flux.fromIterable(usage.getNodeResources())
                        .flatMap(nodeResource -> Flux.just(
                            // CPU Usage (with thermal constraints)
                            Metric.builder()
                                    .name("edge.resource.cpu_utilization")
                                    .value(nodeResource.getCpuUtilizationPercentage())
                                    .unit("percentage")
                                    .tag("node_id", nodeResource.getNodeId())
                                    .tag("cpu_type", nodeResource.getCpuType())
                                    .tag("thermal_status", nodeResource.getThermalStatus())
                                    .metadata(Map.of(
                                        "cpu_frequency_mhz", nodeResource.getCpuFrequencyMhz(),
                                        "core_count", nodeResource.getCoreCount(),
                                        "temperature_celsius", nodeResource.getTemperatureCelsius(),
                                        "throttling_active", nodeResource.isThrottlingActive(),
                                        "power_efficiency", nodeResource.getPowerEfficiency()
                                    ))
                                    .build(),
                            
                            // Memory Usage (with swap considerations)
                            Metric.builder()
                                    .name("edge.resource.memory_utilization")
                                    .value(nodeResource.getMemoryUtilizationPercentage())
                                    .unit("percentage")
                                    .tag("node_id", nodeResource.getNodeId())
                                    .tag("memory_type", nodeResource.getMemoryType())
                                    .metadata(Map.of(
                                        "total_memory_mb", nodeResource.getTotalMemoryMb(),
                                        "available_memory_mb", nodeResource.getAvailableMemoryMb(),
                                        "swap_usage_mb", nodeResource.getSwapUsageMb(),
                                        "memory_pressure", nodeResource.getMemoryPressure(),
                                        "oom_kills_recent", nodeResource.getOomKillsRecent()
                                    ))
                                    .build(),
                            
                            // Storage Usage (with wear leveling for flash)
                            Metric.builder()
                                    .name("edge.resource.storage_utilization")
                                    .value(nodeResource.getStorageUtilizationPercentage())
                                    .unit("percentage")
                                    .tag("node_id", nodeResource.getNodeId())
                                    .tag("storage_type", nodeResource.getStorageType())
                                    .metadata(Map.of(
                                        "total_storage_gb", nodeResource.getTotalStorageGb(),
                                        "available_storage_gb", nodeResource.getAvailableStorageGb(),
                                        "io_operations_per_sec", nodeResource.getIopsUtilization(),
                                        "wear_level_percentage", nodeResource.getWearLevelPercentage(),
                                        "bad_blocks_count", nodeResource.getBadBlocksCount(),
                                        "predicted_lifespan_days", nodeResource.getPredictedLifespanDays()
                                    ))
                                    .build()
                        ))
                );
    }

    /**
     * Edge-to-Cloud Connectivity Monitoring
     */
    private Flux<Metric> collectEdgeToCloudConnectivity() {
        return networkService.getCloudConnectivity()
                .map(connectivity -> Metric.builder()
                        .name("edge.connectivity.cloud_link_quality")
                        .value(connectivity.getLinkQualityScore())
                        .unit("quality_score")
                        .tag("cloud_region", connectivity.getCloudRegion())
                        .tag("connection_method", connectivity.getConnectionMethod())
                        .tag("redundancy_status", connectivity.getRedundancyStatus())
                        .metadata(Map.of(
                            "round_trip_time_ms", connectivity.getRoundTripTimeMs(),
                            "bandwidth_mbps", connectivity.getBandwidthMbps(),
                            "data_sync_lag_seconds", connectivity.getDataSyncLagSeconds(),
                            "connection_stability", connectivity.getConnectionStability(),
                            "failover_tested_hours_ago", connectivity.getFailoverTestedHoursAgo(),
                            "cost_per_gb", connectivity.getCostPerGb(),
                            "edge_cache_hit_rate", connectivity.getEdgeCacheHitRate()
                        ))
                        .build());
    }

    /**
     * Edge Security Posture
     */
    private Flux<Metric> collectSecurityPosture() {
        return securityService.assessEdgeSecurity()
                .flatMapMany(security ->
                    Flux.fromIterable(security.getSecurityAssessments())
                        .map(assessment -> Metric.builder()
                                .name("edge.security.posture_score")
                                .value(assessment.getSecurityScore())
                                .unit("security_score")
                                .tag("node_id", assessment.getNodeId())
                                .tag("security_level", assessment.getSecurityLevel())
                                .tag("threat_level", assessment.getThreatLevel())
                                .metadata(Map.of(
                                    "certificate_expiry_days", assessment.getCertificateExpiryDays(),
                                    "firmware_version", assessment.getFirmwareVersion(),
                                    "security_patches_pending", assessment.getSecurityPatchesPending(),
                                    "intrusion_attempts_24h", assessment.getIntrusionAttempts24h(),
                                    "encryption_status", assessment.getEncryptionStatus(),
                                    "access_control_violations", assessment.getAccessControlViolations(),
                                    "secure_boot_status", assessment.getSecureBootStatus()
                                ))
                                .build())
                );
    }

    /**
     * IoT Device Metrics Aggregation
     */
    private Flux<Metric> collectIoTDeviceMetrics() {
        return nodeService.getIoTDeviceAggregates()
                .map(aggregate -> Metric.builder()
                        .name("edge.iot.device_aggregate")
                        .value(aggregate.getTotalDevices())
                        .unit("device_count")
                        .tag("device_type", aggregate.getDeviceType())
                        .tag("protocol", aggregate.getProtocol())
                        .tag("edge_node", aggregate.getEdgeNodeId())
                        .metadata(Map.of(
                            "active_devices", aggregate.getActiveDevices(),
                            "offline_devices", aggregate.getOfflineDevices(),
                            "battery_low_devices", aggregate.getBatteryLowDevices(),
                            "firmware_outdated_devices", aggregate.getFirmwareOutdatedDevices(),
                            "data_rate_messages_per_hour", aggregate.getDataRateMessagesPerHour(),
                            "average_signal_strength", aggregate.getAverageSignalStrength(),
                            "device_health_distribution", aggregate.getDeviceHealthDistribution()
                        ))
                        .build());
    }

    /**
     * Edge Application Performance
     */
    private Flux<Metric> collectEdgeApplicationPerformance() {
        return nodeService.getEdgeApplications()
                .flatMapMany(applications ->
                    Flux.fromIterable(applications)
                        .flatMap(app -> resourceService.getApplicationPerformance(app))
                        .map(performance -> Metric.builder()
                                .name("edge.application.performance")
                                .value(performance.getPerformanceScore())
                                .unit("performance_score")
                                .tag("application_name", performance.getApplicationName())
                                .tag("edge_node", performance.getEdgeNodeId())
                                .tag("application_type", performance.getApplicationType())
                                .metadata(Map.of(
                                    "response_time_p95_ms", performance.getResponseTimeP95Ms(),
                                    "requests_per_second", performance.getRequestsPerSecond(),
                                    "error_rate_percentage", performance.getErrorRatePercentage(),
                                    "memory_usage_mb", performance.getMemoryUsageMb(),
                                    "cpu_usage_percentage", performance.getCpuUsagePercentage(),
                                    "edge_cache_efficiency", performance.getEdgeCacheEfficiency(),
                                    "local_processing_ratio", performance.getLocalProcessingRatio()
                                ))
                                .build())
                );
    }

    @Override
    public String getCollectorType() {
        return "edge-computing";
    }

    @Override
    public boolean isHealthy() {
        return nodeService.isHealthy() && 
               networkService.isHealthy() && 
               resourceService.isHealthy() &&
               securityService.isHealthy();
    }
}