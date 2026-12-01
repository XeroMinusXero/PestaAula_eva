package cl.duoc.prestaaula.repository

import cl.duoc.prestaaula.data.remote.ReservaDto
import cl.duoc.prestaaula.data.remote.ReservaRequestDto
import cl.duoc.prestaaula.data.remote.ReservasApi
import cl.duoc.prestaaula.data.remote.llamarServicio
import cl.duoc.prestaaula.model.ReservaRemota
import java.time.LocalDateTime

/** Reservas guardadas en el microservicio ms-reservas. */
class ReservaRemotaRepository(private val api: ReservasApi) {

    private val servicio = "el microservicio de reservas"

    suspend fun listarPorDocente(correo: String): List<ReservaRemota> = llamarServicio(servicio) {
        api.listarPorDocente(correo).map { it.aModelo() }
    }

    suspend fun crear(
        equipoId: Long, correo: String, curso: String, inicio: LocalDateTime, fin: LocalDateTime
    ): ReservaRemota = llamarServicio(servicio) {
        // LocalDateTime.toString() produce el formato ISO que entiende Spring Boot.
        api.crear(ReservaRequestDto(equipoId, correo, curso, inicio.toString(), fin.toString())).aModelo()
    }

    suspend fun cancelar(id: Long): ReservaRemota = llamarServicio(servicio) { api.cancelar(id).aModelo() }
}

internal fun ReservaDto.aModelo() = ReservaRemota(
    id = id ?: 0L,
    equipoId = equipoId ?: 0L,
    docenteCorreo = docenteCorreo.orEmpty(),
    curso = curso.orEmpty(),
    inicio = LocalDateTime.parse(inicio.orEmpty()),
    fin = LocalDateTime.parse(fin.orEmpty()),
    cancelada = estado == "CANCELADO"
)
