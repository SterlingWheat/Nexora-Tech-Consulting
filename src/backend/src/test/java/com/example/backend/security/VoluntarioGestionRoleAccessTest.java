package com.example.backend.security;

import com.example.backend.controller.VoluntarioGestionController;
import com.example.backend.repository.UsuarioRepository;
import com.example.backend.service.JwtService;
import com.example.backend.service.VoluntarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(VoluntarioGestionController.class)
@Import({com.example.backend.SecurityConfig.class, JwtAuthenticationFilter.class})
class VoluntarioGestionRoleAccessTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private VoluntarioService voluntarioService;
    @MockitoBean
    private UsuarioRepository usuarioRepository;
    @MockitoBean
    private JwtService jwtService;

    @Test
    void voluntarioNoPuedeListarTodosLosVoluntarios() throws Exception {
        mockMvc.perform(get("/api/voluntarios")
                        .with(user("voluntario@example.com").roles("VOLUNTARIO")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(voluntarioService);
    }

    @Test
    void voluntarioNoPuedeFiltrarVoluntarios() throws Exception {
        mockMvc.perform(get("/api/voluntarios/filtrar")
                        .with(user("voluntario@example.com").roles("VOLUNTARIO")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(voluntarioService);
    }

    @Test
    void noAutenticadoRecibe401AlListarVoluntarios() throws Exception {
        mockMvc.perform(get("/api/voluntarios"))
                .andExpect(status().isUnauthorized());
    }
}