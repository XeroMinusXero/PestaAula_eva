package cl.duoc.prestaaula.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface UsuarioDao {
    @Query("SELECT * FROM usuarios WHERE correo = :correo LIMIT 1")
    suspend fun porCorreo(correo: String): UsuarioEntity?

    @Query("SELECT * FROM usuarios WHERE id = :id LIMIT 1")
    suspend fun porId(id: Long): UsuarioEntity?

    @Query("SELECT COUNT(id) FROM usuarios")
    suspend fun contar(): Int

    @Insert
    suspend fun insertar(usuario: UsuarioEntity): Long
}

@Dao
interface EquipoDao {
    @Query("SELECT * FROM equipos ORDER BY tipo, codigo_interno")
    suspend fun listar(): List<EquipoEntity>

    @Query("SELECT * FROM equipos WHERE id = :id LIMIT 1")
    suspend fun obtener(id: Long): EquipoEntity?

    @Query("SELECT * FROM equipos WHERE codigo_interno = :codigo LIMIT 1")
    suspend fun porCodigo(codigo: String): EquipoEntity?

    @Insert
    suspend fun insertar(equipo: EquipoEntity): Long

    @Query("UPDATE equipos SET estado = :estado WHERE id = :id")
    suspend fun actualizarEstado(id: Long, estado: String): Int
}

@Dao
interface HorarioDao {
    @Query("SELECT * FROM horarios_docente WHERE docente_id = :docenteId")
    suspend fun listar(docenteId: Long): List<HorarioEntity>

    @Query("DELETE FROM horarios_docente WHERE docente_id = :docenteId AND dia_semana = :dia")
    suspend fun borrarDia(docenteId: Long, dia: Int)

    @Insert
    suspend fun insertar(registros: List<HorarioEntity>)
}

@Dao
interface PrestamoDao {
    @Insert
    suspend fun insertar(prestamo: PrestamoEntity): Long

    @Query("SELECT * FROM prestamos WHERE id = :id LIMIT 1")
    suspend fun obtener(id: Long): PrestamoEntity?

    @Query("SELECT * FROM prestamos WHERE equipo_id = :equipoId AND estado IN ('RESERVADO','RETIRADO')")
    suspend fun vigentesEquipo(equipoId: Long): List<PrestamoEntity>

    @Query("SELECT * FROM prestamos WHERE estado IN ('RESERVADO','RETIRADO') AND (" +
        "(estado = 'RETIRADO' AND devolucion IS NULL) OR (inicio < :fin AND fin > :inicio))")
    suspend fun activosEnRango(inicio: String, fin: String): List<PrestamoEntity>

    @Query("UPDATE prestamos SET estado = 'CANCELADO' WHERE id = :id AND docente_id = :docenteId AND estado = 'RESERVADO'")
    suspend fun cancelar(id: Long, docenteId: Long): Int

    @Query("UPDATE prestamos SET estado = 'CANCELADO' WHERE equipo_id = :equipoId AND estado = 'RESERVADO'")
    suspend fun cancelarReservasEquipo(equipoId: Long): Int

    @Query("UPDATE prestamos SET estado = 'RETIRADO', retiro = :retiro WHERE id = :id AND estado = 'RESERVADO'")
    suspend fun entregar(id: Long, retiro: String): Int

    @Query("UPDATE prestamos SET docente_confirma_retiro = :fecha WHERE id = :id " +
        "AND docente_id = :docenteId AND estado = 'RETIRADO' AND docente_confirma_retiro IS NULL")
    suspend fun confirmarRetiro(id: Long, docenteId: Long, fecha: String): Int

    @Query("UPDATE prestamos SET docente_confirma_devolucion = :fecha WHERE id = :id " +
        "AND docente_id = :docenteId AND estado = 'RETIRADO' " +
        "AND docente_confirma_retiro IS NOT NULL AND docente_confirma_devolucion IS NULL")
    suspend fun confirmarDevolucion(id: Long, docenteId: Long, fecha: String): Int

    @Query("UPDATE prestamos SET estado = 'DEVUELTO', devolucion = :fecha, " +
        "estado_devolucion = :estadoDevolucion, observaciones = :observaciones, foto_path = :fotoPath " +
        "WHERE id = :id AND estado = 'RETIRADO'")
    suspend fun devolver(id: Long, fecha: String, estadoDevolucion: String,
                         observaciones: String, fotoPath: String?): Int

    @Query("SELECT * FROM prestamos WHERE docente_id = :docenteId ORDER BY inicio DESC")
    suspend fun porDocente(docenteId: Long): List<PrestamoEntity>

    @Query("SELECT * FROM prestamos WHERE estado IN ('RESERVADO','RETIRADO') ORDER BY inicio")
    suspend fun listarActivos(): List<PrestamoEntity>

    @Query("SELECT * FROM prestamos WHERE equipo_id = :equipoId ORDER BY inicio DESC")
    suspend fun porEquipo(equipoId: Long): List<PrestamoEntity>

    @Query("SELECT * FROM prestamos ORDER BY inicio DESC")
    suspend fun todos(): List<PrestamoEntity>
}
