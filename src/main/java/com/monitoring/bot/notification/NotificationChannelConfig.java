package com.monitoring.bot.notification;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;
import java.util.Map;

/**
 * Configuración base para canales de notificación.
 */
@Data
@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.PROPERTY,
    property = "type"
)
@JsonSubTypes({
    @JsonSubTypes.Type(value = SlackChannelConfig.class, name = "slack"),
    @JsonSubTypes.Type(value = TeamsChannelConfig.class, name = "teams"),
    @JsonSubTypes.Type(value = EmailChannelConfig.class, name = "email"),
    @JsonSubTypes.Type(value = WebhookChannelConfig.class, name = "webhook"),
    @JsonSubTypes.Type(value = SmsChannelConfig.class, name = "sms")
})
public abstract class NotificationChannelConfig {
    
    private String name;
    private String type;
    private Boolean enabled = true;
    private List<String> severityFilter; // Only send for these severities
    private List<String> sourceFilter;   // Only send for these sources
    private Map<String, Object> metadata;
    
    /**
     * Configuración específica para Slack
     */
    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class SlackChannelConfig extends NotificationChannelConfig {
        private String webhookUrl;
        private String channel;
        private String username = "MonitoringBot";
        private String iconEmoji = ":warning:";
        private String iconUrl;
        private Boolean linkNames = true;
        private String color; // good, warning, danger, or hex color
        
        public SlackChannelConfig() {
            setType("slack");
        }
    }
    
    /**
     * Configuración específica para Microsoft Teams
     */
    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class TeamsChannelConfig extends NotificationChannelConfig {
        private String webhookUrl;
        private String title = "System Alert";
        private String themeColor = "FF6D00"; // Orange by default
        private Boolean includeMetadata = true;
        
        public TeamsChannelConfig() {
            setType("teams");
        }
    }
    
    /**
     * Configuración específica para Email
     */
    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class EmailChannelConfig extends NotificationChannelConfig {
        private String smtpHost;
        private Integer smtpPort = 587;
        private String username;
        private String password;
        private Boolean startTls = true;
        private Boolean auth = true;
        private String from;
        private List<String> to;
        private List<String> cc;
        private List<String> bcc;
        private String subject = "System Alert: {{severity}} - {{ruleName}}";
        private Boolean htmlFormat = true;
        
        public EmailChannelConfig() {
            setType("email");
        }
    }
    
    /**
     * Configuración específica para Webhook
     */
    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class WebhookChannelConfig extends NotificationChannelConfig {
        private String url;
        private String method = "POST";
        private Map<String, String> headers;
        private String contentType = "application/json";
        private Integer timeoutSeconds = 30;
        private Boolean includeFullPayload = true;
        private String customPayloadTemplate;
        
        public WebhookChannelConfig() {
            setType("webhook");
        }
    }
    
    /**
     * Configuración específica para SMS
     */
    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class SmsChannelConfig extends NotificationChannelConfig {
        private String provider; // twilio, aws-sns, etc.
        private String apiKey;
        private String apiSecret;
        private String from;
        private List<String> to;
        private String messageTemplate = "ALERT: {{severity}} - {{message}}";
        private Integer maxLength = 160;
        
        public SmsChannelConfig() {
            setType("sms");
        }
    }
}