package cl.duoc.prestaaula.prestamos.controller;

import cl.duoc.prestaaula.prestamos.exception.ReglaNegocioException;
import cl.duoc.prestaaula.prestamos.exception.ServicioNoDisponibleException;
import cl.duoc.prestaaula.prestamos.model.EstadoPrestamo;
import cl.duoc.prestaaula.prestamos.model.Prestamo;
import cl.duoc.prestaaula.prestamos.service.PrestamoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PrestamoController.class)
class PrestamoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PrestamoService service;

    private static final String RESERVA = "{\"equipoId\":1,\"docenteId\":2,\"curso\":\"5°A\","
            + "\"inicio\":\"2026-12-14T08:00:00\",\"fin\":\"2026-12-14T09:30:00\"}";

    @Test
    void listarActivosDevuelveFechasIsoYSinFoto() throws Exception {
        Prestamo p = new Prestamo();
        p.setId(10L);
        p.setEstado(EstadoPrestamo.RESERVADO);
        p.setInicio(LocalDateTime.of(2026, 12, 14, 8, 0));
        p.setFoto("aGVsbG8=");
        when(service.listar(null, null, true)).thenReturn(List.of(p));

        mockMvc.perform(get("/api/prestamos").param("activos", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].inicio").value("2026-12-14T08:00:00"))
                .andExpect(jsonPath("$[0].tieneFoto").value(true))
                .andExpect(jsonPath("$[0].foto").doesNotExist());
    }

    @Test
    void reservaValidaDevuelve201() throws Exception {
        Prestamo p = new Prestamo();
        p.setId(10L);
        when(service.crear(any())).thenReturn(p);

        mockMvc.perform(post("/api/prestamos").contentType(MediaType.APPLICATION_JSON).content(RESERVA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10));
    }

    @Test
    void reglaRotaDevuelve409ConMensaje() throws Exception {
        when(service.crear(any())).thenThrow(new ReglaNegocioException("El equipo ya está reservado o permanece prestado"));

        mockMvc.perform(post("/api/prestamos").contentType(MediaType.APPLICATION_JSON).content(RESERVA))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El equipo ya está reservado o permanece prestado"));
    }

    @Test
    void servicioCaidoDevuelve503() throws Exception {
        when(service.crear(any())).thenThrow(new ServicioNoDisponibleException("El servicio de equipos no responde"));

        mockMvc.perform(post("/api/prestamos").contentType(MediaType.APPLICATION_JSON).content(RESERVA))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void reservaSinCursoDevuelve400() throws Exception {
        mockMvc.perform(post("/api/prestamos").contentType(MediaType.APPLICATION_JSON)
                        .content(RESERVA.replace("5°A", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Elige un curso de 1° a 8° básico (A, B o C)"));
        verify(service, never()).crear(any());
    }

    @Test
    void cursoFueraDeBasicaDevuelve400() throws Exception {
        mockMvc.perform(post("/api/prestamos").contentType(MediaType.APPLICATION_JSON)
                        .content(RESERVA.replace("5°A", "3°M")))
                .andExpect(status().isBadRequest());
        verify(service, never()).crear(any());
    }
}
