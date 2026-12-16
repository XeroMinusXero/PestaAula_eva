package cl.duoc.prestaaula.prestamos.service;

import cl.duoc.prestaaula.prestamos.model.EstadoPrestamo;
import cl.duoc.prestaaula.prestamos.model.Prestamo;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReglasReservaTest {

    private final LocalDateTime ocho = LocalDateTime.of(2026, 12, 14, 8, 0);

    private Prestamo prestamo(EstadoPrestamo estado, LocalDateTime inicio, LocalDateTime fin) {
        Prestamo p = new Prestamo();
        p.setEstado(estado);
        p.setInicio(inicio);
        p.setFin(fin);
        return p;
    }

    @Test
    void bloquesContiguosNoChocan() {
        assertFalse(ReglasReserva.seSolapan(ocho, ocho.plusMinutes(45), ocho.plusMinutes(45), ocho.plusMinutes(90)));
    }

    @Test
    void bloquesQueSeCrucanChocan() {
        assertTrue(ReglasReserva.seSolapan(ocho, ocho.plusMinutes(90), ocho.plusMinutes(45), ocho.plusMinutes(120)));
    }

    @Test
    void unEquipoRetiradoSiempreBloquea() {
        Prestamo enUso = prestamo(EstadoPrestamo.RETIRADO, ocho.minusDays(1), ocho.minusDays(1).plusHours(1));
        assertTrue(ReglasReserva.hayChoque(ocho.plusDays(2), ocho.plusDays(2).plusHours(1), List.of(enUso)));
    }

    @Test
    void unaReservaEnOtroHorarioNoBloquea() {
        Prestamo otra = prestamo(EstadoPrestamo.RESERVADO, ocho.plusHours(3), ocho.plusHours(4));
        assertFalse(ReglasReserva.hayChoque(ocho, ocho.plusMinutes(45), List.of(otra)));
    }
}
