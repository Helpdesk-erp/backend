package com.sistemasintegrados.helpdesk.asistente;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import com.sistemasintegrados.helpdesk.comun.ReglaNegocioException;
import com.sistemasintegrados.helpdesk.config.AppProperties;

/**
 * Cuántas preguntas hizo cada usuario en el último minuto. Protege la cuota de
 * la cuenta de Groq si alguien envía preguntas sin parar. Vive en memoria: se
 * reinicia con el backend, y para este uso no hace falta guardarlo.
 */
@Component
public class LimitePreguntas {

	private static final long MINUTO = 60_000;

	private final Map<String, Deque<Long>> registros = new ConcurrentHashMap<>();

	private final int porMinuto;

	public LimitePreguntas(AppProperties propiedades) {
		this.porMinuto = Math.max(1, propiedades.ia().preguntasPorMinuto());
	}

	public void registrar(String usuarioId) {
		long ahora = System.currentTimeMillis();
		Deque<Long> tiempos = registros.computeIfAbsent(usuarioId, id -> new ArrayDeque<>());
		synchronized (tiempos) {
			while (!tiempos.isEmpty() && ahora - tiempos.peekFirst() > MINUTO) {
				tiempos.pollFirst();
			}
			if (tiempos.size() >= porMinuto) {
				throw new ReglaNegocioException(HttpStatus.TOO_MANY_REQUESTS,
						"Hizo muchas preguntas seguidas. Espere un minuto e intente de nuevo.");
			}
			tiempos.addLast(ahora);
		}
	}

}
