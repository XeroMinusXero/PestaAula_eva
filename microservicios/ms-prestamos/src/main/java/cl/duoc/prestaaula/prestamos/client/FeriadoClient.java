package cl.duoc.prestaaula.prestamos.client;

import cl.duoc.prestaaula.prestamos.dto.FeriadoNager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Feriados nacionales de Chile desde Nager.Date: GET {feriados.url}/PublicHolidays/{año}/CL.
 * Guarda en memoria los feriados de cada año para no consultar la API en cada reserva.
 * Si la API no responde, NO bloquea las reservas (devuelve vacío y deja un aviso en el log).
 */
@Component
public class FeriadoClient {

    private static final Logger LOG = LoggerFactory.getLogger(FeriadoClient.class);

    private final RestTemplate restTemplate;
    private final String url;
    private final Map<Integer, Map<LocalDate, String>> cache = new ConcurrentHashMap<>();

    public FeriadoClient(RestTemplate restTemplate, @Value("${feriados.url}") String url) {
        this.restTemplate = restTemplate;
        this.url = url;
    }

    /** Nombre del feriado si la fecha es feriado nacional; vacío si no lo es o si la API falla. */
    public Optional<String> feriadoEn(LocalDate fecha) {
        Map<LocalDate, String> delAnio = cache.get(fecha.getYear());
        if (delAnio == null) {
            delAnio = descargar(fecha.getYear());
            if (delAnio == null) return Optional.empty();
            cache.put(fecha.getYear(), delAnio);
        }
        return Optional.ofNullable(delAnio.get(fecha));
    }

    private Map<LocalDate, String> descargar(int anio) {
        try {
            FeriadoNager[] lista = restTemplate.getForObject(
                    url + "/PublicHolidays/" + anio + "/CL", FeriadoNager[].class);
            Map<LocalDate, String> mapa = new HashMap<>();
            if (lista != null) {
                for (FeriadoNager f : lista) {
                    if (f.date() != null && !Boolean.FALSE.equals(f.global())) {
                        mapa.put(LocalDate.parse(f.date()), f.localName());
                    }
                }
            }
            return mapa;
        } catch (RestClientException | IllegalArgumentException e) {
            LOG.warn("No se pudieron consultar los feriados de {}: {}", anio, e.getMessage());
            return null;
        }
    }
}
