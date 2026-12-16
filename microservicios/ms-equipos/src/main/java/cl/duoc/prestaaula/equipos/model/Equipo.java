package cl.duoc.prestaaula.equipos.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Entidad JPA: cada objeto Equipo es una fila de la tabla "equipos" en MySQL. */
@Entity
@Table(name = "equipos")
public class Equipo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "codigo_interno", nullable = false, unique = true, length = 30)
    private String codigoInterno;

    @Column(nullable = false, length = 40)
    private String tipo;

    @Column(nullable = false, length = 60)
    private String marca;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoEquipo estado = EstadoEquipo.DISPONIBLE;

    /** Sala o lugar donde se guarda (opcional). */
    @Column(length = 80)
    private String ubicacion;

    /** Id del equipo en el catálogo del profesor (EduForal), si se incorporó desde ahí. */
    @Column(name = "remoto_id", unique = true)
    private Integer remotoId;

    public Equipo() {
        // Constructor vacío requerido por JPA.
    }

    public Equipo(String codigoInterno, String tipo, String marca, String ubicacion) {
        this.codigoInterno = codigoInterno;
        this.tipo = tipo;
        this.marca = marca;
        this.ubicacion = ubicacion;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCodigoInterno() { return codigoInterno; }
    public void setCodigoInterno(String codigoInterno) { this.codigoInterno = codigoInterno; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }
    public EstadoEquipo getEstado() { return estado; }
    public void setEstado(EstadoEquipo estado) { this.estado = estado; }
    public String getUbicacion() { return ubicacion; }
    public void setUbicacion(String ubicacion) { this.ubicacion = ubicacion; }
    public Integer getRemotoId() { return remotoId; }
    public void setRemotoId(Integer remotoId) { this.remotoId = remotoId; }
}
