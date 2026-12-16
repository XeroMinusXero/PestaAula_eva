package cl.duoc.prestaaula.equipos.client;

import cl.duoc.prestaaula.equipos.dto.CatalogoEduForal;
import cl.duoc.prestaaula.equipos.dto.EquipoEduForal;
import cl.duoc.prestaaula.equipos.exception.RecursoNoEncontradoException;
import cl.duoc.prestaaula.equipos.exception.ReglaNegocioException;
import cl.duoc.prestaaula.equipos.exception.ServicioNoDisponibleException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;

/**
 * Consume la API del profesor (EduForal):
 * GET {eduforal.url}/equipos?q=&disponible=   y   GET {eduforal.url}/equipos/{id}
 */
@Component
public class EduForalClient {

    private final RestTemplate restTemplate;
    private final String url;

    public EduForalClient(RestTemplate restTemplate, @Value("${eduforal.url}") String url) {
        this.restTemplate = restTemplate;
        this.url = url;
    }

    public List<EquipoEduForal> listar(String busqueda, Boolean disponible) {
        UriComponentsBuilder uri = UriComponentsBuilder.fromUriString(url + "/equipos");
        if (busqueda != null && !busqueda.isBlank()) uri.queryParam("q", busqueda.trim());
        if (disponible != null) uri.queryParam("disponible", disponible);
        try {
            CatalogoEduForal respuesta = restTemplate.getForObject(uri.build().toUri(), CatalogoEduForal.class);
            return respuesta == null || respuesta.equipos() == null ? List.of() : respuesta.equipos();
        } catch (HttpClientErrorException.BadRequest e) {
            throw new ReglaNegocioException("Revisa el filtro ingresado.");
        } catch (ResourceAccessException e) {
            throw new ServicioNoDisponibleException("La API del profesor no responde");
        }
    }

    public EquipoEduForal obtener(Integer id) {
        try {
            EquipoEduForal equipo = restTemplate.getForObject(url + "/equipos/" + id, EquipoEduForal.class);
            if (equipo == null) throw new RecursoNoEncontradoException("El registro que buscas no está en el catálogo.");
            return equipo;
        } catch (HttpClientErrorException.NotFound e) {
            throw new RecursoNoEncontradoException("El registro que buscas no está en el catálogo.");
        } catch (ResourceAccessException e) {
            throw new ServicioNoDisponibleException("La API del profesor no responde");
        }
    }
}
