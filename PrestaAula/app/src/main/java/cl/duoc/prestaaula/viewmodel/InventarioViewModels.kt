package cl.duoc.prestaaula.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.prestaaula.model.Equipo
import cl.duoc.prestaaula.model.EstadoEquipo
import cl.duoc.prestaaula.model.TIPOS_EQUIPO
import cl.duoc.prestaaula.model.prefijoCodigo
import cl.duoc.prestaaula.model.siguienteCodigo
import cl.duoc.prestaaula.repository.EquipoRepository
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
    /** null = equipo nuevo; con valor = se está editando ese equipo. */
    val editandoId: Long? = null,
    val estado: EstadoEquipo = EstadoEquipo.DISPONIBLE,
    val codigo: String = "",
    val tipo: String = TIPOS_EQUIPO.first(),
    val marca: String = "",
    val ubicacion: String = "",
    val errorCodigo: String? = null,
    val errorMarca: String? = null,
    val error: String? = null,
    val cargando: Boolean = false,
    val guardando: Boolean = false,
    val guardado: Boolean = false,
    val eliminado: Boolean = false,
    /** Equipos ya registrados, para mostrar sus códigos y evitar duplicados. */
    val registrados: List<Equipo> = emptyList()
) {
    val editando: Boolean get() = editandoId != null

    /** Equipo que ya usa el código escrito (sin contar el que se está editando). */
    val codigoDuplicado: Equipo?
        get() {
            val codigo = codigo.trim().uppercase()
            if (codigo.isEmpty()) return null
            return registrados.firstOrNull { it.codigoInterno.uppercase() == codigo && it.id != editandoId }
        }

    /** Códigos del mismo tipo ya registrados (los del prefijo, ej. NTB-...), ordenados. */
    val codigosDelTipo: List<Equipo>
        get() {
            val prefijo = prefijoCodigo(tipo) + "-"
            return registrados.filter { it.codigoInterno.uppercase().startsWith(prefijo) }
                .sortedBy { it.codigoInterno }
        }

    /** Siguiente código libre para el tipo elegido (ej. NTB-005). */
    val codigoSugerido: String get() = siguienteCodigo(tipo, registrados.map { it.codigoInterno })
}

/** Formulario para agregar, editar o eliminar un equipo (se guarda en ms-equipos). */
class EquipoFormViewModel(private val repo: EquipoRepository) : ViewModel() {

    private val _ui = MutableStateFlow(EquipoFormUi())
    val ui: StateFlow<EquipoFormUi> = _ui.asStateFlow()

    fun onCodigo(v: String) = _ui.update { it.copy(codigo = v, errorCodigo = null, error = null) }
    fun onTipo(v: String) = _ui.update { it.copy(tipo = v) }
    fun onMarca(v: String) = _ui.update { it.copy(marca = v, errorMarca = null, error = null) }
    fun onUbicacion(v: String) = _ui.update { it.copy(ubicacion = v) }

    /** Usa el siguiente código libre del tipo elegido. */
    fun usarCodigoSugerido() = onCodigo(_ui.value.codigoSugerido)

    /** Carga los equipos registrados para mostrar sus códigos (copia local si no hay conexión). */
    fun cargarRegistrados() {
        viewModelScope.launch {
            runCatching { repo.listar() }.onSuccess { lista -> _ui.update { it.copy(registrados = lista) } }
        }
    }

    /** Carga los datos actuales del equipo para editarlos. */
    fun cargar(id: Long) {
        if (_ui.value.editandoId == id) return // ya cargado (ej: al girar la pantalla)
        viewModelScope.launch {
            _ui.update { it.copy(cargando = true, error = null) }
            try {
                val e = repo.obtener(id)
                if (e == null) {
                    _ui.update { it.copy(cargando = false, error = "El equipo ya no existe") }
                } else {
                    _ui.update {
                        it.copy(
                            editandoId = e.id, estado = e.estado, codigo = e.codigoInterno,
                            tipo = e.tipo, marca = e.marca, ubicacion = e.ubicacion.orEmpty(), cargando = false
                        )
                    }
                }
            } catch (ex: Exception) {
                _ui.update { it.copy(cargando = false, error = ex.mensajeAmigable()) }
            }
        }
    }

    fun guardar() {
        val s = _ui.value
        val errCodigo = if (s.codigo.isBlank()) "Ingresa el código interno" else null
        val errMarca = if (s.marca.isBlank()) "Ingresa la marca" else null
        if (errCodigo != null || errMarca != null) {
            _ui.update { it.copy(errorCodigo = errCodigo, errorMarca = errMarca) }
            return
        }
        s.codigoDuplicado?.let { otro ->
            _ui.update { it.copy(errorCodigo = "${otro.codigoInterno} ya está registrado (${otro.tipo} ${otro.marca})") }
            return
        }
        val equipo = Equipo(
            id = s.editandoId ?: 0L,
            codigoInterno = s.codigo.trim().uppercase(),
            tipo = s.tipo,
            marca = s.marca.trim(),
            estado = s.estado,
            ubicacion = s.ubicacion.trim().ifBlank { null }
        )
        viewModelScope.launch {
            _ui.update { it.copy(guardando = true, error = null) }
            try {
                if (s.editandoId == null) repo.insertar(equipo) else repo.actualizar(equipo)
                _ui.update { it.copy(guardando = false, guardado = true) }
            } catch (e: Exception) {
                _ui.update { it.copy(guardando = false, error = e.mensajeAmigable()) }
            }
        }
    }

    fun eliminar() {
        val id = _ui.value.editandoId ?: return
        if (_ui.value.estado == EstadoEquipo.PRESTADO) {
            _ui.update { it.copy(error = "No puedes eliminar un equipo prestado") }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(guardando = true, error = null) }
            try {
                repo.eliminar(id)
                _ui.update { it.copy(guardando = false, eliminado = true) }
            } catch (e: Exception) {
                _ui.update { it.copy(guardando = false, error = e.mensajeAmigable()) }
            }
        }
    }
}
