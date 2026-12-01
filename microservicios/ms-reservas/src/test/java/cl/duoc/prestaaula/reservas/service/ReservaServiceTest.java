package cl.duoc.prestaaula.reservas.service;

import cl.duoc.prestaaula.reservas.client.EquipoClient;
import cl.duoc.prestaaula.reservas.dto.EquipoRemoto;
import cl.duoc.prestaaula.reservas.dto.ReservaRequest;
import cl.duoc.prestaaula.reservas.exception.RecursoNoEncontradoException;
import cl.duoc.prestaaula.reservas.exception.ReglaNegocioException;
import cl.duoc.prestaaula.reservas.model.EstadoReserva;
import cl.duoc.prestaaula.reservas.model.Reserva;
import cl.duoc.prestaaula.reservas.repository.ReservaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias de las reglas de reserva del servidor.
 * Se simulan con Mockito la base de datos (ReservaRepository) y el otro microservicio (EquipoClient).
 */
@ExtendWith(MockitoExtension.class)
class ReservaServiceTest {

    @Mock
    private ReservaRepository repository;

    @Mock
    private EquipoClient equipoClient;

    @InjectMocks
    private ReservaService service;

    private final LocalDate manana = LocalDate.now().plusDays(1);
    private final LocalDateTime ocho = LocalDateTime.of(manana, LocalTime.of(8, 0));
    private final LocalDateTime ochoCuarentaCinco = LocalDateTime.of(manana, LocalTime.of(8, 45));
    private final LocalDateTime nueveTreinta = LocalDateTime.of(manana, LocalTime.of(9, 30));

    private ReservaRequest solicitud(LocalDateTime inicio, LocalDateTime fin) {
        return new ReservaRequest(1L, "carlos@colegiomp.cl", "5°A", inicio, fin);
    }

    private Reserva existente(LocalDateTime inicio, LocalDateTime fin) {
        return new Reserva(1L, "ana@colegiomp.cl", "6°B", inicio, fin);
    }

    // ---------- Regla de solapamiento (sin mocks) ----------

    @Test
    void horariosQueSeCruzanSeSolapan() {
        assertTrue(ReservaService.seSolapan(ocho, nueveTreinta, ochoCuarentaCinco, nueveTreinta));
    }

    @Test
    void bloqueQueTerminaCuandoEmpiezaOtroNoSeSolapa() {
        assertFalse(ReservaService.seSolapan(ocho, ochoCuarentaCinco, ochoCuarentaCinco, nueveTreinta));
    }

    // ---------- Creación de reservas ----------

    @Test
    void reservaValidaSeGuardaConEstadoReservado() {
        when(equipoClient.obtener(1L)).thenReturn(new EquipoRemoto(1L, "NTB-001", "DISPONIBLE"));
        when(repository.findByEquipoIdAndEstado(1L, EstadoReserva.RESERVADO)).thenReturn(List.of());
        when(repository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));

        Reserva creada = service.crear(solicitud(ocho, ochoCuarentaCinco));

        assertEquals(EstadoReserva.RESERVADO, creada.getEstado());
        assertEquals("carlos@colegiomp.cl", creada.getDocenteCorreo());
    }

    @Test
    void reservasSuperpuestasGeneranConflicto() {
        when(equipoClient.obtener(1L)).thenReturn(new EquipoRemoto(1L, "NTB-001", "DISPONIBLE"));
        when(repository.findByEquipoIdAndEstado(1L, EstadoReserva.RESERVADO))
                .thenReturn(List.of(existente(ochoCuarentaCinco, nueveTreinta)));

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> service.crear(solicitud(ocho, nueveTreinta)));

        assertEquals("El equipo ya está reservado en ese horario", error.getMessage());
        verify(repository, never()).save(any());
    }

    @Test
    void reservaConsecutivaNoGeneraConflicto() {
        when(equipoClient.obtener(1L)).thenReturn(new EquipoRemoto(1L, "NTB-001", "DISPONIBLE"));
        when(repository.findByEquipoIdAndEstado(1L, EstadoReserva.RESERVADO))
                .thenReturn(List.of(existente(ocho, ochoCuarentaCinco)));
        when(repository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));

        Reserva creada = service.crear(solicitud(ochoCuarentaCinco, nueveTreinta));

        assertEquals(ochoCuarentaCinco, creada.getInicio());
    }

    @Test
    void horarioInvalidoSeRechazaSinConsultarAEquipos() {
        assertThrows(ReglaNegocioException.class, () -> service.crear(solicitud(nueveTreinta, ocho)));
        verifyNoInteractions(equipoClient);
    }

    @Test
    void reservaEnElPasadoEsRechazada() {
        LocalDateTime ayer = LocalDateTime.of(LocalDate.now().minusDays(1), LocalTime.of(8, 0));

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> service.crear(solicitud(ayer, ayer.plusMinutes(45))));

        assertEquals("La reserva debe empezar en el futuro", error.getMessage());
    }

    @Test
    void equipoInexistenteEsRechazado() {
        when(equipoClient.obtener(1L)).thenReturn(null);

        assertThrows(RecursoNoEncontradoException.class, () -> service.crear(solicitud(ocho, ochoCuarentaCinco)));
    }

    @Test
    void equipoEnMantencionEsRechazado() {
        when(equipoClient.obtener(1L)).thenReturn(new EquipoRemoto(1L, "NTB-001", "EN_MANTENCION"));

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> service.crear(solicitud(ocho, ochoCuarentaCinco)));

        assertEquals("El equipo está en mantención", error.getMessage());
    }

    // ---------- Cancelación ----------

    @Test
    void cancelarCambiaElEstadoACancelado() {
        Reserva reserva = existente(ocho, ochoCuarentaCinco);
        when(repository.findById(5L)).thenReturn(Optional.of(reserva));
        when(repository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));

        assertEquals(EstadoReserva.CANCELADO, service.cancelar(5L).getEstado());
    }

    @Test
    void cancelarDosVecesEsRechazado() {
        Reserva reserva = existente(ocho, ochoCuarentaCinco);
        reserva.setEstado(EstadoReserva.CANCELADO);
        when(repository.findById(5L)).thenReturn(Optional.of(reserva));

        assertThrows(ReglaNegocioException.class, () -> service.cancelar(5L));
    }
}
