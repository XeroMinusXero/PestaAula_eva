package cl.duoc.prestaaula.equipos.dto;

import cl.duoc.prestaaula.equipos.model.EstadoEquipo;
import jakarta.validation.constraints.NotNull;

/** Cuerpo de PATCH /api/equipos/{id}/estado. */
public record CambioEstadoRequest(
        @NotNull(message = "Indica el nuevo estado")
        EstadoEquipo estado
) {}
