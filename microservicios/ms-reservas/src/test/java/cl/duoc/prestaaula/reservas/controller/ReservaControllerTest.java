package cl.duoc.prestaaula.reservas.controller;

import cl.duoc.prestaaula.reservas.exception.ReglaNegocioException;
import cl.duoc.prestaaula.reservas.service.ReservaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Pruebas del endpoint POST /api/reservas con MockMvc y el servicio simulado. */
@WebMvcTest(ReservaController.class)
class ReservaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReservaService service;

    @Test
    void reservaSinCursoDevuelve400() throws Exception {
        String json = """
                {"equipoId":1,"docenteCorreo":"carlos@colegiomp.cl","curso":"",
                 "inicio":"2030-05-06T08:00:00","fin":"2030-05-06T08:45:00"}
                """;

        mockMvc.perform(post("/api/reservas").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Debes indicar el curso"));
        verify(service, never()).crear(any());
    }

    @Test
    void choqueDeHorarioDevuelve409ConMensaje() throws Exception {
        when(service.crear(any())).thenThrow(new ReglaNegocioException("El equipo ya está reservado en ese horario"));
        String json = """
                {"equipoId":1,"docenteCorreo":"carlos@colegiomp.cl","curso":"5°A",
                 "inicio":"2030-05-06T08:00:00","fin":"2030-05-06T08:45:00"}
                """;

        mockMvc.perform(post("/api/reservas").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El equipo ya está reservado en ese horario"));
    }
}
