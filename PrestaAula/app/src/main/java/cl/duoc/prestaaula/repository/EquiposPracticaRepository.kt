package cl.duoc.prestaaula.repository

import cl.duoc.prestaaula.data.remote.EduForalApi
import cl.duoc.prestaaula.data.remote.EquipoPracticaDto

/**
 * Catálogo de práctica del profesor. Las excepciones NO se ocultan aquí:
 * el ViewModel las transforma en estados con resolverConsulta.
 */
class EquiposPracticaRepository(private val api: EduForalApi) {

    suspend fun listar(busqueda: String? = null, disponible: Boolean? = null): List<EquipoPracticaDto> =
        api.listarEquipos(busqueda, disponible).equipos

    suspend fun obtener(id: Int): EquipoPracticaDto = api.obtenerEquipo(id)
}
