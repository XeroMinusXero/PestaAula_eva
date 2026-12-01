package cl.duoc.prestaaula.reservas.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/** Datos que la app envía para crear una reserva. Las fechas llegan como "2026-12-01T08:00:00". */
public record ReservaRequest(
        @NotNull(message = "Indica el equipo")
        Long equipoId,

        @NotBlank(message = "Indica el correo del docente")
        @Email(message = "El correo del docente no es válido")
        String docenteCorreo,

        @NotBlank(message = "Debes indicar el curso")
        String curso,

        @NotNull(message = "Indica la hora de inicio")
        LocalDateTime inicio,

        @NotNull(message = "Indica la hora de término")
        LocalDateTime fin
) {}
