package cl.duoc.prestaaula.equipos.config;

import cl.duoc.prestaaula.equipos.model.Equipo;
import cl.duoc.prestaaula.equipos.repository.EquipoRepository;
import cl.duoc.prestaaula.equipos.service.CodigosEquipo;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/** Carga el inventario de ejemplo la primera vez (solo si la tabla está vacía). */
@Configuration
public class DatosIniciales {

    @Bean
    CommandLineRunner cargarEquipos(EquipoRepository repository) {
        return args -> {
            actualizarCodigosAntiguos(repository);
            if (repository.count() == 0) {
                repository.saveAll(List.of(
                        new Equipo("PRY-001", "Proyector", "Epson", "Sala 1° Básico"),
                        new Equipo("PRY-002", "Proyector", "BenQ", "Biblioteca CRA"),
                        new Equipo("NTB-001", "Notebook", "Lenovo", "Carro de notebooks"),
                        new Equipo("NTB-002", "Notebook", "HP", "Carro de notebooks"),
                        new Equipo("NTB-003", "Notebook", "Dell", "Carro de notebooks"),
                        new Equipo("TAB-001", "Tablet", "Samsung", "Biblioteca CRA"),
                        new Equipo("TAB-002", "Tablet", "Lenovo", "Biblioteca CRA"),
                        new Equipo("IMP-001", "Impresora", "Brother", "Sala de profesores"),
                        new Equipo("HDMI-001", "Cable HDMI", "Genérico", "Biblioteca CRA"),
                        new Equipo("HDMI-002", "Cable HDMI", "Genérico", "Biblioteca CRA"),
                        new Equipo("PAR-001", "Parlante", "JBL", "Biblioteca CRA")
                ));
            }
        };
    }

    /**
     * Versiones anteriores guardaban los equipos de la API del profesor como "EDU-001" con marca
     * "Catálogo EduForal". Ahora son equipos normales del inventario: se les da el código de su tipo.
     */
    static void actualizarCodigosAntiguos(EquipoRepository repository) {
        List<Equipo> todos = repository.findAll();
        List<String> codigos = new java.util.ArrayList<>(todos.stream().map(Equipo::getCodigoInterno).toList());
        for (Equipo e : todos) {
            if (e.getCodigoInterno().startsWith("EDU-")) {
                String nuevo = CodigosEquipo.siguiente(e.getTipo(), codigos);
                codigos.add(nuevo);
                e.setCodigoInterno(nuevo);
                if ("Catálogo EduForal".equals(e.getMarca())) e.setMarca("Genérico");
                repository.save(e);
            }
        }
    }
}
