package com.sistemasintegrados.helpdesk.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Cambio de contraseña con la sesión iniciada.
 */
public record CambioClaveRequest(
		@NotBlank(message = "Escriba su contraseña actual")
		String actual,

		@NotBlank(message = "Escriba la nueva contraseña")
		@Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
		@Pattern(regexp = "(?=.*[A-Za-z])(?=.*[0-9]).*", message = "La contraseña debe tener letras y números")
		String nueva) {
}
