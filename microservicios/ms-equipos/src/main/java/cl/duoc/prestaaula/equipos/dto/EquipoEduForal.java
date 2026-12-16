package cl.duoc.prestaaula.equipos.dto;

/** Un equipo tal como lo entrega la API del profesor (EduForal). La ubicación puede ser null. */
public record EquipoEduForal(Integer id, String nombre, Boolean disponible, String ubicacion) {}
