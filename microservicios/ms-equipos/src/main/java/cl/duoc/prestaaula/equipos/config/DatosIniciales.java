package cl.duoc.prestaaula.equipos.config;

import cl.duoc.prestaaula.equipos.model.Equipo;
import cl.duoc.prestaaula.equipos.repository.EquipoRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/** Carga equipos de ejemplo la primera vez (solo si la tabla está vacía). */
@Configuration
public class DatosIniciales {

    @Bean
    CommandLineRunner cargarEquipos(EquipoRepository repository) {
        return args -> {
            if (repository.count() == 0) {
                repository.saveAll(List.of(
                        new Equipo("NTB-001", "Notebook", "Lenovo"),
                        new Equipo("NTB-002", "Notebook", "HP"),
                        new Equipo("TAB-001", "Tablet", "Samsung"),
                        new Equipo("PRY-001", "Proyector", "Epson")
                ));
            }
        };
    }
}
