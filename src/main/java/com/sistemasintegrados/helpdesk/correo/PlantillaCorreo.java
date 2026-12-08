package com.sistemasintegrados.helpdesk.correo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.web.util.HtmlUtils;

/**
 * Arma el HTML de los correos con un diseño fijo: título, saludo, párrafos,
 * una tabla de datos, un botón y una nota final. Todo el texto se escapa, así
 * que un asunto de ticket con etiquetas HTML se muestra tal cual y no se ejecuta.
 *
 * <pre>
 * PlantillaCorreo.nueva("Tiene un ticket nuevo")
 *     .saludo("Hola, Karen:")
 *     .parrafo("El administrador le asignó este ticket.")
 *     .dato("Ticket", "TCK-0007")
 *     .boton("Abrir el ticket", "http://localhost:5173/tickets/TCK-0007")
 *     .armar();
 * </pre>
 */
public final class PlantillaCorreo {

	private static final String AZUL = "#1c5cab";

	private final String titulo;

	private String saludo;

	private final List<String> parrafos = new ArrayList<>();

	private final Map<String, String> datos = new LinkedHashMap<>();

	private String textoBoton;

	private String enlace;

	private String nota;

	private PlantillaCorreo(String titulo) {
		this.titulo = titulo;
	}

	public static PlantillaCorreo nueva(String titulo) {
		return new PlantillaCorreo(titulo);
	}

	public PlantillaCorreo saludo(String texto) {
		this.saludo = texto;
		return this;
	}

	/** Los saltos de línea del texto se respetan. */
	public PlantillaCorreo parrafo(String texto) {
		parrafos.add(texto);
		return this;
	}

	/** Una fila de la tabla de datos. Si el valor es nulo, la fila no se muestra. */
	public PlantillaCorreo dato(String etiqueta, String valor) {
		if (valor != null && !valor.isBlank()) {
			datos.put(etiqueta, valor);
		}
		return this;
	}

	public PlantillaCorreo boton(String texto, String enlace) {
		this.textoBoton = texto;
		this.enlace = enlace;
		return this;
	}

	public PlantillaCorreo nota(String texto) {
		this.nota = texto;
		return this;
	}

	public Mensaje armar() {
		return new Mensaje(html(), texto());
	}

	private String html() {
		StringBuilder cuerpo = new StringBuilder();
		cuerpo.append("<h1 style=\"margin:0 0 16px;font-size:20px;color:#0b0b0b\">").append(e(titulo)).append("</h1>");
		if (saludo != null) {
			cuerpo.append(p(saludo));
		}
		parrafos.forEach(texto -> cuerpo.append(p(texto)));
		if (!datos.isEmpty()) {
			cuerpo.append("<table role=\"presentation\" style=\"border-collapse:collapse;margin:8px 0 20px;width:100%\">");
			datos.forEach((etiqueta, valor) -> cuerpo
				.append("<tr><td style=\"padding:6px 12px 6px 0;color:#52514e;white-space:nowrap;vertical-align:top\">")
				.append(e(etiqueta))
				.append("</td><td style=\"padding:6px 0;color:#0b0b0b;font-weight:600\">")
				.append(conSaltos(valor))
				.append("</td></tr>"));
			cuerpo.append("</table>");
		}
		if (enlace != null) {
			cuerpo.append("<p style=\"margin:24px 0\"><a href=\"").append(e(enlace))
				.append("\" style=\"background:").append(AZUL)
				.append(";color:#ffffff;text-decoration:none;padding:12px 20px;border-radius:8px;font-weight:600;display:inline-block\">")
				.append(e(textoBoton)).append("</a></p>")
				.append("<p style=\"margin:0 0 16px;font-size:13px;color:#52514e\">Si el botón no funciona, copie esta dirección en el navegador:<br>")
				.append("<span style=\"word-break:break-all\">").append(e(enlace)).append("</span></p>");
		}
		if (nota != null) {
			cuerpo.append("<p style=\"margin:16px 0 0;font-size:13px;color:#52514e\">").append(conSaltos(nota)).append("</p>");
		}

		return "<!DOCTYPE html><html lang=\"es\"><body style=\"margin:0;padding:24px;background:#f5f6f8;"
				+ "font-family:system-ui,-apple-system,'Segoe UI',Roboto,sans-serif;font-size:15px;line-height:1.5\">"
				+ "<div style=\"max-width:560px;margin:0 auto;background:#ffffff;border-radius:12px;overflow:hidden;border:1px solid #e1e0d9\">"
				+ "<div style=\"background:" + AZUL + ";color:#ffffff;padding:16px 24px;font-weight:600\">Helpdesk ERP · Sistemas Integrados S.A.</div>"
				+ "<div style=\"padding:24px\">" + cuerpo + "</div>"
				+ "</div>"
				+ "<p style=\"max-width:560px;margin:12px auto 0;font-size:12px;color:#898781;text-align:center\">"
				+ "Mensaje automático de la mesa de ayuda de Sistemas Integrados S.A.</p>"
				+ "</body></html>";
	}

	private String texto() {
		StringBuilder texto = new StringBuilder(titulo).append("\n\n");
		if (saludo != null) {
			texto.append(saludo).append("\n\n");
		}
		parrafos.forEach(p -> texto.append(p).append("\n\n"));
		datos.forEach((etiqueta, valor) -> texto.append(etiqueta).append(": ").append(valor).append('\n'));
		if (!datos.isEmpty()) {
			texto.append('\n');
		}
		if (enlace != null) {
			texto.append(textoBoton).append(": ").append(enlace).append("\n\n");
		}
		if (nota != null) {
			texto.append(nota).append("\n\n");
		}
		return texto.append("Mensaje automático de la mesa de ayuda de Sistemas Integrados S.A.").toString();
	}

	private static String p(String texto) {
		return "<p style=\"margin:0 0 16px;color:#0b0b0b\">" + conSaltos(texto) + "</p>";
	}

	private static String conSaltos(String texto) {
		return e(texto).replace("\n", "<br>");
	}

	private static String e(String texto) {
		return texto == null ? "" : HtmlUtils.htmlEscape(texto, "UTF-8");
	}

}
