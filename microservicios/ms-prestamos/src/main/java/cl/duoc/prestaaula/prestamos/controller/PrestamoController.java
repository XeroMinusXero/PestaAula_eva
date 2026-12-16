package cl.duoc.prestaaula.prestamos.controller;

import cl.duoc.prestaaula.prestamos.dto.AccionDocenteRequest;
import cl.duoc.prestaaula.prestamos.dto.DevolucionRequest;
import cl.duoc.prestaaula.prestamos.dto.FotoResponse;
import cl.duoc.prestaaula.prestamos.dto.ReservaRequest;
import cl.duoc.prestaaula.prestamos.model.Prestamo;
import cl.duoc.prestaaula.prestamos.service.PrestamoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * GET  /api/prestamos?docenteId=&equipoId=&activos=  -> listar (filtros opcionales)
 * GET  /api/prestamos/{id}                           -> detalle
 * GET  /api/prestamos/{id}/foto                      -> foto en Base64
 * POST /api/prestamos                                -> reservar (docente)
 * POST /api/prestamos/{id}/cancelar                  -> cancelar (docente)
 * POST /api/prestamos/{id}/entregar                  -> entregar (encargado CRA)
 * POST /api/prestamos/{id}/confirmar-retiro          -> el docente confirma que lo recibió
 * POST /api/prestamos/{id}/confirmar-devolucion      -> el docente confirma que lo devolvió
 * POST /api/prestamos/{id}/devolver                  -> recepción con estado (encargado CRA)
 * POST /api/prestamos/equipo/{equipoId}/cancelar-reservas -> equipo en mantención o eliminado
 */
@RestController
@RequestMapping("/api/prestamos")
public class PrestamoController {

    private final PrestamoService service;

    public PrestamoController(PrestamoService service) {
        this.service = service;
    }

    @GetMapping
    public List<Prestamo> listar(@RequestParam(required = false) Long docenteId,
                                 @RequestParam(required = false) Long equipoId,
                                 @RequestParam(defaultValue = "false") boolean activos) {
        return service.listar(docenteId, equipoId, activos);
    }

    @GetMapping("/{id}")
    public Prestamo obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @GetMapping("/{id}/foto")
    public FotoResponse foto(@PathVariable Long id) {
        return new FotoResponse(service.foto(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Prestamo reservar(@Valid @RequestBody ReservaRequest datos) {
        return service.crear(datos);
    }

    @PostMapping("/{id}/cancelar")
    public Prestamo cancelar(@PathVariable Long id, @Valid @RequestBody AccionDocenteRequest datos) {
        return service.cancelar(id, datos.docenteId());
    }

    @PostMapping("/{id}/entregar")
    public Prestamo entregar(@PathVariable Long id) {
        return service.entregar(id);
    }

    @PostMapping("/{id}/confirmar-retiro")
    public Prestamo confirmarRetiro(@PathVariable Long id, @Valid @RequestBody AccionDocenteRequest datos) {
        return service.confirmarRetiro(id, datos.docenteId());
    }

    @PostMapping("/{id}/confirmar-devolucion")
    public Prestamo confirmarDevolucion(@PathVariable Long id, @Valid @RequestBody AccionDocenteRequest datos) {
        return service.confirmarDevolucion(id, datos.docenteId());
    }

    @PostMapping("/{id}/devolver")
    public Prestamo devolver(@PathVariable Long id, @Valid @RequestBody DevolucionRequest datos) {
        return service.devolver(id, datos);
    }

    @PostMapping("/equipo/{equipoId}/cancelar-reservas")
    public Map<String, Integer> cancelarReservasDeEquipo(@PathVariable Long equipoId) {
        return Map.of("canceladas", service.cancelarReservasDeEquipo(equipoId));
    }
}
