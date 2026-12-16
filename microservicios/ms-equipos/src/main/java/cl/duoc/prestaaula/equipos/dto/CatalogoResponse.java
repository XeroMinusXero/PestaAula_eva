package cl.duoc.prestaaula.equipos.dto;

import java.util.List;

/** Igual que la API del profesor: {"equipos": [...]}. */
public record CatalogoResponse(List<CatalogoItem> equipos) {}
