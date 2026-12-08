package com.sistemasintegrados.helpdesk.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * @param token    el del enlace del correo
 * @param password la nueva contraseña, con las mismas reglas del registro
 */
public record RestablecerClaveRequest(
		@NotBlank(message = "Falta el enlace de recuperación")
		@Size(max = 100, message = "El enlace no es válido")
		String token,

		@NotBlank(message = "Escriba la nueva contraseña")
		@Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
		@Pattern(regexp = "(?=.*[A-Za-z])(?=.*[0-9]).*", message = "La contraseña debe tener letras y números")
		String password) {
}
