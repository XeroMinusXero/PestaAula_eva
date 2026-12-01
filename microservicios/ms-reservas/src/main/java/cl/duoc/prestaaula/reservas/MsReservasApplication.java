package cl.duoc.prestaaula.reservas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Microservicio de reservas de equipos. Puerto 8082. Consulta a ms-equipos (8081). */
@SpringBootApplication
public class MsReservasApplication {
    public static void main(String[] args) {
        SpringApplication.run(MsReservasApplication.class, args);
    }
}
