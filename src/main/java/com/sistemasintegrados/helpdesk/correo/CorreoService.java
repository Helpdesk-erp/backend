package com.sistemasintegrados.helpdesk.correo;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.sistemasintegrados.helpdesk.config.AppProperties;

/**
 * Envía correos con la API transaccional de Brevo (POST /v3/smtp/email).
 * Sin BREVO_API_KEY o sin MAIL_FROM no envía nada: escribe el correo en el
 * log, así el proyecto corre en cualquier equipo aunque no tenga la clave.
 */
@Service
public class CorreoService {

	private static final Logger log = LoggerFactory.getLogger(CorreoService.class);

	private final AppProperties.Correo config;

	private final RestClient brevo;

	public CorreoService(AppProperties propiedades) {
		this.config = propiedades.correo();
		JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(
				HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build());
		fabrica.setReadTimeout(Duration.ofSeconds(20));
		this.brevo = RestClient.builder().baseUrl("https://api.brevo.com/v3").requestFactory(fabrica).build();
	}

	public boolean configurado() {
		return tiene(config.apiKey()) && tiene(config.remitente());
	}

	/**
	 * @return true si Brevo aceptó el correo para enviarlo
	 */
	public boolean enviar(String para, String nombre, String asunto, Mensaje mensaje) {
		if (!configurado()) {
			log.info("Correo sin enviar porque faltan BREVO_API_KEY o MAIL_FROM en el .env.\nPara: {}\nAsunto: {}\n{}",
					para, asunto, mensaje.texto());
			return false;
		}
		String remitente = tiene(config.nombreRemitente()) ? config.nombreRemitente() : "Helpdesk ERP";
		Map<String, Object> cuerpo = Map.of(
				"sender", Map.of("name", remitente, "email", config.remitente()),
				"to", List.of(Map.of("email", para, "name", tiene(nombre) ? nombre : para)),
				"subject", asunto,
				"htmlContent", mensaje.html(),
				"textContent", mensaje.texto());
		try {
			brevo.post()
				.uri("/smtp/email")
				.header("api-key", config.apiKey())
				.contentType(MediaType.APPLICATION_JSON)
				.accept(MediaType.APPLICATION_JSON)
				.body(cuerpo)
				.retrieve()
				.toBodilessEntity();
			log.info("Correo enviado a {}: {}", para, asunto);
			return true;
		}
		catch (RestClientResponseException e) {
			log.warn("Brevo rechazó el correo a {} ({}): {}", para, e.getStatusCode().value(), e.getResponseBodyAsString());
		}
		catch (RestClientException e) {
			log.warn("No se pudo conectar con Brevo para enviar el correo a {}: {}", para, e.getMessage());
		}
		return false;
	}

	private static boolean tiene(String valor) {
		return valor != null && !valor.isBlank();
	}

}
