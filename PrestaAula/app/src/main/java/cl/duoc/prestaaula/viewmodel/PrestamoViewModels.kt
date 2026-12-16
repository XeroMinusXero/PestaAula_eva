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
    val error: String? = null,
    /** Foto de devolución abierta (bytes JPEG); null = ninguna. */
    val foto: ByteArray? = null,
    val cargandoFoto: Boolean = false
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

    /** Descarga la foto de la devolución desde ms-prestamos. */
    fun verFoto(prestamoId: Long) {
        viewModelScope.launch {
            _ui.update { it.copy(cargandoFoto = true, error = null) }
            try {
                val bytes = prestamos.foto(prestamoId)
                _ui.update {
                    it.copy(cargandoFoto = false, foto = bytes,
                        error = if (bytes == null) "No se pudo abrir la foto" else null)
                }
            } catch (e: Exception) {
                _ui.update { it.copy(cargandoFoto = false, error = e.mensajeAmigable()) }
            }
        }
    }

    fun cerrarFoto() = _ui.update { it.copy(foto = null) }
}
