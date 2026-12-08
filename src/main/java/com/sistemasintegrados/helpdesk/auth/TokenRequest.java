package com.sistemasintegrados.helpdesk.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * @param token el que llegó en el enlace del correo de recuperación
 */
public record TokenRequest(
		@NotBlank(message = "Falta el enlace de recuperación")
		@Size(max = 100, message = "El enlace no es válido")
		String token) {
}
