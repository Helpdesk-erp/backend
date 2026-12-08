package com.sistemasintegrados.helpdesk.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * @param usuario nombre de usuario o correo de la cuenta
 */
public record SolicitudRecuperacionRequest(
		@NotBlank(message = "Escriba su usuario o correo")
		@Size(max = 120, message = "Máximo 120 caracteres")
		String usuario) {
}
