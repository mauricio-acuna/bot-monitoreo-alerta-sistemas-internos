package com.monitoring.bot.alerts;

import com.monitoring.bot.core.AlertEvent;
import com.monitoring.bot.core.MetricData;
import com.monitoring.bot.alerts.config.AlertRule;
import com.monitoring.bot.alerts.config.RuleCondition;
import com.monitoring.bot.alerts.config.RuleOperator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.test.context.ActiveProfiles;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Unit tests for RuleEngine.
 * 
 * Tests demonstrate:
 * - Complex rule evaluation logic
 * - Multiple condition types and operators
 * - Alert generation and correlation
 * - Performance under load
 */
@ActiveProfiles("test") 
@DisplayName("Rule Engine Tests")
class RuleEngineTest {

    private RuleEngine ruleEngine;
    
    @Mock
    private AlertCorrelationService correlationService;
    
    @Mock
    private AlertSuppressionService suppressionService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        ruleEngine = new RuleEngine(correlationService, suppressionService);
        
        // Mock correlation service to pass through alerts unchanged
        when(correlationService.correlateAlert(any(AlertEvent.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));
            
        // Mock suppression service to pass through alerts unchanged    
        when(suppressionService.shouldSuppress(any(AlertEvent.class)))
            .thenReturn(false);
    }

    @Test
    @DisplayName("Should trigger alert when metric exceeds threshold")
    void shouldTriggerAlertWhenMetricExceedsThreshold() {
        // Given
        AlertRule rule = AlertRule.builder()
            .id("high-cpu")
            .name("High CPU Usage")
            .description("CPU usage above 80%")
            .metricName("system.cpu.usage")
            .condition(RuleCondition.builder()
                .operator(RuleOperator.GREATER_THAN)
                .threshold(0.8)
                .build())
            .severity(AlertEvent.Severity.WARNING)
            .build();
            
        ruleEngine.addRule(rule);

        MetricData highCpuMetric = MetricData.builder()
            .name("system.cpu.usage")
            .numericValue(0.85)
            .timestamp(Instant.now())
            .source("test-server")
            .tags(Map.of("host", "server1"))
            .build();

        // When
        Flux<AlertEvent> alerts = ruleEngine.evaluateMetrics(Flux.just(highCpuMetric));

        // Then
        StepVerifier.create(alerts)
            .assertNext(alert -> {
                assertThat(alert.getRuleId()).isEqualTo("high-cpu");
                assertThat(alert.getSeverity()).isEqualTo(AlertEvent.Severity.WARNING);
                assertThat(alert.getMessage()).contains("High CPU Usage");
                assertThat(alert.getMetricValue()).isEqualTo(0.85);
                assertThat(alert.getTags()).containsEntry("host", "server1");
            })
            .verifyComplete();
    }

    @Test
    @DisplayName("Should not trigger alert when metric is below threshold")
    void shouldNotTriggerAlertWhenMetricIsBelowThreshold() {
        // Given
        AlertRule rule = AlertRule.builder()
            .id("high-memory")
            .name("High Memory Usage")
            .metricName("system.memory.usage")
            .condition(RuleCondition.builder()
                .operator(RuleOperator.GREATER_THAN)
                .threshold(0.9)
                .build())
            .severity(AlertEvent.Severity.CRITICAL)
            .build();
            
        ruleEngine.addRule(rule);

        MetricData normalMemoryMetric = MetricData.builder()
            .name("system.memory.usage")
            .numericValue(0.75)
            .timestamp(Instant.now())
            .source("test-server")
            .build();

        // When
        Flux<AlertEvent> alerts = ruleEngine.evaluateMetrics(Flux.just(normalMemoryMetric));

        // Then
        StepVerifier.create(alerts)
            .verifyComplete(); // No alerts should be emitted
    }

    @Test
    @DisplayName("Should handle multiple rules for same metric")
    void shouldHandleMultipleRulesForSameMetric() {
        // Given
        AlertRule warningRule = AlertRule.builder()
            .id("memory-warning")
            .name("Memory Warning")
            .metricName("system.memory.usage")
            .condition(RuleCondition.builder()
                .operator(RuleOperator.GREATER_THAN)
                .threshold(0.8)
                .build())
            .severity(AlertEvent.Severity.WARNING)
            .build();

        AlertRule criticalRule = AlertRule.builder()
            .id("memory-critical")
            .name("Memory Critical")
            .metricName("system.memory.usage")
            .condition(RuleCondition.builder()
                .operator(RuleOperator.GREATER_THAN)
                .threshold(0.95)
                .build())
            .severity(AlertEvent.Severity.CRITICAL)
            .build();

        ruleEngine.addRule(warningRule);
        ruleEngine.addRule(criticalRule);

        MetricData criticalMemoryMetric = MetricData.builder()
            .name("system.memory.usage")
            .numericValue(0.97)
            .timestamp(Instant.now())
            .source("test-server")
            .build();

        // When
        Flux<AlertEvent> alerts = ruleEngine.evaluateMetrics(Flux.just(criticalMemoryMetric));

        // Then - Both rules should trigger
        StepVerifier.create(alerts)
            .assertNext(alert -> {
                assertThat(alert.getRuleId()).isEqualTo("memory-warning");
                assertThat(alert.getSeverity()).isEqualTo(AlertEvent.Severity.WARNING);
            })
            .assertNext(alert -> {
                assertThat(alert.getRuleId()).isEqualTo("memory-critical");
                assertThat(alert.getSeverity()).isEqualTo(AlertEvent.Severity.CRITICAL);
            })
            .verifyComplete();
    }

    @Test
    @DisplayName("Should evaluate string conditions correctly")
    void shouldEvaluateStringConditionsCorrectly() {
        // Given
        AlertRule rule = AlertRule.builder()
            .id("service-down")
            .name("Service Down")
            .metricName("service.status")
            .condition(RuleCondition.builder()
                .operator(RuleOperator.EQUALS)
                .stringValue("DOWN")
                .build())
            .severity(AlertEvent.Severity.CRITICAL)
            .build();
            
        ruleEngine.addRule(rule);

        MetricData serviceStatus = MetricData.builder()
            .name("service.status")
            .stringValue("DOWN")
            .timestamp(Instant.now())
            .source("api-service")
            .build();

        // When
        Flux<AlertEvent> alerts = ruleEngine.evaluateMetrics(Flux.just(serviceStatus));

        // Then
        StepVerifier.create(alerts)
            .assertNext(alert -> {
                assertThat(alert.getRuleId()).isEqualTo("service-down");
                assertThat(alert.getSeverity()).isEqualTo(AlertEvent.Severity.CRITICAL);
                assertThat(alert.getMessage()).contains("Service Down");
            })
            .verifyComplete();
    }

    @Test
    @DisplayName("Should handle regex pattern matching")
    void shouldHandleRegexPatternMatching() {
        // Given
        AlertRule rule = AlertRule.builder()
            .id("error-pattern")
            .name("Error Pattern Detected")
            .metricName("log.message")
            .condition(RuleCondition.builder()
                .operator(RuleOperator.REGEX)
                .stringValue("ERROR.*database.*connection")
                .build())
            .severity(AlertEvent.Severity.WARNING)
            .build();
            
        ruleEngine.addRule(rule);

        MetricData errorLog = MetricData.builder()
            .name("log.message")
            .stringValue("ERROR: Failed to establish database connection to host db-server")
            .timestamp(Instant.now())
            .source("application-log")
            .build();

        // When
        Flux<AlertEvent> alerts = ruleEngine.evaluateMetrics(Flux.just(errorLog));

        // Then
        StepVerifier.create(alerts)
            .assertNext(alert -> {
                assertThat(alert.getRuleId()).isEqualTo("error-pattern");
                assertThat(alert.getSeverity()).isEqualTo(AlertEvent.Severity.WARNING);
            })
            .verifyComplete();
    }

    @Test
    @DisplayName("Should handle high volume of metrics efficiently")
    void shouldHandleHighVolumeOfMetricsEfficiently() {
        // Given
        AlertRule rule = AlertRule.builder()
            .id("load-test")
            .name("Load Test")
            .metricName("test.metric")
            .condition(RuleCondition.builder()
                .operator(RuleOperator.GREATER_THAN)
                .threshold(500.0)
                .build())
            .severity(AlertEvent.Severity.INFO)
            .build();
            
        ruleEngine.addRule(rule);

        // Generate 1000 metrics, 10% should trigger alerts
        Flux<MetricData> metrics = Flux.range(1, 1000)
            .map(i -> MetricData.builder()
                .name("test.metric")
                .numericValue(i % 10 == 0 ? 600.0 : 400.0) // Every 10th metric triggers alert
                .timestamp(Instant.now())
                .source("load-test")
                .build());

        // When
        Flux<AlertEvent> alerts = ruleEngine.evaluateMetrics(metrics);

        // Then - Should process all metrics and generate 100 alerts
        StepVerifier.create(alerts)
            .expectNextCount(100) // 10% of 1000 metrics should trigger
            .verifyComplete();
    }

    @Test
    @DisplayName("Should handle complex conditions with multiple operators")
    void shouldHandleComplexConditionsWithMultipleOperators() {
        // Given - Rule with range condition (between 70-80)
        AlertRule rule = AlertRule.builder()
            .id("optimal-range")
            .name("Outside Optimal Range")
            .metricName("system.temperature")
            .condition(RuleCondition.builder()
                .operator(RuleOperator.LESS_THAN)
                .threshold(70.0)
                .build())
            .severity(AlertEvent.Severity.WARNING)
            .build();

        AlertRule rule2 = AlertRule.builder()
            .id("danger-range")
            .name("Dangerous Temperature")
            .metricName("system.temperature")
            .condition(RuleCondition.builder()
                .operator(RuleOperator.GREATER_THAN)
                .threshold(80.0)
                .build())
            .severity(AlertEvent.Severity.CRITICAL)
            .build();
            
        ruleEngine.addRule(rule);
        ruleEngine.addRule(rule2);

        Flux<MetricData> metrics = Flux.just(
            // Too cold
            MetricData.builder()
                .name("system.temperature")
                .numericValue(65.0)
                .timestamp(Instant.now())
                .source("sensor-1")
                .build(),
            // Normal
            MetricData.builder()
                .name("system.temperature")
                .numericValue(75.0)
                .timestamp(Instant.now())
                .source("sensor-2")
                .build(),
            // Too hot
            MetricData.builder()
                .name("system.temperature")
                .numericValue(85.0)
                .timestamp(Instant.now())
                .source("sensor-3")
                .build()
        );

        // When
        Flux<AlertEvent> alerts = ruleEngine.evaluateMetrics(metrics);

        // Then - Should generate 2 alerts (cold + hot, skip normal)
        StepVerifier.create(alerts)
            .assertNext(alert -> {
                assertThat(alert.getRuleId()).isEqualTo("optimal-range");
                assertThat(alert.getSeverity()).isEqualTo(AlertEvent.Severity.WARNING);
            })
            .assertNext(alert -> {
                assertThat(alert.getRuleId()).isEqualTo("danger-range");
                assertThat(alert.getSeverity()).isEqualTo(AlertEvent.Severity.CRITICAL);
            })
            .verifyComplete();
    }
}