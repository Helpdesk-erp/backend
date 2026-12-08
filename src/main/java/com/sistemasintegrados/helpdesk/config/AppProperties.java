package com.sistemasintegrados.helpdesk.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propiedades propias de la aplicación (prefijo "app" en application.properties).
 *
 * @param frontendUrl dirección del frontend; con ella se arman los enlaces de los correos
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Jwt jwt, Cors cors, String frontendUrl, Correo correo, Ia ia, Recuperacion recuperacion) {

	/**
	 * @param secreto       clave HMAC para firmar los tokens, mínimo 32 caracteres
	 * @param duracionHoras horas que dura una sesión antes de expirar
	 */
	public record Jwt(String secreto, int duracionHoras) {
	}

	/**
	 * @param origenes direcciones desde las que el navegador puede llamar a la API
	 */
	public record Cors(List<String> origenes) {
	}

	/**
	 * Envío de correos con la API transaccional de Brevo. Sin apiKey o sin
	 * remitente los correos se escriben en el log en vez de enviarse.
	 *
	 * @param remitente       correo verificado como remitente en Brevo
	 * @param nombreRemitente nombre que ve el destinatario
	 */
	public record Correo(String apiKey, String remitente, String nombreRemitente) {
	}

	/**
	 * Asistente con IA sobre la base de conocimiento (API de Groq, compatible con OpenAI).
	 *
	 * @param modelo             modelo de Groq, por ejemplo openai/gpt-oss-120b
	 * @param preguntasPorMinuto límite por usuario, para cuidar la cuota de la cuenta
	 */
	public record Ia(String apiKey, String modelo, int preguntasPorMinuto) {
	}

	/**
	 * @param minutos           vigencia del enlace de "¿Olvidó su contraseña?"
	 * @param solicitudesPorHora máximo de enlaces que se envían a una misma cuenta en una hora
	 */
	public record Recuperacion(int minutos, int solicitudesPorHora) {
	}

}
