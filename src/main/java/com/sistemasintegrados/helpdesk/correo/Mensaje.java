package com.sistemasintegrados.helpdesk.correo;

/**
 * Cuerpo de un correo en las dos versiones que pide Brevo: HTML para los
 * clientes de correo que lo muestran y texto plano para los que no.
 */
public record Mensaje(String html, String texto) {
}
