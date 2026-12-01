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

val TIPOS_EQUIPO = listOf("Notebook", "Tablet", "Proyector", "Cable HDMI", "Otro")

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
    val estado: EstadoEquipo = EstadoEquipo.DISPONIBLE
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
    val fotoPath: String? = null,
    val confirmacionRetiroDocente: LocalDateTime? = null,
    val confirmacionDevolucionDocente: LocalDateTime? = null
)

data class PrestamoDetalle(
    val prestamo: Prestamo,
    val equipoDescripcion: String,
    val docenteNombre: String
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
