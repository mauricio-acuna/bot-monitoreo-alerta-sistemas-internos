package com.monitoring.bot.collectors;

import com.monitoring.bot.core.MetricData;
import com.monitoring.bot.collectors.config.HttpEndpointConfig;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.time.Duration;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for HttpEndpointCollector.
 * 
 * Tests demonstrate:
 * - Isolated testing using WireMock
 * - Reactive stream testing with StepVerifier
 * - Error scenarios and timeout handling
 * - Metric validation and data quality
 */
@ActiveProfiles("test")
@DisplayName("HTTP Endpoint Collector Tests")
class HttpEndpointCollectorTest {

    private WireMockServer mockServer;
    private HttpEndpointCollector collector;
    private WebClient webClient;

    @BeforeEach
    void setUp() {
        // Start WireMock server on random port
        mockServer = new WireMockServer(0);
        mockServer.start();
        
        // Configure WebClient
        webClient = WebClient.builder()
            .baseUrl("http://localhost:" + mockServer.port())
            .build();
            
        // Create collector with test configuration
        HttpEndpointConfig config = HttpEndpointConfig.builder()
            .name("test-endpoint")
            .url("http://localhost:" + mockServer.port() + "/api/health")
            .method("GET")
            .timeout(Duration.ofSeconds(5))
            .interval(Duration.ofSeconds(1))
            .build();
            
        collector = new HttpEndpointCollector(config, webClient);
    }

    @AfterEach
    void tearDown() {
        if (mockServer != null) {
            mockServer.stop();
        }
    }

    @Test
    @DisplayName("Should collect metrics from healthy endpoint")
    void shouldCollectMetricsFromHealthyEndpoint() {
        // Given
        mockServer.stubFor(get(urlEqualTo("/api/health"))
            .willReturn(aResponse()
                .withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"status\":\"UP\",\"responseTime\":150}")
                .withFixedDelay(100))); // Simulate 100ms response time

        // When
        Flux<MetricData> metrics = collector.collectMetrics();

        // Then
        StepVerifier.create(metrics.take(1))
            .assertNext(metric -> {
                assertThat(metric.getName()).isEqualTo("http.response.time");
                assertThat(metric.getNumericValue()).isGreaterThan(90.0); // Should include actual network time
                assertThat(metric.getSource()).isEqualTo("test-endpoint");
                assertThat(metric.getTags()).containsEntry("status", "200");
                assertThat(metric.getTags()).containsEntry("method", "GET");
            })
            .verifyComplete();
    }

    @Test
    @DisplayName("Should handle HTTP errors gracefully")
    void shouldHandleHttpErrorsGracefully() {
        // Given
        mockServer.stubFor(get(urlEqualTo("/api/health"))
            .willReturn(aResponse()
                .withStatus(500)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"error\":\"Internal Server Error\"}")));

        // When
        Flux<MetricData> metrics = collector.collectMetrics();

        // Then
        StepVerifier.create(metrics.take(1))
            .assertNext(metric -> {
                assertThat(metric.getName()).isEqualTo("http.response.time");
                assertThat(metric.getTags()).containsEntry("status", "500");
                assertThat(metric.getTags()).containsEntry("error", "true");
            })
            .verifyComplete();
    }

    @Test
    @DisplayName("Should handle connection timeouts")
    void shouldHandleConnectionTimeouts() {
        // Given - Server will delay response beyond timeout
        mockServer.stubFor(get(urlEqualTo("/api/health"))
            .willReturn(aResponse()
                .withStatus(200)
                .withFixedDelay(6000))); // 6 seconds, longer than 5s timeout

        // When
        Flux<MetricData> metrics = collector.collectMetrics();

        // Then
        StepVerifier.create(metrics.take(1))
            .assertNext(metric -> {
                assertThat(metric.getName()).isEqualTo("http.error");
                assertThat(metric.getTags()).containsEntry("error_type", "timeout");
                assertThat(metric.getStringValue()).contains("timeout");
            })
            .verifyComplete();
    }

    @Test
    @DisplayName("Should collect custom metrics from response body")
    void shouldCollectCustomMetricsFromResponseBody() {
        // Given
        String responseBody = "{"
            + "\"status\":\"UP\","
            + "\"metrics\":{"
            + "  \"cpu_usage\":75.5,"
            + "  \"memory_usage\":1024,"
            + "  \"active_connections\":42"
            + "}}";

        mockServer.stubFor(get(urlEqualTo("/api/health"))
            .willReturn(aResponse()
                .withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody(responseBody)));

        // When
        Flux<MetricData> metrics = collector.collectMetrics();

        // Then - Should collect multiple metrics from the response
        StepVerifier.create(metrics.take(4)) // response_time + 3 custom metrics
            .assertNext(metric -> assertThat(metric.getName()).isEqualTo("http.response.time"))
            .assertNext(metric -> {
                assertThat(metric.getName()).isEqualTo("custom.cpu_usage");
                assertThat(metric.getNumericValue()).isEqualTo(75.5);
            })
            .assertNext(metric -> {
                assertThat(metric.getName()).isEqualTo("custom.memory_usage");
                assertThat(metric.getNumericValue()).isEqualTo(1024.0);
            })
            .assertNext(metric -> {
                assertThat(metric.getName()).isEqualTo("custom.active_connections");
                assertThat(metric.getNumericValue()).isEqualTo(42.0);
            })
            .verifyComplete();
    }

    @Test
    @DisplayName("Should handle malformed JSON response")
    void shouldHandleMalformedJsonResponse() {
        // Given
        mockServer.stubFor(get(urlEqualTo("/api/health"))
            .willReturn(aResponse()
                .withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody("{invalid json")));

        // When
        Flux<MetricData> metrics = collector.collectMetrics();

        // Then
        StepVerifier.create(metrics.take(1))
            .assertNext(metric -> {
                assertThat(metric.getName()).isEqualTo("http.response.time");
                assertThat(metric.getTags()).containsEntry("status", "200");
                // Should still collect response time even with malformed JSON
            })
            .verifyComplete();
    }

    @Test
    @DisplayName("Should respect collection interval")
    void shouldRespectCollectionInterval() {
        // Given
        mockServer.stubFor(get(urlEqualTo("/api/health"))
            .willReturn(aResponse()
                .withStatus(200)
                .withBody("{\"status\":\"UP\"}")));

        // When
        Flux<MetricData> metrics = collector.startCollection();

        // Then - Should emit metrics at regular intervals
        StepVerifier.create(metrics.take(3))
            .assertNext(metric -> assertThat(metric.getName()).isEqualTo("http.response.time"))
            .assertNext(metric -> assertThat(metric.getName()).isEqualTo("http.response.time"))
            .assertNext(metric -> assertThat(metric.getName()).isEqualTo("http.response.time"))
            .thenCancel()
            .verify(Duration.ofSeconds(5)); // Should complete within 5 seconds for 3 collections
    }

    @Test
    @DisplayName("Should add proper tags to metrics")
    void shouldAddProperTagsToMetrics() {
        // Given
        mockServer.stubFor(get(urlEqualTo("/api/health"))
            .willReturn(aResponse()
                .withStatus(201)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"status\":\"CREATED\"}")));

        // When
        Flux<MetricData> metrics = collector.collectMetrics();

        // Then
        StepVerifier.create(metrics.take(1))
            .assertNext(metric -> {
                assertThat(metric.getTags()).containsEntry("endpoint", "test-endpoint");
                assertThat(metric.getTags()).containsEntry("method", "GET");
                assertThat(metric.getTags()).containsEntry("status", "201");
                assertThat(metric.getTags()).containsEntry("content_type", "application/json");
                assertThat(metric.getSource()).isEqualTo("test-endpoint");
            })
            .verifyComplete();
    }
}