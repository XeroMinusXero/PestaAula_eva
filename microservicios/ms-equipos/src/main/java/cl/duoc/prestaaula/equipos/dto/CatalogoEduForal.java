package cl.duoc.prestaaula.equipos.dto;

import java.util.List;

/** La API del profesor envuelve la lista: {"equipos": [ ... ]}. */
public record CatalogoEduForal(List<EquipoEduForal> equipos) {}
