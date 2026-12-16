package cl.duoc.prestaaula.prestamos.dto;

import cl.duoc.prestaaula.prestamos.model.EstadoDevolucion;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** La foto es opcional y viaja en Base64. */
public record DevolucionRequest(
        @NotNull(message = "Indica el estado en que vuelve el equipo") EstadoDevolucion estadoDevolucion,
        @Size(max = 500, message = "Las observaciones admiten hasta 500 caracteres") String observaciones,
        String fotoBase64
) {}
