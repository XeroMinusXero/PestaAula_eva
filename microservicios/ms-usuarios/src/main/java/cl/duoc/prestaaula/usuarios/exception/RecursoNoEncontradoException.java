package cl.duoc.prestaaula.usuarios.exception;

/** No existe el registro pedido. Se transforma en HTTP 404. */
public class RecursoNoEncontradoException extends RuntimeException {
    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
