package cl.duoc.prestaaula.prestamos.exception;

/** No existe el registro pedido. Se transforma en HTTP 404. */
public class RecursoNoEncontradoException extends RuntimeException {
    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
