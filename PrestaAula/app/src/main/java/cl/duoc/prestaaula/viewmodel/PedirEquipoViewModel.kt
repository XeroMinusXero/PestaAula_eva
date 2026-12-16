package cl.duoc.prestaaula.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.prestaaula.model.BloquesHorarios
import cl.duoc.prestaaula.model.CURSOS
import cl.duoc.prestaaula.model.Disponibilidad
import cl.duoc.prestaaula.model.EquipoDisponibilidad
import cl.duoc.prestaaula.model.Feriado
import cl.duoc.prestaaula.model.Formatos
import cl.duoc.prestaaula.model.normalizarTexto
import cl.duoc.prestaaula.repository.EquipoRepository
import cl.duoc.prestaaula.repository.FeriadoRepository
import cl.duoc.prestaaula.repository.PrestamoRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Estado de la pantalla "Pedir equipo". La búsqueda es en cascada:
 * tipo de equipo -> texto de búsqueda -> equipo -> fecha y bloques -> curso.
 */
data class PedirEquipoUi(
    val fecha: LocalDate = LocalDate.now(),
    val bloqueDesde: Int = 0,
    val bloqueHasta: Int = 0,
    val tipo: String? = null,
    val busqueda: String = "",
    /**
     * Id que devolvió el buscador del catálogo (ms-equipos, contrato de la API del profesor)
     * para el texto escrito. null = aún no responde o sin conexión: se filtra con la copia local.
     */
    val idsBusquedaServidor: Set<Long>? = null,
    val equipoId: Long? = null,
    val curso: String = "",
    val equipos: List<EquipoDisponibilidad> = emptyList(),
    val feriado: Feriado? = null,
    val avisoFeriado: String? = null,
    val cargando: Boolean = false,
    val guardando: Boolean = false,
    val errorCurso: String? = null,
    val error: String? = null,
    val reservaConfirmada: String? = null
) {
    /** Tipos que existen en el inventario, para los chips del primer paso. */
    val tipos: List<String> get() = equipos.map { it.equipo.tipo }.distinct().sorted()

    /** Equipos que coinciden con el tipo y el texto escrito (código, marca, tipo o ubicación). */
    val resultados: List<EquipoDisponibilidad>
        get() {
            val texto = normalizarTexto(busqueda.trim())
            return equipos
                .filter { tipo == null || it.equipo.tipo == tipo }
                .filter {
                    when {
                        texto.isEmpty() -> true
                        idsBusquedaServidor != null -> it.equipo.id in idsBusquedaServidor
                        else -> normalizarTexto(
                            "${it.equipo.codigoInterno} ${it.equipo.tipo} ${it.equipo.marca} ${it.equipo.ubicacion.orEmpty()}"
                        ).contains(texto)
                    }
                }
                // Primero los libres, para que el docente los vea arriba.
                .sortedBy { if (it.estado == Disponibilidad.LIBRE) 0 else 1 }
        }

    val elegido: EquipoDisponibilidad? get() = equipos.firstOrNull { it.equipo.id == equipoId }

    val horario: String
        get() = "${BloquesHorarios.todos[bloqueDesde].inicio.format(Formatos.HORA)} – " +
            BloquesHorarios.todos[bloqueHasta].fin.format(Formatos.HORA)

    val libres: Int get() = resultados.count { it.estado == Disponibilidad.LIBRE }
}


class PedirEquipoViewModel(
    private val equipos: EquipoRepository,
    private val prestamos: PrestamoRepository,
    private val feriados: FeriadoRepository
) : ViewModel() {

    private val _ui = MutableStateFlow(PedirEquipoUi())
    val ui: StateFlow<PedirEquipoUi> = _ui.asStateFlow()

    private var carga: Job? = null
    private var busquedaRemota: Job? = null

    /** Recalcula la disponibilidad para la fecha y bloques elegidos, y revisa si es feriado. */
    fun cargar() {
        carga?.cancel()
        carga = viewModelScope.launch {
            _ui.update { it.copy(cargando = true, error = null) }
            val s = _ui.value
            try {
                val lista = calcularDisponibilidad(equipos, prestamos, s.fecha, s.bloqueDesde, s.bloqueHasta)
                _ui.update { it.copy(equipos = lista) }
            } catch (e: Exception) {
                _ui.update { it.copy(error = e.mensajeAmigable()) }
            }
            // API externa de feriados: si no responde, se avisa pero se puede seguir.
            try {
                val feriado = feriados.buscar(s.fecha)
                _ui.update { it.copy(feriado = feriado, avisoFeriado = null, cargando = false) }
            } catch (e: Exception) {
                _ui.update {
                    it.copy(feriado = null, cargando = false,
                        avisoFeriado = "No se pudo comprobar si es feriado (sin conexión).")
                }
            }
        }
    }

    // ---------- Paso 1 y 2: tipo, búsqueda y equipo ----------

    fun elegirTipo(tipo: String?) = _ui.update { it.copy(tipo = tipo, error = null) }

    /**
     * Mientras se escribe se filtra al instante con la copia local; 300 ms después de la
     * última tecla se consulta el buscador del catálogo en ms-equipos y se usa su resultado.
     */
    fun onBusqueda(texto: String) {
        _ui.update { it.copy(busqueda = texto, idsBusquedaServidor = null) }
        busquedaRemota?.cancel()
        if (texto.isBlank()) return
        busquedaRemota = viewModelScope.launch {
            delay(300)
            try {
                val ids = equipos.buscarEnCatalogo(texto.trim())
                _ui.update { if (it.busqueda == texto) it.copy(idsBusquedaServidor = ids) else it }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Sin conexión: se queda el filtro local, que ya está aplicado.
            }
        }
    }

    fun elegirEquipo(id: Long) {
        val item = _ui.value.equipos.firstOrNull { it.equipo.id == id } ?: return
        if (item.estado != Disponibilidad.LIBRE) {
            _ui.update { it.copy(error = "Ese equipo no está disponible en el horario elegido") }
            return
        }
        _ui.update { it.copy(equipoId = id, error = null, reservaConfirmada = null) }
    }

    fun quitarEquipo() = _ui.update { it.copy(equipoId = null) }

    // ---------- Paso 3: fecha y bloques ----------

    fun elegirFecha(fecha: LocalDate) {
        if (fecha.isBefore(LocalDate.now())) {
            _ui.update { it.copy(error = "Elige una fecha desde hoy") }
            return
        }
        _ui.update { it.copy(fecha = fecha, error = null, reservaConfirmada = null) }
        cargar()
    }

    fun elegirDesde(i: Int) {
        _ui.update { it.copy(bloqueDesde = i, bloqueHasta = maxOf(it.bloqueHasta, i), reservaConfirmada = null) }
        cargar()
    }

    fun elegirHasta(i: Int) {
        _ui.update { it.copy(bloqueHasta = i, bloqueDesde = minOf(it.bloqueDesde, i), reservaConfirmada = null) }
        cargar()
    }

    // ---------- Paso 4: curso y confirmación ----------

    fun onCurso(texto: String) = _ui.update { it.copy(curso = texto, errorCurso = null, error = null) }

    fun confirmar(docenteId: Long) {
        val s = _ui.value
        val elegido = s.elegido
        val inicio = LocalDateTime.of(s.fecha, BloquesHorarios.todos[s.bloqueDesde].inicio)
        val fin = LocalDateTime.of(s.fecha, BloquesHorarios.todos[s.bloqueHasta].fin)
        val error = when {
            elegido == null -> "Elige un equipo"
            elegido.estado != Disponibilidad.LIBRE -> "Ese equipo ya no está disponible en el horario elegido"
            s.feriado != null -> "El ${s.fecha.format(Formatos.FECHA)} es feriado (${s.feriado.nombre}). No hay clases."
            !inicio.isAfter(LocalDateTime.now()) -> "El horario elegido ya comenzó. Elige un bloque posterior."
            else -> null
        }
        val errorCurso = when {
            s.curso.isBlank() -> "Elige el curso"
            s.curso.trim() !in CURSOS -> "Elige un curso de la lista (1°A a 8°C)"
            else -> null
        }
        if (error != null || errorCurso != null || elegido == null) {
            _ui.update { it.copy(error = error, errorCurso = errorCurso) }
            return
        }

        viewModelScope.launch {
            _ui.update { it.copy(guardando = true, error = null) }
            try {
                prestamos.crearReserva(elegido.equipo.id, docenteId, s.curso.trim(), inicio, fin)
                _ui.update {
                    it.copy(
                        guardando = false,
                        equipoId = null,
                        curso = "",
                        reservaConfirmada = "Reservaste ${elegido.equipo.tipo} ${elegido.equipo.codigoInterno} " +
                            "para el ${s.fecha.format(Formatos.FECHA)}, de ${s.horario}."
                    )
                }
                cargar()
            } catch (e: Exception) {
                _ui.update { it.copy(guardando = false, error = e.mensajeAmigable()) }
            }
        }
    }
}
