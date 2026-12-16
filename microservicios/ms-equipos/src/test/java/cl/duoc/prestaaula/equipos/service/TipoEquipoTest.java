package cl.duoc.prestaaula.equipos.service;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TipoEquipoTest {

    @ParameterizedTest
    @CsvSource({
            "Notebook de aula, Notebook",
            "Proyector, Proyector",
            "Cámara web, Cámara",
            "Tablet Samsung, Tablet",
            "Cable HDMI 3m, Cable HDMI",
            "Pizarra, Otro"
    })
    void deduceElTipoDesdeElNombre(String nombre, String esperado) {
        assertEquals(esperado, TipoEquipo.inferir(nombre));
    }
}
