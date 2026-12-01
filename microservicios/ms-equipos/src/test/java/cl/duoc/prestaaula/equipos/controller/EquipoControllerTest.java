package cl.duoc.prestaaula.equipos.controller;

import cl.duoc.prestaaula.equipos.exception.RecursoNoEncontradoException;
import cl.duoc.prestaaula.equipos.model.Equipo;
import cl.duoc.prestaaula.equipos.service.EquipoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de los endpoints con MockMvc: se simula una petición HTTP sin levantar el servidor
 * ni MySQL. El servicio se reemplaza por un mock (@MockitoBean).
 */
@WebMvcTest(EquipoController.class)
class EquipoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EquipoService service;

    @Test
    void listarDevuelveLosEquiposEnJson() throws Exception {
        Equipo e = new Equipo("NTB-001", "Notebook", "Lenovo");
        e.setId(1L);
        when(service.listar()).thenReturn(List.of(e));

        mockMvc.perform(get("/api/equipos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigoInterno").value("NTB-001"))
                .andExpect(jsonPath("$[0].estado").value("DISPONIBLE"));
    }

    @Test
    void crearSinMarcaDevuelve400ConMensaje() throws Exception {
        String json = "{\"codigoInterno\":\"NTB-010\",\"tipo\":\"Notebook\",\"marca\":\"\"}";

        mockMvc.perform(post("/api/equipos").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Ingresa la marca"));
        verify(service, never()).crear(any());
    }

    @Test
    void equipoInexistenteDevuelve404() throws Exception {
        when(service.obtener(99L)).thenThrow(new RecursoNoEncontradoException("No existe el equipo con id 99"));

        mockMvc.perform(get("/api/equipos/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe el equipo con id 99"));
    }
}
