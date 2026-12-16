package cl.duoc.prestaaula.data.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Base local del teléfono (copia de los microservicios).
 * Versión 7: Room deja de ser la base principal y pasa a ser caché. Como todo su
 * contenido se puede volver a descargar del servidor, al actualizar desde una versión
 * anterior se recrea vacía (fallbackToDestructiveMigration) en vez de migrar datos.
 */
@Database(
    entities = [
        UsuarioEntity::class, SesionEntity::class, EquipoEntity::class,
        PrestamoEntity::class, HorarioEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class PrestaAulaDatabase : RoomDatabase() {
    abstract fun usuarios(): UsuarioDao
    abstract fun sesion(): SesionDao
    abstract fun equipos(): EquipoDao
    abstract fun prestamos(): PrestamoDao
    abstract fun horarios(): HorarioDao

    companion object {
        @Volatile private var instancia: PrestaAulaDatabase? = null

        fun obtener(context: Context): PrestaAulaDatabase = instancia ?: synchronized(this) {
            instancia ?: Room.databaseBuilder(
                context.applicationContext,
                PrestaAulaDatabase::class.java,
                "prestaaula.db"
            ).fallbackToDestructiveMigration(dropAllTables = true)
                .build().also { instancia = it }
        }
    }
}
