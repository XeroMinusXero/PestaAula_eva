package cl.duoc.prestaaula.usuarios.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Un bloque en que el docente hace clases: día (1 = lunes ... 7 = domingo)
 * y bloque (0 = primer bloque 08:00 ... 8 = último bloque). Tabla "horarios".
 */
@Entity
@Table(name = "horarios", uniqueConstraints = @UniqueConstraint(columnNames = {"docente_id", "dia_semana", "bloque"}))
public class BloqueHorario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "docente_id", nullable = false)
    private Long docenteId;

    @Column(name = "dia_semana", nullable = false)
    private Integer diaSemana;

    @Column(nullable = false)
    private Integer bloque;

    public BloqueHorario() {
    }

    public BloqueHorario(Long docenteId, Integer diaSemana, Integer bloque) {
        this.docenteId = docenteId;
        this.diaSemana = diaSemana;
        this.bloque = bloque;
    }

    public Long getId() { return id; }
    public Long getDocenteId() { return docenteId; }
    public Integer getDiaSemana() { return diaSemana; }
    public Integer getBloque() { return bloque; }
}
