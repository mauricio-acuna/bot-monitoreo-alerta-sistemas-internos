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
import java.util.Map;

/**
 * Canal de notificación para Slack.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SlackNotificationChannel implements NotificationChannel {
    
    private final WebClient webClient;
    
    @Override
    public String getChannelType() {
        return "slack";
    }
    
    @Override
    public Mono<NotificationResult> sendAlert(AlertEvent alert, NotificationChannelConfig config) {
        if (!(config instanceof NotificationChannelConfig.SlackChannelConfig slackConfig)) {
            return Mono.just(NotificationResult.failure(
                getChannelType(), "unknown", "Invalid configuration type"));
        }
        
        Instant startTime = Instant.now();
        
        SlackMessage message = createSlackMessage(alert, slackConfig);
        
        return webClient
            .post()
            .uri(slackConfig.getWebhookUrl())
            .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .bodyValue(message)
            .retrieve()
            .toBodilessEntity()
            .map(response -> {
                long responseTime = java.time.Duration.between(startTime, Instant.now()).toMillis();
                return NotificationResult.builder()
                    .success(true)
                    .channelType(getChannelType())
                    .destination(slackConfig.getChannel())
                    .messageId(alert.getId())
                    .sentAt(startTime)
                    .responseTimeMs(responseTime)
                    .build();
            })
            .onErrorResume(error -> {
                log.error("Failed to send Slack notification: {}", error.getMessage());
                return Mono.just(NotificationResult.failure(
                    getChannelType(), slackConfig.getChannel(), error.getMessage()));
            });
    }
    
    private SlackMessage createSlackMessage(AlertEvent alert, NotificationChannelConfig.SlackChannelConfig config) {
        String color = determineColor(alert.getSeverity(), config.getColor());
        String emoji = getSeverityEmoji(alert.getSeverity());
        
        SlackAttachment attachment = SlackAttachment.builder()
            .color(color)
            .title(String.format("%s %s", emoji, alert.getRuleName()))
            .text(alert.getMessage())
            .timestamp(alert.getTriggeredAt().getEpochSecond())
            .build();
            
        attachment.addField("Source", alert.getSource(), true);
        attachment.addField("Severity", alert.getSeverity().name(), true);
        attachment.addField("Time", 
            DateTimeFormatter.ISO_INSTANT.format(alert.getTriggeredAt()), true);
        
        if (alert.getDescription() != null) {
            attachment.addField("Description", alert.getDescription(), false);
        }
        
        if (alert.getTriggerMetric() != null) {
            attachment.addField("Metric Value", 
                String.valueOf(alert.getTriggerMetric().getValue()), true);
        }
        
        return SlackMessage.builder()
            .channel(config.getChannel())
            .username(config.getUsername())
            .iconEmoji(config.getIconEmoji())
            .iconUrl(config.getIconUrl())
            .linkNames(config.getLinkNames())
            .text(String.format("Alert triggered: %s", alert.getRuleName()))
            .attachment(attachment)
            .build();
    }
    
    private String determineColor(AlertEvent.Severity severity, String configColor) {
        if (configColor != null && !configColor.isEmpty()) {
            return configColor;
        }
        
        return switch (severity) {
            case CRITICAL -> "danger";
            case ERROR -> "danger";
            case WARNING -> "warning";
            case INFO -> "good";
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
        if (!(config instanceof NotificationChannelConfig.SlackChannelConfig slackConfig)) {
            return false;
        }
        
        return slackConfig.getWebhookUrl() != null &&
               slackConfig.getWebhookUrl().startsWith("https://hooks.slack.com/") &&
               slackConfig.getChannel() != null &&
               !slackConfig.getChannel().trim().isEmpty();
    }
    
    // Helper classes for Slack API
    
    @lombok.Data
    @lombok.Builder
    private static class SlackMessage {
        private String channel;
        private String username;
        private String text;
        private String iconEmoji;
        private String iconUrl;
        private Boolean linkNames;
        private SlackAttachment attachment;
        
        // Custom serialization for attachments array
        public java.util.List<SlackAttachment> getAttachments() {
            return attachment != null ? java.util.List.of(attachment) : java.util.List.of();
        }
    }
    
    @lombok.Data
    @lombok.Builder
    private static class SlackAttachment {
        private String color;
        private String title;
        private String text;
        private Long timestamp;
        
        @lombok.Builder.Default
        private final java.util.List<SlackField> fields = new java.util.ArrayList<>();
        
        public void addField(String title, String value, boolean shortField) {
            fields.add(new SlackField(title, value, shortField));
        }
    }
    
    @lombok.Data
    @lombok.AllArgsConstructor
    private static class SlackField {
        private String title;
        private String value;
        @lombok.JsonProperty("short")
        private Boolean shortField;
    }
}