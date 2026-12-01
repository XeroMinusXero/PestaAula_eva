package cl.duoc.prestaaula.equipos.dto;

/** Formato de los errores: {"mensaje": "..."}. La app muestra este mensaje al usuario. */
public record ErrorResponse(String mensaje) {}
