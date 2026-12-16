package cl.duoc.prestaaula.repository

import cl.duoc.prestaaula.data.remote.CambioEstadoBody
import cl.duoc.prestaaula.data.remote.EquipoPracticaDto
import cl.duoc.prestaaula.data.remote.EquiposApi
import cl.duoc.prestaaula.data.remote.PrestamosApi
import cl.duoc.prestaaula.data.room.EquipoDao
import cl.duoc.prestaaula.model.Equipo
import cl.duoc.prestaaula.model.EstadoEquipo
import retrofit2.HttpException

/**
 * Inventario del colegio. Fuente oficial: ms-equipos (MySQL). Copia local: Room.
 * Incluye los equipos de la API del profesor, que ms-equipos copia automáticamente.
 */
class EquipoRepository(
    private val api: EquiposApi,
    private val prestamosApi: PrestamosApi,
    private val dao: EquipoDao
) {
    suspend fun listar(): List<Equipo> = leerConCache(
        refrescar = { dao.reemplazarTodos(api.listar().map { it.aEntidad() }) },
        leerLocal = { dao.listar().map { it.aModelo() } }
    )

    suspend fun obtener(id: Long): Equipo? = leerConCache(
        refrescar = {
            try {
                dao.guardar(api.obtener(id).aEntidad())
            } catch (e: HttpException) {
                if (e.code() == 404) dao.borrar(id) else throw e // lo eliminaron desde otro teléfono
            }
        },
        leerLocal = { dao.obtener(id)?.aModelo() }
    )

    suspend fun insertar(equipo: Equipo): Long {
        val creado = enServidor("agregar equipos") { api.crear(equipo.aBody()) }
        dao.guardar(creado.aEntidad())
        return creado.id
    }

    suspend fun actualizar(equipo: Equipo): Equipo {
        val editado = enServidor("editar equipos") { api.actualizar(equipo.id, equipo.aBody()) }
        dao.guardar(editado.aEntidad())
        return editado.aEntidad().aModelo()
    }

    /** Al pasar a mantención se cancelan sus reservas pendientes (en ms-prestamos). */
    suspend fun cambiarEstado(id: Long, estado: EstadoEquipo) {
        require(estado != EstadoEquipo.PRESTADO) { "El estado PRESTADO solo se obtiene con una entrega" }
        val dto = enServidor("cambiar el estado") { api.cambiarEstado(id, CambioEstadoBody(estado.name)) }
        dao.guardar(dto.aEntidad())
        if (estado == EstadoEquipo.EN_MANTENCION) {
            enServidor("cancelar sus reservas") { prestamosApi.cancelarReservasDeEquipo(id) }
        }
    }

    /** Elimina en el servidor (rechaza equipos prestados) y luego cancela sus reservas pendientes. */
    suspend fun eliminar(id: Long) {
        enServidor("eliminar equipos") {
            val respuesta = api.eliminar(id)
            if (!respuesta.isSuccessful) throw HttpException(respuesta)
        }
        dao.borrar(id)
        enServidor("cancelar sus reservas") { prestamosApi.cancelarReservasDeEquipo(id) }
    }

    // ----- Catálogo (contrato de la API del profesor sobre todo el inventario; requiere conexión) -----

    suspend fun catalogo(busqueda: String?, disponible: Boolean?): List<EquipoPracticaDto> =
        api.catalogo(busqueda, disponible).equipos

    suspend fun detalleCatalogo(id: Long): EquipoPracticaDto = api.detalleCatalogo(id)

    /**
     * Búsqueda de "Pedir equipo": usa el buscador del catálogo (contrato de la API del profesor)
     * y devuelve los id que coinciden. Sin conexión lanza la excepción y la pantalla filtra
     * con la copia local.
     */
    suspend fun buscarEnCatalogo(texto: String): Set<Long> =
        api.catalogo(texto, null).equipos.map { it.id }.toSet()
}
