package cl.duoc.prestaaula.equipos.repository;

import cl.duoc.prestaaula.equipos.model.Equipo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Acceso a la tabla "equipos". JpaRepository ya trae save, findById, findAll y delete.
 * Los métodos de abajo los genera Spring Data a partir de su nombre.
 */
public interface EquipoRepository extends JpaRepository<Equipo, Long> {
    boolean existsByCodigoInterno(String codigoInterno);
    boolean existsByCodigoInternoAndIdNot(String codigoInterno, Long id);
    boolean existsByRemotoId(Integer remotoId);
    Optional<Equipo> findByRemotoId(Integer remotoId);
    List<Equipo> findAllByOrderByCodigoInternoAsc();
}
