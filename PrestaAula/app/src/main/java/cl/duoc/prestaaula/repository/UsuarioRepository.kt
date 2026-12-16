package cl.duoc.prestaaula.repository

import cl.duoc.prestaaula.data.remote.LoginBody
import cl.duoc.prestaaula.data.remote.UsuariosApi
import cl.duoc.prestaaula.data.remote.mensajeHttp
import cl.duoc.prestaaula.data.room.SesionDao
import cl.duoc.prestaaula.data.room.SesionEntity
import cl.duoc.prestaaula.data.room.UsuarioDao
import cl.duoc.prestaaula.data.room.UsuarioEntity
import cl.duoc.prestaaula.model.Rol
import cl.duoc.prestaaula.model.Usuario
import retrofit2.HttpException
import java.io.IOException

/** Sesión guardada en Room: quién entró y en qué pantalla estaba. */
data class SesionGuardada(val usuario: Usuario, val ultimaRuta: String?)

/**
 * Inicio de sesión contra ms-usuarios. La clave se valida SOLO en el servidor;
 * Room guarda la sesión abierta para no pedir login cada vez que se abre la app.
 */
class UsuarioRepository(
    private val api: UsuariosApi,
    private val usuarios: UsuarioDao,
    private val sesion: SesionDao
) {
    /** Devuelve el usuario, o null si el correo o la clave no coinciden (HTTP 401). */
    suspend fun login(correo: String, clave: String): Usuario? {
        val dto = try {
            api.login(LoginBody(correo.trim().lowercase(), clave))
        } catch (e: HttpException) {
            if (e.code() == 401) return null
            throw IllegalStateException(mensajeHttp(e, "de usuarios"))
        } catch (e: IOException) {
            Conectividad.marcarSinConexion()
            throw SinConexionException("iniciar sesión")
        }
        Conectividad.marcarEnLinea()
        val rol = runCatching { Rol.valueOf(dto.rol) }.getOrNull()
            ?: throw IllegalStateException("El servidor envió un rol desconocido: ${dto.rol}")
        usuarios.guardar(UsuarioEntity(dto.id, dto.nombre, dto.correo, dto.rol))
        sesion.guardar(SesionEntity(usuarioId = dto.id, nombre = dto.nombre, correo = dto.correo, rol = dto.rol))
        return Usuario(dto.id, dto.nombre, dto.correo, rol)
    }

    suspend fun sesionGuardada(): SesionGuardada? {
        val s = sesion.obtener() ?: return null
        val rol = runCatching { Rol.valueOf(s.rol) }.getOrNull() ?: return null
        return SesionGuardada(Usuario(s.usuarioId, s.nombre, s.correo, rol), s.ultimaRuta)
    }

    suspend fun guardarRuta(ruta: String) = sesion.guardarRuta(ruta)

    suspend fun cerrarSesion() = sesion.borrar()
}
