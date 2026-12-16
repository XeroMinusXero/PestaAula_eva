package cl.duoc.prestaaula.equipos.service;

import cl.duoc.prestaaula.equipos.client.EduForalClient;
import cl.duoc.prestaaula.equipos.dto.CatalogoItem;
import cl.duoc.prestaaula.equipos.dto.CatalogoResponse;
import cl.duoc.prestaaula.equipos.dto.EquipoEduForal;
import cl.duoc.prestaaula.equipos.exception.RecursoNoEncontradoException;
import cl.duoc.prestaaula.equipos.exception.ServicioNoDisponibleException;
import cl.duoc.prestaaula.equipos.model.Equipo;
import cl.duoc.prestaaula.equipos.model.EstadoEquipo;
import cl.duoc.prestaaula.equipos.repository.EquipoRepository;
import cl.duoc.prestaaula.equipos.repository.RemotoDescartadoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Catálogo basado en la API del profesor: sincronización hacia MySQL y búsqueda con su
 * mismo contrato sobre todo el inventario. API y MySQL se simulan (sin internet ni XAMPP).
 */
@ExtendWith(MockitoExtension.class)
class CatalogoServiceTest {

    @Mock private EduForalClient eduForal;
    @Mock private EquipoRepository repository;
    @Mock private RemotoDescartadoRepository descartados;

    @InjectMocks private CatalogoService service;

    private final EquipoEduForal notebook = new EquipoEduForal(1, "Notebook de aula", true, null);
    private final EquipoEduForal proyector = new EquipoEduForal(2, "Proyector", false, "Sala B-201");

    private Equipo equipo(long id, String codigo, String tipo, String marca, String ubicacion) {
        Equipo e = new Equipo(codigo, tipo, marca, ubicacion);
        e.setId(id);
        return e;
    }

    @Test
    void sincronizarCopiaLosEquiposNuevosConCodigoDeSuTipo() {
        when(eduForal.listar(null, null)).thenReturn(List.of(notebook, proyector));
        when(repository.findAll()).thenReturn(List.of(equipo(1, "NTB-001", "Notebook", "Lenovo", null),
                equipo(2, "NTB-002", "Notebook", "HP", null)));
        when(repository.existsByRemotoId(any())).thenReturn(false);
        when(descartados.existsById(any())).thenReturn(false);

        int nuevos = service.sincronizar();

        assertEquals(2, nuevos);
        ArgumentCaptor<Equipo> guardados = ArgumentCaptor.forClass(Equipo.class);
        verify(repository, times(2)).save(guardados.capture());
        assertEquals("NTB-003", guardados.getAllValues().get(0).getCodigoInterno());
        assertEquals("PRY-001", guardados.getAllValues().get(1).getCodigoInterno());
        assertEquals("Genérico", guardados.getAllValues().get(0).getMarca());
    }

    @Test
    void noCopiaDosVecesNiLosQueElCraElimino() {
        when(eduForal.listar(null, null)).thenReturn(List.of(notebook, proyector));
        when(repository.findAll()).thenReturn(List.of());
        when(repository.existsByRemotoId(1)).thenReturn(true);   // ya está en el inventario
        when(repository.existsByRemotoId(2)).thenReturn(false);
        when(descartados.existsById(2)).thenReturn(true);        // el CRA lo eliminó

        assertEquals(0, service.sincronizar());
        verify(repository, never()).save(any());
    }

    @Test
    void siLaApiDelProfesorNoRespondeNoSeTocaElInventario() {
        when(eduForal.listar(null, null)).thenThrow(new ServicioNoDisponibleException("La API del profesor no responde"));

        assertThrows(ServicioNoDisponibleException.class, () -> service.sincronizar());
        verify(repository, never()).save(any());
    }

    @Test
    void conversionAplicaLaRegla() {
        Equipo convertido = CatalogoService.convertir(proyector, new ArrayList<>(List.of("PRY-001", "PRY-002")));

        assertEquals("PRY-003", convertido.getCodigoInterno());
        assertEquals("Proyector", convertido.getTipo());
        assertEquals("Genérico", convertido.getMarca());
        assertEquals("Sala B-201", convertido.getUbicacion());
        assertEquals(2, convertido.getRemotoId());
        assertEquals(EstadoEquipo.EN_MANTENCION, convertido.getEstado());
    }

    @Test
    void equipoDisponibleQuedaDisponibleYSinUbicacion() {
        Equipo convertido = CatalogoService.convertir(notebook, new ArrayList<>());

        assertEquals("NTB-001", convertido.getCodigoInterno());
        assertEquals(EstadoEquipo.DISPONIBLE, convertido.getEstado());
        assertNull(convertido.getUbicacion());
    }

    @Test
    void buscarRecorreTodoElInventarioConElContratoDeLaApi() {
        Equipo prestado = equipo(6, "PRY-001", "Proyector", "Epson", "Biblioteca");
        prestado.setEstado(EstadoEquipo.PRESTADO);
        when(repository.findAllByOrderByCodigoInternoAsc()).thenReturn(List.of(
                equipo(5, "NTB-001", "Notebook", "Lenovo", "Biblioteca"), prestado,
                equipo(7, "TAB-001", "Tablet", "Samsung", "Sala 3")));

        CatalogoResponse todos = service.listar("biblióteca", null);
        CatalogoResponse disponibles = service.listar("biblioteca", true);

        assertEquals(List.of("NTB-001", "PRY-001"), todos.equipos().stream().map(CatalogoItem::codigo).toList());
        assertEquals(List.of(5L), disponibles.equipos().stream().map(CatalogoItem::id).toList());
        assertEquals("Notebook Lenovo", todos.equipos().get(0).nombre());
    }

    @Test
    void detalleInexistenteEs404() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> service.obtener(99L));
    }
}
