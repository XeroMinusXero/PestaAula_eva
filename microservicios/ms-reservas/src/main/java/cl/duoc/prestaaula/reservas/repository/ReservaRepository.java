package cl.duoc.prestaaula.reservas.repository;

import cl.duoc.prestaaula.reservas.model.EstadoReserva;
import cl.duoc.prestaaula.reservas.model.Reserva;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {
    List<Reserva> findByEquipoIdAndEstado(Long equipoId, EstadoReserva estado);
    List<Reserva> findByDocenteCorreoOrderByInicioAsc(String docenteCorreo);
    List<Reserva> findAllByOrderByInicioAsc();
}
