package cl.duoc.prestaaula.reservas.exception;

/** Una regla de reserva no se cumple (choque de horario, fecha pasada...). Se transforma en HTTP 409. */
public class ReglaNegocioException extends RuntimeException {
    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
