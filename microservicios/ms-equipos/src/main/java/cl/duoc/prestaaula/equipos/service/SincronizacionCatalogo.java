package cl.duoc.prestaaula.equipos.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Sincroniza la API del profesor con el inventario: al arrancar el microservicio y luego
 * cada 10 minutos. Si la API del profesor no responde, se deja un aviso en la consola
 * y el inventario sigue funcionando con lo que ya tiene.
 */
@Component
public class SincronizacionCatalogo {

    private static final Logger LOG = LoggerFactory.getLogger(SincronizacionCatalogo.class);

    private final CatalogoService catalogo;

    public SincronizacionCatalogo(CatalogoService catalogo) {
        this.catalogo = catalogo;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void alIniciar() {
        ejecutar();
    }

    @Scheduled(initialDelayString = "${catalogo.sincronizar-cada-ms:600000}",
               fixedDelayString = "${catalogo.sincronizar-cada-ms:600000}")
    public void periodica() {
        ejecutar();
    }

    void ejecutar() {
        try {
            int nuevos = catalogo.sincronizar();
            LOG.info("Catálogo sincronizado con la API del profesor: {} equipo(s) nuevo(s)", nuevos);
        } catch (RuntimeException e) {
            LOG.warn("No se pudo sincronizar con la API del profesor: {}", e.getMessage());
        }
    }
}
