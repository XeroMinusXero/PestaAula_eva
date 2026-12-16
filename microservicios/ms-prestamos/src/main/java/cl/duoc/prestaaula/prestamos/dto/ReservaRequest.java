package cl.duoc.prestaaula.prestamos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDateTime;

/** Fechas en formato ISO: "2026-12-14T08:00:00". */
public record ReservaRequest(
        @NotNull(message = "Elige un equipo") Long equipoId,
        @NotNull(message = "Falta el docente") Long docenteId,
        // Cursos de educación básica: 1°A a 8°C (mismo mensaje en ambas reglas, así el error es siempre igual)
        @NotBlank(message = ReservaRequest.CURSO_INVALIDO) @Pattern(regexp = "\\s*[1-8]°[ABC]\\s*", message = ReservaRequest.CURSO_INVALIDO) String curso,
        @NotNull(message = "Falta la hora de inicio") LocalDateTime inicio,
        @NotNull(message = "Falta la hora de término") LocalDateTime fin
) {
    public static final String CURSO_INVALIDO = "Elige un curso de 1° a 8° básico (A, B o C)";
}
