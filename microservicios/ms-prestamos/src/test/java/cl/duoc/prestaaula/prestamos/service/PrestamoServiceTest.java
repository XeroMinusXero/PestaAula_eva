package cl.duoc.prestaaula.prestamos.service;

import cl.duoc.prestaaula.prestamos.client.EquipoClient;
import cl.duoc.prestaaula.prestamos.client.FeriadoClient;
import cl.duoc.prestaaula.prestamos.client.UsuarioClient;
import cl.duoc.prestaaula.prestamos.dto.BloqueRemoto;
import cl.duoc.prestaaula.prestamos.dto.DevolucionRequest;
import cl.duoc.prestaaula.prestamos.dto.EquipoRemoto;
import cl.duoc.prestaaula.prestamos.dto.ReservaRequest;
import cl.duoc.prestaaula.prestamos.dto.UsuarioRemoto;
import cl.duoc.prestaaula.prestamos.exception.ReglaNegocioException;
import cl.duoc.prestaaula.prestamos.model.EstadoDevolucion;
import cl.duoc.prestaaula.prestamos.model.EstadoPrestamo;
import cl.duoc.prestaaula.prestamos.model.Prestamo;
import cl.duoc.prestaaula.prestamos.repository.PrestamoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Reglas de préstamo con los otros servicios simulados (Mockito) y un reloj fijo:
 * "hoy" es el viernes 11/12/2026 a las 10:00, así las pruebas no dependen de la fecha real.
 */
@ExtendWith(MockitoExtension.class)
class PrestamoServiceTest {

    @Mock private PrestamoRepository repository;
    @Mock private EquipoClient equipos;
    @Mock private UsuarioClient usuarios;
    @Mock private FeriadoClient feriados;

    private PrestamoService service;

    /** Lunes 14/12/2026, bloques 1 y 2 (08:00 - 09:30). */
    private final LocalDateTime inicio = LocalDateTime.of(2026, 12, 14, 8, 0);
    private final LocalDateTime fin = LocalDateTime.of(2026, 12, 14, 9, 30);
    private final ReservaRequest reserva = new ReservaRequest(1L, 2L, " 5°A ", inicio, fin);

    @BeforeEach
    void preparar() {
        Clock reloj = Clock.fixed(LocalDateTime.of(2026, 12, 11, 10, 0)
                .atZone(ZoneId.of("America/Santiago")).toInstant(), ZoneId.of("America/Santiago"));
        service = new PrestamoService(repository, equipos, usuarios, feriados, reloj);
    }

    private void escenarioValido() {
        when(feriados.feriadoEn(inicio.toLocalDate())).thenReturn(Optional.empty());
        when(usuarios.obtener(2L)).thenReturn(new UsuarioRemoto(2L, "Carlos Rojas", "DOCENTE"));
        when(usuarios.horario(2L)).thenReturn(List.of(new BloqueRemoto(1, 0), new BloqueRemoto(1, 1)));
        when(equipos.obtener(1L)).thenReturn(new EquipoRemoto(1L, "NTB-001", "Notebook", "Lenovo", "DISPONIBLE"));
    }

    private Prestamo prestamo(EstadoPrestamo estado) {
        Prestamo p = new Prestamo();
        p.setId(10L);
        p.setEquipoId(1L);
        p.setDocenteId(2L);
        p.setInicio(inicio);
        p.setFin(fin);
        p.setEstado(estado);
        return p;
    }

    @Test
    void reservaValidaGuardaCopiaDeDocenteYEquipo() {
        escenarioValido();
        when(repository.findByEquipoIdAndEstadoIn(eq(1L), anyList())).thenReturn(List.of());
        when(repository.save(any(Prestamo.class))).thenAnswer(inv -> inv.getArgument(0));

        Prestamo p = service.crear(reserva);

        assertEquals(EstadoPrestamo.RESERVADO, p.getEstado());
        assertEquals("Carlos Rojas", p.getDocenteNombre());
        assertEquals("Notebook Lenovo · NTB-001", p.getEquipoDescripcion());
        assertEquals("5°A", p.getCurso());
    }

    @Test
    void reservaEnFeriadoEsRechazadaConElNombre() {
        when(feriados.feriadoEn(inicio.toLocalDate())).thenReturn(Optional.of("Día de prueba"));

        ReglaNegocioException e = assertThrows(ReglaNegocioException.class, () -> service.crear(reserva));

        assertEquals("El 14/12/2026 es feriado (Día de prueba). No hay clases.", e.getMessage());
        verify(repository, never()).save(any());
    }

    @Test
    void horarioQueYaComenzoEsRechazado() {
        ReservaRequest pasada = new ReservaRequest(1L, 2L, "5°A",
                LocalDateTime.of(2026, 12, 11, 8, 0), LocalDateTime.of(2026, 12, 11, 8, 45));

        assertThrows(ReglaNegocioException.class, () -> service.crear(pasada));
    }

    @Test
    void horarioInvertidoEsRechazado() {
        assertThrows(ReglaNegocioException.class,
                () -> service.crear(new ReservaRequest(1L, 2L, "5°A", fin, inicio)));
    }

    @Test
    void unEncargadoNoPuedeReservar() {
        when(feriados.feriadoEn(any())).thenReturn(Optional.empty());
        when(usuarios.obtener(2L)).thenReturn(new UsuarioRemoto(2L, "Marta Soto", "ENCARGADO_CRA"));

        ReglaNegocioException e = assertThrows(ReglaNegocioException.class, () -> service.crear(reserva));
        assertEquals("Solo los docentes pueden reservar", e.getMessage());
    }

    @Test
    void bloqueFueraDelHorarioDocenteEsRechazado() {
        when(feriados.feriadoEn(any())).thenReturn(Optional.empty());
        when(usuarios.obtener(2L)).thenReturn(new UsuarioRemoto(2L, "Ana Pérez", "DOCENTE"));
        when(usuarios.horario(2L)).thenReturn(List.of(new BloqueRemoto(1, 0)));

        ReglaNegocioException e = assertThrows(ReglaNegocioException.class, () -> service.crear(reserva));
        assertTrue(e.getMessage().startsWith("Ese horario no figura en tu disponibilidad docente"));
    }

    @Test
    void horaQueNoEsDeBloqueEsRechazada() {
        when(feriados.feriadoEn(any())).thenReturn(Optional.empty());
        when(usuarios.obtener(2L)).thenReturn(new UsuarioRemoto(2L, "Carlos Rojas", "DOCENTE"));

        assertThrows(ReglaNegocioException.class, () -> service.crear(
                new ReservaRequest(1L, 2L, "5°A", inicio.plusMinutes(10), fin)));
    }

    @Test
    void equipoEnMantencionEsRechazado() {
        escenarioValido();
        when(equipos.obtener(1L)).thenReturn(new EquipoRemoto(1L, "NTB-001", "Notebook", "Lenovo", "EN_MANTENCION"));

        assertThrows(ReglaNegocioException.class, () -> service.crear(reserva));
    }

    @Test
    void choqueConOtraReservaEsRechazado() {
        escenarioValido();
        Prestamo otra = prestamo(EstadoPrestamo.RESERVADO);
        otra.setInicio(inicio.plusMinutes(45));
        otra.setFin(fin.plusMinutes(45));
        when(repository.findByEquipoIdAndEstadoIn(eq(1L), anyList())).thenReturn(List.of(otra));

        ReglaNegocioException e = assertThrows(ReglaNegocioException.class, () -> service.crear(reserva));
        assertEquals("El equipo ya está reservado o permanece prestado", e.getMessage());
    }

    @Test
    void entregarCambiaEstadoYAvisaAEquipos() {
        when(repository.findById(10L)).thenReturn(Optional.of(prestamo(EstadoPrestamo.RESERVADO)));
        when(repository.save(any(Prestamo.class))).thenAnswer(inv -> inv.getArgument(0));

        Prestamo p = service.entregar(10L);

        assertEquals(EstadoPrestamo.RETIRADO, p.getEstado());
        assertNotNull(p.getRetiro());
        verify(equipos).entregar(1L);
    }

    @Test
    void noSeEntregaUnaReservaCancelada() {
        when(repository.findById(10L)).thenReturn(Optional.of(prestamo(EstadoPrestamo.CANCELADO)));

        assertThrows(ReglaNegocioException.class, () -> service.entregar(10L));
        verify(equipos, never()).entregar(anyLong());
    }

    @Test
    void otroDocenteNoPuedeCancelar() {
        when(repository.findById(10L)).thenReturn(Optional.of(prestamo(EstadoPrestamo.RESERVADO)));

        assertThrows(ReglaNegocioException.class, () -> service.cancelar(10L, 99L));
    }

    @Test
    void confirmarDevolucionExigeRetiroConfirmado() {
        when(repository.findById(10L)).thenReturn(Optional.of(prestamo(EstadoPrestamo.RETIRADO)));

        assertThrows(ReglaNegocioException.class, () -> service.confirmarDevolucion(10L, 2L));
    }

    @Test
    void recibirSinConfirmacionDelDocenteEsRechazado() {
        when(repository.findById(10L)).thenReturn(Optional.of(prestamo(EstadoPrestamo.RETIRADO)));

        ReglaNegocioException e = assertThrows(ReglaNegocioException.class, () -> service.devolver(10L,
                new DevolucionRequest(EstadoDevolucion.BUEN_ESTADO, "", null)));
        assertEquals("El docente debe confirmar la devolución antes de recibirla", e.getMessage());
    }

    @Test
    void danoSinDescripcionEsRechazado() {
        Prestamo p = prestamo(EstadoPrestamo.RETIRADO);
        p.setConfirmaRetiro(inicio);
        p.setConfirmaDevolucion(fin);
        when(repository.findById(10L)).thenReturn(Optional.of(p));

        assertThrows(ReglaNegocioException.class, () -> service.devolver(10L,
                new DevolucionRequest(EstadoDevolucion.DANADO, "mal", null)));
        verify(equipos, never()).recibir(anyLong(), anyBoolean());
    }

    @Test
    void devolucionDanadaDejaMantencionYCancelaPendientes() {
        Prestamo p = prestamo(EstadoPrestamo.RETIRADO);
        p.setConfirmaRetiro(inicio);
        p.setConfirmaDevolucion(fin);
        Prestamo pendiente = prestamo(EstadoPrestamo.RESERVADO);
        pendiente.setId(11L);
        when(repository.findById(10L)).thenReturn(Optional.of(p));
        when(repository.save(any(Prestamo.class))).thenAnswer(inv -> inv.getArgument(0));
        when(repository.findByEquipoIdAndEstado(1L, EstadoPrestamo.RESERVADO))
                .thenReturn(new ArrayList<>(List.of(pendiente)));

        Prestamo devuelto = service.devolver(10L,
                new DevolucionRequest(EstadoDevolucion.DANADO, "Pantalla trizada", "aGVsbG8="));

        verify(equipos).recibir(1L, true);
        assertEquals(EstadoPrestamo.DEVUELTO, devuelto.getEstado());
        assertTrue(devuelto.isTieneFoto());
        assertEquals(EstadoPrestamo.CANCELADO, pendiente.getEstado());
    }

    @Test
    void devolucionEnBuenEstadoNoCancelaNada() {
        Prestamo p = prestamo(EstadoPrestamo.RETIRADO);
        p.setConfirmaRetiro(inicio);
        p.setConfirmaDevolucion(fin);
        when(repository.findById(10L)).thenReturn(Optional.of(p));
        when(repository.save(any(Prestamo.class))).thenAnswer(inv -> inv.getArgument(0));

        Prestamo devuelto = service.devolver(10L, new DevolucionRequest(EstadoDevolucion.BUEN_ESTADO, null, null));

        verify(equipos).recibir(1L, false);
        assertFalse(devuelto.isTieneFoto());
        verify(repository, never()).findByEquipoIdAndEstado(anyLong(), any());
    }

    @Test
    void cancelarReservasDeEquipoSoloTocaLasPendientes() {
        Prestamo pendiente = prestamo(EstadoPrestamo.RESERVADO);
        when(repository.findByEquipoIdAndEstado(1L, EstadoPrestamo.RESERVADO)).thenReturn(List.of(pendiente));

        int canceladas = service.cancelarReservasDeEquipo(1L);

        assertEquals(1, canceladas);
        assertEquals(EstadoPrestamo.CANCELADO, pendiente.getEstado());
    }
}
