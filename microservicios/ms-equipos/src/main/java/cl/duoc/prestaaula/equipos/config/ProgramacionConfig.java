package cl.duoc.prestaaula.equipos.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Activa las tareas programadas (@Scheduled): la sincronización con la API del profesor. */
@Configuration
@EnableScheduling
public class ProgramacionConfig {
}
