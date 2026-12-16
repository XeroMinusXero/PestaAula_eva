package cl.duoc.prestaaula.prestamos.exception;

/** Se rompió una regla del negocio. Se transforma en HTTP 409. */
public class ReglaNegocioException extends RuntimeException {
    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
