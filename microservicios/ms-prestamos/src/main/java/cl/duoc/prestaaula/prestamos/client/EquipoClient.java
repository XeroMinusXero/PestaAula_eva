package cl.duoc.prestaaula.prestamos.client;

import cl.duoc.prestaaula.prestamos.dto.EquipoRemoto;
import cl.duoc.prestaaula.prestamos.dto.RecepcionRemota;
import cl.duoc.prestaaula.prestamos.exception.ServicioNoDisponibleException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

/** Comunicación con ms-equipos (puerto 8081). */
@Component
public class EquipoClient {

    private static final String NO_RESPONDE = "El servicio de equipos no responde";

    private final RestTemplate restTemplate;
    private final String url;

    public EquipoClient(RestTemplate restTemplate, @Value("${equipos.url}") String url) {
        this.restTemplate = restTemplate;
        this.url = url;
    }

    public EquipoRemoto obtener(Long id) {
        try {
            return restTemplate.getForObject(url + "/api/equipos/" + id, EquipoRemoto.class);
        } catch (HttpClientErrorException e) {
            throw ErroresRemotos.traducir(e, "El equipo no existe");
        } catch (ResourceAccessException e) {
            throw new ServicioNoDisponibleException(NO_RESPONDE);
        }
    }

    /** DISPONIBLE -> PRESTADO. ms-equipos responde 409 si el equipo no está disponible. */
    public void entregar(Long id) {
        try {
            restTemplate.postForObject(url + "/api/equipos/" + id + "/entregar", null, EquipoRemoto.class);
        } catch (HttpClientErrorException e) {
            throw ErroresRemotos.traducir(e, "El equipo ya está prestado o en mantención");
        } catch (ResourceAccessException e) {
            throw new ServicioNoDisponibleException(NO_RESPONDE);
        }
    }

    /** PRESTADO -> DISPONIBLE (buen estado) o EN_MANTENCION (con problemas). */
    public void recibir(Long id, boolean conProblemas) {
        try {
            restTemplate.postForObject(url + "/api/equipos/" + id + "/recibir",
                    new RecepcionRemota(conProblemas), EquipoRemoto.class);
        } catch (HttpClientErrorException e) {
            throw ErroresRemotos.traducir(e, "No se pudo actualizar el estado del equipo");
        } catch (ResourceAccessException e) {
            throw new ServicioNoDisponibleException(NO_RESPONDE);
        }
    }
}
