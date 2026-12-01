package cl.duoc.prestaaula.equipos.service;

import cl.duoc.prestaaula.equipos.dto.EquipoRequest;
import cl.duoc.prestaaula.equipos.exception.RecursoNoEncontradoException;
import cl.duoc.prestaaula.equipos.exception.ReglaNegocioException;
import cl.duoc.prestaaula.equipos.model.Equipo;
import cl.duoc.prestaaula.equipos.model.EstadoEquipo;
import cl.duoc.prestaaula.equipos.repository.EquipoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias del servicio de equipos.
 * El repositorio (la base de datos) se simula con Mockito: no se necesita MySQL.
 */
@ExtendWith(MockitoExtension.class)
class EquipoServiceTest {

    @Mock
    private EquipoRepository repository;

    @InjectMocks
    private EquipoService service;

    private Equipo equipo(EstadoEquipo estado) {
        Equipo e = new Equipo("NTB-001", "Notebook", "Lenovo");
        e.setId(1L);
        e.setEstado(estado);
        return e;
    }

    @Test
    void crearEquipoNormalizaElCodigoAMayusculas() {
        when(repository.existsByCodigoInterno("NTB-010")).thenReturn(false);
        when(repository.save(any(Equipo.class))).thenAnswer(inv -> inv.getArgument(0));

        Equipo creado = service.crear(new EquipoRequest("  ntb-010 ", "Notebook", " Lenovo "));

        assertEquals("NTB-010", creado.getCodigoInterno());
        assertEquals("Lenovo", creado.getMarca());
        assertEquals(EstadoEquipo.DISPONIBLE, creado.getEstado());
    }

    @Test
    void codigoDuplicadoEsRechazado() {
        when(repository.existsByCodigoInterno("NTB-001")).thenReturn(true);

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> service.crear(new EquipoRequest("NTB-001", "Notebook", "HP")));

        assertEquals("Ya existe un equipo con el código NTB-001", error.getMessage());
        verify(repository, never()).save(any());
    }

    @Test
    void obtenerEquipoInexistenteLanzaNoEncontrado() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> service.obtener(99L));
    }

    @Test
    void equipoDisponiblePuedeIrAMantencion() {
        when(repository.findById(1L)).thenReturn(Optional.of(equipo(EstadoEquipo.DISPONIBLE)));
        when(repository.save(any(Equipo.class))).thenAnswer(inv -> inv.getArgument(0));

        Equipo actualizado = service.cambiarEstado(1L, EstadoEquipo.EN_MANTENCION);

        assertEquals(EstadoEquipo.EN_MANTENCION, actualizado.getEstado());
    }

    @Test
    void estadoPrestadoNoSePuedeAsignarManualmente() {
        when(repository.findById(1L)).thenReturn(Optional.of(equipo(EstadoEquipo.DISPONIBLE)));

        assertThrows(ReglaNegocioException.class,
                () -> service.cambiarEstado(1L, EstadoEquipo.PRESTADO));
        verify(repository, never()).save(any());
    }

    @Test
    void equipoPrestadoNoSePuedeEliminar() {
        when(repository.findById(1L)).thenReturn(Optional.of(equipo(EstadoEquipo.PRESTADO)));

        assertThrows(ReglaNegocioException.class, () -> service.eliminar(1L));
        verify(repository, never()).delete(any());
    }

    @Test
    void equipoDisponibleSeElimina() {
        Equipo existente = equipo(EstadoEquipo.DISPONIBLE);
        when(repository.findById(1L)).thenReturn(Optional.of(existente));

        service.eliminar(1L);

        verify(repository).delete(existente);
    }
}
