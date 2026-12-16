package cl.duoc.prestaaula.data.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * Room es la COPIA LOCAL del teléfono (caché), igual que Facebook guarda el último
 * feed: la app abre al instante con lo último descargado y se puede leer sin conexión.
 * Los datos "oficiales" viven en MySQL (XAMPP) y se modifican solo con los microservicios.
 * Por eso los id NO son autogenerados: son los mismos id que entrega el servidor.
 */

/** Usuario que inició sesión en este teléfono (sin clave: la clave solo vive en ms-usuarios). */
@Entity(tableName = "usuarios")
data class UsuarioEntity(
    @PrimaryKey val id: Long,
    val nombre: String,
    val correo: String,
    val rol: String
)

/**
 * Sesión abierta y última pantalla visitada (una sola fila, id = 1).
 * Si Android cierra la app o el usuario la vuelve a abrir, se restaura sin pedir login.
 */
@Entity(tableName = "sesion")
data class SesionEntity(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "usuario_id") val usuarioId: Long,
    val nombre: String,
    val correo: String,
    val rol: String,
    @ColumnInfo(name = "ultima_ruta") val ultimaRuta: String? = null
)

@Entity(tableName = "equipos", indices = [Index(value = ["codigo_interno"])])
data class EquipoEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "codigo_interno") val codigoInterno: String,
    val tipo: String,
    val marca: String,
    val estado: String,
    val ubicacion: String? = null,
    @ColumnInfo(name = "remoto_id") val remotoId: Int? = null
)

/** Copia de un préstamo de ms-prestamos, con el nombre del docente y el equipo ya resueltos. */
@Entity(tableName = "prestamos", indices = [Index("equipo_id"), Index("docente_id")])
data class PrestamoEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "equipo_id") val equipoId: Long,
    @ColumnInfo(name = "equipo_descripcion") val equipoDescripcion: String,
    @ColumnInfo(name = "equipo_tipo") val equipoTipo: String = "",
    @ColumnInfo(name = "docente_id") val docenteId: Long,
    @ColumnInfo(name = "docente_nombre") val docenteNombre: String,
    val curso: String,
    val inicio: String,
    val fin: String,
    val retiro: String? = null,
    val devolucion: String? = null,
    val estado: String,
    @ColumnInfo(name = "estado_devolucion") val estadoDevolucion: String? = null,
    @ColumnInfo(defaultValue = "''") val observaciones: String = "",
    @ColumnInfo(name = "tiene_foto") val tieneFoto: Boolean = false,
    @ColumnInfo(name = "docente_confirma_retiro") val confirmaRetiro: String? = null,
    @ColumnInfo(name = "docente_confirma_devolucion") val confirmaDevolucion: String? = null
)

@Entity(tableName = "horarios_docente", primaryKeys = ["docente_id", "dia_semana", "bloque"])
data class HorarioEntity(
    @ColumnInfo(name = "docente_id") val docenteId: Long,
    @ColumnInfo(name = "dia_semana") val diaSemana: Int,
    val bloque: Int
)
