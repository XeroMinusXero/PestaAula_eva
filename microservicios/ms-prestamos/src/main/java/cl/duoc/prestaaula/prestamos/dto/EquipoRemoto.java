package cl.duoc.prestaaula.prestamos.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Lo que ms-prestamos necesita de un equipo de ms-equipos. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EquipoRemoto(Long id, String codigoInterno, String tipo, String marca, String estado) {

    /** "Notebook Lenovo · NTB-001": se guarda en el préstamo para el historial. */
    public String descripcion() {
        return tipo + " " + marca + " · " + codigoInterno;
    }
}
