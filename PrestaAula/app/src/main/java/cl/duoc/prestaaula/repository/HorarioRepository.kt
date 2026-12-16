package cl.duoc.prestaaula.repository

import cl.duoc.prestaaula.data.remote.BloqueDto
import cl.duoc.prestaaula.data.remote.HorarioDiaBody
import cl.duoc.prestaaula.data.remote.UsuariosApi
import cl.duoc.prestaaula.data.room.HorarioDao
import cl.duoc.prestaaula.data.room.HorarioEntity
import cl.duoc.prestaaula.model.BloquesHorarios

/** Horario del docente: se guarda en ms-usuarios y se copia en Room. */
class HorarioRepository(
    private val api: UsuariosApi,
    private val dao: HorarioDao
) {
    suspend fun listar(docenteId: Long): Map<Int, Set<Int>> = leerConCache(
        refrescar = { dao.reemplazar(docenteId, api.horario(docenteId).aEntidades(docenteId)) },
        leerLocal = {
            dao.listar(docenteId).groupBy({ it.diaSemana }, { it.bloque }).mapValues { it.value.toSet() }
        }
    )

    suspend fun guardarDia(docenteId: Long, dia: Int, bloques: Set<Int>) {
        require(dia in 1..7) { "Día inválido" }
        require(bloques.all { it in BloquesHorarios.todos.indices }) { "Bloque inválido" }
        val actualizado = enServidor("guardar tu horario") {
            api.guardarDia(docenteId, dia, HorarioDiaBody(bloques.sorted()))
        }
        dao.reemplazar(docenteId, actualizado.aEntidades(docenteId))
    }

    private fun List<BloqueDto>.aEntidades(docenteId: Long) =
        map { HorarioEntity(docenteId, it.diaSemana, it.bloque) }
}
