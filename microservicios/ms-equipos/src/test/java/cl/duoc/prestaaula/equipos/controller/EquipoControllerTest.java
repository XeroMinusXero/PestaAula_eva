package cl.duoc.prestaaula.equipos.controller;

import cl.duoc.prestaaula.equipos.exception.RecursoNoEncontradoException;
import cl.duoc.prestaaula.equipos.exception.ReglaNegocioException;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Endpoints con MockMvc: sin levantar el servidor ni MySQL. */
@WebMvcTest(EquipoController.class)
class EquipoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EquipoService service;

    private Equipo equipo() {
        Equipo e = new Equipo("NTB-001", "Notebook", "Lenovo", "Carro");
        e.setId(1L);
        return e;
    }

    @Test
    void listarDevuelveJson() throws Exception {
        when(service.listar()).thenReturn(List.of(equipo()));

        mockMvc.perform(get("/api/equipos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigoInterno").value("NTB-001"))
                .andExpect(jsonPath("$[0].ubicacion").value("Carro"))
                .andExpect(jsonPath("$[0].estado").value("DISPONIBLE"));
    }

    @Test
    void equipoInexistenteDevuelve404() throws Exception {
        when(service.obtener(99L)).thenThrow(new RecursoNoEncontradoException("El equipo no existe"));

        mockMvc.perform(get("/api/equipos/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("El equipo no existe"));
    }

    @Test
    void crearConDatosVaciosDevuelve400() throws Exception {
        mockMvc.perform(post("/api/equipos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigoInterno\":\"\",\"tipo\":\"Notebook\",\"marca\":\"HP\"}"))
                .andExpect(status().isBadRequest());
        verify(service, never()).crear(any());
    }

    @Test
    void crearDevuelve201() throws Exception {
        when(service.crear(any())).thenReturn(equipo());

        mockMvc.perform(post("/api/equipos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigoInterno\":\"NTB-001\",\"tipo\":\"Notebook\",\"marca\":\"Lenovo\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void editarDevuelve200() throws Exception {
        when(service.actualizar(eq(1L), any())).thenReturn(equipo());

        mockMvc.perform(put("/api/equipos/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigoInterno\":\"NTB-001\",\"tipo\":\"Notebook\",\"marca\":\"Lenovo\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void eliminarPrestadoDevuelve409() throws Exception {
        doThrow(new ReglaNegocioException("No puedes eliminar un equipo prestado")).when(service).eliminar(1L);

        mockMvc.perform(delete("/api/equipos/1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("No puedes eliminar un equipo prestado"));
    }
}
