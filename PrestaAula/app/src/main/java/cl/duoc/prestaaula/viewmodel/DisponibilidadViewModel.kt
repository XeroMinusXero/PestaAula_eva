package cl.duoc.prestaaula.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.prestaaula.repository.EquipoRepository
import cl.duoc.prestaaula.repository.PrestamoRepository
import cl.duoc.prestaaula.model.BloquesHorarios
import cl.duoc.prestaaula.model.Disponibilidad
import cl.duoc.prestaaula.model.EquipoDisponibilidad
import cl.duoc.prestaaula.model.EstadoEquipo
import cl.duoc.prestaaula.model.EstadoPrestamo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

data class DisponibilidadUi(
    val fecha: LocalDate = LocalDate.now(),
    val bloqueDesde: Int = 0,
    val bloqueHasta: Int = 0,
    val filtroTipo: String? = null,
    val todos: List<EquipoDisponibilidad> = emptyList(),
    val cargando: Boolean = false,
    val error: String? = null
) {
    val tipos: List<String> get() = todos.map { it.equipo.tipo }.distinct()
    val visibles: List<EquipoDisponibilidad>
        get() = if (filtroTipo == null) todos else todos.filter { it.equipo.tipo == filtroTipo }
}

class DisponibilidadViewModel(
    private val equipos: EquipoRepository,
    private val prestamos: PrestamoRepository
) : ViewModel() {

    private val _ui = MutableStateFlow(DisponibilidadUi())
    val ui: StateFlow<DisponibilidadUi> = _ui.asStateFlow()

    fun cargar() {
        viewModelScope.launch {
            _ui.update { it.copy(cargando = true, error = null) }
            try {
                val s = _ui.value
                val inicio = LocalDateTime.of(s.fecha, BloquesHorarios.todos[s.bloqueDesde].inicio)
                val fin = LocalDateTime.of(s.fecha, BloquesHorarios.todos[s.bloqueHasta].fin)
                val ocupaciones = prestamos.activosConDocenteEnRango(inicio, fin)
                val lista = equipos.listar().map { e ->
                    // Si el equipo sigue retirado, ese préstamo tiene prioridad sobre las reservas.
                    val ocupacion = ocupaciones.firstOrNull {
                        it.prestamo.equipoId == e.id && it.prestamo.estado == EstadoPrestamo.RETIRADO
                    } ?: ocupaciones.firstOrNull { it.prestamo.equipoId == e.id }
                    val estado = when {
                        e.estado == EstadoEquipo.EN_MANTENCION -> Disponibilidad.EN_MANTENCION
                        e.estado == EstadoEquipo.PRESTADO || ocupacion != null -> Disponibilidad.OCUPADO
                        else -> Disponibilidad.LIBRE
                    }
                    EquipoDisponibilidad(
                        equipo = e,
                        estado = estado,
                        docenteResponsable = if (estado == Disponibilidad.OCUPADO) ocupacion?.docenteNombre else null,
                        estadoPrestamo = if (estado == Disponibilidad.OCUPADO) ocupacion?.prestamo?.estado else null
                    )
                }
                _ui.update { it.copy(todos = lista, cargando = false) }
            } catch (e: Exception) {
                _ui.update { it.copy(cargando = false, error = e.mensajeAmigable()) }
            }
        }
    }

    fun cambiarDia(delta: Long) {
        elegirFecha(_ui.value.fecha.plusDays(delta))
    }

    // Se usa tanto al pulsar Anterior/Siguiente como al elegir una fecha en el calendario.
    fun elegirFecha(fecha: LocalDate) {
        if (fecha.isBefore(LocalDate.now())) {
            _ui.update { it.copy(error = "Selecciona una fecha desde hoy") }
            return
        }
        _ui.update { it.copy(fecha = fecha, error = null) }
        cargar()
    }

    fun elegirDesde(indice: Int) {
        _ui.update { it.copy(bloqueDesde = indice, bloqueHasta = maxOf(it.bloqueHasta, indice)) }
        cargar()
    }

    fun elegirHasta(indice: Int) {
        _ui.update { it.copy(bloqueHasta = indice, bloqueDesde = minOf(it.bloqueDesde, indice)) }
        cargar()
    }

    fun filtrar(tipo: String?) = _ui.update { it.copy(filtroTipo = tipo) }
}
