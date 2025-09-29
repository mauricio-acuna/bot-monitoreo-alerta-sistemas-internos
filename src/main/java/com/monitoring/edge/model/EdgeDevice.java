package com.monitoring.edge.model;

import lombok.Builder;
import lombok.Data;
import lombok.NonNull;

import java.time.Instant;
import java.util.Map;

/**
 * Modelo para dispositivos de edge computing
 */
@Data
@Builder
public class EdgeDevice {
    
    @NonNull
    private final String deviceId;
    
    @NonNull
    private final String location;
    
    @NonNull
    private final DeviceType type;
    
    @NonNull
    private final Instant lastSeen;
    
    private final String firmwareVersion;
    private final Double batteryLevel; // 0.0 - 100.0
    private final Integer signalStrength; // dBm
    private final Double temperature; // Celsius
    private final Double cpuUsage; // 0.0 - 100.0
    private final Double memoryUsage; // 0.0 - 100.0
    private final ConnectionStatus connectionStatus;
    private final Map<String, Object> sensorData;
    private final String networkProvider;
    private final Double dataTransferRate; // Mbps
    
    /**
     * Verifica si el dispositivo está saludable
     */
    public boolean isHealthy() {
        boolean batteryOk = batteryLevel == null || batteryLevel > 20.0;
        boolean tempOk = temperature == null || (temperature > -40 && temperature < 85);
        boolean cpuOk = cpuUsage == null || cpuUsage < 90.0;
        boolean memoryOk = memoryUsage == null || memoryUsage < 90.0;
        boolean connectionOk = connectionStatus == ConnectionStatus.CONNECTED;
        
        return batteryOk && tempOk && cpuOk && memoryOk && connectionOk;
    }
    
    /**
     * Calcula el score de performance del dispositivo
     */
    public Double getPerformanceScore() {
        double score = 100.0;
        
        if (batteryLevel != null) score *= (batteryLevel / 100.0);
        if (cpuUsage != null) score *= (1.0 - cpuUsage / 100.0);
        if (memoryUsage != null) score *= (1.0 - memoryUsage / 100.0);
        if (connectionStatus != ConnectionStatus.CONNECTED) score *= 0.5;
        
        return Math.max(0.0, score);
    }
    
    public enum DeviceType {
        IOT_SENSOR, EDGE_GATEWAY, INDUSTRIAL_PLC, 
        SMART_CAMERA, ENVIRONMENTAL_MONITOR, VEHICLE_UNIT
    }
    
    public enum ConnectionStatus {
        CONNECTED, DISCONNECTED, INTERMITTENT, UNKNOWN
    }
}