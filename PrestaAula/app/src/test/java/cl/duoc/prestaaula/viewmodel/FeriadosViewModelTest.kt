package cl.duoc.prestaaula.viewmodel

import cl.duoc.prestaaula.model.Feriado
import cl.duoc.prestaaula.repository.FeriadoRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate

/** Pantalla de feriados: carga por año, error sin conexión y próximo feriado destacado. */
@OptIn(ExperimentalCoroutinesApi::class)
class FeriadosViewModelTest {

    private val repo = mockk<FeriadoRepository>()

    @BeforeEach fun setUp() = Dispatchers.setMain(StandardTestDispatcher())
    @AfterEach fun tearDown() = Dispatchers.resetMain()

    @Test fun cargaLaListaDelAnioElegido() = runTest {
        val navidad = Feriado(LocalDate.of(2030, 12, 25), "Navidad")
        coEvery { repo.feriados(2030) } returns listOf(navidad)
        val vm = FeriadosViewModel(repo)

        vm.cargar(2030)
        advanceUntilIdle()

        assertEquals(2030, vm.ui.value.anio)
        assertEquals(listOf(navidad), vm.ui.value.feriados)
        assertNull(vm.ui.value.error)
    }

    @Test fun sinConexionMuestraErrorYListaVacia() = runTest {
        coEvery { repo.feriados(any()) } throws IllegalStateException("No se pudo conectar con la API de feriados")
        val vm = FeriadosViewModel(repo)

        vm.cargar(2030)
        advanceUntilIdle()

        assertEquals("No se pudo conectar con la API de feriados", vm.ui.value.error)
        assertEquals(emptyList<Feriado>(), vm.ui.value.feriados)
    }

    @Test fun proximoFeriadoEsElPrimeroDesdeHoy() {
        val hoy = LocalDate.now()
        val ui = FeriadosUi(
            feriados = listOf(
                Feriado(hoy.minusDays(10), "Pasado"),
                Feriado(hoy.plusDays(5), "Próximo"),
                Feriado(hoy.plusDays(30), "Después")
            )
        )
        assertEquals("Próximo", ui.proximo?.nombre)
    }
}
