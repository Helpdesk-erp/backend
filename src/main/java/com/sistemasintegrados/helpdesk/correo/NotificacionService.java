package com.sistemasintegrados.helpdesk.correo;

import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import com.sistemasintegrados.helpdesk.config.AppProperties;

/**
 * Los correos que envía el sistema. El parámetro nombre es como se saluda al
 * destinatario. Cada método corre en otro hilo (@Async):
 * quien lo llama no espera a Brevo, y un fallo del correo no deshace la acción
 * que lo originó. Los errores quedan en el log.
 */
@Service
public class NotificacionService {

	private static final Logger log = LoggerFactory.getLogger(NotificacionService.class);

	private final CorreoService correo;

	private final MongoTemplate mongo;

	private final String frontend;

	public NotificacionService(CorreoService correo, MongoTemplate mongo, AppProperties propiedades) {
		this.correo = correo;
		this.mongo = mongo;
		String url = propiedades.frontendUrl() == null ? "http://localhost:5173" : propiedades.frontendUrl().trim();
		this.frontend = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
	}

	/** Al agente cuando el administrador le asigna (o le reasigna) un ticket. */
	@Async
	public void ticketAsignado(String para, String nombre, ResumenTicket ticket, boolean reasignado) {
		Mensaje mensaje = PlantillaCorreo.nueva("Tiene un ticket por atender")
			.saludo("Hola, " + nombre + ":")
			.parrafo(reasignado ? "El administrador le reasignó este ticket." : "El administrador le asignó este ticket.")
			.dato("Ticket", ticket.id())
			.dato("Asunto", ticket.asunto())
			.dato("Cliente", ticket.cliente())
			.dato("Paquete", ticket.paquete())
			.dato("Prioridad", ticket.prioridad())
			.boton("Abrir el ticket", frontend + "/tickets/" + ticket.id())
			.nota("Cuando empiece a atenderlo, márquelo como «En proceso» para que el cliente vea el avance.")
			.armar();
		enviar(para, nombre, "Ticket " + ticket.id() + " asignado: " + ticket.asunto(), mensaje);
	}

	/** A quien reportó el ticket cuando soporte lo marca como resuelto. */
	@Async
	public void ticketResuelto(String para, String nombre, ResumenTicket ticket, String solucion) {
		Mensaje mensaje = PlantillaCorreo.nueva("Soporte resolvió su ticket")
			.saludo("Hola, " + nombre + ":")
			.parrafo("Soporte marcó como resuelto el ticket " + ticket.id() + " «" + ticket.asunto() + "». Esta fue la solución:")
			.parrafo(solucion)
			.parrafo("Si el problema quedó resuelto, entre al ticket y confirme la solución para cerrarlo.")
			.boton("Ver el ticket", frontend + "/tickets/" + ticket.id())
			.armar();
		enviar(para, nombre, "Su ticket " + ticket.id() + " fue resuelto", mensaje);
	}

	/**
	 * Usuario y contraseña temporal de una cuenta que creó el administrador.
	 * Si Brevo acepta el correo, credenciales_enviadas pasa a true (RF-10).
	 */
	@Async
	public void credenciales(String usuarioId, String para, String nombre, String usuario, String clave) {
		Mensaje mensaje = PlantillaCorreo.nueva("Ya tiene cuenta en Helpdesk ERP")
			.saludo("Hola, " + nombre + ":")
			.parrafo("El administrador le creó una cuenta para entrar a la mesa de ayuda de Sistemas Integrados S.A.")
			.dato("Usuario", usuario)
			.dato("Contraseña temporal", clave)
			.boton("Iniciar sesión", frontend + "/login")
			.nota("Después de entrar, cambie la contraseña desde el menú de su cuenta, en «Cambiar contraseña».")
			.armar();
		if (enviar(para, nombre, "Su cuenta en Helpdesk ERP", mensaje)) {
			mongo.updateFirst(query(where("_id").is(usuarioId)), Update.update("credenciales_enviadas", true), "usuarios");
		}
	}

	/** Enlace de "¿Olvidó su contraseña?". */
	@Async
	public void recuperacion(String para, String nombre, String usuario, String enlace, int minutos) {
		Mensaje mensaje = PlantillaCorreo.nueva("Restablecer contraseña")
			.saludo("Hola, " + nombre + ":")
			.parrafo("Recibimos una solicitud para cambiar la contraseña de la cuenta «" + usuario + "». "
					+ "Use el botón para crear una nueva. El enlace vence en " + minutos + " minutos y sirve una sola vez.")
			.boton("Crear nueva contraseña", enlace)
			.nota("Si usted no pidió este cambio, ignore este correo: su contraseña sigue igual.")
			.armar();
		enviar(para, nombre, "Restablecer su contraseña de Helpdesk ERP", mensaje);
	}

	public String frontend() {
		return frontend;
	}

	/** false si falta BREVO_API_KEY o MAIL_FROM: los correos solo se escriben en el log. */
	public boolean enviaCorreos() {
		return correo.configurado();
	}

	private boolean enviar(String para, String nombre, String asunto, Mensaje mensaje) {
		if (para == null || para.isBlank()) {
			log.warn("No se envió «{}»: la cuenta no tiene correo", asunto);
			return false;
		}
		try {
			return correo.enviar(para, nombre, asunto, mensaje);
		}
		catch (RuntimeException e) {
			log.error("Error al enviar «{}» a {}", asunto, para, e);
			return false;
		}
	}

	/**
	 * Para saludar a un empleado: "Karen Julieth Sanguino Pérez" -> "Karen". A
	 * un cliente se le saluda con su nombre completo o su razón social.
	 */
	public static String primerNombre(String nombre) {
		return nombre == null || nombre.isBlank() ? "" : nombre.trim().split("\\s+")[0];
	}

}
