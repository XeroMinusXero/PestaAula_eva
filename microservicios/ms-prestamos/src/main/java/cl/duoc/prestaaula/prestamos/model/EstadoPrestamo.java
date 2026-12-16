package cl.duoc.prestaaula.prestamos.model;

/** RESERVADO -> RETIRADO -> DEVUELTO. Una reserva se puede CANCELAR antes de entregarse. */
public enum EstadoPrestamo {
    RESERVADO, RETIRADO, DEVUELTO, CANCELADO
}
