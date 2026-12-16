package cl.duoc.prestaaula.usuarios.config;

import cl.duoc.prestaaula.usuarios.model.BloqueHorario;
import cl.duoc.prestaaula.usuarios.model.Rol;
import cl.duoc.prestaaula.usuarios.model.Usuario;
import cl.duoc.prestaaula.usuarios.repository.HorarioRepository;
import cl.duoc.prestaaula.usuarios.repository.UsuarioRepository;
import cl.duoc.prestaaula.usuarios.service.ClaveSegura;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

/**
 * Cuentas de demostración (clave 1234), solo si la tabla está vacía.
 * Carlos trae horario completo de lunes a viernes para probar reservas al tiro;
 * Ana parte sin horario para mostrar la regla "configura Mi horario".
 */
@Configuration
public class DatosIniciales {

    @Bean
    CommandLineRunner cargarUsuarios(UsuarioRepository usuarios, HorarioRepository horarios) {
        return args -> {
            if (usuarios.count() > 0) return;
            usuarios.saveAll(List.of(
                    new Usuario("Marta Soto", "cra@colegiomp.cl", ClaveSegura.generar("1234"), Rol.ENCARGADO_CRA),
                    new Usuario("Ana Pérez", "ana@colegiomp.cl", ClaveSegura.generar("1234"), Rol.DOCENTE),
                    new Usuario("Patricia Lagos", "utp@colegiomp.cl", ClaveSegura.generar("1234"), Rol.UTP),
                    new Usuario("Jorge Vega", "finanzas@colegiomp.cl", ClaveSegura.generar("1234"), Rol.ADMIN_FINANZAS)
            ));
            Usuario carlos = usuarios.save(
                    new Usuario("Carlos Rojas", "carlos@colegiomp.cl", ClaveSegura.generar("1234"), Rol.DOCENTE));
            List<BloqueHorario> bloques = new ArrayList<>();
            for (int dia = 1; dia <= 5; dia++) {
                for (int bloque = 0; bloque < 9; bloque++) {
                    bloques.add(new BloqueHorario(carlos.getId(), dia, bloque));
                }
            }
            horarios.saveAll(bloques);
        };
    }
}
