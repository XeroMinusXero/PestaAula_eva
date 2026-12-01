package cl.duoc.prestaaula.equipos.exception;

/** Se transforma en HTTP 404. */
public class RecursoNoEncontradoException extends RuntimeException {
    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
