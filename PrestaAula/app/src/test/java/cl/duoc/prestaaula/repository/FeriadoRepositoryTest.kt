package cl.duoc.prestaaula.repository

import cl.duoc.prestaaula.data.remote.FeriadoDto
import cl.duoc.prestaaula.data.remote.FeriadosApi
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException
import java.time.LocalDate

/**
 * API externa de feriados (Nager.Date). La interfaz Retrofit se simula con MockK:
 * no se necesita internet para probar.
 */
class FeriadoRepositoryTest {

    private val feriadosApi = mockk<FeriadosApi>()

    @Test fun buscarDevuelveElFeriadoNacionalDeEsaFecha() = runTest {
        coEvery { feriadosApi.feriadosDeChile(2030) } returns listOf(
            FeriadoDto("2030-12-25", "Navidad", "Christmas Day", true)
        )

        val feriado = FeriadoRepository(feriadosApi).buscar(LocalDate.of(2030, 12, 25))

        assertEquals("Navidad", feriado?.nombre)
    }

    @Test fun diaHabilNoEsFeriado() = runTest {
        coEvery { feriadosApi.feriadosDeChile(2030) } returns listOf(
            FeriadoDto("2030-12-25", "Navidad", "Christmas Day", true)
        )

        assertNull(FeriadoRepository(feriadosApi).buscar(LocalDate.of(2030, 12, 26)))
    }

    @Test fun feriadosRegionalesSeIgnoran() = runTest {
        coEvery { feriadosApi.feriadosDeChile(2030) } returns listOf(
            FeriadoDto("2030-06-07", "Asalto y Toma del Morro de Arica", "Assault and Capture of Cape Arica", false)
        )

        assertNull(FeriadoRepository(feriadosApi).buscar(LocalDate.of(2030, 6, 7)))
    }

    @Test fun losFeriadosDeUnAnioSeConsultanUnaSolaVez() = runTest {
        coEvery { feriadosApi.feriadosDeChile(2030) } returns emptyList()
        val repo = FeriadoRepository(feriadosApi)

        repo.buscar(LocalDate.of(2030, 3, 1))
        repo.buscar(LocalDate.of(2030, 4, 1))

        coVerify(exactly = 1) { feriadosApi.feriadosDeChile(2030) }
    }

    @Test fun sinConexionMuestraMensajeEntendible() = runTest {
        coEvery { feriadosApi.feriadosDeChile(any()) } throws IOException("Unable to resolve host")

        val error = runCatching { FeriadoRepository(feriadosApi).feriados(2030) }.exceptionOrNull()

        assertTrue(error!!.message!!.startsWith("No se pudo conectar con la API de feriados"))
    }
}
