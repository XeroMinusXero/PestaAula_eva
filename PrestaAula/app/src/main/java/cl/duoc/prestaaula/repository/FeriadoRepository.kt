package cl.duoc.prestaaula.repository

import cl.duoc.prestaaula.data.remote.FeriadosApi
import cl.duoc.prestaaula.data.remote.llamarServicio
import cl.duoc.prestaaula.model.Feriado
import java.time.LocalDate

/**
 * Feriados de Chile desde la API externa Nager.Date.
 * Se guardan en memoria por año para no repetir la misma consulta.
 */
class FeriadoRepository(private val api: FeriadosApi) {

    private val cache = mutableMapOf<Int, List<Feriado>>()

    suspend fun feriados(anio: Int): List<Feriado> = cache[anio] ?: llamarServicio("la API de feriados") {
        api.feriadosDeChile(anio)
            .filter { it.global != false } // solo feriados nacionales
            .mapNotNull { dto -> dto.date?.let { Feriado(LocalDate.parse(it), dto.localName ?: dto.name.orEmpty()) } }
            .sortedBy { it.fecha }
    }.also { cache[anio] = it }

    /** Devuelve el feriado de esa fecha, o null si es un día hábil. */
    suspend fun buscar(fecha: LocalDate): Feriado? = feriados(fecha.year).firstOrNull { it.fecha == fecha }
}
