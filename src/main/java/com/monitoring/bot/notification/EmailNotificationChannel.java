package com.monitoring.bot.notification;

import com.monitoring.bot.core.AlertEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import jakarta.mail.internet.MimeMessage;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Canal de notificación para Email.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class EmailNotificationChannel implements NotificationChannel {
    
    private final ConcurrentHashMap<String, JavaMailSender> mailSenders = new ConcurrentHashMap<>();
    
    @Override
    public String getChannelType() {
        return "email";
    }
    
    @Override
    public Mono<NotificationResult> sendAlert(AlertEvent alert, NotificationChannelConfig config) {
        if (!(config instanceof NotificationChannelConfig.EmailChannelConfig emailConfig)) {
            return Mono.just(NotificationResult.failure(
                getChannelType(), "unknown", "Invalid configuration type"));
        }
        
        return Mono.fromCallable(() -> sendEmail(alert, emailConfig))
            .subscribeOn(Schedulers.boundedElastic())
            .onErrorResume(error -> {
                log.error("Failed to send email notification: {}", error.getMessage());
                return Mono.just(NotificationResult.failure(
                    getChannelType(), 
                    String.join(",", emailConfig.getTo()), 
                    error.getMessage()));
            });
    }
    
    private NotificationResult sendEmail(AlertEvent alert, NotificationChannelConfig.EmailChannelConfig config) {
        Instant startTime = Instant.now();
        
        try {
            JavaMailSender mailSender = getOrCreateMailSender(config);
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            
            // Set recipients
            helper.setFrom(config.getFrom());
            helper.setTo(config.getTo().toArray(new String[0]));
            
            if (config.getCc() != null && !config.getCc().isEmpty()) {
                helper.setCc(config.getCc().toArray(new String[0]));
            }
            
            if (config.getBcc() != null && !config.getBcc().isEmpty()) {
                helper.setBcc(config.getBcc().toArray(new String[0]));
            }
            
            // Set subject and content
            String subject = replaceTemplateVariables(config.getSubject(), alert);
            helper.setSubject(subject);
            
            String content = config.getHtmlFormat() ? 
                createHtmlContent(alert) : createTextContent(alert);
            helper.setText(content, config.getHtmlFormat());
            
            mailSender.send(message);
            
            long responseTime = java.time.Duration.between(startTime, Instant.now()).toMillis();
            
            return NotificationResult.builder()
                .success(true)
                .channelType(getChannelType())
                .destination(String.join(",", config.getTo()))
                .messageId(alert.getId())
                .sentAt(startTime)
                .responseTimeMs(responseTime)
                .build();
                
        } catch (Exception e) {
            throw new RuntimeException("Failed to send email", e);
        }
    }
    
    private JavaMailSender getOrCreateMailSender(NotificationChannelConfig.EmailChannelConfig config) {
        String key = config.getSmtpHost() + ":" + config.getSmtpPort() + ":" + config.getUsername();
        
        return mailSenders.computeIfAbsent(key, k -> createMailSender(config));
    }
    
    private JavaMailSender createMailSender(NotificationChannelConfig.EmailChannelConfig config) {
        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
        
        mailSender.setHost(config.getSmtpHost());
        mailSender.setPort(config.getSmtpPort());
        mailSender.setUsername(config.getUsername());
        mailSender.setPassword(config.getPassword());
        
        Properties props = mailSender.getJavaMailProperties();
        props.put("mail.transport.protocol", "smtp");
        props.put("mail.smtp.auth", config.getAuth());
        props.put("mail.smtp.starttls.enable", config.getStartTls());
        props.put("mail.debug", "false");
        
        return mailSender;
    }
    
    private String createHtmlContent(AlertEvent alert) {
        String severityColor = getSeverityColor(alert.getSeverity());
        String emoji = getSeverityEmoji(alert.getSeverity());
        
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html>");
        html.append("<html><head><style>");
        html.append("body { font-family: Arial, sans-serif; line-height: 1.6; margin: 20px; }");
        html.append(".alert-header { background-color: ").append(severityColor).append("; color: white; padding: 15px; border-radius: 5px; }");
        html.append(".alert-body { background-color: #f9f9f9; padding: 15px; border-left: 4px solid ").append(severityColor).append("; margin: 10px 0; }");
        html.append(".metadata { background-color: #f0f0f0; padding: 10px; border-radius: 3px; margin-top: 10px; }");
        html.append("table { border-collapse: collapse; width: 100%; }");
        html.append("th, td { border: 1px solid #ddd; padding: 8px; text-align: left; }");
        html.append("th { background-color: #f2f2f2; }");
        html.append("</style></head><body>");
        
        html.append("<div class='alert-header'>");
        html.append("<h2>").append(emoji).append(" ").append(alert.getRuleName()).append("</h2>");
        html.append("<p><strong>Severity:</strong> ").append(alert.getSeverity()).append("</p>");
        html.append("</div>");
        
        html.append("<div class='alert-body'>");
        html.append("<p><strong>Message:</strong> ").append(alert.getMessage()).append("</p>");
        html.append("<p><strong>Source:</strong> ").append(alert.getSource()).append("</p>");
        html.append("<p><strong>Triggered At:</strong> ").append(
            DateTimeFormatter.ISO_INSTANT.format(alert.getTriggeredAt())).append("</p>");
        
        if (alert.getDescription() != null) {
            html.append("<p><strong>Description:</strong> ").append(alert.getDescription()).append("</p>");
        }
        html.append("</div>");
        
        if (alert.getTriggerMetric() != null) {
            html.append("<div class='metadata'>");
            html.append("<h3>Metric Details</h3>");
            html.append("<table>");
            html.append("<tr><th>Metric Name</th><td>").append(alert.getTriggerMetric().getMetricName()).append("</td></tr>");
            html.append("<tr><th>Value</th><td>").append(alert.getTriggerMetric().getValue()).append("</td></tr>");
            html.append("<tr><th>Timestamp</th><td>").append(
                DateTimeFormatter.ISO_INSTANT.format(alert.getTriggerMetric().getTimestamp())).append("</td></tr>");
            html.append("</table>");
            html.append("</div>");
        }
        
        html.append("<hr>");
        html.append("<p><small>This alert was generated by the Monitoring Bot System</small></p>");
        html.append("</body></html>");
        
        return html.toString();
    }
    
    private String createTextContent(AlertEvent alert) {
        StringBuilder text = new StringBuilder();
        
        text.append("SYSTEM ALERT\n");
        text.append("=============\n\n");
        text.append("Rule Name: ").append(alert.getRuleName()).append("\n");
        text.append("Severity: ").append(alert.getSeverity()).append("\n");
        text.append("Message: ").append(alert.getMessage()).append("\n");
        text.append("Source: ").append(alert.getSource()).append("\n");
        text.append("Triggered At: ").append(DateTimeFormatter.ISO_INSTANT.format(alert.getTriggeredAt())).append("\n");
        
        if (alert.getDescription() != null) {
            text.append("Description: ").append(alert.getDescription()).append("\n");
        }
        
        if (alert.getTriggerMetric() != null) {
            text.append("\nMETRIC DETAILS:\n");
            text.append("- Metric Name: ").append(alert.getTriggerMetric().getMetricName()).append("\n");
            text.append("- Value: ").append(alert.getTriggerMetric().getValue()).append("\n");
            text.append("- Timestamp: ").append(DateTimeFormatter.ISO_INSTANT.format(alert.getTriggerMetric().getTimestamp())).append("\n");
        }
        
        text.append("\n---\n");
        text.append("Generated by Monitoring Bot System");
        
        return text.toString();
    }
    
    private String replaceTemplateVariables(String template, AlertEvent alert) {
        return template
            .replace("{{severity}}", alert.getSeverity().name())
            .replace("{{ruleName}}", alert.getRuleName())
            .replace("{{source}}", alert.getSource())
            .replace("{{message}}", alert.getMessage());
    }
    
    private String getSeverityColor(AlertEvent.Severity severity) {
        return switch (severity) {
            case CRITICAL -> "#dc3545"; // Red
            case ERROR -> "#fd7e14";    // Orange
            case WARNING -> "#ffc107";  // Yellow
            case INFO -> "#0dcaf0";     // Light blue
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
        if (!(config instanceof NotificationChannelConfig.EmailChannelConfig emailConfig)) {
            return false;
        }
        
        return emailConfig.getSmtpHost() != null &&
               !emailConfig.getSmtpHost().trim().isEmpty() &&
               emailConfig.getSmtpPort() > 0 &&
               emailConfig.getSmtpPort() <= 65535 &&
               emailConfig.getFrom() != null &&
               !emailConfig.getFrom().trim().isEmpty() &&
               emailConfig.getTo() != null &&
               !emailConfig.getTo().isEmpty();
    }
}