package cl.duoc.prestaaula.reservas.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Entidad JPA: tabla "reservas".
 * Solo guarda el id del equipo: el equipo vive en otro microservicio (ms-equipos),
 * por eso no hay una relación @ManyToOne entre tablas.
 */
@Entity
@Table(name = "reservas")
public class Reserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "equipo_id", nullable = false)
    private Long equipoId;

    @Column(name = "docente_correo", nullable = false, length = 120)
    private String docenteCorreo;

    @Column(nullable = false, length = 20)
    private String curso;

    @Column(nullable = false)
    private LocalDateTime inicio;

    @Column(nullable = false)
    private LocalDateTime fin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoReserva estado = EstadoReserva.RESERVADO;

    public Reserva() {
        // Constructor vacío requerido por JPA.
    }

    public Reserva(Long equipoId, String docenteCorreo, String curso, LocalDateTime inicio, LocalDateTime fin) {
        this.equipoId = equipoId;
        this.docenteCorreo = docenteCorreo;
        this.curso = curso;
        this.inicio = inicio;
        this.fin = fin;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getEquipoId() { return equipoId; }
    public void setEquipoId(Long equipoId) { this.equipoId = equipoId; }
    public String getDocenteCorreo() { return docenteCorreo; }
    public void setDocenteCorreo(String docenteCorreo) { this.docenteCorreo = docenteCorreo; }
    public String getCurso() { return curso; }
    public void setCurso(String curso) { this.curso = curso; }
    public LocalDateTime getInicio() { return inicio; }
    public void setInicio(LocalDateTime inicio) { this.inicio = inicio; }
    public LocalDateTime getFin() { return fin; }
    public void setFin(LocalDateTime fin) { this.fin = fin; }
    public EstadoReserva getEstado() { return estado; }
    public void setEstado(EstadoReserva estado) { this.estado = estado; }
}
