package cl.duoc.prestaaula.usuarios.service;

import cl.duoc.prestaaula.usuarios.dto.BloqueResponse;
import cl.duoc.prestaaula.usuarios.exception.RecursoNoEncontradoException;
import cl.duoc.prestaaula.usuarios.exception.ReglaNegocioException;
import cl.duoc.prestaaula.usuarios.model.Rol;
import cl.duoc.prestaaula.usuarios.model.Usuario;
import cl.duoc.prestaaula.usuarios.repository.HorarioRepository;
import cl.duoc.prestaaula.usuarios.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarios;

    @Mock
    private HorarioRepository horarios;

    @InjectMocks
    private UsuarioService service;

    private Usuario usuario(Rol rol) {
        Usuario u = new Usuario("Carlos Rojas", "carlos@colegiomp.cl", ClaveSegura.generar("1234"), rol);
        u.setId(2L);
        return u;
    }

    @Test
    void loginCorrectoNormalizaElCorreo() {
        when(usuarios.findByCorreo("carlos@colegiomp.cl")).thenReturn(Optional.of(usuario(Rol.DOCENTE)));

        Usuario u = service.login("  Carlos@ColegioMP.cl ", "1234");

        assertEquals("Carlos Rojas", u.getNombre());
    }

    @Test
    void claveIncorrectaLanzaCredencialesInvalidas() {
        when(usuarios.findByCorreo("carlos@colegiomp.cl")).thenReturn(Optional.of(usuario(Rol.DOCENTE)));

        assertThrows(CredencialesInvalidasException.class, () -> service.login("carlos@colegiomp.cl", "0000"));
    }

    @Test
    void correoDesconocidoUsaElMismoMensaje() {
        when(usuarios.findByCorreo("nadie@colegiomp.cl")).thenReturn(Optional.empty());

        CredencialesInvalidasException e = assertThrows(CredencialesInvalidasException.class,
                () -> service.login("nadie@colegiomp.cl", "1234"));
        assertEquals("Correo o clave incorrectos", e.getMessage());
    }

    @Test
    void usuarioInexistenteLanzaNoEncontrado() {
        when(usuarios.findById(9L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> service.obtener(9L));
    }

    @Test
    void soloUnDocenteGuardaHorario() {
        when(usuarios.findById(2L)).thenReturn(Optional.of(usuario(Rol.ENCARGADO_CRA)));

        assertThrows(ReglaNegocioException.class, () -> service.guardarDia(2L, 1, Set.of(0, 1)));
        verify(horarios, never()).saveAll(anyList());
    }

    @Test
    void bloqueFueraDeRangoEsRechazado() {
        assertThrows(ReglaNegocioException.class, () -> service.guardarDia(2L, 1, Set.of(9)));
    }

    @Test
    void diaInvalidoEsRechazado() {
        assertThrows(ReglaNegocioException.class, () -> service.guardarDia(2L, 8, Set.of(0)));
    }

    @Test
    void guardarDiaReemplazaLosBloques() {
        when(usuarios.findById(2L)).thenReturn(Optional.of(usuario(Rol.DOCENTE)));
        when(horarios.findByDocenteIdOrderByDiaSemanaAscBloqueAsc(2L)).thenReturn(List.of());

        List<BloqueResponse> resultado = service.guardarDia(2L, 3, Set.of(2, 0));

        verify(horarios).deleteByDocenteIdAndDiaSemana(2L, 3);
        verify(horarios).saveAll(anyList());
        assertEquals(0, resultado.size());
    }
}
