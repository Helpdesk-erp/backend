package com.sistemasintegrados.helpdesk.asistente;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sistemasintegrados.helpdesk.auth.UsuarioAutenticado;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/asistente")
public class AsistenteController {

	private final AsistenteService asistente;

	public AsistenteController(AsistenteService asistente) {
		this.asistente = asistente;
	}

	/** Pregunta en lenguaje natural; responde con los artículos de la base de conocimiento. */
	@PostMapping("/preguntas")
	@PreAuthorize("hasAuthority('conocimiento:buscar')")
	public RespuestaAsistente preguntar(@Valid @RequestBody PreguntaRequest datos,
			@AuthenticationPrincipal UsuarioAutenticado usuario) {
		return asistente.preguntar(datos, usuario);
	}

}
