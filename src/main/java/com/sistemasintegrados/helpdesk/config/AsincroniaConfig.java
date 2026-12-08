package com.sistemasintegrados.helpdesk.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Permite métodos @Async. Los correos se envían en otro hilo: la petición del
 * usuario no espera a Brevo, y si Brevo falla la acción igual queda guardada.
 */
@Configuration
@EnableAsync
public class AsincroniaConfig {
}
