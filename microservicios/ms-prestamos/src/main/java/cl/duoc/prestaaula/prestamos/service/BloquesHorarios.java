package cl.duoc.prestaaula.prestamos.service;

import java.time.LocalTime;
import java.util.List;

/** Los mismos 9 bloques escolares de la app. El índice (0 a 8) es el que guarda ms-usuarios. */
public final class BloquesHorarios {

    public record Bloque(LocalTime inicio, LocalTime fin) {}

    public static final List<Bloque> TODOS = List.of(
            new Bloque(LocalTime.of(8, 0), LocalTime.of(8, 45)),
            new Bloque(LocalTime.of(8, 45), LocalTime.of(9, 30)),
            new Bloque(LocalTime.of(9, 45), LocalTime.of(10, 30)),
            new Bloque(LocalTime.of(10, 30), LocalTime.of(11, 15)),
            new Bloque(LocalTime.of(11, 30), LocalTime.of(12, 15)),
            new Bloque(LocalTime.of(12, 15), LocalTime.of(13, 0)),
            new Bloque(LocalTime.of(14, 0), LocalTime.of(14, 45)),
            new Bloque(LocalTime.of(14, 45), LocalTime.of(15, 30)),
            new Bloque(LocalTime.of(15, 10), LocalTime.of(16, 40))
    );

    private BloquesHorarios() {
    }

    public static int indiceInicio(LocalTime hora) {
        for (int i = 0; i < TODOS.size(); i++) if (TODOS.get(i).inicio().equals(hora)) return i;
        return -1;
    }

    public static int indiceFin(LocalTime hora) {
        for (int i = 0; i < TODOS.size(); i++) if (TODOS.get(i).fin().equals(hora)) return i;
        return -1;
    }
}
