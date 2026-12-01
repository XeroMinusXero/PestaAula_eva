package cl.duoc.prestaaula.repository

import androidx.room.withTransaction
import cl.duoc.prestaaula.data.room.EquipoEntity
import cl.duoc.prestaaula.data.room.PrestaAulaDatabase
import cl.duoc.prestaaula.model.Equipo
import cl.duoc.prestaaula.model.EstadoEquipo

class EquipoRepository(private val db: PrestaAulaDatabase) {
    suspend fun listar(): List<Equipo> = db.equipos().listar().map { it.aModelo() }

    suspend fun obtener(id: Long): Equipo? = db.equipos().obtener(id)?.aModelo()

    suspend fun insertar(equipo: Equipo): Long = db.withTransaction {
        require(db.equipos().porCodigo(equipo.codigoInterno) == null) {
            "Ya existe un equipo con el código ${equipo.codigoInterno}"
        }
        db.equipos().insertar(EquipoEntity(equipo.id, equipo.codigoInterno,
            equipo.tipo, equipo.marca, equipo.estado.name))
    }

    suspend fun cambiarEstado(id: Long, estado: EstadoEquipo) = db.withTransaction {
        require(estado != EstadoEquipo.PRESTADO) { "El estado PRESTADO solo se obtiene con una entrega" }
        val actual = db.equipos().obtener(id) ?: throw IllegalArgumentException("Equipo inexistente")
        check(actual.estado != EstadoEquipo.PRESTADO.name) { "No puedes modificar un equipo prestado" }
        if (estado == EstadoEquipo.EN_MANTENCION) db.prestamos().cancelarReservasEquipo(id)
        db.equipos().actualizarEstado(id, estado.name)
        Unit
    }
}

internal fun EquipoEntity.aModelo() = Equipo(id, codigoInterno, tipo, marca, EstadoEquipo.valueOf(estado))
