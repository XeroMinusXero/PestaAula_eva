package cl.duoc.prestaaula.data.remote

/*
 * DTO = objetos que viajan en JSON entre la app y los servicios.
 * Moshi convierte el JSON en estas clases. Los campos opcionales (?) evitan
 * que un dato ausente cierre la app.
 */

/** Formato de error de los microservicios: {"mensaje": "..."}. */
data class ErrorDto(val mensaje: String? = null)

/** API externa Nager.Date (feriados). */
data class FeriadoDto(
    val date: String? = null,      // "2026-12-25"
    val localName: String? = null, // "Navidad"
    val name: String? = null,      // "Christmas Day"
    val global: Boolean? = null    // true = feriado nacional (false = solo algunas regiones)
)

// ---------- ms-usuarios ----------

data class LoginBody(val correo: String, val clave: String)

data class UsuarioDto(val id: Long, val nombre: String, val correo: String, val rol: String)

/** {"diaSemana":1,"bloque":0}: lunes, primer bloque. */
data class BloqueDto(val diaSemana: Int, val bloque: Int)

data class HorarioDiaBody(val bloques: List<Int>)

// ---------- ms-equipos ----------

data class EquipoDto(
    val id: Long,
    val codigoInterno: String,
    val tipo: String,
    val marca: String,
    val estado: String,
    val ubicacion: String? = null,
    val remotoId: Int? = null
)

data class EquipoBody(val codigoInterno: String, val tipo: String, val marca: String, val ubicacion: String?)

data class CambioEstadoBody(val estado: String)

/**
 * Un equipo del catálogo con el MISMO contrato de la API del profesor (id, nombre,
 * disponible, ubicacion), que ms-equipos publica para todo el inventario del colegio.
 * codigo, tipo y estado son campos extra del inventario.
 */
data class EquipoPracticaDto(
    val id: Long,
    val nombre: String,
    val disponible: Boolean,
    val ubicacion: String? = null,
    val codigo: String? = null,
    val tipo: String? = null,
    /** DISPONIBLE, PRESTADO o EN_MANTENCION. */
    val estado: String? = null
)

/** Igual que la API del profesor: {"equipos": [...]}. */
data class CatalogoDto(val equipos: List<EquipoPracticaDto> = emptyList())

// ---------- ms-prestamos ----------

data class PrestamoDto(
    val id: Long,
    val equipoId: Long,
    val equipoDescripcion: String? = null,
    val equipoTipo: String? = null,
    val docenteId: Long,
    val docenteNombre: String? = null,
    val curso: String? = null,
    val inicio: String,
    val fin: String,
    val estado: String,
    val retiro: String? = null,
    val confirmaRetiro: String? = null,
    val confirmaDevolucion: String? = null,
    val devolucion: String? = null,
    val estadoDevolucion: String? = null,
    val observaciones: String? = null,
    val tieneFoto: Boolean = false
)

/** Fechas ISO: "2026-12-14T08:00:00". */
data class ReservaBody(
    val equipoId: Long,
    val docenteId: Long,
    val curso: String,
    val inicio: String,
    val fin: String
)

data class AccionDocenteBody(val docenteId: Long)

data class DevolucionBody(val estadoDevolucion: String, val observaciones: String, val fotoBase64: String?)

data class FotoDto(val foto: String? = null)

data class CanceladasDto(val canceladas: Int = 0)
