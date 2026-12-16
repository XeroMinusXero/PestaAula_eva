package cl.duoc.prestaaula.equipos.dto;

/** Cuerpo de POST /api/equipos/{id}/recibir: si llegó con problemas pasa a mantención. */
public record RecepcionRequest(boolean conProblemas) {}
