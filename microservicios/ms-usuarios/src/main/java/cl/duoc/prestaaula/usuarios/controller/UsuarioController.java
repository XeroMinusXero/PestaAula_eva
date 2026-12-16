package cl.duoc.prestaaula.usuarios.controller;

import cl.duoc.prestaaula.usuarios.dto.BloqueResponse;
import cl.duoc.prestaaula.usuarios.dto.HorarioDiaRequest;
import cl.duoc.prestaaula.usuarios.dto.LoginRequest;
import cl.duoc.prestaaula.usuarios.model.Usuario;
import cl.duoc.prestaaula.usuarios.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * POST /api/usuarios/login               -> usuario (401 si correo o clave no coinciden)
 * GET  /api/usuarios                     -> todos los usuarios (sin claves)
 * GET  /api/usuarios/{id}                -> un usuario (lo usa ms-prestamos)
 * GET  /api/usuarios/{id}/horario        -> bloques del docente
 * PUT  /api/usuarios/{id}/horario/{dia}  -> reemplaza los bloques de ese día
 */
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    @PostMapping("/login")
    public Usuario login(@Valid @RequestBody LoginRequest datos) {
        return service.login(datos.correo(), datos.clave());
    }

    @GetMapping
    public List<Usuario> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public Usuario obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @GetMapping("/{id}/horario")
    public List<BloqueResponse> horario(@PathVariable Long id) {
        return service.horario(id);
    }

    @PutMapping("/{id}/horario/{dia}")
    public List<BloqueResponse> guardarDia(@PathVariable Long id, @PathVariable int dia,
                                           @Valid @RequestBody HorarioDiaRequest datos) {
        return service.guardarDia(id, dia, datos.bloques());
    }
}
