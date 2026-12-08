package com.sistemasintegrados.helpdesk.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RecuperacionServiceTest {

	@Test
	void elHashTieneElFormatoQuePideElValidador() {
		// El $jsonSchema de recuperaciones_clave exige ^[0-9a-f]{64}$
		assertThat(RecuperacionService.hash("token-de-prueba")).matches("[0-9a-f]{64}");
	}

	@Test
	void elMismoTokenSiempreDaElMismoHash() {
		assertThat(RecuperacionService.hash("abc")).isEqualTo(RecuperacionService.hash("abc"))
			.isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
	}

}
