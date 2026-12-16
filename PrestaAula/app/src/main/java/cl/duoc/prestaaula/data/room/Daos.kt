package cl.duoc.prestaaula.data.room

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert

/*
 * Los DAO que reemplazan listas completas son "abstract class" para poder usar
 * @Transaction: borrar + insertar ocurre todo junto o no ocurre.
 */

@Dao
interface UsuarioDao {
    @Query("SELECT * FROM usuarios WHERE id = :id LIMIT 1")
    suspend fun porId(id: Long): UsuarioEntity?

    @Upsert
    suspend fun guardar(usuario: UsuarioEntity)
}

@Dao
interface SesionDao {
    @Query("SELECT * FROM sesion WHERE id = 1 LIMIT 1")
    suspend fun obtener(): SesionEntity?

    @Upsert
    suspend fun guardar(sesion: SesionEntity)

    @Query("UPDATE sesion SET ultima_ruta = :ruta WHERE id = 1")
    suspend fun guardarRuta(ruta: String?)

    @Query("DELETE FROM sesion")
    suspend fun borrar()
}

@Dao
abstract class EquipoDao {
    @Query("SELECT * FROM equipos ORDER BY tipo, codigo_interno")
    abstract suspend fun listar(): List<EquipoEntity>

    @Query("SELECT * FROM equipos WHERE id = :id LIMIT 1")
    abstract suspend fun obtener(id: Long): EquipoEntity?

    @Upsert
    abstract suspend fun guardar(equipo: EquipoEntity)

    @Upsert
    abstract suspend fun guardarTodos(equipos: List<EquipoEntity>)

    @Query("DELETE FROM equipos WHERE id = :id")
    abstract suspend fun borrar(id: Long)

    @Query("DELETE FROM equipos")
    abstract suspend fun borrarTodos()

    /** La lista del servidor pasa a ser la copia local (incluye equipos eliminados por otro teléfono). */
    @Transaction
    open suspend fun reemplazarTodos(equipos: List<EquipoEntity>) {
        borrarTodos()
        guardarTodos(equipos)
    }
}

@Dao
abstract class HorarioDao {
    @Query("SELECT * FROM horarios_docente WHERE docente_id = :docenteId ORDER BY dia_semana, bloque")
    abstract suspend fun listar(docenteId: Long): List<HorarioEntity>

    @Query("DELETE FROM horarios_docente WHERE docente_id = :docenteId")
    abstract suspend fun borrarDocente(docenteId: Long)

    @Upsert
    abstract suspend fun guardarTodos(bloques: List<HorarioEntity>)

    @Transaction
    open suspend fun reemplazar(docenteId: Long, bloques: List<HorarioEntity>) {
        borrarDocente(docenteId)
        guardarTodos(bloques)
    }
}

@Dao
abstract class PrestamoDao {
    @Upsert
    abstract suspend fun guardar(prestamo: PrestamoEntity)

    @Upsert
    abstract suspend fun guardarTodos(prestamos: List<PrestamoEntity>)

    @Query("DELETE FROM prestamos")
    abstract suspend fun borrarTodos()

    @Transaction
    open suspend fun reemplazarTodos(prestamos: List<PrestamoEntity>) {
        borrarTodos()
        guardarTodos(prestamos)
    }

    @Query("DELETE FROM prestamos WHERE estado IN ('RESERVADO','RETIRADO')")
    abstract suspend fun borrarActivos()

    @Query("DELETE FROM prestamos WHERE docente_id = :docenteId")
    abstract suspend fun borrarDeDocente(docenteId: Long)

    @Query("DELETE FROM prestamos WHERE equipo_id = :equipoId")
    abstract suspend fun borrarDeEquipo(equipoId: Long)

    /**
     * Cada pantalla descarga solo su parte y reemplaza esa parte de la copia local.
     * Ej.: si una reserva activa fue devuelta en otro teléfono, ya no viene en "activos"
     * y se quita de la copia local de activos.
     */
    @Transaction
    open suspend fun reemplazarActivos(prestamos: List<PrestamoEntity>) {
        borrarActivos()
        guardarTodos(prestamos)
    }

    @Transaction
    open suspend fun reemplazarDeDocente(docenteId: Long, prestamos: List<PrestamoEntity>) {
        borrarDeDocente(docenteId)
        guardarTodos(prestamos)
    }

    @Transaction
    open suspend fun reemplazarDeEquipo(equipoId: Long, prestamos: List<PrestamoEntity>) {
        borrarDeEquipo(equipoId)
        guardarTodos(prestamos)
    }

    @Query("SELECT * FROM prestamos WHERE id = :id LIMIT 1")
    abstract suspend fun obtener(id: Long): PrestamoEntity?

    @Query("DELETE FROM prestamos WHERE id = :id")
    abstract suspend fun borrar(id: Long)

    @Query("SELECT * FROM prestamos WHERE estado IN ('RESERVADO','RETIRADO') AND (" +
        "(estado = 'RETIRADO' AND devolucion IS NULL) OR (inicio < :fin AND fin > :inicio))")
    abstract suspend fun activosEnRango(inicio: String, fin: String): List<PrestamoEntity>

    @Query("SELECT * FROM prestamos WHERE docente_id = :docenteId ORDER BY inicio DESC")
    abstract suspend fun porDocente(docenteId: Long): List<PrestamoEntity>

    @Query("SELECT * FROM prestamos WHERE estado IN ('RESERVADO','RETIRADO') ORDER BY inicio")
    abstract suspend fun listarActivos(): List<PrestamoEntity>

    @Query("SELECT * FROM prestamos WHERE equipo_id = :equipoId ORDER BY inicio DESC")
    abstract suspend fun porEquipo(equipoId: Long): List<PrestamoEntity>

    @Query("SELECT * FROM prestamos ORDER BY inicio DESC")
    abstract suspend fun todos(): List<PrestamoEntity>
}
