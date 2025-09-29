package com.monitoring.sustainability.model;

import lombok.Builder;
import lombok.Data;
import lombok.NonNull;

import java.time.Instant;
import java.util.Map;

/**
 * Modelo para representar la huella de carbono de operaciones del sistema
 */
@Data
@Builder
public class CarbonFootprint {
    
    @NonNull
    private final String operationId;
    
    @NonNull
    private final Double carbonEmissionKg;
    
    @NonNull
    private final PowerConsumption powerConsumption;
    
    @NonNull
    private final Instant timestamp;
    
    private final String region;
    private final String datacenter;
    private final Map<String, Double> emissionFactors;
    private final Double energyEfficiencyRating;
    private final String carbonSource; // RENEWABLE, FOSSIL, MIXED
    
    /**
     * Calcula el impacto de carbono por operación
     */
    public Double getCarbonPerOperation() {
        return carbonEmissionKg / powerConsumption.getOperationsCount();
    }
    
    /**
     * Verifica si la operación cumple con estándares ESG
     */
    public boolean isESGCompliant() {
        return carbonEmissionKg < 0.1; // Límite ESG ejemplo
    }
}