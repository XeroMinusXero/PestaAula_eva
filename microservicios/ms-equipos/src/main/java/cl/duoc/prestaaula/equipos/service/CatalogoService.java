package cl.duoc.prestaaula.equipos.service;

import cl.duoc.prestaaula.equipos.client.EduForalClient;
import cl.duoc.prestaaula.equipos.dto.CatalogoItem;
import cl.duoc.prestaaula.equipos.dto.CatalogoResponse;
import cl.duoc.prestaaula.equipos.dto.EquipoEduForal;
import cl.duoc.prestaaula.equipos.exception.RecursoNoEncontradoException;
import cl.duoc.prestaaula.equipos.model.Equipo;
import cl.duoc.prestaaula.equipos.model.EstadoEquipo;
import cl.duoc.prestaaula.equipos.repository.EquipoRepository;
import cl.duoc.prestaaula.equipos.repository.RemotoDescartadoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * La API del profesor es la base del catálogo:
 * 1) SINCRONIZAR: sus equipos se copian al inventario del colegio (MySQL) automáticamente.
 * 2) BUSCAR: este microservicio publica el inventario COMPLETO con el mismo contrato de la
 *    API del profesor (GET /equipos?q=&disponible= y GET /equipos/{id}).
 * Así la app trabaja con un solo inventario, sin distinguir de dónde vino cada equipo.
 * (La API del profesor solo permite leer; por eso el inventario se guarda en MySQL.)
 */
@Service
public class CatalogoService {

    /** La API del profesor no informa marca. */
    static final String MARCA_SIN_INFORMAR = "Genérico";

    private final EduForalClient eduForal;
    private final EquipoRepository repository;
    private final RemotoDescartadoRepository descartados;

    public CatalogoService(EduForalClient eduForal, EquipoRepository repository,
                           RemotoDescartadoRepository descartados) {
        this.eduForal = eduForal;
        this.repository = repository;
        this.descartados = descartados;
    }

    /** Búsqueda con el contrato de la API del profesor sobre todo el inventario del colegio. */
    public CatalogoResponse listar(String busqueda, Boolean disponible) {
        String texto = busqueda == null ? "" : TipoEquipo.normalizar(busqueda.trim());
        List<CatalogoItem> equipos = repository.findAllByOrderByCodigoInternoAsc().stream()
                .filter(e -> disponible == null || (e.getEstado() == EstadoEquipo.DISPONIBLE) == disponible)
                .filter(e -> texto.isEmpty() || TipoEquipo.normalizar(textoBuscable(e)).contains(texto))
                .map(CatalogoService::aItem)
                .toList();
        return new CatalogoResponse(equipos);
    }

    public CatalogoItem obtener(Long id) {
        return repository.findById(id).map(CatalogoService::aItem)
                .orElseThrow(() -> new RecursoNoEncontradoException("El registro que buscas no está en el catálogo."));
    }

    /**
     * Copia al inventario los equipos de la API del profesor que aún no están
     * (ni fueron eliminados a propósito por el CRA). Devuelve cuántos agregó.
     * Si la API del profesor no responde, lanza ServicioNoDisponibleException.
     */
    @Transactional
    public int sincronizar() {
        List<EquipoEduForal> remotos = eduForal.listar(null, null);
        List<String> codigos = new ArrayList<>(repository.findAll().stream().map(Equipo::getCodigoInterno).toList());
        int nuevos = 0;
        for (EquipoEduForal remoto : remotos) {
            if (remoto.id() == null || repository.existsByRemotoId(remoto.id()) || descartados.existsById(remoto.id())) {
                continue;
            }
            Equipo equipo = convertir(remoto, codigos);
            repository.save(equipo);
            codigos.add(equipo.getCodigoInterno());
            nuevos++;
        }
        return nuevos;
    }

    /**
     * Regla de conversión (explicable en la defensa):
     * - tipo: se deduce del nombre ("Notebook de aula" -> Notebook)
     * - código: el siguiente libre de ese tipo (NTB-004, PRY-003...), como cualquier equipo
     * - marca: "Genérico" (la API no la informa; el CRA la puede editar)
     * - ubicación: la que informa la API
     * - estado: DISPONIBLE si la API lo informa disponible; si no, EN_MANTENCION
     * - remotoId: el id de la API, solo para no copiarlo dos veces (no se muestra en la app)
     */
    static Equipo convertir(EquipoEduForal remoto, List<String> codigosRegistrados) {
        String tipo = TipoEquipo.inferir(remoto.nombre());
        Equipo equipo = new Equipo(
                CodigosEquipo.siguiente(tipo, codigosRegistrados),
                tipo,
                MARCA_SIN_INFORMAR,
                remoto.ubicacion()
        );
        equipo.setRemotoId(remoto.id());
        equipo.setEstado(Boolean.TRUE.equals(remoto.disponible()) ? EstadoEquipo.DISPONIBLE : EstadoEquipo.EN_MANTENCION);
        return equipo;
    }

    private static String textoBuscable(Equipo e) {
        return e.getTipo() + " " + e.getMarca() + " " + e.getCodigoInterno() + " "
                + (e.getUbicacion() == null ? "" : e.getUbicacion());
    }

    private static CatalogoItem aItem(Equipo e) {
        return new CatalogoItem(
                e.getId(),
                e.getTipo() + " " + e.getMarca(),
                e.getEstado() == EstadoEquipo.DISPONIBLE,
                e.getUbicacion(),
                e.getCodigoInterno(),
                e.getTipo(),
                e.getEstado().name()
        );
    }
}
