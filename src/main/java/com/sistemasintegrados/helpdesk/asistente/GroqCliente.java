package com.sistemasintegrados.helpdesk.asistente;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.sistemasintegrados.helpdesk.comun.ReglaNegocioException;
import com.sistemasintegrados.helpdesk.config.AppProperties;

/**
 * Cliente de la API de Groq (POST /openai/v1/chat/completions, el mismo
 * formato de OpenAI). Solo se usa desde AsistenteService.
 */
@Component
public class GroqCliente {

	private static final Logger log = LoggerFactory.getLogger(GroqCliente.class);

	private static final String NO_DISPONIBLE = "El asistente no está disponible en este momento. "
			+ "Mientras tanto puede usar la búsqueda de la base de conocimiento.";

	private final AppProperties.Ia config;

	private final RestClient groq;

	public GroqCliente(AppProperties propiedades) {
		this.config = propiedades.ia();
		JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(
				HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build());
		fabrica.setReadTimeout(Duration.ofSeconds(45));
		this.groq = RestClient.builder().baseUrl("https://api.groq.com/openai/v1").requestFactory(fabrica).build();
	}

	public boolean configurado() {
		return config.apiKey() != null && !config.apiKey().isBlank();
	}

	/**
	 * @param mensajes    lista de { role: system | user | assistant, content }
	 * @param maxTokens   incluye los tokens de razonamiento en los modelos que razonan
	 * @param temperatura 0 para respuestas fijas, más alta para variar
	 * @return el texto de la respuesta del modelo
	 */
	@SuppressWarnings("unchecked")
	public String completar(List<Map<String, String>> mensajes, int maxTokens, double temperatura) {
		if (!configurado()) {
			throw new ReglaNegocioException(HttpStatus.SERVICE_UNAVAILABLE,
					"El asistente no está configurado: falta AI_GROQ_API_KEY en el .env del backend.");
		}
		Map<String, Object> cuerpo = new LinkedHashMap<>();
		cuerpo.put("model", config.modelo());
		cuerpo.put("messages", mensajes);
		cuerpo.put("temperature", temperatura);
		cuerpo.put("max_completion_tokens", maxTokens);
		if (config.modelo().startsWith("openai/gpt-oss")) {
			// Estos modelos razonan antes de responder; con poco razonamiento contestan más rápido
			cuerpo.put("reasoning_effort", "low");
		}

		try {
			Map<String, Object> respuesta = groq.post()
				.uri("/chat/completions")
				.header("Authorization", "Bearer " + config.apiKey())
				.contentType(MediaType.APPLICATION_JSON)
				.accept(MediaType.APPLICATION_JSON)
				.body(cuerpo)
				.retrieve()
				.body(Map.class);
			List<Map<String, Object>> opciones = (List<Map<String, Object>>) respuesta.get("choices");
			Map<String, Object> mensaje = (Map<String, Object>) opciones.getFirst().get("message");
			Object contenido = mensaje.get("content");
			return contenido == null ? "" : contenido.toString().trim();
		}
		catch (RestClientResponseException e) {
			if (e.getStatusCode().value() == 429) {
				throw new ReglaNegocioException(HttpStatus.TOO_MANY_REQUESTS,
						"El asistente está recibiendo muchas preguntas. Intente de nuevo en un minuto.");
			}
			if (e.getStatusCode().value() == 401) {
				log.error("Groq rechazó la clave: revise AI_GROQ_API_KEY en el .env");
			}
			else {
				log.warn("Groq respondió {}: {}", e.getStatusCode().value(), e.getResponseBodyAsString());
			}
			throw new ReglaNegocioException(HttpStatus.SERVICE_UNAVAILABLE, NO_DISPONIBLE);
		}
		catch (RestClientException | ClassCastException | NullPointerException | IndexOutOfBoundsException e) {
			log.warn("No se pudo obtener respuesta de Groq: {}", e.getMessage());
			throw new ReglaNegocioException(HttpStatus.SERVICE_UNAVAILABLE, NO_DISPONIBLE);
		}
	}

}
