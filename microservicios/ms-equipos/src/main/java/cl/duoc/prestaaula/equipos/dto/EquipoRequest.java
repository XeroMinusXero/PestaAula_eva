package cl.duoc.prestaaula.equipos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Datos que la app envía para crear o editar un equipo. La ubicación es opcional. */
public record EquipoRequest(
        @NotBlank(message = "Ingresa el código interno")
        @Size(max = 30, message = "El código admite hasta 30 caracteres")
        String codigoInterno,

        @NotBlank(message = "Ingresa el tipo de equipo")
        String tipo,

        @NotBlank(message = "Ingresa la marca")
        String marca,

        @Size(max = 80, message = "La ubicación admite hasta 80 caracteres")
        String ubicacion
) {}
