package cl.duoc.prestaaula.reservas.dto;

/** Lo que ms-reservas necesita saber de un equipo que entrega ms-equipos. */
public record EquipoRemoto(Long id, String codigoInterno, String estado) {}
