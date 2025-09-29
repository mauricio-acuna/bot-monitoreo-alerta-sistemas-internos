package com.monitoring.bot;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Test de integración básico para verificar que la aplicación se inicia correctamente.
 */
@SpringBootTest
@ActiveProfiles("test")
class MonitoringBotApplicationTests {

    @Test
    void contextLoads() {
        // Este test verifica que el contexto de Spring se carga correctamente
        // sin errores de configuración
    }
}