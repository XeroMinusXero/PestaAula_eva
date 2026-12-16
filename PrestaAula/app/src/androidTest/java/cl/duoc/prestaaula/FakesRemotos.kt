package cl.duoc.prestaaula

import cl.duoc.prestaaula.data.remote.AccionDocenteBody
import cl.duoc.prestaaula.data.remote.BloqueDto
import cl.duoc.prestaaula.data.remote.CambioEstadoBody
import cl.duoc.prestaaula.data.remote.CanceladasDto
import cl.duoc.prestaaula.data.remote.CatalogoDto
import cl.duoc.prestaaula.data.remote.DevolucionBody
import cl.duoc.prestaaula.data.remote.EquipoBody
import cl.duoc.prestaaula.data.remote.EquipoDto
import cl.duoc.prestaaula.data.remote.EquipoPracticaDto
import cl.duoc.prestaaula.data.remote.EquiposApi
import cl.duoc.prestaaula.data.remote.FotoDto
import cl.duoc.prestaaula.data.remote.HorarioDiaBody
import cl.duoc.prestaaula.data.remote.LoginBody
import cl.duoc.prestaaula.data.remote.PrestamoDto
import cl.duoc.prestaaula.data.remote.PrestamosApi
import cl.duoc.prestaaula.data.remote.ReservaBody
import cl.duoc.prestaaula.data.remote.UsuarioDto
import cl.duoc.prestaaula.data.remote.UsuariosApi
import okhttp3.MediaType
import okhttp3.ResponseBody
import okio.Buffer
import okio.BufferedSource
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/*
 * Microservicios FALSOS para las pruebas instrumentadas: responden como los reales
 * pero en memoria. Con "sinConexion = true" se comportan como un PC apagado (IOException).
 * Así se prueba Room como caché sin depender de XAMPP ni de la red.
 */

/** Error HTTP con cuerpo {"mensaje": "..."}, igual que ManejadorErrores de Spring. */
fun errorHttp(codigo: Int, mensaje: String): HttpException {
    val bytes = """{"mensaje":"$mensaje"}""".toByteArray()
    val cuerpo = object : ResponseBody() {
        override fun contentType(): MediaType? = null
        override fun contentLength(): Long = bytes.size.toLong()
        override fun source(): BufferedSource = Buffer().write(bytes)
    }
    return HttpException(Response.error<Any>(codigo, cuerpo))
}

open class RedFalsa {
    var sinConexion = false
    protected fun red() {
        if (sinConexion) throw IOException("El PC no responde")
    }
}

class UsuariosApiFalsa : RedFalsa(), UsuariosApi {
    private val usuarios = listOf(
        UsuarioDto(1, "Marta Soto", "cra@colegiomp.cl", "ENCARGADO_CRA"),
        UsuarioDto(2, "Carlos Rojas", "carlos@colegiomp.cl", "DOCENTE")
    )
    val horarios = mutableMapOf<Long, MutableList<BloqueDto>>()

    override suspend fun login(datos: LoginBody): UsuarioDto {
        red()
        val u = usuarios.firstOrNull { it.correo == datos.correo }
        if (u == null || datos.clave != "1234") throw errorHttp(401, "Correo o clave incorrectos")
        return u
    }

    override suspend fun horario(docenteId: Long): List<BloqueDto> {
        red()
        return horarios[docenteId].orEmpty().toList()
    }

    override suspend fun guardarDia(docenteId: Long, dia: Int, datos: HorarioDiaBody): List<BloqueDto> {
        red()
        val lista = horarios.getOrPut(docenteId) { mutableListOf() }
        lista.removeAll { it.diaSemana == dia }
        lista += datos.bloques.map { BloqueDto(dia, it) }
        return lista.toList()
    }
}

class EquiposApiFalsa : RedFalsa(), EquiposApi {
    val equipos = mutableListOf(
        EquipoDto(1, "NTB-001", "Notebook", "Lenovo", "DISPONIBLE", "Carro de notebooks"),
        EquipoDto(2, "PRY-001", "Proyector", "Epson", "DISPONIBLE", "Sala 1° Básico")
    )
    private var siguienteId = 3L

    override suspend fun listar(): List<EquipoDto> { red(); return equipos.toList() }

    override suspend fun obtener(id: Long): EquipoDto {
        red()
        return equipos.firstOrNull { it.id == id } ?: throw errorHttp(404, "El equipo no existe")
    }

    override suspend fun crear(datos: EquipoBody): EquipoDto {
        red()
        if (equipos.any { it.codigoInterno == datos.codigoInterno })
            throw errorHttp(409, "Ya existe un equipo con el código ${datos.codigoInterno}")
        return EquipoDto(siguienteId++, datos.codigoInterno, datos.tipo, datos.marca, "DISPONIBLE", datos.ubicacion)
            .also { equipos += it }
    }

    override suspend fun actualizar(id: Long, datos: EquipoBody): EquipoDto {
        red()
        val i = equipos.indexOfFirst { it.id == id }
        val nuevo = equipos[i].copy(codigoInterno = datos.codigoInterno, tipo = datos.tipo,
            marca = datos.marca, ubicacion = datos.ubicacion)
        equipos[i] = nuevo
        return nuevo
    }

    override suspend fun cambiarEstado(id: Long, datos: CambioEstadoBody): EquipoDto {
        red()
        val i = equipos.indexOfFirst { it.id == id }
        equipos[i] = equipos[i].copy(estado = datos.estado)
        return equipos[i]
    }

    override suspend fun eliminar(id: Long): Response<Unit> {
        red()
        equipos.removeAll { it.id == id }
        return Response.success(Unit)
    }

    override suspend fun catalogo(busqueda: String?, disponible: Boolean?): CatalogoDto {
        red()
        return CatalogoDto(equipos.map {
            EquipoPracticaDto(it.id, "${it.tipo} ${it.marca}", it.estado == "DISPONIBLE", it.ubicacion,
                it.codigoInterno, it.tipo, it.estado)
        })
    }

    override suspend fun detalleCatalogo(id: Long): EquipoPracticaDto {
        red()
        val e = equipos.firstOrNull { it.id == id } ?: throw errorHttp(404, "El registro que buscas no está en el catálogo.")
        return EquipoPracticaDto(e.id, "${e.tipo} ${e.marca}", e.estado == "DISPONIBLE", e.ubicacion, e.codigoInterno, e.tipo, e.estado)
    }
}

class PrestamosApiFalsa : RedFalsa(), PrestamosApi {
    val prestamos = mutableListOf<PrestamoDto>()
    private var siguienteId = 1L

    override suspend fun listar(docenteId: Long?, equipoId: Long?, activos: Boolean?): List<PrestamoDto> {
        red()
        return prestamos.filter {
            (docenteId == null || it.docenteId == docenteId) &&
                (equipoId == null || it.equipoId == equipoId) &&
                (activos != true || it.estado == "RESERVADO" || it.estado == "RETIRADO")
        }
    }

    override suspend fun obtener(id: Long): PrestamoDto {
        red()
        return prestamos.firstOrNull { it.id == id } ?: throw errorHttp(404, "El préstamo no existe")
    }

    override suspend fun foto(id: Long): FotoDto { red(); return FotoDto(null) }

    override suspend fun reservar(datos: ReservaBody): PrestamoDto {
        red()
        return PrestamoDto(
            id = siguienteId++, equipoId = datos.equipoId, equipoDescripcion = "Notebook Lenovo · NTB-001",
            equipoTipo = "Notebook", docenteId = datos.docenteId, docenteNombre = "Carlos Rojas",
            curso = datos.curso, inicio = datos.inicio, fin = datos.fin, estado = "RESERVADO"
        ).also { prestamos += it }
    }

    private fun cambiar(id: Long, cambio: (PrestamoDto) -> PrestamoDto): PrestamoDto {
        red()
        val i = prestamos.indexOfFirst { it.id == id }
        prestamos[i] = cambio(prestamos[i])
        return prestamos[i]
    }

    override suspend fun cancelar(id: Long, datos: AccionDocenteBody) = cambiar(id) { it.copy(estado = "CANCELADO") }
    override suspend fun entregar(id: Long) = cambiar(id) { it.copy(estado = "RETIRADO", retiro = it.inicio) }
    override suspend fun confirmarRetiro(id: Long, datos: AccionDocenteBody) = cambiar(id) { it.copy(confirmaRetiro = it.inicio) }
    override suspend fun confirmarDevolucion(id: Long, datos: AccionDocenteBody) = cambiar(id) { it.copy(confirmaDevolucion = it.fin) }
    override suspend fun devolver(id: Long, datos: DevolucionBody) = cambiar(id) {
        it.copy(estado = "DEVUELTO", devolucion = it.fin, estadoDevolucion = datos.estadoDevolucion,
            observaciones = datos.observaciones, tieneFoto = datos.fotoBase64 != null)
    }

    override suspend fun cancelarReservasDeEquipo(equipoId: Long): CanceladasDto {
        red()
        var n = 0
        prestamos.replaceAll { if (it.equipoId == equipoId && it.estado == "RESERVADO") { n++; it.copy(estado = "CANCELADO") } else it }
        return CanceladasDto(n)
    }
}
