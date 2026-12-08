package com.sistemasintegrados.helpdesk.correo;

import java.util.Map;

import org.bson.Document;

/**
 * Los datos de un ticket que aparecen en los correos.
 */
public record ResumenTicket(String id, String asunto, String cliente, String paquete, String prioridad) {

	private static final Map<String, String> PRIORIDADES = Map.of("alta", "Alta", "media", "Media", "baja", "Baja");

	/** A partir del detalle que arma TicketService.detalle(). */
	public static ResumenTicket de(Document ticket) {
		Document cliente = ticket.get("cliente", Document.class);
		String prioridad = ticket.getString("prioridad");
		return new ResumenTicket(
				ticket.getString("id"),
				ticket.getString("asunto"),
				cliente == null ? null : cliente.getString("nombre"),
				ticket.getString("paquete_nombre") != null ? ticket.getString("paquete_nombre") : ticket.getString("paquete"),
				PRIORIDADES.getOrDefault(prioridad, prioridad));
	}

}
