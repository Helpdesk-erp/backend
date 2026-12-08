package com.sistemasintegrados.helpdesk.asistente;

import java.util.List;
import java.util.Map;

/**
 * @param respuesta     texto para mostrar, sin Markdown
 * @param fuentes       artículos de la base de conocimiento en los que se basó
 * @param conFuentes    false si no encontró ningún artículo relacionado
 * @param sugerirTicket true si a un cliente le conviene abrir un ticket
 */
public record RespuestaAsistente(String respuesta, List<Map<String, Object>> fuentes, boolean conFuentes,
		boolean sugerirTicket) {
}
