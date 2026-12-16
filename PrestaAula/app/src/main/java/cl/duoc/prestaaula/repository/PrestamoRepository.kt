package cl.duoc.prestaaula.repository

import cl.duoc.prestaaula.data.remote.AccionDocenteBody
import cl.duoc.prestaaula.data.remote.DevolucionBody
import cl.duoc.prestaaula.data.remote.PrestamoDto
import cl.duoc.prestaaula.data.remote.PrestamosApi
import cl.duoc.prestaaula.data.remote.ReservaBody
import cl.duoc.prestaaula.data.room.PrestamoDao
import cl.duoc.prestaaula.model.EstadoDevolucion
import cl.duoc.prestaaula.model.EstadoPrestamo
import cl.duoc.prestaaula.model.Prestamo
import cl.duoc.prestaaula.model.PrestamoDetalle
import cl.duoc.prestaaula.model.ResumenEquipo
import cl.duoc.prestaaula.model.aBd
import cl.duoc.prestaaula.model.aServidor
import cl.duoc.prestaaula.util.FotoStorage
import java.time.LocalDateTime
import java.util.Base64

/**
 * Préstamos. Las reglas (horario docente, choques, feriados, estados) las valida
 * ms-prestamos; aquí solo hay validaciones de formulario para no enviar datos vacíos.
 * Cada lectura descarga del servidor y actualiza la copia local en Room.
 */
class PrestamoRepository(
    private val api: PrestamosApi,
    private val dao: PrestamoDao,
    private val equipos: EquipoRepository,
    /** Convierte la foto tomada en Base64 (en las pruebas se reemplaza por una función simple). */
    private val codificarFoto: (String) -> String? = FotoStorage::aBase64
) {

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
        val dto = enServidor("reservar") {
            api.reservar(ReservaBody(equipoId, docenteId, curso.trim(), inicio.aServidor(), fin.aServidor()))
        }
        guardar(dto)
        return dto.id
    }

    suspend fun activosEnRango(inicio: LocalDateTime, fin: LocalDateTime): List<Prestamo> =
        activosConDocenteEnRango(inicio, fin).map { it.prestamo }

    suspend fun activosConDocenteEnRango(inicio: LocalDateTime, fin: LocalDateTime): List<PrestamoDetalle> =
        leerConCache(
            refrescar = { dao.reemplazarActivos(api.listar(activos = true).map { it.aEntidad() }) },
            leerLocal = { dao.activosEnRango(inicio.aBd(), fin.aBd()).map { it.aDetalle() } }
        )

    suspend fun cancelar(prestamoId: Long, docenteId: Long) =
        guardar(enServidor("cancelar la reserva") { api.cancelar(prestamoId, AccionDocenteBody(docenteId)) })

    suspend fun registrarRetiro(prestamoId: Long) =
        guardar(enServidor("registrar la entrega") { api.entregar(prestamoId) })

    suspend fun confirmarRetiroDocente(prestamoId: Long, docenteId: Long) =
        guardar(enServidor("confirmar el retiro") { api.confirmarRetiro(prestamoId, AccionDocenteBody(docenteId)) })

    suspend fun confirmarDevolucionDocente(prestamoId: Long, docenteId: Long) =
        guardar(enServidor("confirmar la devolución") {
            api.confirmarDevolucion(prestamoId, AccionDocenteBody(docenteId))
        })

    suspend fun registrarDevolucion(
        prestamoId: Long,
        estadoDevolucion: EstadoDevolucion,
        observaciones: String,
        fotoPath: String?
    ) {
        if (estadoDevolucion != EstadoDevolucion.BUEN_ESTADO && observaciones.trim().length < 5)
            throw IllegalArgumentException("Describe la incidencia (mínimo 5 caracteres)")
        val foto = fotoPath?.let(codificarFoto)
        guardar(enServidor("registrar la devolución") {
            api.devolver(prestamoId, DevolucionBody(estadoDevolucion.name, observaciones.trim(), foto))
        })
    }

    suspend fun listarPorDocente(docenteId: Long): List<PrestamoDetalle> = leerConCache(
        refrescar = { dao.reemplazarDeDocente(docenteId, api.listar(docenteId = docenteId).map { it.aEntidad() }) },
        leerLocal = { dao.porDocente(docenteId).map { it.aDetalle() } }
    )

    suspend fun listarActivos(): List<PrestamoDetalle> = leerConCache(
        refrescar = { dao.reemplazarActivos(api.listar(activos = true).map { it.aEntidad() }) },
        leerLocal = { dao.listarActivos().map { it.aDetalle() } }
    )

    suspend fun historialDeEquipo(equipoId: Long): List<PrestamoDetalle> = leerConCache(
        refrescar = { dao.reemplazarDeEquipo(equipoId, api.listar(equipoId = equipoId).map { it.aEntidad() }) },
        leerLocal = { dao.porEquipo(equipoId).map { it.aDetalle() } }
    )

    suspend fun obtenerDetalle(prestamoId: Long): PrestamoDetalle? = leerConCache(
        refrescar = { guardar(api.obtener(prestamoId)) },
        leerLocal = { dao.obtener(prestamoId)?.aDetalle() }
    )

    /** Foto de la devolución (requiere conexión: las fotos no se copian al teléfono). */
    suspend fun foto(prestamoId: Long): ByteArray? {
        val base64 = enServidor("ver la foto") { api.foto(prestamoId).foto } ?: return null
        return runCatching { Base64.getDecoder().decode(base64) }.getOrNull()
    }

    /** Reportes de uso e incidencias, calculados con la copia local recién actualizada. */
    suspend fun resumenPorEquipo(): List<ResumenEquipo> {
        val inventario = equipos.listar()
        val prestamos = leerConCache(
            refrescar = { dao.reemplazarTodos(api.listar().map { it.aEntidad() }) },
            leerLocal = { dao.todos().map { it.aDetalle() } }
        ).groupBy { it.prestamo.equipoId }
        return inventario.map { e ->
            val movimientos = prestamos[e.id].orEmpty().filter {
                it.prestamo.estado == EstadoPrestamo.RETIRADO || it.prestamo.estado == EstadoPrestamo.DEVUELTO
            }
            val ultimo = movimientos.filter { it.prestamo.retiro != null }.maxByOrNull { it.prestamo.retiro!! }
            ResumenEquipo(
                equipo = e,
                totalPrestamos = movimientos.size,
                incidencias = movimientos.count {
                    it.prestamo.estadoDevolucion == EstadoDevolucion.CON_DETALLES ||
                        it.prestamo.estadoDevolucion == EstadoDevolucion.DANADO
                },
                ultimoResponsable = ultimo?.docenteNombre
            )
        }.sortedByDescending { it.totalPrestamos }
    }

    private suspend fun guardar(dto: PrestamoDto) = dao.guardar(dto.aEntidad())
}
