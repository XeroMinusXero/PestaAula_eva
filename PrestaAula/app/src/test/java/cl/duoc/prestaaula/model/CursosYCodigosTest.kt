package cl.duoc.prestaaula.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Cursos de básica (1°A a 8°C) y siguiente código libre del inventario. */
class CursosYCodigosTest {

    @Test fun hayVeinticuatroCursosDePrimeroAOctavo() {
        assertEquals(24, CURSOS.size)
        assertEquals("1°A", CURSOS.first())
        assertEquals("8°C", CURSOS.last())
        assertEquals(listOf("5°A", "5°B", "5°C"), CURSOS.filter { it.startsWith("5°") })
    }

    @Test fun nombreDelCursoEnPalabras() {
        assertEquals("Quinto básico A", nombreCurso("5°A"))
        assertEquals("Octavo básico C", nombreCurso("8°C"))
    }

    @Test fun siguienteCodigoSigueAlMayorDelTipo() {
        val registrados = listOf("NTB-001", "ntb-002 ", "NTB-004", "PRY-009", "NTB-X")
        assertEquals("NTB-005", siguienteCodigo("Notebook", registrados))
        assertEquals("PRY-010", siguienteCodigo("Proyector", registrados))
    }

    @Test fun primerCodigoDeUnTipoSinEquipos() {
        assertEquals("CAM-001", siguienteCodigo("Cámara", emptyList()))
        assertEquals("HDMI-001", siguienteCodigo("Cable HDMI", listOf("NTB-001")))
    }
}
