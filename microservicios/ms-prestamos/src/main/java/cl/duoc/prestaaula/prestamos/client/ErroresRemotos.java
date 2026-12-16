package cl.duoc.prestaaula.prestamos.client;

import cl.duoc.prestaaula.prestamos.dto.ErrorResponse;
import cl.duoc.prestaaula.prestamos.exception.RecursoNoEncontradoException;
import cl.duoc.prestaaula.prestamos.exception.ReglaNegocioException;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;

/** Traduce un error HTTP de otro microservicio a nuestras excepciones, conservando su mensaje. */
final class ErroresRemotos {

    private ErroresRemotos() {
    }

    static RuntimeException traducir(HttpClientErrorException e, String mensajePorDefecto) {
        String mensaje = mensajePorDefecto;
        try {
            ErrorResponse cuerpo = e.getResponseBodyAs(ErrorResponse.class);
            if (cuerpo != null && cuerpo.mensaje() != null && !cuerpo.mensaje().isBlank()) {
                mensaje = cuerpo.mensaje();
            }
        } catch (RuntimeException ignorado) {
            // El cuerpo no era JSON: se usa el mensaje por defecto.
        }
        if (e.getStatusCode().isSameCodeAs(HttpStatus.NOT_FOUND)) {
            return new RecursoNoEncontradoException(mensaje);
        }
        return new ReglaNegocioException(mensaje);
    }
}
