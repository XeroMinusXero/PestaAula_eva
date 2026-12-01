package cl.duoc.prestaaula.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.prestaaula.repository.PrestamoRepository
import cl.duoc.prestaaula.model.EstadoEquipo
import cl.duoc.prestaaula.model.ResumenEquipo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class OrdenReporte(val etiqueta: String) {
    MAS_USADOS("Más usados"),
    MAS_INCIDENCIAS("Más incidencias")
}

data class ReportesUi(
    val resumen: List<ResumenEquipo> = emptyList(),
    val orden: OrdenReporte = OrdenReporte.MAS_USADOS,
    val cargando: Boolean = false,
    val error: String? = null
) {
    val ordenado: List<ResumenEquipo>
        get() = when (orden) {
            OrdenReporte.MAS_USADOS -> resumen.sortedByDescending { it.totalPrestamos }
            OrdenReporte.MAS_INCIDENCIAS -> resumen.sortedByDescending { it.incidencias }
        }
    val totalPrestamos: Int get() = resumen.sumOf { it.totalPrestamos }
    val totalIncidencias: Int get() = resumen.sumOf { it.incidencias }
    val enMantencion: Int get() = resumen.count { it.equipo.estado == EstadoEquipo.EN_MANTENCION }
}

class ReportesViewModel(private val repo: PrestamoRepository) : ViewModel() {

    private val _ui = MutableStateFlow(ReportesUi())
    val ui: StateFlow<ReportesUi> = _ui.asStateFlow()

    fun cargar() {
        viewModelScope.launch {
            _ui.update { it.copy(cargando = true, error = null) }
            try {
                val lista = repo.resumenPorEquipo()
                _ui.update { it.copy(resumen = lista, cargando = false) }
            } catch (e: Exception) {
                _ui.update { it.copy(cargando = false, error = e.mensajeAmigable()) }
            }
        }
    }

    fun ordenar(orden: OrdenReporte) = _ui.update { it.copy(orden = orden) }
}
