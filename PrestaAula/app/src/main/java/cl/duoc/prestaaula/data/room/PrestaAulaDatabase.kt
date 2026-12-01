package cl.duoc.prestaaula.data.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import cl.duoc.prestaaula.util.ClaveSegura

@Database(
    entities = [UsuarioEntity::class, EquipoEntity::class, PrestamoEntity::class, HorarioEntity::class],
    version = 5,
    exportSchema = false
)
abstract class PrestaAulaDatabase : RoomDatabase() {
    abstract fun usuarios(): UsuarioDao
    abstract fun equipos(): EquipoDao
    abstract fun prestamos(): PrestamoDao
    abstract fun horarios(): HorarioDao

    companion object {
        @Volatile private var instancia: PrestaAulaDatabase? = null

        fun obtener(context: Context): PrestaAulaDatabase = instancia ?: synchronized(this) {
            instancia ?: Room.databaseBuilder(
                context.applicationContext,
                PrestaAulaDatabase::class.java,
                "prestaaula.db" // MISMO archivo: conserva el historial del proyecto anterior.
            ).addMigrations(MIGRACION_1_5, MIGRACION_2_5, MIGRACION_3_5, MIGRACION_4_5)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        sembrarPruebas(db)
                    }
                })
                .build().also { instancia = it }
        }

        /** Migraciones explícitas de las versiones 1 a 4 de SQLiteOpenHelper. */
        private val MIGRACION_1_5 = migracion(1)
        private val MIGRACION_2_5 = migracion(2)
        private val MIGRACION_3_5 = migracion(3)
        private val MIGRACION_4_5 = migracion(4)

        private fun migracion(desde: Int) = object : Migration(desde, 5) {
            override fun migrate(db: SupportSQLiteDatabase) = reconstruirConservandoDatos(db)
        }

        private fun reconstruirConservandoDatos(db: SupportSQLiteDatabase) {
            // Primero renombrar las tablas antiguas: SQLite actualiza las FK de sus dependientes.
            // Esto evita desactivar las claves foráneas dentro de la transacción de Room.
            val existeHorario = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='horarios_docente'")
                .use { it.moveToFirst() }
            db.execSQL("ALTER TABLE usuarios RENAME TO viejos_usuarios")
            db.execSQL("ALTER TABLE equipos RENAME TO viejos_equipos")
            db.execSQL("ALTER TABLE prestamos RENAME TO viejos_prestamos")
            if (existeHorario) db.execSQL("ALTER TABLE horarios_docente RENAME TO viejos_horarios")

            db.execSQL("""CREATE TABLE IF NOT EXISTS `usuarios` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `nombre` TEXT NOT NULL, `correo` TEXT NOT NULL, `clave` TEXT NOT NULL, `rol` TEXT NOT NULL)""")
            db.execSQL("""CREATE TABLE IF NOT EXISTS `equipos` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `codigo_interno` TEXT NOT NULL, `tipo` TEXT NOT NULL, `marca` TEXT NOT NULL, `estado` TEXT NOT NULL)""")
            db.execSQL("""CREATE TABLE IF NOT EXISTS `prestamos` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `equipo_id` INTEGER NOT NULL, `docente_id` INTEGER NOT NULL, `curso` TEXT NOT NULL, `inicio` TEXT NOT NULL, `fin` TEXT NOT NULL, `retiro` TEXT, `devolucion` TEXT, `estado` TEXT NOT NULL, `estado_devolucion` TEXT, `observaciones` TEXT NOT NULL DEFAULT '', `foto_path` TEXT, `docente_confirma_retiro` TEXT, `docente_confirma_devolucion` TEXT, FOREIGN KEY(`equipo_id`) REFERENCES `equipos`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION, FOREIGN KEY(`docente_id`) REFERENCES `usuarios`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION)""")
            db.execSQL("""CREATE TABLE IF NOT EXISTS `horarios_docente` (`docente_id` INTEGER NOT NULL, `dia_semana` INTEGER NOT NULL, `bloque` INTEGER NOT NULL, PRIMARY KEY(`docente_id`, `dia_semana`, `bloque`), FOREIGN KEY(`docente_id`) REFERENCES `usuarios`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION)""")
            db.execSQL("INSERT INTO usuarios SELECT id, nombre, correo, clave, rol FROM viejos_usuarios")
            db.execSQL("INSERT INTO equipos SELECT id, codigo_interno, tipo, marca, estado FROM viejos_equipos")
            val columnas = mutableSetOf<String>()
            db.query("PRAGMA table_info(viejos_prestamos)").use { c ->
                val pos = c.getColumnIndex("name")
                while (c.moveToNext()) columnas.add(c.getString(pos))
            }
            val confirmacionRetiro = if ("docente_confirma_retiro" in columnas) "docente_confirma_retiro" else "NULL"
            val confirmacionDevolucion = if ("docente_confirma_devolucion" in columnas) "docente_confirma_devolucion" else "NULL"
            db.execSQL("""INSERT INTO prestamos SELECT id, equipo_id, docente_id, curso, inicio, fin, retiro, devolucion, estado, estado_devolucion, observaciones, foto_path, $confirmacionRetiro, $confirmacionDevolucion FROM viejos_prestamos""")
            if (existeHorario)
                db.execSQL("INSERT INTO horarios_docente SELECT docente_id, dia_semana, bloque FROM viejos_horarios")

            if (existeHorario) db.execSQL("DROP TABLE viejos_horarios")
            db.execSQL("DROP TABLE viejos_prestamos")
            db.execSQL("DROP TABLE viejos_equipos")
            db.execSQL("DROP TABLE viejos_usuarios")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_usuarios_correo ON usuarios(correo)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_equipos_codigo_interno ON equipos(codigo_interno)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_prestamos_equipo_id ON prestamos(equipo_id)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_prestamos_docente_id ON prestamos(docente_id)")
            // En la versión inicial las claves eran texto plano; no se conservan así.
            val claves = mutableListOf<Pair<Long, String>>()
            db.query("SELECT id, clave FROM usuarios").use { c ->
                while (c.moveToNext()) if (!c.getString(1).startsWith("pbkdf2$"))
                    claves.add(c.getLong(0) to c.getString(1))
            }
            claves.forEach { (id, clave) ->
                db.execSQL(
                    "UPDATE usuarios SET clave = ? WHERE id = ?",
                    arrayOf<Any?>(ClaveSegura.generar(clave), id)
                )            }
        }

        /** Solo para una instalación nueva. Son cuentas demostrativas, no credenciales reales. */
        private fun sembrarPruebas(db: SupportSQLiteDatabase) {
            listOf(
                listOf("Marta Soto", "cra@colegiomp.cl", "ENCARGADO_CRA"),
                listOf("Carlos Rojas", "carlos@colegiomp.cl", "DOCENTE"),
                listOf("Ana Pérez", "ana@colegiomp.cl", "DOCENTE"),
                listOf("Patricia Lagos", "utp@colegiomp.cl", "UTP"),
                listOf("Jorge Vega", "finanzas@colegiomp.cl", "ADMIN_FINANZAS")
            ).forEach { (nombre, correo, rol) ->
                db.execSQL("INSERT INTO usuarios (nombre, correo, clave, rol) VALUES (?, ?, ?, ?)",
                    arrayOf(nombre, correo, ClaveSegura.generar("1234"), rol))
            }
            listOf(
                listOf("PRY-001", "Proyector", "Epson"), listOf("PRY-002", "Proyector", "BenQ"),
                listOf("NTB-001", "Notebook", "Lenovo"), listOf("NTB-002", "Notebook", "HP"),
                listOf("NTB-003", "Notebook", "Dell"), listOf("TAB-001", "Tablet", "Samsung"),
                listOf("TAB-002", "Tablet", "Lenovo"), listOf("HDMI-001", "Cable HDMI", "Genérico"),
                listOf("HDMI-002", "Cable HDMI", "Genérico")
            ).forEach { (codigo, tipo, marca) ->
                db.execSQL("INSERT INTO equipos (codigo_interno, tipo, marca, estado) VALUES (?, ?, ?, 'DISPONIBLE')",
                    arrayOf(codigo, tipo, marca))
            }
        }
    }
}
