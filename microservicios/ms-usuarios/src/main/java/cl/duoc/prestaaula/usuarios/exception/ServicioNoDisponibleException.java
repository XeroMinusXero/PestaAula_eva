package cl.duoc.prestaaula.usuarios.exception;

/** Otro servicio no responde. Se transforma en HTTP 503. */
public class ServicioNoDisponibleException extends RuntimeException {
    public ServicioNoDisponibleException(String mensaje) {
        super(mensaje);
    }
}
