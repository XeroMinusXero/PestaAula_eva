package cl.duoc.prestaaula.data.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "usuarios", indices = [Index(value = ["correo"], unique = true)])
data class UsuarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val correo: String,
    val clave: String,
    val rol: String
)

@Entity(tableName = "equipos", indices = [Index(value = ["codigo_interno"], unique = true)])
data class EquipoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "codigo_interno") val codigoInterno: String,
    val tipo: String,
    val marca: String,
    val estado: String
)

@Entity(
    tableName = "prestamos",
    foreignKeys = [
        ForeignKey(entity = EquipoEntity::class, parentColumns = ["id"], childColumns = ["equipo_id"]),
        ForeignKey(entity = UsuarioEntity::class, parentColumns = ["id"], childColumns = ["docente_id"])
    ],
    indices = [Index("equipo_id"), Index("docente_id")]
)
data class PrestamoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "equipo_id") val equipoId: Long,
    @ColumnInfo(name = "docente_id") val docenteId: Long,
    val curso: String,
    val inicio: String,
    val fin: String,
    val retiro: String? = null,
    val devolucion: String? = null,
    val estado: String,
    @ColumnInfo(name = "estado_devolucion") val estadoDevolucion: String? = null,
    @ColumnInfo(defaultValue = "''") val observaciones: String = "",
    @ColumnInfo(name = "foto_path") val fotoPath: String? = null,
    @ColumnInfo(name = "docente_confirma_retiro") val confirmaRetiro: String? = null,
    @ColumnInfo(name = "docente_confirma_devolucion") val confirmaDevolucion: String? = null
)

@Entity(
    tableName = "horarios_docente",
    primaryKeys = ["docente_id", "dia_semana", "bloque"],
    foreignKeys = [ForeignKey(entity = UsuarioEntity::class,
        parentColumns = ["id"], childColumns = ["docente_id"]) ]
)
data class HorarioEntity(
    @ColumnInfo(name = "docente_id") val docenteId: Long,
    @ColumnInfo(name = "dia_semana") val diaSemana: Int,
    val bloque: Int
)
