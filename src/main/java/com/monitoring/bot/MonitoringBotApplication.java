package com.monitoring.bot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;
import reactor.core.publisher.Hooks;

/**
 * Bot de Monitoreo y Alerta de Sistemas Internos
 * 
 * Aplicación principal del sistema de monitoreo inteligente que proporciona:
 * - Monitoreo unificado de sistemas corporativos
 * - Alertas inteligentes con ML
 * - Notificaciones multi-canal
 * - Setup simplificado
 * 
 * @author Sistema de Monitoreo
 * @version 1.0.0
 */
@SpringBootApplication
@EnableScheduling
@ConfigurationPropertiesScan
public class MonitoringBotApplication {

    public static void main(String[] args) {
        // Enable debug mode for reactor (development only)
        if (isDebugMode()) {
            Hooks.onOperatorDebug();
        }
        
        SpringApplication.run(MonitoringBotApplication.class, args);
    }
    
    private static boolean isDebugMode() {
        return "development".equals(System.getProperty("spring.profiles.active")) ||
               "true".equals(System.getProperty("reactor.debug"));
    }
}