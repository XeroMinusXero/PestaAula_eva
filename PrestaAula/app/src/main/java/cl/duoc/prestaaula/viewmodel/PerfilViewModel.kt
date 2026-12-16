package cl.duoc.prestaaula.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.prestaaula.model.EstadoPrestamo
import cl.duoc.prestaaula.model.PrestamoDetalle
import cl.duoc.prestaaula.model.Rol
import cl.duoc.prestaaula.model.Usuario
import cl.duoc.prestaaula.repository.HorarioRepository
import cl.duoc.prestaaula.repository.PrestamoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDateTime

data class PerfilUi(
    val horario: Map<Int, Set<Int>> = emptyMap(),
    val reservas: List<PrestamoDetalle> = emptyList(),
    val cargando: Boolean = false,
    val error: String? = null
) {
    val bloquesSemana: Int get() = horario.values.sumOf { it.size }
    val activas: Int get() = reservas.count { it.prestamo.estado == EstadoPrestamo.RESERVADO || it.prestamo.estado == EstadoPrestamo.RETIRADO }
    val devueltas: Int get() = reservas.count { it.prestamo.estado == EstadoPrestamo.DEVUELTO }

    /** Próxima reserva vigente (la más cercana desde ahora). */
    val proxima: PrestamoDetalle?
        get() = reservas
            .filter { it.prestamo.estado == EstadoPrestamo.RESERVADO && it.prestamo.fin.isAfter(LocalDateTime.now()) }
            .minByOrNull { it.prestamo.inicio }
}

/**
 * "Mi perfil": datos del usuario con la sesión abierta. Para un docente agrega su horario
 * y el resumen de SUS reservas (nunca las de otros docentes). Funciona sin conexión con
 * la copia local.
 */
class PerfilViewModel(
    private val horarios: HorarioRepository,
    private val prestamos: PrestamoRepository
) : ViewModel() {

    private val _ui = MutableStateFlow(PerfilUi())
    val ui: StateFlow<PerfilUi> = _ui.asStateFlow()

    fun cargar(usuario: Usuario) {
        if (usuario.rol != Rol.DOCENTE) return
        viewModelScope.launch {
            _ui.update { it.copy(cargando = true, error = null) }
            try {
                val horario = horarios.listar(usuario.id)
                val reservas = prestamos.listarPorDocente(usuario.id)
                _ui.update { it.copy(horario = horario, reservas = reservas, cargando = false) }
            } catch (e: Exception) {
                _ui.update { it.copy(cargando = false, error = e.mensajeAmigable()) }
            }
        }
    }
}
