package cl.duoc.prestaaula.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.prestaaula.repository.EquipoRepository
import cl.duoc.prestaaula.model.Equipo
import cl.duoc.prestaaula.model.EstadoEquipo
import cl.duoc.prestaaula.model.TIPOS_EQUIPO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InventarioUi(
    val equipos: List<Equipo> = emptyList(),
    val cargando: Boolean = false,
    val error: String? = null
)

class InventarioViewModel(private val repo: EquipoRepository) : ViewModel() {

    private val _ui = MutableStateFlow(InventarioUi())
    val ui: StateFlow<InventarioUi> = _ui.asStateFlow()

    fun cargar() {
        viewModelScope.launch {
            _ui.update { it.copy(cargando = true, error = null) }
            try {
                val lista = repo.listar()
                _ui.update { it.copy(equipos = lista, cargando = false) }
            } catch (e: Exception) {
                _ui.update { it.copy(cargando = false, error = e.mensajeAmigable()) }
            }
        }
    }

    /** Envía el equipo a mantención o lo vuelve a habilitar. No aplica si está prestado. */
    fun alternarMantencion(equipo: Equipo) {
        if (equipo.estado == EstadoEquipo.PRESTADO) {
            _ui.update { it.copy(error = "No se puede cambiar el estado de un equipo prestado") }
            return
        }
        val nuevo =
            if (equipo.estado == EstadoEquipo.EN_MANTENCION) EstadoEquipo.DISPONIBLE
            else EstadoEquipo.EN_MANTENCION
        viewModelScope.launch {
            try {
                repo.cambiarEstado(equipo.id, nuevo)
                cargar()
            } catch (e: Exception) {
                _ui.update { it.copy(error = e.mensajeAmigable()) }
            }
        }
    }
}

data class EquipoFormUi(
    val codigo: String = "",
    val tipo: String = TIPOS_EQUIPO.first(),
    val marca: String = "",
    val errorCodigo: String? = null,
    val errorMarca: String? = null,
    val error: String? = null,
    val guardando: Boolean = false,
    val guardado: Boolean = false
)

class EquipoFormViewModel(private val repo: EquipoRepository) : ViewModel() {

    private val _ui = MutableStateFlow(EquipoFormUi())
    val ui: StateFlow<EquipoFormUi> = _ui.asStateFlow()

    fun onCodigo(v: String) = _ui.update { it.copy(codigo = v, errorCodigo = null, error = null) }
    fun onTipo(v: String) = _ui.update { it.copy(tipo = v) }
    fun onMarca(v: String) = _ui.update { it.copy(marca = v, errorMarca = null, error = null) }

    fun guardar() {
        val s = _ui.value
        val errCodigo = if (s.codigo.isBlank()) "Ingresa el código interno" else null
        val errMarca = if (s.marca.isBlank()) "Ingresa la marca" else null
        if (errCodigo != null || errMarca != null) {
            _ui.update { it.copy(errorCodigo = errCodigo, errorMarca = errMarca) }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(guardando = true, error = null) }
            try {
                repo.insertar(
                    Equipo(
                        codigoInterno = s.codigo.trim().uppercase(),
                        tipo = s.tipo,
                        marca = s.marca.trim()
                    )
                )
                _ui.update { it.copy(guardando = false, guardado = true) }
            } catch (e: Exception) {
                _ui.update { it.copy(guardando = false, error = e.mensajeAmigable()) }
            }
        }
    }
}
