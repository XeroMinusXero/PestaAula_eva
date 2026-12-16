package cl.duoc.prestaaula.equipos.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Equipo de la API del profesor que el encargado CRA eliminó del inventario.
 * Se recuerda para que la sincronización automática no lo vuelva a agregar.
 */
@Entity
@Table(name = "catalogo_descartados")
public class RemotoDescartado {

    @Id
    @Column(name = "remoto_id")
    private Integer remotoId;

    public RemotoDescartado() {
    }

    public RemotoDescartado(Integer remotoId) {
        this.remotoId = remotoId;
    }

    public Integer getRemotoId() { return remotoId; }
}
