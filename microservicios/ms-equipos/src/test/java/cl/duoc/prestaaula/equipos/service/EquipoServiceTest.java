package cl.duoc.prestaaula.equipos.service;

import cl.duoc.prestaaula.equipos.dto.EquipoRequest;
import cl.duoc.prestaaula.equipos.exception.RecursoNoEncontradoException;
import cl.duoc.prestaaula.equipos.exception.ReglaNegocioException;
import cl.duoc.prestaaula.equipos.model.Equipo;
import cl.duoc.prestaaula.equipos.model.EstadoEquipo;
import cl.duoc.prestaaula.equipos.model.RemotoDescartado;
import cl.duoc.prestaaula.equipos.repository.EquipoRepository;
import cl.duoc.prestaaula.equipos.repository.RemotoDescartadoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias del inventario. El repositorio (MySQL) se simula con Mockito.
 */
@ExtendWith(MockitoExtension.class)
class EquipoServiceTest {

    @Mock
    private EquipoRepository repository;

    @Mock
    private RemotoDescartadoRepository descartados;

    @InjectMocks
    private EquipoService service;

    private Equipo equipo(EstadoEquipo estado) {
        Equipo e = new Equipo("NTB-001", "Notebook", "Lenovo", "Carro de notebooks");
        e.setId(1L);
        e.setEstado(estado);
        return e;
    }

    @Test
    void crearNormalizaCodigoYLimpiaUbicacionVacia() {
        when(repository.existsByCodigoInterno("NTB-010")).thenReturn(false);
        when(repository.save(any(Equipo.class))).thenAnswer(inv -> inv.getArgument(0));

        Equipo creado = service.crear(new EquipoRequest("  ntb-010 ", "Notebook", " Lenovo ", "   "));

        assertEquals("NTB-010", creado.getCodigoInterno());
        assertEquals("Lenovo", creado.getMarca());
        assertNull(creado.getUbicacion());
        assertEquals(EstadoEquipo.DISPONIBLE, creado.getEstado());
    }

    @Test
    void codigoDuplicadoEsRechazado() {
        when(repository.existsByCodigoInterno("NTB-001")).thenReturn(true);

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> service.crear(new EquipoRequest("NTB-001", "Notebook", "HP", null)));

        assertEquals("Ya existe un equipo con el código NTB-001", error.getMessage());
        verify(repository, never()).save(any());
    }

    @Test
    void editarCambiaDatosYUbicacion() {
        Equipo e = equipo(EstadoEquipo.DISPONIBLE);
        when(repository.findById(1L)).thenReturn(Optional.of(e));
        when(repository.existsByCodigoInternoAndIdNot("NTB-001", 1L)).thenReturn(false);
        when(repository.save(any(Equipo.class))).thenAnswer(inv -> inv.getArgument(0));

        Equipo editado = service.actualizar(1L, new EquipoRequest("ntb-001", "Notebook", "Asus", "Sala 3"));

        assertEquals("Asus", editado.getMarca());
        assertEquals("Sala 3", editado.getUbicacion());
    }

    @Test
    void editarConCodigoDeOtroEquipoEsRechazado() {
        when(repository.findById(1L)).thenReturn(Optional.of(equipo(EstadoEquipo.DISPONIBLE)));
        when(repository.existsByCodigoInternoAndIdNot("PRY-001", 1L)).thenReturn(true);

        assertThrows(ReglaNegocioException.class,
                () -> service.actualizar(1L, new EquipoRequest("PRY-001", "Notebook", "HP", null)));
        verify(repository, never()).save(any());
    }

    @Test
    void obtenerEquipoInexistenteLanzaNoEncontrado() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> service.obtener(99L));
    }

    @Test
    void noSePuedeMarcarPrestadoManualmente() {
        when(repository.findById(1L)).thenReturn(Optional.of(equipo(EstadoEquipo.DISPONIBLE)));

        assertThrows(ReglaNegocioException.class, () -> service.cambiarEstado(1L, EstadoEquipo.PRESTADO));
    }

    @Test
    void entregarPasaDeDisponibleAPrestado() {
        when(repository.findById(1L)).thenReturn(Optional.of(equipo(EstadoEquipo.DISPONIBLE)));
        when(repository.save(any(Equipo.class))).thenAnswer(inv -> inv.getArgument(0));

        assertEquals(EstadoEquipo.PRESTADO, service.entregar(1L).getEstado());
    }

    @Test
    void entregarEquipoEnMantencionEsRechazado() {
        when(repository.findById(1L)).thenReturn(Optional.of(equipo(EstadoEquipo.EN_MANTENCION)));

        assertThrows(ReglaNegocioException.class, () -> service.entregar(1L));
    }

    @Test
    void recibirConProblemasDejaEnMantencion() {
        when(repository.findById(1L)).thenReturn(Optional.of(equipo(EstadoEquipo.PRESTADO)));
        when(repository.save(any(Equipo.class))).thenAnswer(inv -> inv.getArgument(0));

        assertEquals(EstadoEquipo.EN_MANTENCION, service.recibir(1L, true).getEstado());
    }

    @Test
    void recibirEnBuenEstadoDejaDisponible() {
        when(repository.findById(1L)).thenReturn(Optional.of(equipo(EstadoEquipo.PRESTADO)));
        when(repository.save(any(Equipo.class))).thenAnswer(inv -> inv.getArgument(0));

        assertEquals(EstadoEquipo.DISPONIBLE, service.recibir(1L, false).getEstado());
    }

    @Test
    void noSeEliminaUnEquipoPrestado() {
        when(repository.findById(1L)).thenReturn(Optional.of(equipo(EstadoEquipo.PRESTADO)));

        assertThrows(ReglaNegocioException.class, () -> service.eliminar(1L));
        verify(repository, never()).delete(any());
    }

    @Test
    void eliminarEquipoDisponible() {
        Equipo e = equipo(EstadoEquipo.DISPONIBLE);
        when(repository.findById(1L)).thenReturn(Optional.of(e));

        service.eliminar(1L);

        verify(repository).delete(e);
    }

    @Test
    void eliminarUnEquipoDeLaApiDelProfesorLoRecuerdaComoDescartado() {
        Equipo e = equipo(EstadoEquipo.DISPONIBLE);
        e.setRemotoId(2);
        when(repository.findById(1L)).thenReturn(Optional.of(e));

        service.eliminar(1L);

        verify(descartados).save(any(RemotoDescartado.class));
        verify(repository).delete(e);
    }
}
