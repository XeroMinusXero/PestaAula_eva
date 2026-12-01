package cl.duoc.prestaaula.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.prestaaula.repository.HorarioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HorarioUi(
    val dia: Int = 1,
    val horarios: Map<Int, Set<Int>> = emptyMap(),
    val cargando: Boolean = false,
    val guardando: Boolean = false,
    val mensaje: String? = null,
    val error: String? = null
) {
    val seleccion: Set<Int> get() = horarios[dia].orEmpty()
}

class HorarioViewModel(private val repo: HorarioRepository) : ViewModel() {
    private val _ui = MutableStateFlow(HorarioUi())
    val ui = _ui.asStateFlow()

    fun cargar(docenteId: Long) {
        viewModelScope.launch {
            _ui.update { it.copy(cargando = true, error = null) }
            try {
                val horarios = repo.listar(docenteId)
                _ui.update { it.copy(horarios = horarios, cargando = false) }
            } catch (e: Exception) {
                _ui.update { it.copy(error = e.mensajeAmigable(), cargando = false) }
            }
        }
    }

    fun cambiarDia(dia: Int) = _ui.update { it.copy(dia = dia, mensaje = null, error = null) }

    fun alternarBloque(bloque: Int) = _ui.update { s ->
        val nuevo = s.seleccion.toMutableSet()
        if (!nuevo.add(bloque)) nuevo.remove(bloque)
        s.copy(horarios = s.horarios + (s.dia to nuevo), mensaje = null, error = null)
    }

    fun guardar(docenteId: Long) {
        val s = _ui.value
        viewModelScope.launch {
            _ui.update { it.copy(guardando = true, mensaje = null, error = null) }
            try {
                repo.guardarDia(docenteId, s.dia, s.seleccion)
                _ui.update { it.copy(guardando = false, mensaje = "Horario del día guardado") }
            } catch (e: Exception) {
                _ui.update { it.copy(guardando = false, error = e.mensajeAmigable()) }
            }
        }
    }
}
