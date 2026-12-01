package cl.duoc.prestaaula.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.prestaaula.model.BloquesHorarios
import cl.duoc.prestaaula.model.Equipo
import cl.duoc.prestaaula.model.EstadoEquipo
import cl.duoc.prestaaula.model.Feriado
import cl.duoc.prestaaula.model.Formatos
import cl.duoc.prestaaula.model.ReservaRemota
import cl.duoc.prestaaula.model.TIPOS_EQUIPO
import cl.duoc.prestaaula.repository.EquipoRemotoRepository
import cl.duoc.prestaaula.repository.EquipoRepository
import cl.duoc.prestaaula.repository.FeriadoRepository
import cl.duoc.prestaaula.repository.ReservaRemotaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeParseException

// =====================================================================
// Inventario en el servidor (ms-equipos): insertar, editar, eliminar
// =====================================================================

data class EquiposRemotosUi(
    val equipos: List<Equipo> = emptyList(),
    val cargando: Boolean = false,
    val error: String? = null,
    val mensaje: String? = null,
    // Formulario: si editandoId es null se crea un equipo nuevo; si no, se edita ese equipo.
    val editandoId: Long? = null,
    val codigo: String = "",
    val tipo: String = TIPOS_EQUIPO.first(),
    val marca: String = "",
    val errorCodigo: String? = null,
    val errorMarca: String? = null
)

class EquiposRemotosViewModel(
    private val remoto: EquipoRemotoRepository,
    private val local: EquipoRepository
) : ViewModel() {

    private val _ui = MutableStateFlow(EquiposRemotosUi())
    val ui: StateFlow<EquiposRemotosUi> = _ui.asStateFlow()

    fun cargar() {
        viewModelScope.launch {
            _ui.update { it.copy(cargando = true, error = null) }
            try {
                val lista = remoto.listar()
                _ui.update { it.copy(cargando = false, equipos = lista) }
            } catch (e: Exception) {
                _ui.update { it.copy(cargando = false, error = e.mensajeAmigable()) }
            }
        }
    }

    fun onCodigo(v: String) = _ui.update { it.copy(codigo = v, errorCodigo = null, error = null, mensaje = null) }
    fun onTipo(v: String) = _ui.update { it.copy(tipo = v) }
    fun onMarca(v: String) = _ui.update { it.copy(marca = v, errorMarca = null, error = null, mensaje = null) }

    /** Carga un equipo en el formulario para editarlo. */
    fun editar(e: Equipo) = _ui.update {
        it.copy(editandoId = e.id, codigo = e.codigoInterno, tipo = e.tipo, marca = e.marca,
            errorCodigo = null, errorMarca = null, error = null, mensaje = null)
    }

    fun cancelarEdicion() = _ui.update {
        it.copy(editandoId = null, codigo = "", tipo = TIPOS_EQUIPO.first(), marca = "",
            errorCodigo = null, errorMarca = null)
    }

    fun guardar() {
        val s = _ui.value
        val errCodigo = if (s.codigo.isBlank()) "Ingresa el código interno" else null
        val errMarca = if (s.marca.isBlank()) "Ingresa la marca" else null
        if (errCodigo != null || errMarca != null) {
            _ui.update { it.copy(errorCodigo = errCodigo, errorMarca = errMarca) }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(cargando = true, error = null) }
            try {
                val id = s.editandoId
                if (id == null) {
                    remoto.crear(s.codigo.trim(), s.tipo, s.marca.trim())
                } else {
                    remoto.actualizar(id, s.codigo.trim(), s.tipo, s.marca.trim())
                }
                cancelarEdicion()
                _ui.update { it.copy(mensaje = if (id == null) "Equipo creado en el servidor" else "Equipo actualizado") }
                cargar()
            } catch (e: Exception) {
                _ui.update { it.copy(cargando = false, error = e.mensajeAmigable()) }
            }
        }
    }

    fun eliminar(e: Equipo) {
        viewModelScope.launch {
            try {
                remoto.eliminar(e.id)
                _ui.update { it.copy(mensaje = "Equipo ${e.codigoInterno} eliminado") }
                cargar()
            } catch (ex: Exception) {
                _ui.update { it.copy(error = ex.mensajeAmigable()) }
            }
        }
    }

    fun alternarMantencion(e: Equipo) {
        val nuevo = if (e.estado == EstadoEquipo.EN_MANTENCION) EstadoEquipo.DISPONIBLE else EstadoEquipo.EN_MANTENCION
        viewModelScope.launch {
            try {
                remoto.cambiarEstado(e.id, nuevo)
                cargar()
            } catch (ex: Exception) {
                _ui.update { it.copy(error = ex.mensajeAmigable()) }
            }
        }
    }

    /**
     * Copia al inventario local (Room) los equipos del servidor que aún no existen en el teléfono,
     * para poder usarlos en el flujo de préstamo local. Los que ya existen se omiten.
     */
    fun copiarAlInventarioLocal() {
        viewModelScope.launch {
            try {
                var agregados = 0
                remoto.listar().forEach { e ->
                    val resultado = runCatching {
                        local.insertar(Equipo(codigoInterno = e.codigoInterno, tipo = e.tipo, marca = e.marca))
                    }
                    if (resultado.isSuccess) agregados++
                }
                _ui.update { it.copy(mensaje = "Se agregaron $agregados equipos al inventario local", error = null) }
            } catch (ex: Exception) {
                _ui.update { it.copy(error = ex.mensajeAmigable()) }
            }
        }
    }
}

// =====================================================================
// Reservas en el servidor (ms-reservas) + validación de feriados (API externa)
// =====================================================================

data class ReservasRemotasUi(
    val equipos: List<Equipo> = emptyList(),
    val equipoId: Long? = null,
    val fechaTexto: String = LocalDate.now().plusDays(1).format(Formatos.FECHA),
    val bloqueDesde: Int = 0,
    val bloqueHasta: Int = 0,
    val curso: String = "",
    val reservas: List<ReservaRemota> = emptyList(),
    val cargando: Boolean = false,
    val guardando: Boolean = false,
    val error: String? = null,
    val aviso: String? = null,
    val mensaje: String? = null
)

class ReservasRemotasViewModel(
    private val reservas: ReservaRemotaRepository,
    private val equipos: EquipoRemotoRepository,
    private val feriados: FeriadoRepository
) : ViewModel() {

    private val _ui = MutableStateFlow(ReservasRemotasUi())
    val ui: StateFlow<ReservasRemotasUi> = _ui.asStateFlow()

    fun cargar(correo: String) {
        viewModelScope.launch {
            _ui.update { it.copy(cargando = true, error = null) }
            try {
                val lista = equipos.listar()
                val mias = reservas.listarPorDocente(correo)
                _ui.update { s ->
                    s.copy(cargando = false, equipos = lista, reservas = mias,
                        equipoId = s.equipoId ?: lista.firstOrNull { it.estado == EstadoEquipo.DISPONIBLE }?.id)
                }
            } catch (e: Exception) {
                _ui.update { it.copy(cargando = false, error = e.mensajeAmigable()) }
            }
        }
    }

    fun elegirEquipo(id: Long) = _ui.update { it.copy(equipoId = id, error = null, mensaje = null) }
    fun onFecha(v: String) = _ui.update { it.copy(fechaTexto = v, error = null, aviso = null, mensaje = null) }
    fun onCurso(v: String) = _ui.update { it.copy(curso = v, error = null, mensaje = null) }
    fun elegirDesde(i: Int) = _ui.update { it.copy(bloqueDesde = i, bloqueHasta = maxOf(it.bloqueHasta, i)) }
    fun elegirHasta(i: Int) = _ui.update { it.copy(bloqueHasta = i, bloqueDesde = minOf(it.bloqueDesde, i)) }

    fun reservar(correo: String) {
        val s = _ui.value
        val equipoId = s.equipoId
        val fecha = try {
            LocalDate.parse(s.fechaTexto.trim(), Formatos.FECHA)
        } catch (e: DateTimeParseException) {
            null
        }
        val error = when {
            equipoId == null -> "Elige un equipo"
            fecha == null -> "Usa el formato dd/mm/aaaa"
            fecha.isBefore(LocalDate.now()) -> "La fecha no puede ser pasada"
            s.curso.isBlank() -> "Ingresa el curso (ej: 5°A)"
            else -> null
        }
        if (error != null || equipoId == null || fecha == null) {
            _ui.update { it.copy(error = error) }
            return
        }
        val inicio = LocalDateTime.of(fecha, BloquesHorarios.todos[s.bloqueDesde].inicio)
        val fin = LocalDateTime.of(fecha, BloquesHorarios.todos[s.bloqueHasta].fin)

        viewModelScope.launch {
            _ui.update { it.copy(guardando = true, error = null, aviso = null, mensaje = null) }

            // 1) API externa: no se reserva en feriados. Si la API no responde, se avisa y se continúa.
            val feriado: Feriado? = try {
                feriados.buscar(fecha)
            } catch (e: Exception) {
                _ui.update { it.copy(aviso = "No se pudo verificar si es feriado: ${e.mensajeAmigable()}") }
                null
            }
            if (feriado != null) {
                _ui.update {
                    it.copy(guardando = false,
                        error = "El ${fecha.format(Formatos.FECHA)} es feriado (${feriado.nombre}). No hay clases.")
                }
                return@launch
            }

            // 2) Microservicio propio: el servidor valida choques y guarda en MySQL.
            try {
                reservas.crear(equipoId, correo, s.curso.trim(), inicio, fin)
                _ui.update { it.copy(guardando = false, curso = "", mensaje = "Reserva guardada en el servidor") }
                cargar(correo)
            } catch (e: Exception) {
                _ui.update { it.copy(guardando = false, error = e.mensajeAmigable()) }
            }
        }
    }

    fun cancelar(id: Long, correo: String) {
        viewModelScope.launch {
            try {
                reservas.cancelar(id)
                _ui.update { it.copy(mensaje = "Reserva cancelada") }
                cargar(correo)
            } catch (e: Exception) {
                _ui.update { it.copy(error = e.mensajeAmigable()) }
            }
        }
    }
}

// =====================================================================
// Feriados (API externa Nager.Date)
// =====================================================================

data class FeriadosUi(
    val anio: Int = LocalDate.now().year,
    val feriados: List<Feriado> = emptyList(),
    val cargando: Boolean = false,
    val error: String? = null
)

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
