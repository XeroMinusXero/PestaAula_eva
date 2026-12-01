package cl.duoc.prestaaula.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.prestaaula.data.remote.EquipoPracticaDto
import cl.duoc.prestaaula.data.remote.EstadoRemoto
import cl.duoc.prestaaula.data.remote.resolverConsulta
import cl.duoc.prestaaula.repository.EquiposPracticaRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Lista, búsqueda y detalle del catálogo de práctica (API EduForal del profesor). */
class EquiposPracticaViewModel(private val repositorio: EquiposPracticaRepository) : ViewModel() {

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
                repositorio.listar(consulta.ifBlank { null }, if (soloDisponibles) true else null)
            }
        }
    }

    /** El detalle consulta al servidor con el id de la tarjeta (no busca en la lista ya cargada). */
    fun abrirDetalle(id: Int) {
        cargaDetalle?.cancel()
        cargaDetalle = viewModelScope.launch {
            _detalle.value = EstadoRemoto.Cargando
            _detalle.value = resolverConsulta { repositorio.obtener(id) }
        }
    }
}
