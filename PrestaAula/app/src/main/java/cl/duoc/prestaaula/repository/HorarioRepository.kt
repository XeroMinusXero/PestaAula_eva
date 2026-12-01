package cl.duoc.prestaaula.repository

import androidx.room.withTransaction
import cl.duoc.prestaaula.data.room.HorarioEntity
import cl.duoc.prestaaula.data.room.PrestaAulaDatabase
import cl.duoc.prestaaula.model.BloquesHorarios

class HorarioRepository(private val db: PrestaAulaDatabase) {
    suspend fun listar(docenteId: Long): Map<Int, Set<Int>> =
        db.horarios().listar(docenteId).groupBy({ it.diaSemana }, { it.bloque })
            .mapValues { it.value.toSet() }

    suspend fun guardarDia(docenteId: Long, dia: Int, bloques: Set<Int>) {
        require(dia in 1..7) { "Día inválido" }
        require(bloques.all { it in BloquesHorarios.todos.indices }) { "Bloque inválido" }
        db.withTransaction {
            require(db.usuarios().porId(docenteId)?.rol == "DOCENTE") {
                "Solo los docentes pueden definir su horario"
            }
            db.horarios().borrarDia(docenteId, dia)
            db.horarios().insertar(bloques.map { HorarioEntity(docenteId, dia, it) })
        }
    }
}
