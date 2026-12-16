package cl.duoc.prestaaula.prestamos.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Fila de la tabla "prestamos". Guarda una copia del nombre del docente y de la descripción
 * del equipo al momento de reservar, así el historial se lee sin consultar otros servicios.
 */
@Entity
@Table(name = "prestamos")
public class Prestamo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "equipo_id", nullable = false)
    private Long equipoId;

    @Column(name = "equipo_descripcion", nullable = false, length = 120)
    private String equipoDescripcion;

    @Column(name = "equipo_tipo", length = 40)
    private String equipoTipo;

    @Column(name = "docente_id", nullable = false)
    private Long docenteId;

    @Column(name = "docente_nombre", nullable = false, length = 80)
    private String docenteNombre;

    @Column(nullable = false, length = 40)
    private String curso;

    @Column(nullable = false)
    private LocalDateTime inicio;

    @Column(nullable = false)
    private LocalDateTime fin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoPrestamo estado = EstadoPrestamo.RESERVADO;

    private LocalDateTime retiro;

    @Column(name = "docente_confirma_retiro")
    private LocalDateTime confirmaRetiro;

    @Column(name = "docente_confirma_devolucion")
    private LocalDateTime confirmaDevolucion;

    private LocalDateTime devolucion;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_devolucion", length = 20)
    private EstadoDevolucion estadoDevolucion;

    @Column(length = 500)
    private String observaciones;

    /** Foto de la devolución en Base64 (JPEG comprimido por la app). No viaja en los listados. */
    @JsonIgnore
    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String foto;

    public Prestamo() {
    }

    /** En el JSON aparece como "tieneFoto": true/false. */
    public boolean isTieneFoto() {
        return foto != null && !foto.isBlank();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getEquipoId() { return equipoId; }
    public void setEquipoId(Long equipoId) { this.equipoId = equipoId; }
    public String getEquipoDescripcion() { return equipoDescripcion; }
    public void setEquipoDescripcion(String equipoDescripcion) { this.equipoDescripcion = equipoDescripcion; }
    public String getEquipoTipo() { return equipoTipo; }
    public void setEquipoTipo(String equipoTipo) { this.equipoTipo = equipoTipo; }
    public Long getDocenteId() { return docenteId; }
    public void setDocenteId(Long docenteId) { this.docenteId = docenteId; }
    public String getDocenteNombre() { return docenteNombre; }
    public void setDocenteNombre(String docenteNombre) { this.docenteNombre = docenteNombre; }
    public String getCurso() { return curso; }
    public void setCurso(String curso) { this.curso = curso; }
    public LocalDateTime getInicio() { return inicio; }
    public void setInicio(LocalDateTime inicio) { this.inicio = inicio; }
    public LocalDateTime getFin() { return fin; }
    public void setFin(LocalDateTime fin) { this.fin = fin; }
    public EstadoPrestamo getEstado() { return estado; }
    public void setEstado(EstadoPrestamo estado) { this.estado = estado; }
    public LocalDateTime getRetiro() { return retiro; }
    public void setRetiro(LocalDateTime retiro) { this.retiro = retiro; }
    public LocalDateTime getConfirmaRetiro() { return confirmaRetiro; }
    public void setConfirmaRetiro(LocalDateTime confirmaRetiro) { this.confirmaRetiro = confirmaRetiro; }
    public LocalDateTime getConfirmaDevolucion() { return confirmaDevolucion; }
    public void setConfirmaDevolucion(LocalDateTime confirmaDevolucion) { this.confirmaDevolucion = confirmaDevolucion; }
    public LocalDateTime getDevolucion() { return devolucion; }
    public void setDevolucion(LocalDateTime devolucion) { this.devolucion = devolucion; }
    public EstadoDevolucion getEstadoDevolucion() { return estadoDevolucion; }
    public void setEstadoDevolucion(EstadoDevolucion estadoDevolucion) { this.estadoDevolucion = estadoDevolucion; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    public String getFoto() { return foto; }
    public void setFoto(String foto) { this.foto = foto; }
}
