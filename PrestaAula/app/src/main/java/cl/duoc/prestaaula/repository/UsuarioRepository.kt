package cl.duoc.prestaaula.repository

import cl.duoc.prestaaula.data.room.PrestaAulaDatabase
import cl.duoc.prestaaula.model.Rol
import cl.duoc.prestaaula.model.Usuario
import cl.duoc.prestaaula.util.ClaveSegura

class UsuarioRepository(private val db: PrestaAulaDatabase) {
    suspend fun login(correo: String, clave: String): Usuario? {
        val entidad = db.usuarios().porCorreo(correo.trim().lowercase()) ?: return null
        return if (ClaveSegura.verificar(clave, entidad.clave))
            Usuario(entidad.id, entidad.nombre, entidad.correo, Rol.valueOf(entidad.rol))
        else null
    }
}
