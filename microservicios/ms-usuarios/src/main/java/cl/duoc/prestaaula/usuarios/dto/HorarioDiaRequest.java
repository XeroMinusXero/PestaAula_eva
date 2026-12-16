package cl.duoc.prestaaula.usuarios.dto;

import jakarta.validation.constraints.NotNull;

import java.util.Set;

/** Bloques marcados para un día. Un conjunto vacío borra el día. */
public record HorarioDiaRequest(@NotNull(message = "Indica los bloques") Set<Integer> bloques) {}
