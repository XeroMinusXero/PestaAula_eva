package cl.duoc.prestaaula.repository

import androidx.room.withTransaction
import cl.duoc.prestaaula.data.room.PrestamoEntity
import cl.duoc.prestaaula.data.room.PrestaAulaDatabase
import cl.duoc.prestaaula.model.BloquesHorarios
import cl.duoc.prestaaula.model.ChoqueDeHorarioException
import cl.duoc.prestaaula.model.EquipoNoDisponibleException
import cl.duoc.prestaaula.model.EstadoDevolucion
import cl.duoc.prestaaula.model.EstadoEquipo
import cl.duoc.prestaaula.model.EstadoPrestamo
import cl.duoc.prestaaula.model.Prestamo
import cl.duoc.prestaaula.model.PrestamoDetalle
import cl.duoc.prestaaula.model.ReglasReserva
import cl.duoc.prestaaula.model.ResumenEquipo
import cl.duoc.prestaaula.model.aBd
import cl.duoc.prestaaula.model.desdeBd
import java.time.LocalDateTime

/** Toda la lógica de datos pasa por DAO Room; no se accede directamente a SQLiteOpenHelper. */
class PrestamoRepository(private val db: PrestaAulaDatabase) {
    private val dao get() = db.prestamos()

    suspend fun crearReserva(
        equipoId: Long,
        docenteId: Long,
        curso: String,
        inicio: LocalDateTime,
        fin: LocalDateTime
    ): Long {
        require(curso.isNotBlank()) { "Debes indicar el curso" }
        require(inicio.isBefore(fin)) { "El horario es inválido" }
        require(inicio.isAfter(LocalDateTime.now())) { "La reserva debe empezar en el futuro" }
        require(inicio.toLocalDate() == fin.toLocalDate()) { "La reserva debe estar en un mismo día" }
        return db.withTransaction {
            require(db.usuarios().porId(docenteId)?.rol == "DOCENTE") { "Solo los docentes pueden reservar" }
            val indiceDesde = BloquesHorarios.todos.indexOfFirst { it.inicio == inicio.toLocalTime() }
            val indiceHasta = BloquesHorarios.todos.indexOfFirst { it.fin == fin.toLocalTime() }
            require(indiceDesde >= 0 && indiceHasta >= indiceDesde) { "Usa bloques escolares válidos" }
            val bloquesAsignados = db.horarios().listar(docenteId)
                .filter { it.diaSemana == inicio.dayOfWeek.value }.map { it.bloque }.toSet()
            require((indiceDesde..indiceHasta).all { it in bloquesAsignados }) {
                "Ese horario no figura en tu disponibilidad docente. Configúralo en Mi horario"
            }
            val equipo = db.equipos().obtener(equipoId)
                ?: throw IllegalArgumentException("El equipo no existe")
            if (equipo.estado != EstadoEquipo.DISPONIBLE.name) {
                throw EquipoNoDisponibleException("El equipo está prestado o en mantención")
            }
            val activos = dao.vigentesEquipo(equipoId).map { it.aModelo() }
            if (ReglasReserva.hayChoque(inicio, fin, activos) ||
                activos.any { it.estado == EstadoPrestamo.RETIRADO && it.devolucion == null }
            ) {
                throw ChoqueDeHorarioException("El equipo ya está reservado o permanece prestado")
            }
            dao.insertar(PrestamoEntity(equipoId = equipoId, docenteId = docenteId,
                curso = curso.trim(), inicio = inicio.aBd(), fin = fin.aBd(),
                estado = EstadoPrestamo.RESERVADO.name))
        }
    }

    suspend fun activosEnRango(inicio: LocalDateTime, fin: LocalDateTime): List<Prestamo> =
        dao.activosEnRango(inicio.aBd(), fin.aBd()).map { it.aModelo() }

    // También obtiene el nombre del docente usando las consultas Room existentes.
    suspend fun activosConDocenteEnRango(inicio: LocalDateTime, fin: LocalDateTime): List<PrestamoDetalle> =
        dao.activosEnRango(inicio.aBd(), fin.aBd()).map { it.aDetalle() }

    suspend fun cancelar(prestamoId: Long, docenteId: Long) {
        if (dao.cancelar(prestamoId, docenteId) == 0)
            throw IllegalStateException("Solo se pueden cancelar reservas vigentes")
    }

    suspend fun registrarRetiro(prestamoId: Long) = db.withTransaction {
        val prestamo = dao.obtener(prestamoId) ?: throw IllegalArgumentException("El préstamo no existe")
        check(prestamo.estado == EstadoPrestamo.RESERVADO.name) {
            "Solo se puede entregar una reserva vigente"
        }
        val ahora = LocalDateTime.now()
        /*if (ahora.isBefore(prestamo.inicio.desdeBd()) || !ahora.isBefore(prestamo.fin.desdeBd())) {
            throw IllegalStateException("La entrega debe realizarse dentro del horario reservado")
        }*/
        val equipo = db.equipos().obtener(prestamo.equipoId)
            ?: throw IllegalArgumentException("El equipo no existe")
        if (equipo.estado != EstadoEquipo.DISPONIBLE.name)
            throw EquipoNoDisponibleException("El equipo ya está prestado o en mantención")
        check(dao.entregar(prestamoId, ahora.aBd()) == 1) { "Ya no es posible entregar esa reserva" }
        db.equipos().actualizarEstado(prestamo.equipoId, EstadoEquipo.PRESTADO.name)
        Unit
    }

    suspend fun confirmarRetiroDocente(prestamoId: Long, docenteId: Long) {
        if (dao.confirmarRetiro(prestamoId, docenteId, LocalDateTime.now().aBd()) == 0)
            throw IllegalStateException("Solo puedes confirmar un retiro propio y pendiente")
    }

    suspend fun confirmarDevolucionDocente(prestamoId: Long, docenteId: Long) {
        if (dao.confirmarDevolucion(prestamoId, docenteId, LocalDateTime.now().aBd()) == 0)
            throw IllegalStateException("Primero debes confirmar el retiro del equipo")
    }

    suspend fun registrarDevolucion(
        prestamoId: Long,
        estadoDevolucion: EstadoDevolucion,
        observaciones: String,
        fotoPath: String?
    ) = db.withTransaction {
        val prestamo = dao.obtener(prestamoId) ?: throw IllegalArgumentException("El préstamo no existe")
        check(prestamo.estado == EstadoPrestamo.RETIRADO.name) {
            "Solo se puede recibir un equipo que fue entregado"
        }
        check(prestamo.confirmaDevolucion != null) {
            "El docente debe confirmar la devolución antes de recibirla"
        }
        if (estadoDevolucion != EstadoDevolucion.BUEN_ESTADO && observaciones.trim().length < 5)
            throw IllegalArgumentException("Describe la incidencia (mínimo 5 caracteres)")
        check(dao.devolver(prestamoId, LocalDateTime.now().aBd(), estadoDevolucion.name,
            observaciones, fotoPath) == 1) { "Ya se registró esa devolución" }
        val nuevoEstado = if (estadoDevolucion == EstadoDevolucion.BUEN_ESTADO)
            EstadoEquipo.DISPONIBLE else EstadoEquipo.EN_MANTENCION
        if (nuevoEstado == EstadoEquipo.EN_MANTENCION)
            dao.cancelarReservasEquipo(prestamo.equipoId)
        db.equipos().actualizarEstado(prestamo.equipoId, nuevoEstado.name)
        Unit
    }

    suspend fun listarPorDocente(docenteId: Long): List<PrestamoDetalle> =
        dao.porDocente(docenteId).map { it.aDetalle() }

    suspend fun listarActivos(): List<PrestamoDetalle> =
        dao.listarActivos().map { it.aDetalle() }

    suspend fun historialDeEquipo(equipoId: Long): List<PrestamoDetalle> =
        dao.porEquipo(equipoId).map { it.aDetalle() }

    suspend fun obtenerDetalle(prestamoId: Long): PrestamoDetalle? =
        dao.obtener(prestamoId)?.aDetalle()

    /** Reportes de uso e incidencias; suma registros de Room sin SQL crudo. */
    suspend fun resumenPorEquipo(): List<ResumenEquipo> {
        val prestamos = dao.todos().groupBy { it.equipoId }
        return db.equipos().listar().map { e ->
            val movimientos = prestamos[e.id].orEmpty()
                .filter { it.estado == EstadoPrestamo.RETIRADO.name || it.estado == EstadoPrestamo.DEVUELTO.name }
            val ultimo = movimientos.filter { it.retiro != null }.maxByOrNull { it.retiro!! }
            ResumenEquipo(
                equipo = e.aModelo(),
                totalPrestamos = movimientos.size,
                incidencias = movimientos.count { it.estadoDevolucion == "CON_DETALLES" || it.estadoDevolucion == "DANADO" },
                ultimoResponsable = ultimo?.let { db.usuarios().porId(it.docenteId)?.nombre }
            )
        }.sortedByDescending { it.totalPrestamos }
    }

    private suspend fun PrestamoEntity.aDetalle(): PrestamoDetalle {
        val equipo = db.equipos().obtener(equipoId)
        val docente = db.usuarios().porId(docenteId)
        return PrestamoDetalle(
            prestamo = aModelo(),
            equipoDescripcion = if (equipo == null) "Equipo $equipoId"
                else "${equipo.tipo} ${equipo.marca} · ${equipo.codigoInterno}",
            docenteNombre = docente?.nombre ?: "Docente $docenteId"
        )
    }
}

internal fun PrestamoEntity.aModelo() = Prestamo(
    id = id, equipoId = equipoId, docenteId = docenteId, curso = curso,
    inicio = inicio.desdeBd(), fin = fin.desdeBd(),
    retiro = retiro?.desdeBd(), devolucion = devolucion?.desdeBd(),
    estado = EstadoPrestamo.valueOf(estado),
    estadoDevolucion = estadoDevolucion?.let { EstadoDevolucion.valueOf(it) },
    observaciones = observaciones, fotoPath = fotoPath,
    confirmacionRetiroDocente = confirmaRetiro?.desdeBd(),
    confirmacionDevolucionDocente = confirmaDevolucion?.desdeBd()
)
