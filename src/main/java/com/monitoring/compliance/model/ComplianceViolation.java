package com.monitoring.compliance.model;

import lombok.Builder;
import lombok.Data;
import lombok.NonNull;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Modelo para violaciones de compliance predichas por IA
 */
@Data
@Builder
public class ComplianceViolation {
    
    @NonNull
    private final String violationId;
    
    @NonNull
    private final ComplianceStandard standard; // GDPR, SOX, HIPAA, PCI_DSS
    
    @NonNull
    private final ViolationType type;
    
    @NonNull
    private final Double predictionConfidence; // 0.0 - 1.0
    
    @NonNull
    private final Instant predictedOccurrence;
    
    private final String affectedSystem;
    private final String dataCategory;
    private final List<String> rootCauses;
    private final Map<String, Object> evidenceData;
    private final String recommendedAction;
    private final ViolationSeverity severity;
    private final Double financialImpact; // Estimated cost
    
    /**
     * Verifica si la violación requiere acción inmediata
     */
    public boolean requiresImmediateAction() {
        return predictionConfidence > 0.8 && 
               (severity == ViolationSeverity.HIGH || severity == ViolationSeverity.CRITICAL);
    }
    
    /**
     * Calcula el tiempo disponible para remediar
     */
    public long getTimeToRemediate() {
        return predictedOccurrence.getEpochSecond() - Instant.now().getEpochSecond();
    }
    
    public enum ComplianceStandard {
        GDPR, SOX, HIPAA, PCI_DSS, ISO27001, NIST, CCPA
    }
    
    public enum ViolationType {
        DATA_BREACH, UNAUTHORIZED_ACCESS, DATA_RETENTION, 
        ENCRYPTION_FAILURE, AUDIT_TRAIL_GAP, PRIVACY_VIOLATION
    }
    
    public enum ViolationSeverity {
        LOW, MEDIUM, HIGH, CRITICAL
    }
}