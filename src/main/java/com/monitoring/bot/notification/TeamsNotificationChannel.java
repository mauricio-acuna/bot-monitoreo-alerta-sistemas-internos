package com.monitoring.bot.notification;

import com.monitoring.bot.core.AlertEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Canal de notificación para Microsoft Teams.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class TeamsNotificationChannel implements NotificationChannel {
    
    private final WebClient webClient;
    
    @Override
    public String getChannelType() {
        return "teams";
    }
    
    @Override
    public Mono<NotificationResult> sendAlert(AlertEvent alert, NotificationChannelConfig config) {
        if (!(config instanceof NotificationChannelConfig.TeamsChannelConfig teamsConfig)) {
            return Mono.just(NotificationResult.failure(
                getChannelType(), "unknown", "Invalid configuration type"));
        }
        
        Instant startTime = Instant.now();
        
        TeamsMessage message = createTeamsMessage(alert, teamsConfig);
        
        return webClient
            .post()
            .uri(teamsConfig.getWebhookUrl())
            .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .bodyValue(message)
            .retrieve()
            .toBodilessEntity()
            .map(response -> {
                long responseTime = java.time.Duration.between(startTime, Instant.now()).toMillis();
                return NotificationResult.builder()
                    .success(true)
                    .channelType(getChannelType())
                    .destination("teams-channel")
                    .messageId(alert.getId())
                    .sentAt(startTime)
                    .responseTimeMs(responseTime)
                    .build();
            })
            .onErrorResume(error -> {
                log.error("Failed to send Teams notification: {}", error.getMessage());
                return Mono.just(NotificationResult.failure(
                    getChannelType(), "teams-channel", error.getMessage()));
            });
    }
    
    private TeamsMessage createTeamsMessage(AlertEvent alert, NotificationChannelConfig.TeamsChannelConfig config) {
        String themeColor = determineThemeColor(alert.getSeverity(), config.getThemeColor());
        String emoji = getSeverityEmoji(alert.getSeverity());
        
        TeamsMessage.TeamsSection section = TeamsMessage.TeamsSection.builder()
            .activityTitle(String.format("%s %s", emoji, alert.getRuleName()))
            .activitySubtitle(alert.getMessage())
            .build();
        
        // Add facts (key-value pairs)
        section.addFact("Source", alert.getSource());
        section.addFact("Severity", alert.getSeverity().name());
        section.addFact("Time", DateTimeFormatter.ISO_INSTANT.format(alert.getTriggeredAt()));
        
        if (alert.getDescription() != null) {
            section.addFact("Description", alert.getDescription());
        }
        
        if (alert.getTriggerMetric() != null) {
            section.addFact("Metric Value", String.valueOf(alert.getTriggerMetric().getValue()));
            section.addFact("Metric Name", alert.getTriggerMetric().getMetricName());
        }
        
        return TeamsMessage.builder()
            .type("MessageCard")
            .context("http://schema.org/extensions")
            .themeColor(themeColor)
            .summary(String.format("Alert: %s - %s", alert.getSeverity(), alert.getRuleName()))
            .title(config.getTitle())
            .text(String.format("**%s** alert has been triggered", alert.getSeverity().name()))
            .section(section)
            .build();
    }
    
    private String determineThemeColor(AlertEvent.Severity severity, String configColor) {
        if (configColor != null && !configColor.isEmpty()) {
            return configColor;
        }
        
        return switch (severity) {
            case CRITICAL -> "FF0000"; // Red
            case ERROR -> "FF6600";   // Orange-Red
            case WARNING -> "FFD700"; // Gold
            case INFO -> "0078D4";    // Blue
        };
    }
    
    private String getSeverityEmoji(AlertEvent.Severity severity) {
        return switch (severity) {
            case CRITICAL -> "🔥";
            case ERROR -> "❌";
            case WARNING -> "⚠️";
            case INFO -> "ℹ️";
        };
    }
    
    @Override
    public boolean validateConfig(NotificationChannelConfig config) {
        if (!(config instanceof NotificationChannelConfig.TeamsChannelConfig teamsConfig)) {
            return false;
        }
        
        return teamsConfig.getWebhookUrl() != null &&
               teamsConfig.getWebhookUrl().startsWith("https://") &&
               teamsConfig.getWebhookUrl().contains("webhook.office.com");
    }
    
    // Helper classes for Teams API
    
    @lombok.Data
    @lombok.Builder
    private static class TeamsMessage {
        @lombok.JsonProperty("@type")
        private String type;
        
        @lombok.JsonProperty("@context")
        private String context;
        
        private String themeColor;
        private String summary;
        private String title;
        private String text;
        private TeamsSection section;
        
        // Custom serialization for sections array
        public List<TeamsSection> getSections() {
            return section != null ? List.of(section) : List.of();
        }
        
        @lombok.Data
        @lombok.Builder
        public static class TeamsSection {
            private String activityTitle;
            private String activitySubtitle;
            private String activityImage;
            
            @lombok.Builder.Default
            private final List<TeamsFact> facts = new java.util.ArrayList<>();
            
            public void addFact(String name, String value) {
                facts.add(new TeamsFact(name, value));
            }
        }
        
        @lombok.Data
        @lombok.AllArgsConstructor
        public static class TeamsFact {
            private String name;
            private String value;
        }
    }
}