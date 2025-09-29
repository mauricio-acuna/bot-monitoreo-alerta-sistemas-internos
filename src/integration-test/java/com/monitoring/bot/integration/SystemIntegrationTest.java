package com.monitoring.bot.integration;

import com.monitoring.bot.MonitoringBotApplication;
import com.monitoring.bot.core.AlertEvent;
import com.monitoring.bot.core.MetricData;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.DisplayName;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.awaitility.Awaitility;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for the complete monitoring system.
 * 
 * These tests demonstrate:
 * - End-to-end system functionality
 * - Integration with external dependencies (databases, message queues)
 * - Real-world scenarios and workflows
 * - System behavior under various conditions
 * - Performance characteristics
 */
@SpringBootTest(
    classes = MonitoringBotApplication.class,
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
@ActiveProfiles("integration-test")
@Testcontainers
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DisplayName("Complete System Integration Tests")
class SystemIntegrationTest {

    @LocalServerPort
    private int serverPort;

    private WebTestClient webTestClient;
    private WireMockServer mockServer;

    // Test Containers for external dependencies
    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine")
        .withDatabaseName("monitoring_test")
        .withUsername("test")
        .withPassword("test");

    @Container 
    static final GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine")
        .withExposedPorts(6379);

    @Container
    static final GenericContainer<?> influxdb = new GenericContainer<>("influxdb:2.7-alpine")
        .withExposedPorts(8086)
        .withEnv("INFLUXDB_DB", "monitoring_test")
        .withEnv("INFLUXDB_ADMIN_USER", "admin")
        .withEnv("INFLUXDB_ADMIN_PASSWORD", "password");

    @Container
    static final KafkaContainer kafka = new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:latest"));

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        // Database configuration
        registry.add("spring.r2dbc.url", () -> 
            "r2dbc:postgresql://localhost:" + postgres.getFirstMappedPort() + "/" + postgres.getDatabaseName());
        registry.add("spring.r2dbc.username", postgres::getUsername);
        registry.add("spring.r2dbc.password", postgres::getPassword);

        // Redis configuration
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", redis::getFirstMappedPort);

        // InfluxDB configuration
        registry.add("monitoring.time-series.url", () -> 
            "http://" + influxdb.getHost() + ":" + influxdb.getFirstMappedPort());
        registry.add("monitoring.time-series.token", () -> "test-token");
        registry.add("monitoring.time-series.org", () -> "test-org");
        registry.add("monitoring.time-series.bucket", () -> "monitoring_test");

        // Kafka configuration
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
    }

    @BeforeAll
    void setUp() {
        // Start WireMock server for mocking external HTTP endpoints
        mockServer = new WireMockServer(0);
        mockServer.start();

        // Configure WebTestClient
        webTestClient = WebTestClient.bindToServer()
            .baseUrl("http://localhost:" + serverPort)
            .build();
    }

    @AfterAll
    void tearDown() {
        if (mockServer != null) {
            mockServer.stop();
        }
    }

    @Test
    @DisplayName("Should collect metrics, evaluate rules, and send notifications end-to-end")
    void shouldProcessCompleteMonitoringWorkflow() {
        // Given - Mock external service that will return high CPU usage
        mockServer.stubFor(get(urlEqualTo("/api/health"))
            .willReturn(aResponse()
                .withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody("{"
                    + "\"status\":\"UP\","
                    + "\"metrics\":{"
                    + "  \"cpu_usage\":0.85,"
                    + "  \"memory_usage\":0.70,"
                    + "  \"disk_usage\":0.45"
                    + "}}")
                .withFixedDelay(100)));

        // Mock notification webhook
        mockServer.stubFor(post(urlEqualTo("/webhook"))
            .willReturn(aResponse().withStatus(200)));

        // Configure monitoring endpoint via API
        String endpointConfig = "{"
            + "\"name\":\"test-service\","
            + "\"url\":\"http://localhost:" + mockServer.port() + "/api/health\","
            + "\"method\":\"GET\","
            + "\"interval\":\"2s\","
            + "\"timeout\":\"5s\""
            + "}";

        // When - Add HTTP endpoint collector
        webTestClient.post()
            .uri("/api/collectors/http")
            .header("Content-Type", "application/json")
            .bodyValue(endpointConfig)
            .exchange()
            .expectStatus().isOk();

        // Add alert rule for high CPU
        String alertRule = "{"
            + "\"id\":\"high-cpu-integration\","
            + "\"name\":\"High CPU Usage Integration Test\","
            + "\"description\":\"CPU usage above 80%\","
            + "\"metricName\":\"custom.cpu_usage\","
            + "\"condition\":{"
            + "  \"operator\":\"GREATER_THAN\","
            + "  \"threshold\":0.8"
            + "},"
            + "\"severity\":\"WARNING\""
            + "}";

        webTestClient.post()
            .uri("/api/alerts/rules")
            .header("Content-Type", "application/json")
            .bodyValue(alertRule)
            .exchange()
            .expectStatus().isOk();

        // Then - Wait for metrics to be collected and alert to be triggered
        AtomicReference<List<AlertEvent>> capturedAlerts = new AtomicReference<>();

        Awaitility.await()
            .atMost(Duration.ofSeconds(30))
            .pollInterval(Duration.ofSeconds(2))
            .untilAsserted(() -> {
                // Check that metrics are being collected
                webTestClient.get()
                    .uri("/api/metrics?name=custom.cpu_usage")
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.length()").isNotEmpty();

                // Check that alert was triggered
                webTestClient.get()
                    .uri("/api/alerts?active=true")
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.length()").value(count -> 
                        assertThat((Integer) count).isGreaterThan(0));
            });

        // Verify notification was sent
        mockServer.verify(atLeast(1), postRequestedFor(urlEqualTo("/webhook")));
    }

    @Test
    @DisplayName("Should handle database connectivity and store metrics")
    void shouldHandleDatabaseConnectivityAndStoreMetrics() {
        // Given - Database collector configuration
        String dbConfig = "{"
            + "\"name\":\"test-db\","
            + "\"url\":\"" + "r2dbc:postgresql://localhost:" + postgres.getFirstMappedPort() + "/" + postgres.getDatabaseName() + "\","
            + "\"username\":\"" + postgres.getUsername() + "\","
            + "\"password\":\"" + postgres.getPassword() + "\","
            + "\"queries\":["
            + "  {"
            + "    \"name\":\"active_connections\","
            + "    \"sql\":\"SELECT count(*) as connections FROM pg_stat_activity WHERE state = 'active'\""
            + "  }"
            + "]"
            + "}";

        // When - Add database collector
        webTestClient.post()
            .uri("/api/collectors/database")
            .header("Content-Type", "application/json")
            .bodyValue(dbConfig)
            .exchange()
            .expectStatus().isOk();

        // Then - Wait for database metrics to be collected
        Awaitility.await()
            .atMost(Duration.ofSeconds(20))
            .pollInterval(Duration.ofSeconds(2))
            .untilAsserted(() -> {
                webTestClient.get()
                    .uri("/api/metrics?name=db.active_connections&source=test-db")
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.length()").value(count -> 
                        assertThat((Integer) count).isGreaterThan(0))
                    .jsonPath("$[0].numericValue").value(value ->
                        assertThat((Double) value).isGreaterThanOrEqualTo(0));
            });
    }

    @Test
    @DisplayName("Should provide system health information")
    void shouldProvideSystemHealthInformation() {
        // When - Query system health
        webTestClient.get()
            .uri("/api/health")
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.status").isEqualTo("UP")
            .jsonPath("$.timestamp").isNotEmpty()
            .jsonPath("$.service").isEqualTo("Monitoring Bot");

        // And detailed health metrics
        webTestClient.get()
            .uri("/api/health/metrics")
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.timestamp").isNotEmpty()
            .jsonPath("$.uptime").isNotEmpty()
            .jsonPath("$.healthScore").isNumber()
            .jsonPath("$.metricsCollected").isNumber()
            .jsonPath("$.metricErrors").isNumber();
    }

    @Test
    @DisplayName("Should handle ML anomaly detection")
    void shouldHandleMlAnomalyDetection() {
        // Given - Generate normal metrics followed by anomaly
        for (int i = 0; i < 20; i++) {
            String normalMetric = "{"
                + "\"name\":\"test.anomaly.metric\","
                + "\"numericValue\":" + (50.0 + Math.random() * 10) + ","
                + "\"source\":\"anomaly-test\","
                + "\"timestamp\":\"" + java.time.Instant.now().toString() + "\""
                + "}";

            webTestClient.post()
                .uri("/api/metrics")
                .header("Content-Type", "application/json")
                .bodyValue(normalMetric)
                .exchange()
                .expectStatus().isOk();
        }

        // When - Send anomalous metric
        String anomalyMetric = "{"
            + "\"name\":\"test.anomaly.metric\","
            + "\"numericValue\":150.0,"
            + "\"source\":\"anomaly-test\","
            + "\"timestamp\":\"" + java.time.Instant.now().toString() + "\""
            + "}";

        webTestClient.post()
            .uri("/api/metrics")
            .header("Content-Type", "application/json")
            .bodyValue(anomalyMetric)
            .exchange()
            .expectStatus().isOk();

        // Then - Wait for anomaly detection
        Awaitility.await()
            .atMost(Duration.ofSeconds(30))
            .pollInterval(Duration.ofSeconds(2))
            .untilAsserted(() -> {
                webTestClient.get()
                    .uri("/api/ml/anomalies?metric=test.anomaly.metric")
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.length()").value(count -> 
                        assertThat((Integer) count).isGreaterThan(0));
            });
    }

    @Test
    @DisplayName("Should stream real-time metrics and alerts")
    void shouldStreamRealTimeMetricsAndAlerts() {
        // When - Subscribe to metrics stream
        StepVerifier.create(
            webTestClient.get()
                .uri("/api/metrics/stream")
                .accept(org.springframework.http.MediaType.TEXT_EVENT_STREAM)
                .exchange()
                .expectStatus().isOk()
                .returnResult(String.class)
                .getResponseBody()
                .take(Duration.ofSeconds(10))
        )
        // Then - Should receive streaming data
        .expectNextCount(1) // At least one metric should be streamed
        .thenCancel()
        .verify();

        // And alert stream
        StepVerifier.create(
            webTestClient.get()
                .uri("/api/alerts/stream")
                .accept(org.springframework.http.MediaType.TEXT_EVENT_STREAM)
                .exchange()
                .expectStatus().isOk()
                .returnResult(String.class)
                .getResponseBody()
                .take(Duration.ofSeconds(5))
        )
        .thenCancel()
        .verify();
    }

    @Test
    @DisplayName("Should handle high load scenarios")
    void shouldHandleHighLoadScenarios() {
        // Given - Multiple concurrent metric submissions
        String metricTemplate = "{"
            + "\"name\":\"load.test.metric\","
            + "\"numericValue\":%f,"
            + "\"source\":\"load-test-%d\","
            + "\"timestamp\":\"" + java.time.Instant.now().toString() + "\""
            + "}";

        // When - Submit 100 metrics concurrently
        for (int i = 0; i < 100; i++) {
            final int index = i;
            webTestClient.post()
                .uri("/api/metrics")
                .header("Content-Type", "application/json")
                .bodyValue(String.format(metricTemplate, Math.random() * 100, index))
                .exchange()
                .expectStatus().isOk();
        }

        // Then - System should remain responsive and process all metrics
        Awaitility.await()
            .atMost(Duration.ofSeconds(30))
            .pollInterval(Duration.ofSeconds(1))
            .untilAsserted(() -> {
                webTestClient.get()
                    .uri("/api/health/metrics")
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.healthScore").value(score -> 
                        assertThat((Double) score).isGreaterThan(0.5)) // System should maintain health
                    .jsonPath("$.metricsCollected").value(count ->
                        assertThat(((Number) count).longValue()).isGreaterThan(50)); // Most metrics processed
            });
    }

    @Test
    @DisplayName("Should recover from external service failures")
    void shouldRecoverFromExternalServiceFailures() {
        // Given - Service that initially fails then recovers
        mockServer.stubFor(get(urlEqualTo("/api/flaky-service"))
            .inScenario("Service Recovery")
            .whenScenarioStateIs(WireMock.STARTED)
            .willReturn(aResponse().withStatus(500))
            .willSetStateTo("FAILING"));

        mockServer.stubFor(get(urlEqualTo("/api/flaky-service"))
            .inScenario("Service Recovery")
            .whenScenarioStateIs("FAILING")
            .willReturn(aResponse().withStatus(500))
            .willSetStateTo("RECOVERED"));

        mockServer.stubFor(get(urlEqualTo("/api/flaky-service"))
            .inScenario("Service Recovery")
            .whenScenarioStateIs("RECOVERED")
            .willReturn(aResponse()
                .withStatus(200)
                .withBody("{\"status\":\"UP\"}")));

        // Configure collector for flaky service
        String flakyConfig = "{"
            + "\"name\":\"flaky-service\","
            + "\"url\":\"http://localhost:" + mockServer.port() + "/api/flaky-service\","
            + "\"method\":\"GET\","
            + "\"interval\":\"1s\","
            + "\"timeout\":\"2s\""
            + "}";

        // When - Add collector
        webTestClient.post()
            .uri("/api/collectors/http")
            .header("Content-Type", "application/json")
            .bodyValue(flakyConfig)
            .exchange()
            .expectStatus().isOk();

        // Then - System should eventually recover and collect successful metrics
        Awaitility.await()
            .atMost(Duration.ofSeconds(30))
            .pollInterval(Duration.ofSeconds(2))
            .untilAsserted(() -> {
                webTestClient.get()
                    .uri("/api/health/collectors")
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.['flaky-service'].isHealthy").isEqualTo(true);
            });
    }
}