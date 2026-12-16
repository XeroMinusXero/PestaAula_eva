package cl.duoc.prestaaula.equipos.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CodigosEquipoTest {

    @Test
    void sigueAlMayorDelTipo() {
        assertEquals("NTB-005", CodigosEquipo.siguiente("Notebook", List.of("NTB-001", "ntb-002 ", "NTB-004", "PRY-009")));
    }

    @Test
    void primerCodigoDeUnTipoNuevo() {
        assertEquals("CAM-001", CodigosEquipo.siguiente("Cámara", List.of()));
        assertEquals("OTR-001", CodigosEquipo.siguiente("Pizarra", List.of()));
    }
}
