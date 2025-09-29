package com.monitoring.bot.alerting;

import com.monitoring.bot.core.MetricData;
import lombok.Builder;
import lombok.Data;
import lombok.NonNull;

import java.time.Duration;
import java.util.List;
import java.util.function.Predicate;

/**
 * Define las condiciones específicas que deben cumplirse para que se active una alerta.
 * 
 * Soporta diferentes tipos de evaluaciones:
 * - Comparaciones numéricas (>, <, =, >=, <=)
 * - Comparaciones de cadenas 
 * - Evaluaciones de ventana de tiempo
 * - Conteo de ocurrencias
 */
@Data
@Builder
public class RuleCondition {
    
    @NonNull
    private final String metric;
    
    @NonNull
    private final Operator operator;
    
    private final Double threshold;
    
    private final String value;
    
    private final Duration evaluationWindow;
    
    private final Integer minimumOccurrences;
    
    private final Predicate<MetricData> customPredicate;
    
    /**
     * Evalúa la condición contra una lista de puntos de datos de métrica
     */
    public boolean evaluate(List<MetricData> dataPoints) {
        if (dataPoints == null || dataPoints.isEmpty()) {
            return false;
        }
        
        // Filtrar solo los puntos de datos que coincidan con la métrica objetivo
        List<MetricData> relevantData = dataPoints.stream()
            .filter(data -> metric.equals(data.getMetricName()))
            .toList();
            
        if (relevantData.isEmpty()) {
            return false;
        }
        
        // Si hay un predicado personalizado, usarlo
        if (customPredicate != null) {
            return relevantData.stream().anyMatch(customPredicate);
        }
        
        // Evaluar condición basada en operador
        long matchingOccurrences = relevantData.stream()
            .mapToLong(data -> evaluateSingleDataPoint(data) ? 1 : 0)
            .sum();
            
        int requiredOccurrences = minimumOccurrences != null ? minimumOccurrences : 1;
        return matchingOccurrences >= requiredOccurrences;
    }
    
    /**
     * Evalúa un único punto de datos contra la condición
     */
    private boolean evaluateSingleDataPoint(MetricData data) {
        switch (operator) {
            case GREATER_THAN:
                return compareNumeric(data, (actual, expected) -> actual > expected);
                
            case LESS_THAN:
                return compareNumeric(data, (actual, expected) -> actual < expected);
                
            case EQUALS:
                if (threshold != null) {
                    return compareNumeric(data, Double::equals);
                } else if (value != null) {
                    return compareString(data, String::equals);
                }
                return false;
                
            case GREATER_THAN_OR_EQUAL:
                return compareNumeric(data, (actual, expected) -> actual >= expected);
                
            case LESS_THAN_OR_EQUAL:
                return compareNumeric(data, (actual, expected) -> actual <= expected);
                
            case NOT_EQUALS:
                if (threshold != null) {
                    return compareNumeric(data, (actual, expected) -> !actual.equals(expected));
                } else if (value != null) {
                    return compareString(data, (actual, expected) -> !actual.equals(expected));
                }
                return false;
                
            case CONTAINS:
                return compareString(data, (actual, expected) -> actual.contains(expected));
                
            case NOT_CONTAINS:
                return compareString(data, (actual, expected) -> !actual.contains(expected));
                
            case MATCHES_REGEX:
                return compareString(data, (actual, pattern) -> actual.matches(pattern));
                
            default:
                return false;
        }
    }
    
    /**
     * Compara valores numéricos
     */
    private boolean compareNumeric(MetricData data, NumericComparator comparator) {
        if (threshold == null) {
            return false;
        }
        
        Double actualValue = data.getNumericValue();
        if (actualValue == null) {
            return false;
        }
        
        return comparator.compare(actualValue, threshold);
    }
    
    /**
     * Compara valores de cadena
     */
    private boolean compareString(MetricData data, StringComparator comparator) {
        if (value == null) {
            return false;
        }
        
        String actualValue = String.valueOf(data.getValue());
        return comparator.compare(actualValue, value);
    }
    
    /**
     * Operadores soportados para las condiciones
     */
    public enum Operator {
        GREATER_THAN,
        LESS_THAN,
        EQUALS,
        GREATER_THAN_OR_EQUAL,
        LESS_THAN_OR_EQUAL,
        NOT_EQUALS,
        CONTAINS,
        NOT_CONTAINS,
        MATCHES_REGEX
    }
    
    @FunctionalInterface
    private interface NumericComparator {
        boolean compare(Double actual, Double expected);
    }
    
    @FunctionalInterface
    private interface StringComparator {
        boolean compare(String actual, String expected);
    }
    
    // Builder methods para condiciones comunes
    public static RuleCondition.RuleConditionBuilder forMetric(String metricName) {
        return RuleCondition.builder().metric(metricName);
    }
    
    public static RuleCondition greaterThan(String metricName, Double threshold) {
        return RuleCondition.builder()
            .metric(metricName)
            .operator(Operator.GREATER_THAN)
            .threshold(threshold)
            .minimumOccurrences(1)
            .build();
    }
    
    public static RuleCondition lessThan(String metricName, Double threshold) {
        return RuleCondition.builder()
            .metric(metricName)
            .operator(Operator.LESS_THAN)
            .threshold(threshold)
            .minimumOccurrences(1)
            .build();
    }
    
    public static RuleCondition equals(String metricName, String value) {
        return RuleCondition.builder()
            .metric(metricName)
            .operator(Operator.EQUALS)
            .value(value)
            .minimumOccurrences(1)
            .build();
    }
    
    public static RuleCondition contains(String metricName, String substring) {
        return RuleCondition.builder()
            .metric(metricName)
            .operator(Operator.CONTAINS)
            .value(substring)
            .minimumOccurrences(1)
            .build();
    }
}