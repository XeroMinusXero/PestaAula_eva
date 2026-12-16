package cl.duoc.prestaaula.equipos.exception;

/** La API del profesor no responde. Se transforma en HTTP 503. */
public class ServicioNoDisponibleException extends RuntimeException {
    public ServicioNoDisponibleException(String mensaje) {
        super(mensaje);
    }
}
