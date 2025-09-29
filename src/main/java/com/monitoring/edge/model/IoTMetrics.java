package com.monitoring.edge.model;

import lombok.Builder;
import lombok.Data;
import lombok.NonNull;

import java.time.Instant;
import java.util.Map;

/**
 * Métricas específicas de dispositivos IoT
 */
@Data
@Builder
public class IoTMetrics {
    
    @NonNull
    private final String deviceId;
    
    @NonNull
    private final Instant timestamp;
    
    // Network Metrics
    private final Long bytesReceived;
    private final Long bytesSent;
    private final Integer packetsLost;
    private final Double latency; // milliseconds
    private final Double jitter; // milliseconds
    
    // Device Health
    private final Integer uptimeSeconds;
    private final Integer restartCount;
    private final Double errorRate; // errors per hour
    private final Map<String, Integer> errorCounts;
    
    // Sensor Data Quality
    private final Double dataAccuracy; // 0.0 - 1.0
    private final Integer missedReadings;
    private final Double calibrationDrift;
    private final Instant lastCalibration;
    
    // Edge Processing
    private final Integer localProcessingTasks;
    private final Double edgeComputeUtilization;
    private final Long dataProcessedLocally; // bytes
    private final Long dataForwardedToCloud; // bytes
    
    // Security Metrics
    private final Integer authenticationFailures;
    private final Integer securityAlerts;
    private final String encryptionStatus;
    private final Instant lastSecurityUpdate;
    
    /**
     * Calcula la confiabilidad del dispositivo
     */
    public Double getReliabilityScore() {
        double uptimeScore = uptimeSeconds != null ? 
            Math.min(1.0, uptimeSeconds / (24.0 * 3600.0)) : 0.5;
        
        double errorScore = errorRate != null ? 
            Math.max(0.0, 1.0 - (errorRate / 10.0)) : 1.0;
        
        double dataQualityScore = dataAccuracy != null ? dataAccuracy : 0.8;
        
        return (uptimeScore + errorScore + dataQualityScore) / 3.0;
    }
    
    /**
     * Verifica si el dispositivo necesita mantenimiento
     */
    public boolean needsMaintenance() {
        boolean highErrorRate = errorRate != null && errorRate > 5.0;
        boolean oldCalibration = lastCalibration != null && 
            lastCalibration.isBefore(Instant.now().minusSeconds(30 * 24 * 3600)); // 30 days
        boolean lowDataQuality = dataAccuracy != null && dataAccuracy < 0.8;
        
        return highErrorRate || oldCalibration || lowDataQuality;
    }
}