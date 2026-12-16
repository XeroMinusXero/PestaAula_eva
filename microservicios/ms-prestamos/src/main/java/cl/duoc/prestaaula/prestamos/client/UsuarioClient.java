package cl.duoc.prestaaula.prestamos.client;

import cl.duoc.prestaaula.prestamos.dto.BloqueRemoto;
import cl.duoc.prestaaula.prestamos.dto.UsuarioRemoto;
import cl.duoc.prestaaula.prestamos.exception.ServicioNoDisponibleException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.List;

/** Comunicación con ms-usuarios (puerto 8083). */
@Component
public class UsuarioClient {

    private static final String NO_RESPONDE = "El servicio de usuarios no responde";

    private final RestTemplate restTemplate;
    private final String url;

    public UsuarioClient(RestTemplate restTemplate, @Value("${usuarios.url}") String url) {
        this.restTemplate = restTemplate;
        this.url = url;
    }

    public UsuarioRemoto obtener(Long id) {
        try {
            return restTemplate.getForObject(url + "/api/usuarios/" + id, UsuarioRemoto.class);
        } catch (HttpClientErrorException e) {
            throw ErroresRemotos.traducir(e, "El usuario no existe");
        } catch (ResourceAccessException e) {
            throw new ServicioNoDisponibleException(NO_RESPONDE);
        }
    }

    public List<BloqueRemoto> horario(Long docenteId) {
        try {
            BloqueRemoto[] bloques = restTemplate.getForObject(
                    url + "/api/usuarios/" + docenteId + "/horario", BloqueRemoto[].class);
            return bloques == null ? List.of() : Arrays.asList(bloques);
        } catch (HttpClientErrorException e) {
            throw ErroresRemotos.traducir(e, "El usuario no existe");
        } catch (ResourceAccessException e) {
            throw new ServicioNoDisponibleException(NO_RESPONDE);
        }
    }
}
