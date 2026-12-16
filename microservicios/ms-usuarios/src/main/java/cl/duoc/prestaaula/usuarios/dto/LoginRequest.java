package cl.duoc.prestaaula.usuarios.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "Ingresa tu correo") String correo,
        @NotBlank(message = "Ingresa tu clave") String clave
) {}
