package cl.duoc.prestaaula.prestamos.repository;

import cl.duoc.prestaaula.prestamos.model.EstadoPrestamo;
import cl.duoc.prestaaula.prestamos.model.Prestamo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface PrestamoRepository extends JpaRepository<Prestamo, Long> {
    List<Prestamo> findByEquipoIdAndEstadoIn(Long equipoId, Collection<EstadoPrestamo> estados);
    List<Prestamo> findByEquipoIdAndEstado(Long equipoId, EstadoPrestamo estado);
    List<Prestamo> findByDocenteIdOrderByInicioDesc(Long docenteId);
    List<Prestamo> findByEquipoIdOrderByInicioDesc(Long equipoId);
    List<Prestamo> findByEstadoInOrderByInicioAsc(Collection<EstadoPrestamo> estados);
    List<Prestamo> findAllByOrderByInicioDesc();
}
