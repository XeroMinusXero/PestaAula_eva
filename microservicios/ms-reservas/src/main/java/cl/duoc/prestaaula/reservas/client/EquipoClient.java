package cl.duoc.prestaaula.reservas.client;

import cl.duoc.prestaaula.reservas.dto.EquipoRemoto;
import cl.duoc.prestaaula.reservas.exception.ServicioNoDisponibleException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

/**
 * Comunicación entre microservicios: pide a ms-equipos los datos de un equipo
 * con GET {equipos.url}/api/equipos/{id}.
 */
@Component
public class EquipoClient {

    private final RestTemplate restTemplate;
    private final String equiposUrl;

    public EquipoClient(RestTemplate restTemplate, @Value("${equipos.url}") String equiposUrl) {
        this.restTemplate = restTemplate;
        this.equiposUrl = equiposUrl;
    }

    /** Devuelve el equipo, o null si ms-equipos responde 404 (no existe). */
    public EquipoRemoto obtener(Long equipoId) {
        try {
            return restTemplate.getForObject(equiposUrl + "/api/equipos/" + equipoId, EquipoRemoto.class);
        } catch (HttpClientErrorException.NotFound e) {
            return null;
        } catch (ResourceAccessException e) {
            throw new ServicioNoDisponibleException("El microservicio de equipos no responde");
        }
    }
}
