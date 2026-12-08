package com.sistemasintegrados.helpdesk.usuarios;

/**
 * Respuesta al crear una cuenta desde el panel del administrador.
 *
 * @param registro       lo que se creó: la fila del usuario (RF-06) o el cliente (RF-11)
 * @param usuarioId      código de la cuenta (USR-...)
 * @param usuario        nombre de usuario para iniciar sesión
 * @param claveTemporal  contraseña inicial; solo se entrega en esta respuesta
 * @param correo         a dónde se envían las credenciales
 * @param envioPorCorreo true si el correo con las credenciales quedó en camino;
 *                       false si el backend no tiene Brevo configurado
 */
public record CuentaCreada(Object registro, String usuarioId, String usuario, String claveTemporal, String correo,
		boolean envioPorCorreo) {

	public CuentaCreada conEnvio(boolean enCamino) {
		return new CuentaCreada(registro, usuarioId, usuario, claveTemporal, correo, enCamino);
	}

}
