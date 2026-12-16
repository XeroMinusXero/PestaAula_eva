package cl.duoc.prestaaula.usuarios.dto;

/** Un bloque del horario tal como lo recibe la app: {"diaSemana":1,"bloque":0}. */
public record BloqueResponse(Integer diaSemana, Integer bloque) {}
