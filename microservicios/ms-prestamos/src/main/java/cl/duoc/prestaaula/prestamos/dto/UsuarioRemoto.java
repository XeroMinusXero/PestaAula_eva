package cl.duoc.prestaaula.prestamos.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UsuarioRemoto(Long id, String nombre, String rol) {}
