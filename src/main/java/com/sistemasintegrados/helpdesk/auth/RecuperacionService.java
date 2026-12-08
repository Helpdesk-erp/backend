package com.sistemasintegrados.helpdesk.auth;

import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mongodb.client.result.UpdateResult;
import com.sistemasintegrados.helpdesk.comun.ReglaNegocioException;
import com.sistemasintegrados.helpdesk.config.AppProperties;
import com.sistemasintegrados.helpdesk.correo.NotificacionService;
import com.sistemasintegrados.helpdesk.usuarios.Usuario;
import com.sistemasintegrados.helpdesk.usuarios.UsuarioRepository;
import com.sistemasintegrados.helpdesk.usuarios.UsuarioService;

/**
 * "¿Olvidó su contraseña?". El usuario recibe un enlace con un token aleatorio;
 * en la colección recuperaciones_clave solo queda el SHA-256 del token, así que
 * quien lea la base no puede usar los enlaces. El índice TTL borra los vencidos.
 */
@Service
public class RecuperacionService {

	private static final Logger log = LoggerFactory.getLogger(RecuperacionService.class);

	private static final SecureRandom AZAR = new SecureRandom();

	private static final String ENLACE_NO_VALIDO = "El enlace venció o ya se usó. Pida uno nuevo desde «¿Olvidó su contraseña?»";

	private final UsuarioRepository usuarios;

	private final UsuarioService cuentas;

	private final AuthService auth;

	private final MongoTemplate mongo;

	private final PasswordEncoder encoder;

	private final NotificacionService notificaciones;

	private final AppProperties.Recuperacion config;

	public RecuperacionService(UsuarioRepository usuarios, UsuarioService cuentas, AuthService auth, MongoTemplate mongo,
			PasswordEncoder encoder, NotificacionService notificaciones, AppProperties propiedades) {
		this.usuarios = usuarios;
		this.cuentas = cuentas;
		this.auth = auth;
		this.mongo = mongo;
		this.encoder = encoder;
		this.notificaciones = notificaciones;
		this.config = propiedades.recuperacion();
	}

	/**
	 * Envía el enlace si la cuenta existe y está activa. Si no, no hace nada: el
	 * controlador responde lo mismo en los dos casos, para que nadie pueda
	 * averiguar qué correos están registrados. Tampoco envía más de
	 * solicitudes-por-hora enlaces a la misma cuenta.
	 */
	public void solicitar(String usuarioOCorreo, String ip) {
		String dato = usuarioOCorreo.trim().toLowerCase();
		Usuario usuario = (dato.contains("@") ? usuarios.findByCorreo(dato) : usuarios.findByUsuario(dato)).orElse(null);
		if (usuario == null || !usuario.activo()) {
			log.info("Recuperación pedida para una cuenta que no existe o no está activa");
			return;
		}

		Instant ahora = Instant.now();
		long recientes = mongo.count(query(where("usuario_id").is(usuario.id())
			.and("fecha_creacion").gte(Date.from(ahora.minus(Duration.ofHours(1))))), "recuperaciones_clave");
		if (recientes >= config.solicitudesPorHora()) {
			log.warn("{} pidió más de {} enlaces de recuperación en una hora; no se envía otro", usuario.id(),
					config.solicitudesPorHora());
			return;
		}

		String token = nuevoToken();
		Document enlace = new Document("usuario_id", usuario.id())
			.append("token_hash", hash(token))
			.append("fecha_creacion", Date.from(ahora))
			.append("fecha_expiracion", Date.from(ahora.plus(Duration.ofMinutes(config.minutos()))))
			.append("usado", false);
		if (ip != null && !ip.isBlank()) {
			enlace.append("ip", ip);
		}
		mongo.insert(enlace, "recuperaciones_clave");

		// El token va después de # en el enlace: esa parte no viaja al servidor ni queda en los logs
		String url = notificaciones.frontend() + "/restablecer#" + token;
		notificaciones.recuperacion(usuario.correo(), saludo(usuario.id()), usuario.usuario(), url, config.minutos());
	}

	/** Para que el frontend sepa, antes de mostrar el formulario, si el enlace todavía sirve. */
	public Map<String, Object> validar(String token) {
		return vigente(token)
			.flatMap(enlace -> usuarios.findById(enlace.getString("usuario_id")))
			.filter(Usuario::activo)
			.<Map<String, Object>>map(usuario -> Map.of("valido", true, "usuario", usuario.usuario()))
			.orElse(Map.of("valido", false, "mensaje", ENLACE_NO_VALIDO));
	}

	/**
	 * Transacción multi-documento: cambia la contraseña en usuarios, marca el
	 * enlace (y cualquier otro pendiente de la cuenta) como usado en
	 * recuperaciones_clave y cierra las sesiones abiertas en sesiones. Si algo
	 * falla, no queda ninguno de los tres cambios.
	 */
	@Transactional
	public void restablecer(String token, String clave) {
		Document enlace = vigente(token).orElseThrow(() -> new ReglaNegocioException(HttpStatus.BAD_REQUEST, ENLACE_NO_VALIDO));
		String usuarioId = enlace.getString("usuario_id");
		Usuario usuario = usuarios.findById(usuarioId).filter(Usuario::activo)
			.orElseThrow(() -> new ReglaNegocioException(HttpStatus.CONFLICT,
					"La cuenta está bloqueada o inactiva. Comuníquese con el administrador"));

		Date ahora = new Date();
		// La condición usado=false hace que dos peticiones con el mismo enlace no lo usen las dos
		UpdateResult marcado = mongo.updateFirst(query(where("_id").is(enlace.getObjectId("_id")).and("usado").is(false)),
				Update.update("usado", true).set("fecha_uso", ahora), "recuperaciones_clave");
		if (marcado.getModifiedCount() == 0) {
			throw new ReglaNegocioException(HttpStatus.BAD_REQUEST, ENLACE_NO_VALIDO);
		}
		mongo.updateMulti(query(where("usuario_id").is(usuarioId).and("usado").is(false)),
				Update.update("usado", true).set("fecha_uso", ahora), "recuperaciones_clave");
		mongo.updateFirst(query(where("_id").is(usuario.id())), Update.update("password_hash", encoder.encode(clave)), "usuarios");
		auth.cerrarSesionesDe(usuario.id());
	}

	private Optional<Document> vigente(String token) {
		if (token == null || token.isBlank()) {
			return Optional.empty();
		}
		return Optional.ofNullable(mongo.findOne(query(where("token_hash").is(hash(token.trim()))
			.and("usado").is(false)
			.and("fecha_expiracion").gt(new Date())), Document.class, "recuperaciones_clave"));
	}

	/** Empleados por su primer nombre; clientes por su nombre completo o razón social. */
	private String saludo(String usuarioId) {
		List<Document> fila = cuentas.listar(new Document("_id", usuarioId));
		if (fila.isEmpty()) {
			return "";
		}
		String nombre = fila.getFirst().getString("nombre");
		return "empleado".equals(fila.getFirst().getString("vinculo")) ? NotificacionService.primerNombre(nombre) : nombre;
	}

	/** 32 bytes al azar en base64 para URL (43 caracteres). */
	private static String nuevoToken() {
		byte[] bytes = new byte[32];
		AZAR.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	static String hash(String token) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		}
		catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("La JVM no tiene SHA-256", e);
		}
	}

}
