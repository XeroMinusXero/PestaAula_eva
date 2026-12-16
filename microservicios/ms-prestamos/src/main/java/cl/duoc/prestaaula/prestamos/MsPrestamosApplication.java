package cl.duoc.prestaaula.prestamos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Microservicio de préstamos: reservas, entregas, confirmaciones y devoluciones. Puerto 8082. */
@SpringBootApplication
public class MsPrestamosApplication {
    public static void main(String[] args) {
        SpringApplication.run(MsPrestamosApplication.class, args);
    }
}
