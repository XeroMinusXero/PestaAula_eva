package cl.duoc.prestaaula.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.prestaaula.data.remote.EquipoPracticaDto
import cl.duoc.prestaaula.data.remote.EstadoRemoto
import cl.duoc.prestaaula.data.remote.resolverConsulta
import cl.duoc.prestaaula.repository.EquipoRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Catálogo del colegio con la búsqueda de la API del profesor (texto + "solo disponibles")
 * y detalle por id. ms-equipos ya trae los equipos de la API del profesor al inventario,
 * así que aquí hay una sola lista.
 */
class EquiposPracticaViewModel(private val repositorio: EquipoRepository) : ViewModel() {

    private var cargaLista: Job? = null
    private var cargaDetalle: Job? = null

    private val _lista = MutableStateFlow<EstadoRemoto<List<EquipoPracticaDto>>>(EstadoRemoto.Inicio)
    val lista: StateFlow<EstadoRemoto<List<EquipoPracticaDto>>> = _lista.asStateFlow()

    private val _detalle = MutableStateFlow<EstadoRemoto<EquipoPracticaDto>>(EstadoRemoto.Inicio)
    val detalle: StateFlow<EstadoRemoto<EquipoPracticaDto>> = _detalle.asStateFlow()

    /** Carga inicial: la misma consulta que Buscar, sin filtros. */
    fun cargarLista() = buscar("", soloDisponibles = false)

    fun buscar(texto: String, soloDisponibles: Boolean) {
        val consulta = texto.trim()
        cargaLista?.cancel() // si el usuario busca otra vez, se descarta la búsqueda anterior
        if (consulta.length > 80) {
            _lista.value = EstadoRemoto.Error("Escribe hasta 80 caracteres.")
            return
        }
        cargaLista = viewModelScope.launch {
            _lista.value = EstadoRemoto.Cargando
            _lista.value = resolverConsulta {
                repositorio.catalogo(consulta.ifBlank { null }, if (soloDisponibles) true else null)
            }
        }
    }

    /** El detalle consulta al servidor con el id de la tarjeta (no busca en la lista ya cargada). */
    fun abrirDetalle(id: Long) {
        cargaDetalle?.cancel()
        cargaDetalle = viewModelScope.launch {
            _detalle.value = EstadoRemoto.Cargando
            _detalle.value = resolverConsulta { repositorio.detalleCatalogo(id) }
        }
    }
}
