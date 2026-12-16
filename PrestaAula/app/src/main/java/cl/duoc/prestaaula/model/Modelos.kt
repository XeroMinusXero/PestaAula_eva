package cl.duoc.prestaaula.model

import java.time.LocalDateTime

enum class Rol(val etiqueta: String) {
    DOCENTE("Docente"),
    ENCARGADO_CRA("Encargado CRA"),
    UTP("Jefe de UTP"),
    ADMIN_FINANZAS("Jefe de Administración y Finanzas")
}

enum class EstadoEquipo(val etiqueta: String) {
    DISPONIBLE("Disponible"),
    PRESTADO("Prestado"),
    EN_MANTENCION("En mantención")
}

enum class EstadoPrestamo(val etiqueta: String) {
    RESERVADO("Reservado"),
    RETIRADO("Retirado"),
    DEVUELTO("Devuelto"),
    CANCELADO("Cancelado")
}

enum class EstadoDevolucion(val etiqueta: String) {
    BUEN_ESTADO("Buen estado"),
    CON_DETALLES("Con detalles"),
    DANADO("Dañado o incompleto")
}

enum class Disponibilidad(val etiqueta: String) {
    LIBRE("Libre"),
    OCUPADO("Ocupado en ese horario"),
    EN_MANTENCION("En mantención")
}

/** Tipos de equipo del CRA. El primero es el valor por defecto del formulario. */
val TIPOS_EQUIPO = listOf(
    "Notebook", "Tablet", "Proyector", "Impresora", "Cable HDMI", "Parlante", "Cámara", "Otro"
)

data class Usuario(
    val id: Long,
    val nombre: String,
    val correo: String,
    val rol: Rol
)

data class Equipo(
    val id: Long = 0L,
    val codigoInterno: String,
    val tipo: String,
    val marca: String,
    val estado: EstadoEquipo = EstadoEquipo.DISPONIBLE,
    /** Sala o lugar donde se guarda (opcional). */
    val ubicacion: String? = null,
    /** Id del equipo en el catálogo del profesor, si se incorporó desde ahí. */
    val remotoId: Int? = null
)

data class Prestamo(
    val id: Long = 0L,
    val equipoId: Long,
    val docenteId: Long,
    val curso: String,
    val inicio: LocalDateTime,
    val fin: LocalDateTime,
    val retiro: LocalDateTime? = null,
    val devolucion: LocalDateTime? = null,
    val estado: EstadoPrestamo = EstadoPrestamo.RESERVADO,
    val estadoDevolucion: EstadoDevolucion? = null,
    val observaciones: String = "",
    /** true si la devolución tiene foto guardada en el servidor. */
    val tieneFoto: Boolean = false,
    val confirmacionRetiroDocente: LocalDateTime? = null,
    val confirmacionDevolucionDocente: LocalDateTime? = null
)

data class PrestamoDetalle(
    val prestamo: Prestamo,
    val equipoDescripcion: String,
    val docenteNombre: String,
    /** Tipo del equipo (para mostrar su ícono). Vacío si no se conoce. */
    val equipoTipo: String = ""
)

data class EquipoDisponibilidad(
    val equipo: Equipo,
    val estado: Disponibilidad,
    val docenteResponsable: String? = null,
    val estadoPrestamo: EstadoPrestamo? = null
)

data class ResumenEquipo(
    val equipo: Equipo,
    val totalPrestamos: Int,
    val incidencias: Int,
    val ultimoResponsable: String?
)
