package cl.duoc.prestaaula.reservas.exception;

/** ms-equipos no responde. Se transforma en HTTP 503. */
public class ServicioNoDisponibleException extends RuntimeException {
    public ServicioNoDisponibleException(String mensaje) {
        super(mensaje);
    }
}
