package com.sistemasintegrados.helpdesk.correo;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PlantillaCorreoTest {

	@Test
	void escapaElTextoQueEscribeElUsuario() {
		Mensaje mensaje = PlantillaCorreo.nueva("Tiene un ticket por atender")
			.dato("Asunto", "<script>alert('x')</script> Caja \"1\"")
			.armar();

		assertThat(mensaje.html()).doesNotContain("<script>").contains("&lt;script&gt;");
		assertThat(mensaje.texto()).contains("Asunto: <script>alert('x')</script> Caja \"1\"");
	}

	@Test
	void armaElBotonYLaVersionDeTexto() {
		Mensaje mensaje = PlantillaCorreo.nueva("Restablecer contraseña")
			.saludo("Hola, Karen:")
			.parrafo("Primera línea\nSegunda línea")
			.boton("Crear nueva contraseña", "http://localhost:5173/restablecer#abc")
			.armar();

		assertThat(mensaje.html())
			.contains("href=\"http://localhost:5173/restablecer#abc\"")
			.contains("Primera línea<br>Segunda línea");
		assertThat(mensaje.texto()).contains("Crear nueva contraseña: http://localhost:5173/restablecer#abc");
	}

	@Test
	void omiteLosDatosVacios() {
		Mensaje mensaje = PlantillaCorreo.nueva("Título").dato("Cliente", null).dato("Paquete", " ").armar();

		assertThat(mensaje.html()).doesNotContain("<table");
	}

}
