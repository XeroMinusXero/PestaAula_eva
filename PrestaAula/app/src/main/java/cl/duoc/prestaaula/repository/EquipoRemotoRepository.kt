package cl.duoc.prestaaula.repository

import cl.duoc.prestaaula.data.remote.CambioEstadoDto
import cl.duoc.prestaaula.data.remote.EquipoDto
import cl.duoc.prestaaula.data.remote.EquipoRequestDto
import cl.duoc.prestaaula.data.remote.EquiposApi
import cl.duoc.prestaaula.data.remote.llamarServicio
import cl.duoc.prestaaula.model.Equipo
import cl.duoc.prestaaula.model.EstadoEquipo

/**
 * Inventario guardado en el microservicio ms-equipos (persistencia remota).
 * El ViewModel no sabe nada de HTTP: solo llama a estas funciones.
 */
class EquipoRemotoRepository(private val api: EquiposApi) {

    private val servicio = "el microservicio de equipos"

    suspend fun listar(): List<Equipo> = llamarServicio(servicio) { api.listar().map { it.aModelo() } }

    suspend fun crear(codigo: String, tipo: String, marca: String): Equipo = llamarServicio(servicio) {
        api.crear(EquipoRequestDto(codigo, tipo, marca)).aModelo()
    }

    suspend fun actualizar(id: Long, codigo: String, tipo: String, marca: String): Equipo =
        llamarServicio(servicio) { api.actualizar(id, EquipoRequestDto(codigo, tipo, marca)).aModelo() }

    suspend fun cambiarEstado(id: Long, estado: EstadoEquipo): Equipo = llamarServicio(servicio) {
        api.cambiarEstado(id, CambioEstadoDto(estado.name)).aModelo()
    }

    suspend fun eliminar(id: Long) = llamarServicio(servicio) {
        val respuesta = api.eliminar(id)
        if (!respuesta.isSuccessful) throw retrofit2.HttpException(respuesta)
    }
}

internal fun EquipoDto.aModelo() = Equipo(
    id = id ?: 0L,
    codigoInterno = codigoInterno.orEmpty(),
    tipo = tipo.orEmpty(),
    marca = marca.orEmpty(),
    estado = runCatching { EstadoEquipo.valueOf(estado.orEmpty()) }.getOrDefault(EstadoEquipo.DISPONIBLE)
)
