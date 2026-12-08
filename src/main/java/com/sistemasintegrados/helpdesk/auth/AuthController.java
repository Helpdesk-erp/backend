package com.sistemasintegrados.helpdesk.auth;

import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.sistemasintegrados.helpdesk.clientes.RegistroClienteService;
import com.sistemasintegrados.helpdesk.clientes.RegistroRequest;
import com.sistemasintegrados.helpdesk.usuarios.Usuario;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService auth;

	private final RegistroClienteService registro;

	private final RecuperacionService recuperacion;

	public AuthController(AuthService auth, RegistroClienteService registro, RecuperacionService recuperacion) {
		this.auth = auth;
		this.registro = registro;
		this.recuperacion = recuperacion;
	}

	@PostMapping("/login")
	public LoginResponse login(@Valid @RequestBody LoginRequest datos, HttpServletRequest peticion) {
		return auth.login(datos, peticion.getRemoteAddr(), peticion.getHeader(HttpHeaders.USER_AGENT));
	}

	/** Crea el cliente y su usuario en una transacción y deja la sesión iniciada. */
	@PostMapping("/registro")
	@ResponseStatus(HttpStatus.CREATED)
	public LoginResponse registro(@Valid @RequestBody RegistroRequest datos, HttpServletRequest peticion) {
		Usuario usuario = registro.registrar(datos);
		return auth.abrirSesion(usuario, "cliente", peticion.getRemoteAddr(), peticion.getHeader(HttpHeaders.USER_AGENT));
	}

	@PostMapping("/logout")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void logout(@AuthenticationPrincipal UsuarioAutenticado usuario) {
		auth.cerrarSesion(usuario.sesionId());
	}

	@GetMapping("/me")
	public UsuarioActual yo(@AuthenticationPrincipal UsuarioAutenticado usuario) {
		return auth.usuarioActual(usuario);
	}

	/** Cambiar la contraseña con la sesión iniciada. */
	@PostMapping("/clave")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void cambiarClave(@AuthenticationPrincipal UsuarioAutenticado usuario, @Valid @RequestBody CambioClaveRequest datos) {
		auth.cambiarClave(usuario, datos.actual(), datos.nueva());
	}

	/**
	 * "¿Olvidó su contraseña?". La respuesta es la misma exista o no la cuenta,
	 * para no revelar qué usuarios o correos están registrados.
	 */
	@PostMapping("/recuperacion")
	@ResponseStatus(HttpStatus.ACCEPTED)
	public Map<String, String> recuperar(@Valid @RequestBody SolicitudRecuperacionRequest datos, HttpServletRequest peticion) {
		recuperacion.solicitar(datos.usuario(), peticion.getRemoteAddr());
		return Map.of("mensaje", "Si hay una cuenta activa con esos datos, le enviamos un correo con un enlace para crear "
				+ "una nueva contraseña. Revise también la carpeta de spam.");
	}

	/** Dice si el enlace del correo todavía sirve, antes de mostrar el formulario. */
	@PostMapping("/restablecimiento/validacion")
	public Map<String, Object> validarEnlace(@Valid @RequestBody TokenRequest datos) {
		return recuperacion.validar(datos.token());
	}

	@PostMapping("/restablecimiento")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void restablecer(@Valid @RequestBody RestablecerClaveRequest datos) {
		recuperacion.restablecer(datos.token(), datos.password());
	}

}
