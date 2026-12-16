package cl.duoc.prestaaula.usuarios.controller;

import cl.duoc.prestaaula.usuarios.model.Rol;
import cl.duoc.prestaaula.usuarios.model.Usuario;
import cl.duoc.prestaaula.usuarios.service.CredencialesInvalidasException;
import cl.duoc.prestaaula.usuarios.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UsuarioController.class)
class UsuarioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UsuarioService service;

    @Test
    void loginCorrectoNoExponeLaClave() throws Exception {
        Usuario u = new Usuario("Marta Soto", "cra@colegiomp.cl", "pbkdf2$1$a$b", Rol.ENCARGADO_CRA);
        u.setId(1L);
        when(service.login("cra@colegiomp.cl", "1234")).thenReturn(u);

        mockMvc.perform(post("/api/usuarios/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"cra@colegiomp.cl\",\"clave\":\"1234\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("ENCARGADO_CRA"))
                .andExpect(jsonPath("$.claveHash").doesNotExist());
    }

    @Test
    void loginIncorrectoDevuelve401() throws Exception {
        when(service.login("cra@colegiomp.cl", "0000")).thenThrow(new CredencialesInvalidasException());

        mockMvc.perform(post("/api/usuarios/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"cra@colegiomp.cl\",\"clave\":\"0000\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Correo o clave incorrectos"));
    }

    @Test
    void loginSinClaveDevuelve400() throws Exception {
        mockMvc.perform(post("/api/usuarios/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"cra@colegiomp.cl\",\"clave\":\"\"}"))
                .andExpect(status().isBadRequest());
        verify(service, never()).login(anyString(), anyString());
    }
}
