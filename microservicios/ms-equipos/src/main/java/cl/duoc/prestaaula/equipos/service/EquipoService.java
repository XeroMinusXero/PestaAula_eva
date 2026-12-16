package cl.duoc.prestaaula.equipos.service;

import cl.duoc.prestaaula.equipos.dto.EquipoRequest;
import cl.duoc.prestaaula.equipos.exception.RecursoNoEncontradoException;
import cl.duoc.prestaaula.equipos.exception.ReglaNegocioException;
import cl.duoc.prestaaula.equipos.model.Equipo;
import cl.duoc.prestaaula.equipos.model.EstadoEquipo;
import cl.duoc.prestaaula.equipos.model.RemotoDescartado;
import cl.duoc.prestaaula.equipos.repository.EquipoRepository;
import cl.duoc.prestaaula.equipos.repository.RemotoDescartadoRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/** Reglas de negocio del inventario. El controlador solo recibe y responde; aquí se decide. */
@Service
public class EquipoService {

    private final EquipoRepository repository;
    private final RemotoDescartadoRepository descartados;

    public EquipoService(EquipoRepository repository, RemotoDescartadoRepository descartados) {
        this.repository = repository;
        this.descartados = descartados;
    }

    public List<Equipo> listar() {
        return repository.findAllByOrderByCodigoInternoAsc();
    }

    public Equipo obtener(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("El equipo no existe"));
    }

    public Equipo crear(EquipoRequest datos) {
        String codigo = normalizarCodigo(datos.codigoInterno());
        if (repository.existsByCodigoInterno(codigo)) {
            throw new ReglaNegocioException("Ya existe un equipo con el código " + codigo);
        }
        Equipo equipo = new Equipo(codigo, datos.tipo().trim(), datos.marca().trim(), limpiar(datos.ubicacion()));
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
        equipo.setUbicacion(limpiar(datos.ubicacion()));
        return repository.save(equipo);
    }

    /** Cambio manual del encargado CRA: solo DISPONIBLE o EN_MANTENCION. */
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

    /** Lo usa ms-prestamos al registrar una entrega: DISPONIBLE -> PRESTADO. */
    public Equipo entregar(Long id) {
        Equipo equipo = obtener(id);
        if (equipo.getEstado() != EstadoEquipo.DISPONIBLE) {
            throw new ReglaNegocioException("El equipo ya está prestado o en mantención");
        }
        equipo.setEstado(EstadoEquipo.PRESTADO);
        return repository.save(equipo);
    }

    /** Lo usa ms-prestamos al registrar una devolución: PRESTADO -> DISPONIBLE o EN_MANTENCION. */
    public Equipo recibir(Long id, boolean conProblemas) {
        Equipo equipo = obtener(id);
        if (equipo.getEstado() != EstadoEquipo.PRESTADO) {
            throw new ReglaNegocioException("Solo se puede recibir un equipo que fue entregado");
        }
        equipo.setEstado(conProblemas ? EstadoEquipo.EN_MANTENCION : EstadoEquipo.DISPONIBLE);
        return repository.save(equipo);
    }

    public void eliminar(Long id) {
        Equipo equipo = obtener(id);
        if (equipo.getEstado() == EstadoEquipo.PRESTADO) {
            throw new ReglaNegocioException("No puedes eliminar un equipo prestado");
        }
        // Si vino de la API del profesor, se recuerda para que la sincronización no lo vuelva a traer.
        if (equipo.getRemotoId() != null) {
            descartados.save(new RemotoDescartado(equipo.getRemotoId()));
        }
        repository.delete(equipo);
    }

    /** "  ntb-001 " se guarda como "NTB-001", igual que en la app. */
    private String normalizarCodigo(String codigo) {
        return codigo.trim().toUpperCase();
    }

    private String limpiar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
