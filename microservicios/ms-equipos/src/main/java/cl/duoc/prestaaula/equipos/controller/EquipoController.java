package cl.duoc.prestaaula.equipos.controller;

import cl.duoc.prestaaula.equipos.dto.CambioEstadoRequest;
import cl.duoc.prestaaula.equipos.dto.EquipoRequest;
import cl.duoc.prestaaula.equipos.dto.RecepcionRequest;
import cl.duoc.prestaaula.equipos.model.Equipo;
import cl.duoc.prestaaula.equipos.service.EquipoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Endpoints REST del inventario.
 * GET    /api/equipos                -> listar
 * GET    /api/equipos/{id}           -> obtener uno
 * POST   /api/equipos                -> crear
 * PUT    /api/equipos/{id}           -> editar código, tipo, marca y ubicación
 * PATCH  /api/equipos/{id}/estado    -> DISPONIBLE / EN_MANTENCION (cambio manual del CRA)
 * POST   /api/equipos/{id}/entregar  -> PRESTADO (lo llama ms-prestamos)
 * POST   /api/equipos/{id}/recibir   -> DISPONIBLE o EN_MANTENCION (lo llama ms-prestamos)
 * DELETE /api/equipos/{id}           -> eliminar
 */
@RestController
@RequestMapping("/api/equipos")
public class EquipoController {

    private final EquipoService service;

    public EquipoController(EquipoService service) {
        this.service = service;
    }

    @GetMapping
    public List<Equipo> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public Equipo obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Equipo crear(@Valid @RequestBody EquipoRequest datos) {
        return service.crear(datos);
    }

    @PutMapping("/{id}")
    public Equipo actualizar(@PathVariable Long id, @Valid @RequestBody EquipoRequest datos) {
        return service.actualizar(id, datos);
    }

    @PatchMapping("/{id}/estado")
    public Equipo cambiarEstado(@PathVariable Long id, @Valid @RequestBody CambioEstadoRequest datos) {
        return service.cambiarEstado(id, datos.estado());
    }

    @PostMapping("/{id}/entregar")
    public Equipo entregar(@PathVariable Long id) {
        return service.entregar(id);
    }

    @PostMapping("/{id}/recibir")
    public Equipo recibir(@PathVariable Long id, @RequestBody RecepcionRequest datos) {
        return service.recibir(id, datos.conProblemas());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        service.eliminar(id);
    }
}
