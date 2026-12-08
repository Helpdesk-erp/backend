package com.sistemasintegrados.helpdesk.asistente;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * @param pregunta  lo que escribió el usuario
 * @param paquete   opcional: limita la búsqueda a un paquete del ERP
 * @param historial mensajes anteriores de la conversación, para preguntas de seguimiento
 */
public record PreguntaRequest(
		@NotBlank(message = "Escriba su pregunta")
		@Size(max = 600, message = "La pregunta puede tener hasta 600 caracteres")
		String pregunta,

		@Pattern(regexp = "(VENTAS_ONLINE|INVENTARIOS|COMPRAS|PRODUCCION|POS)?", message = "Paquete no válido")
		String paquete,

		@Size(max = 6, message = "Se envían como máximo los 6 mensajes anteriores")
		List<@Valid Mensaje> historial) {

	/**
	 * @param rol usuario (quien pregunta) o asistente
	 */
	public record Mensaje(
			@Pattern(regexp = "usuario|asistente", message = "El rol del mensaje debe ser usuario o asistente")
			String rol,

			@NotBlank(message = "El mensaje está vacío")
			@Size(max = 3000, message = "Mensaje demasiado largo")
			String texto) {
	}

}
