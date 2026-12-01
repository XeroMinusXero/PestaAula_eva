package cl.duoc.prestaaula.equipos.service;

import cl.duoc.prestaaula.equipos.dto.EquipoRequest;
import cl.duoc.prestaaula.equipos.exception.RecursoNoEncontradoException;
import cl.duoc.prestaaula.equipos.exception.ReglaNegocioException;
import cl.duoc.prestaaula.equipos.model.Equipo;
import cl.duoc.prestaaula.equipos.model.EstadoEquipo;
import cl.duoc.prestaaula.equipos.repository.EquipoRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/** Reglas de negocio del inventario. El controlador solo recibe y responde; aquí se decide. */
@Service
public class EquipoService {

    private final EquipoRepository repository;

    public EquipoService(EquipoRepository repository) {
        this.repository = repository;
    }

    public List<Equipo> listar() {
        return repository.findAllByOrderByCodigoInternoAsc();
    }

    public Equipo obtener(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el equipo con id " + id));
    }

    public Equipo crear(EquipoRequest datos) {
        String codigo = normalizarCodigo(datos.codigoInterno());
        if (repository.existsByCodigoInterno(codigo)) {
            throw new ReglaNegocioException("Ya existe un equipo con el código " + codigo);
        }
        Equipo equipo = new Equipo(codigo, datos.tipo().trim(), datos.marca().trim());
        return repository.save(equipo);
    }

    public Equipo actualizar(Long id, EquipoRequest datos) {
        Equipo equipo = obtener(id);
        String codigo = normalizarCodigo(datos.codigoInterno());
        if (repository.existsByCodigoInternoAndIdNot(codigo, id)) {
            throw new ReglaNegocioException("Ya existe un equipo con el código " + codigo);
        }
        equipo.setCodigoInterno(codigo);
        equipo.setTipo(datos.tipo().trim());
        equipo.setMarca(datos.marca().trim());
        return repository.save(equipo);
    }

    public Equipo cambiarEstado(Long id, EstadoEquipo nuevoEstado) {
        Equipo equipo = obtener(id);
        if (nuevoEstado == EstadoEquipo.PRESTADO) {
            throw new ReglaNegocioException("El estado PRESTADO solo se obtiene con una entrega");
        }
        if (equipo.getEstado() == EstadoEquipo.PRESTADO) {
            throw new ReglaNegocioException("No puedes modificar un equipo prestado");
        }
        equipo.setEstado(nuevoEstado);
        return repository.save(equipo);
    }

    public void eliminar(Long id) {
        Equipo equipo = obtener(id);
        if (equipo.getEstado() == EstadoEquipo.PRESTADO) {
            throw new ReglaNegocioException("No puedes eliminar un equipo prestado");
        }
        repository.delete(equipo);
    }

    /** "  ntb-001 " se guarda como "NTB-001", igual que en la app. */
    private String normalizarCodigo(String codigo) {
        return codigo.trim().toUpperCase();
    }
}
