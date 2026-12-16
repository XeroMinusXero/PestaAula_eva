package cl.duoc.prestaaula.usuarios.service;

import cl.duoc.prestaaula.usuarios.dto.BloqueResponse;
import cl.duoc.prestaaula.usuarios.exception.RecursoNoEncontradoException;
import cl.duoc.prestaaula.usuarios.exception.ReglaNegocioException;
import cl.duoc.prestaaula.usuarios.model.BloqueHorario;
import cl.duoc.prestaaula.usuarios.model.Rol;
import cl.duoc.prestaaula.usuarios.model.Usuario;
import cl.duoc.prestaaula.usuarios.repository.HorarioRepository;
import cl.duoc.prestaaula.usuarios.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

/** Inicio de sesión y horario docente. */
@Service
public class UsuarioService {

    /** Hay 9 bloques escolares: 0 (08:00) a 8 (15:10). */
    public static final int TOTAL_BLOQUES = 9;

    private final UsuarioRepository usuarios;
    private final HorarioRepository horarios;

    public UsuarioService(UsuarioRepository usuarios, HorarioRepository horarios) {
        this.usuarios = usuarios;
        this.horarios = horarios;
    }

    /** Mensaje único para correo o clave incorrectos: no revela cuál de los dos falló. */
    public Usuario login(String correo, String clave) {
        Usuario usuario = usuarios.findByCorreo(correo.trim().toLowerCase())
                .orElseThrow(() -> new CredencialesInvalidasException());
        if (!ClaveSegura.verificar(clave, usuario.getClaveHash())) {
            throw new CredencialesInvalidasException();
        }
        return usuario;
    }

    public List<Usuario> listar() {
        return usuarios.findAll();
    }

    public Usuario obtener(Long id) {
        return usuarios.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("El usuario no existe"));
    }

    public List<BloqueResponse> horario(Long docenteId) {
        obtener(docenteId);
        return horarios.findByDocenteIdOrderByDiaSemanaAscBloqueAsc(docenteId).stream()
                .map(b -> new BloqueResponse(b.getDiaSemana(), b.getBloque()))
                .toList();
    }

    /** Reemplaza los bloques de un día. Solo los docentes tienen horario. */
    @Transactional
    public List<BloqueResponse> guardarDia(Long docenteId, int dia, Set<Integer> bloques) {
        if (dia < 1 || dia > 7) throw new ReglaNegocioException("Día inválido");
        if (bloques.stream().anyMatch(b -> b == null || b < 0 || b >= TOTAL_BLOQUES)) {
            throw new ReglaNegocioException("Bloque inválido");
        }
        if (obtener(docenteId).getRol() != Rol.DOCENTE) {
            throw new ReglaNegocioException("Solo los docentes pueden definir su horario");
        }
        horarios.deleteByDocenteIdAndDiaSemana(docenteId, dia);
        horarios.flush();
        horarios.saveAll(bloques.stream().sorted().map(b -> new BloqueHorario(docenteId, dia, b)).toList());
        return horario(docenteId);
    }
}
