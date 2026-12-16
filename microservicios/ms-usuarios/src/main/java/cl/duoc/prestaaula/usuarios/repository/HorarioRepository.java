package cl.duoc.prestaaula.usuarios.repository;

import cl.duoc.prestaaula.usuarios.model.BloqueHorario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface HorarioRepository extends JpaRepository<BloqueHorario, Long> {
    List<BloqueHorario> findByDocenteIdOrderByDiaSemanaAscBloqueAsc(Long docenteId);

    @Transactional
    void deleteByDocenteIdAndDiaSemana(Long docenteId, Integer diaSemana);
}
