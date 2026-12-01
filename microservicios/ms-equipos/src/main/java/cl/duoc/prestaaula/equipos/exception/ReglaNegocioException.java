package cl.duoc.prestaaula.equipos.exception;

/** Una regla de PrestaAula no se cumple (por ejemplo, código repetido). Se transforma en HTTP 409. */
public class ReglaNegocioException extends RuntimeException {
    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
