package cl.duoc.prestaaula.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.prestaaula.repository.EquipoRepository
import cl.duoc.prestaaula.repository.PrestamoRepository
import cl.duoc.prestaaula.model.BloquesHorarios
import cl.duoc.prestaaula.model.Equipo
import cl.duoc.prestaaula.model.EstadoDevolucion
import cl.duoc.prestaaula.model.Formatos
import cl.duoc.prestaaula.model.PrestamoDetalle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeParseException

// ---------------- Crear reserva (docente) ----------------

data class ReservaUi(
    val equipo: Equipo? = null,
    val fechaTexto: String = LocalDate.now().format(Formatos.FECHA),
    val bloqueDesde: Int = 0,
    val bloqueHasta: Int = 0,
    val curso: String = "",
    val errorFecha: String? = null,
    val errorCurso: String? = null,
    val error: String? = null,
    val guardando: Boolean = false,
    val guardado: Boolean = false
)

class ReservaViewModel(
    private val equipos: EquipoRepository,
    private val prestamos: PrestamoRepository
) : ViewModel() {

    private val _ui = MutableStateFlow(ReservaUi())
    val ui: StateFlow<ReservaUi> = _ui.asStateFlow()

    fun configurarFechaYBloques(fechaISO: String, desde: Int, hasta: Int) {
        val fecha = runCatching { LocalDate.parse(fechaISO) }.getOrNull() ?: return
        if (desde !in BloquesHorarios.todos.indices || hasta !in BloquesHorarios.todos.indices || desde > hasta) return
        _ui.update {
            it.copy(fechaTexto = fecha.format(Formatos.FECHA), bloqueDesde = desde, bloqueHasta = hasta)
        }
    }

    fun cargar(equipoId: Long) {
        viewModelScope.launch {
            try {
                val e = equipos.obtener(equipoId)
                _ui.update { it.copy(equipo = e) }
            } catch (ex: Exception) {
                _ui.update { it.copy(error = ex.mensajeAmigable()) }
            }
        }
    }

    fun onFecha(v: String) = _ui.update { it.copy(fechaTexto = v, errorFecha = null, error = null) }
    fun onCurso(v: String) = _ui.update { it.copy(curso = v, errorCurso = null, error = null) }

    fun elegirDesde(i: Int) =
        _ui.update { it.copy(bloqueDesde = i, bloqueHasta = maxOf(it.bloqueHasta, i)) }

    fun elegirHasta(i: Int) =
        _ui.update { it.copy(bloqueHasta = i, bloqueDesde = minOf(it.bloqueDesde, i)) }

    fun guardar(docenteId: Long) {
        val s = _ui.value
        val equipo = s.equipo ?: return

        val fecha = try {
            LocalDate.parse(s.fechaTexto.trim(), Formatos.FECHA)
        } catch (e: DateTimeParseException) {
            null
        }
        val errFecha = when {
            fecha == null -> "Usa el formato dd/mm/aaaa"
            fecha.isBefore(LocalDate.now()) -> "La fecha no puede ser pasada"
            else -> null
        }
        val errCurso = if (s.curso.isBlank()) "Ingresa el curso (ej: 5°A)" else null
        if (errFecha != null || errCurso != null || fecha == null) {
            _ui.update { it.copy(errorFecha = errFecha, errorCurso = errCurso) }
            return
        }

        val inicio = LocalDateTime.of(fecha, BloquesHorarios.todos[s.bloqueDesde].inicio)
        val fin = LocalDateTime.of(fecha, BloquesHorarios.todos[s.bloqueHasta].fin)
        if (!inicio.isAfter(LocalDateTime.now())) {
            _ui.update { it.copy(error = "El horario de inicio debe ser futuro") }
            return
        }

        viewModelScope.launch {
            _ui.update { it.copy(guardando = true, error = null) }
            try {
                prestamos.crearReserva(equipo.id, docenteId, s.curso.trim(), inicio, fin)
                _ui.update { it.copy(guardando = false, guardado = true) }
            } catch (e: Exception) {
                _ui.update { it.copy(guardando = false, error = e.mensajeAmigable()) }
            }
        }
    }
}

// ---------------- Listas de préstamos ----------------

data class ListaPrestamosUi(
    val items: List<PrestamoDetalle> = emptyList(),
    val cargando: Boolean = false,
    val error: String? = null
)

class MisReservasViewModel(private val repo: PrestamoRepository) : ViewModel() {

    private val _ui = MutableStateFlow(ListaPrestamosUi())
    val ui: StateFlow<ListaPrestamosUi> = _ui.asStateFlow()

    fun cargar(docenteId: Long) {
        viewModelScope.launch {
            _ui.update { it.copy(cargando = true, error = null) }
            try {
                val lista = repo.listarPorDocente(docenteId)
                _ui.update { it.copy(items = lista, cargando = false) }
            } catch (e: Exception) {
                _ui.update { it.copy(cargando = false, error = e.mensajeAmigable()) }
            }
        }
    }

    fun confirmarRetiro(prestamoId: Long, docenteId: Long) {
        viewModelScope.launch {
            try {
                repo.confirmarRetiroDocente(prestamoId, docenteId)
                cargar(docenteId)
            } catch (e: Exception) {
                _ui.update { it.copy(error = e.mensajeAmigable()) }
            }
        }
    }

    fun confirmarDevolucion(prestamoId: Long, docenteId: Long) {
        viewModelScope.launch {
            try {
                repo.confirmarDevolucionDocente(prestamoId, docenteId)
                cargar(docenteId)
            } catch (e: Exception) {
                _ui.update { it.copy(error = e.mensajeAmigable()) }
            }
        }
    }

    fun cancelar(prestamoId: Long, docenteId: Long) {
        viewModelScope.launch {
            try {
                repo.cancelar(prestamoId, docenteId)
                cargar(docenteId)
            } catch (e: Exception) {
                _ui.update { it.copy(error = e.mensajeAmigable()) }
            }
        }
    }
}

class GestionPrestamosViewModel(private val repo: PrestamoRepository) : ViewModel() {

    private val _ui = MutableStateFlow(ListaPrestamosUi())
    val ui: StateFlow<ListaPrestamosUi> = _ui.asStateFlow()

    fun cargar() {
        viewModelScope.launch {
            _ui.update { it.copy(cargando = true, error = null) }
            try {
                val lista = repo.listarActivos()
                _ui.update { it.copy(items = lista, cargando = false) }
            } catch (e: Exception) {
                _ui.update { it.copy(cargando = false, error = e.mensajeAmigable()) }
            }
        }
    }

    fun entregar(prestamoId: Long) {
        viewModelScope.launch {
            try {
                repo.registrarRetiro(prestamoId)
                cargar()
            } catch (e: Exception) {
                _ui.update { it.copy(error = e.mensajeAmigable()) }
            }
        }
    }
}

// ---------------- Devolución (encargado) ----------------

data class DevolucionUi(
    val detalle: PrestamoDetalle? = null,
    val estado: EstadoDevolucion = EstadoDevolucion.BUEN_ESTADO,
    val observaciones: String = "",
    val fotoPath: String? = null,
    val errorObservaciones: String? = null,
    val error: String? = null,
    val guardando: Boolean = false,
    val guardado: Boolean = false
)

class DevolucionViewModel(private val repo: PrestamoRepository) : ViewModel() {

    private val _ui = MutableStateFlow(DevolucionUi())
    val ui: StateFlow<DevolucionUi> = _ui.asStateFlow()

    fun cargar(prestamoId: Long) {
        viewModelScope.launch {
            try {
                val d = repo.obtenerDetalle(prestamoId)
                _ui.update { it.copy(detalle = d) }
            } catch (e: Exception) {
                _ui.update { it.copy(error = e.mensajeAmigable()) }
            }
        }
    }

    fun onEstado(v: EstadoDevolucion) = _ui.update { it.copy(estado = v, errorObservaciones = null) }
    fun onObservaciones(v: String) = _ui.update { it.copy(observaciones = v, errorObservaciones = null) }
    fun onFoto(ruta: String) = _ui.update { it.copy(fotoPath = ruta) }

    fun guardar() {
        val s = _ui.value
        val detalle = s.detalle ?: return
        if (s.estado != EstadoDevolucion.BUEN_ESTADO && s.observaciones.trim().length < 5) {
            _ui.update { it.copy(errorObservaciones = "Describe el problema (mínimo 5 caracteres)") }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(guardando = true, error = null) }
            try {
                repo.registrarDevolucion(detalle.prestamo.id, s.estado, s.observaciones.trim(), s.fotoPath)
                _ui.update { it.copy(guardando = false, guardado = true) }
            } catch (e: Exception) {
                _ui.update { it.copy(guardando = false, error = e.mensajeAmigable()) }
            }
        }
    }
}

// ---------------- Historial de un equipo ----------------

data class HistorialUi(
    val equipo: Equipo? = null,
    val items: List<PrestamoDetalle> = emptyList(),
    val cargando: Boolean = false,
    val error: String? = null
)

class HistorialViewModel(
    private val equipos: EquipoRepository,
    private val prestamos: PrestamoRepository
) : ViewModel() {

    private val _ui = MutableStateFlow(HistorialUi())
    val ui: StateFlow<HistorialUi> = _ui.asStateFlow()

    fun cargar(equipoId: Long) {
        viewModelScope.launch {
            _ui.update { it.copy(cargando = true, error = null) }
            try {
                val e = equipos.obtener(equipoId)
                val lista = prestamos.historialDeEquipo(equipoId)
                _ui.update { it.copy(equipo = e, items = lista, cargando = false) }
            } catch (ex: Exception) {
                _ui.update { it.copy(cargando = false, error = ex.mensajeAmigable()) }
            }
        }
    }
}
