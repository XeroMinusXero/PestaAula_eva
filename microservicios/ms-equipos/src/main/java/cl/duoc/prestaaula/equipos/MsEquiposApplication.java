package cl.duoc.prestaaula.equipos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Microservicio de inventario de equipos del CRA. Puerto 8081. */
@SpringBootApplication
public class MsEquiposApplication {
    public static void main(String[] args) {
        SpringApplication.run(MsEquiposApplication.class, args);
    }
}
