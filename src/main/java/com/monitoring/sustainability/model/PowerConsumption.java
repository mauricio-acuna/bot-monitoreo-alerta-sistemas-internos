package com.monitoring.sustainability.model;

import lombok.Builder;
import lombok.Data;
import lombok.NonNull;

import java.time.Duration;
import java.time.Instant;

/**
 * Modelo para consumo de energía del sistema
 */
@Data
@Builder
public class PowerConsumption {
    
    @NonNull
    private final Double watts;
    
    @NonNull
    private final Duration duration;
    
    @NonNull
    private final Instant timestamp;
    
    private final String component; // CPU, GPU, MEMORY, STORAGE, NETWORK
    private final Integer operationsCount;
    private final Double efficiency; // Operaciones por watt
    private final String powerSource; // GRID, SOLAR, WIND, BATTERY
    
    /**
     * Calcula el consumo total en kWh
     */
    public Double getKilowattHours() {
        return (watts * duration.toHours()) / 1000.0;
    }
    
    /**
     * Calcula eficiencia energética
     */
    public Double getEnergyEfficiency() {
        return operationsCount != null ? operationsCount / watts : 0.0;
    }
}