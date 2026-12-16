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
import cl.duoc.prestaaula.model.normalizarTexto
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
    /** Texto del buscador: código, tipo, marca o sala. */
    val busqueda: String = "",
    val todos: List<EquipoDisponibilidad> = emptyList(),
    val cargando: Boolean = false,
    val error: String? = null
) {
    val tipos: List<String> get() = todos.map { it.equipo.tipo }.distinct()
    val visibles: List<EquipoDisponibilidad>
        get() {
            val texto = normalizarTexto(busqueda.trim())
            return todos
                .filter { filtroTipo == null || it.equipo.tipo == filtroTipo }
                .filter {
                    texto.isEmpty() || normalizarTexto(
                        "${it.equipo.codigoInterno} ${it.equipo.tipo} ${it.equipo.marca} ${it.equipo.ubicacion.orEmpty()}"
                    ).contains(texto)
                }
        }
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
                val lista = calcularDisponibilidad(equipos, prestamos, s.fecha, s.bloqueDesde, s.bloqueHasta)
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

    fun onBusqueda(texto: String) = _ui.update { it.copy(busqueda = texto) }
}

/**
 * Calcula, para una fecha y un rango de bloques, si cada equipo está libre, ocupado o en mantención.
 * La usan la pantalla de disponibilidad (CRA) y la de pedir equipo (docente).
 */
suspend fun calcularDisponibilidad(
    equipos: EquipoRepository,
    prestamos: PrestamoRepository,
    fecha: LocalDate,
    bloqueDesde: Int,
    bloqueHasta: Int
): List<EquipoDisponibilidad> {
    val inicio = LocalDateTime.of(fecha, BloquesHorarios.todos[bloqueDesde].inicio)
    val fin = LocalDateTime.of(fecha, BloquesHorarios.todos[bloqueHasta].fin)
    val ocupaciones = prestamos.activosConDocenteEnRango(inicio, fin)
    return equipos.listar().map { e ->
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
}
