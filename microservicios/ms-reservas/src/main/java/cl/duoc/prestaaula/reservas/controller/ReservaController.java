package cl.duoc.prestaaula.reservas.controller;

import cl.duoc.prestaaula.reservas.dto.ReservaRequest;
import cl.duoc.prestaaula.reservas.model.Reserva;
import cl.duoc.prestaaula.reservas.service.ReservaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Endpoints REST de reservas.
 * GET    /api/reservas?docenteCorreo=...  -> reservas de un docente (sin parámetro: todas)
 * POST   /api/reservas                    -> crear (valida choques y consulta ms-equipos)
 * PATCH  /api/reservas/{id}/cancelar      -> cancelar
 * DELETE /api/reservas/{id}               -> eliminar
 */
@RestController
@RequestMapping("/api/reservas")
public class ReservaController {

    private final ReservaService service;

    public ReservaController(ReservaService service) {
        this.service = service;
    }

    @GetMapping
    public List<Reserva> listar(@RequestParam(required = false) String docenteCorreo) {
        return service.listar(docenteCorreo);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Reserva crear(@Valid @RequestBody ReservaRequest datos) {
        return service.crear(datos);
    }

    @PatchMapping("/{id}/cancelar")
    public Reserva cancelar(@PathVariable Long id) {
        return service.cancelar(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        service.eliminar(id);
    }
}
