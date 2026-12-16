package cl.duoc.prestaaula.prestamos.dto;

import jakarta.validation.constraints.NotNull;

/** Cancelar o confirmar: el servicio comprueba que la reserva sea de este docente. */
public record AccionDocenteRequest(@NotNull(message = "Falta el docente") Long docenteId) {}
