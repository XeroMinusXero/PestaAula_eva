package cl.duoc.prestaaula.prestamos.service;

import cl.duoc.prestaaula.prestamos.model.EstadoPrestamo;
import cl.duoc.prestaaula.prestamos.model.Prestamo;

import java.time.LocalDateTime;
import java.util.List;

/** Misma regla de choque que la app: dos horarios chocan si uno empieza antes de que termine el otro. */
public final class ReglasReserva {

    private ReglasReserva() {
    }

    public static boolean seSolapan(LocalDateTime inicioA, LocalDateTime finA,
                                    LocalDateTime inicioB, LocalDateTime finB) {
        return inicioA.isBefore(finB) && finA.isAfter(inicioB);
    }

    /** Choca con una reserva vigente, o el equipo sigue prestado (RETIRADO sin devolver). */
    public static boolean hayChoque(LocalDateTime inicio, LocalDateTime fin, List<Prestamo> vigentes) {
        return vigentes.stream().anyMatch(p ->
                p.getEstado() == EstadoPrestamo.RETIRADO
                        || (p.getEstado() == EstadoPrestamo.RESERVADO
                        && seSolapan(inicio, fin, p.getInicio(), p.getFin())));
    }
}
