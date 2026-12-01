package cl.duoc.prestaaula.data.remote

/*
 * DTO = objetos que viajan en JSON entre la app y los servicios.
 * Moshi convierte el JSON en estas clases. Los campos que llegan del servidor son
 * opcionales (?) para que un dato ausente no cierre la app.
 */

// ---------- ms-equipos ----------

data class EquipoDto(
    val id: Long? = null,
    val codigoInterno: String? = null,
    val tipo: String? = null,
    val marca: String? = null,
    val estado: String? = null
)

/** Cuerpo de POST /api/equipos y PUT /api/equipos/{id}. */
data class EquipoRequestDto(
    val codigoInterno: String,
    val tipo: String,
    val marca: String
)

/** Cuerpo de PATCH /api/equipos/{id}/estado. */
data class CambioEstadoDto(val estado: String)

// ---------- ms-reservas ----------

data class ReservaDto(
    val id: Long? = null,
    val equipoId: Long? = null,
    val docenteCorreo: String? = null,
    val curso: String? = null,
    val inicio: String? = null, // "2026-12-01T08:00:00"
    val fin: String? = null,
    val estado: String? = null
)

/** Cuerpo de POST /api/reservas. */
data class ReservaRequestDto(
    val equipoId: Long,
    val docenteCorreo: String,
    val curso: String,
    val inicio: String,
    val fin: String
)

// ---------- Errores de los microservicios: {"mensaje": "..."} ----------

data class ErrorDto(val mensaje: String? = null)

// ---------- API externa Nager.Date ----------

data class FeriadoDto(
    val date: String? = null,      // "2026-12-25"
    val localName: String? = null, // "Navidad"
    val name: String? = null,      // "Christmas Day"
    val global: Boolean? = null    // true = feriado nacional (false = solo algunas regiones)
)
