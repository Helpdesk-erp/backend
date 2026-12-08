package com.sistemasintegrados.helpdesk.asistente;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AsistenteServiceTest {

	@Test
	void quitaElMarkdownDeLaRespuesta() {
		String respuesta = """
				## Solución (según [KB-001])

				1. **Abra Chrome** y vaya a `Configuración`.\s\s
				* Borre las cookies.



				Listo.""";

		assertThat(AsistenteService.limpiar(respuesta)).isEqualTo("""
				Solución (según [KB-001])

				1. Abra Chrome y vaya a Configuración.
				- Borre las cookies.

				Listo.""");
	}

}
