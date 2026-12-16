package cl.duoc.prestaaula.equipos.controller;

import cl.duoc.prestaaula.equipos.dto.CatalogoItem;
import cl.duoc.prestaaula.equipos.dto.CatalogoResponse;
import cl.duoc.prestaaula.equipos.service.CatalogoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * El inventario completo del colegio publicado con el MISMO contrato de la API del profesor
 * (misma ruta "practica/v1", mismos parámetros y misma forma de respuesta):
 * GET  /api/practica/v1/equipos?q=&disponible=  -> {"equipos": [...]}
 * GET  /api/practica/v1/equipos/{id}            -> un equipo (404 si no existe)
 * POST /api/practica/v1/sincronizar             -> trae ahora los equipos nuevos de la API del profesor
 */
@RestController
@RequestMapping("/api/practica/v1")
public class CatalogoController {

    private final CatalogoService service;

    public CatalogoController(CatalogoService service) {
        this.service = service;
    }

    @GetMapping("/equipos")
    public CatalogoResponse listar(@RequestParam(required = false) String q,
                                   @RequestParam(required = false) Boolean disponible) {
        return service.listar(q, disponible);
    }

    @GetMapping("/equipos/{id}")
    public CatalogoItem obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @PostMapping("/sincronizar")
    public Map<String, Integer> sincronizar() {
        return Map.of("nuevos", service.sincronizar());
    }
}
