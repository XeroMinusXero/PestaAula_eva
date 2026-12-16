package cl.duoc.prestaaula.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.prestaaula.model.Feriado
import cl.duoc.prestaaula.repository.FeriadoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class FeriadosUi(
    val anio: Int = LocalDate.now().year,
    val feriados: List<Feriado> = emptyList(),
    val cargando: Boolean = false,
    val error: String? = null
) {
    /** Primer feriado desde hoy (para destacarlo arriba de la lista). */
    val proximo: Feriado? get() = feriados.firstOrNull { !it.fecha.isBefore(LocalDate.now()) }
}

/** Feriados nacionales desde la API externa Nager.Date. */
class FeriadosViewModel(private val repo: FeriadoRepository) : ViewModel() {

    private val _ui = MutableStateFlow(FeriadosUi())
    val ui: StateFlow<FeriadosUi> = _ui.asStateFlow()

    fun cargar(anio: Int = _ui.value.anio) {
        viewModelScope.launch {
            _ui.update { it.copy(anio = anio, cargando = true, error = null) }
            try {
                val lista = repo.feriados(anio)
                _ui.update { it.copy(cargando = false, feriados = lista) }
            } catch (e: Exception) {
                _ui.update { it.copy(cargando = false, feriados = emptyList(), error = e.mensajeAmigable()) }
            }
        }
    }
}
