package cl.duoc.prestaaula.equipos.dto;

/**
 * Un equipo con el MISMO contrato de la API del profesor (id, nombre, disponible, ubicacion)
 * más tres campos del inventario (codigo, tipo, estado). Un cliente hecho para la API del
 * profesor puede leerlo sin cambios: los campos extra simplemente se ignoran.
 */
public record CatalogoItem(
        Long id,
        String nombre,
        boolean disponible,
        String ubicacion,
        String codigo,
        String tipo,
        String estado
) {}
