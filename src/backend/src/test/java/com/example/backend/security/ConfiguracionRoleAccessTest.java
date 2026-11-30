package com.example.backend.security;

import com.example.backend.controller.ConfiguracionController;
import com.example.backend.dto.ConfiguracionUpdateRequest;
import com.example.backend.service.ConfiguracionService;
import com.example.backend.service.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ConfiguracionController.class)
@Import({com.example.backend.SecurityConfig.class, JwtAuthenticationFilter.class})
class ConfiguracionRoleAccessTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private ConfiguracionService configuracionService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void personalTIPuedeConsultarConfiguraciones() throws Exception {
        when(configuracionService.obtenerTodas()).thenReturn(List.of());

        mockMvc.perform(get("/api/configuracion").with(user("ti").roles("TI")))
                .andExpect(status().isOk());
    }

    @Test
    void administradorPuedeConsultarConfiguraciones() throws Exception {
        when(configuracionService.obtenerTodas()).thenReturn(List.of());

        mockMvc.perform(get("/api/configuracion").with(user("admin").roles("ADMINISTRADOR")))
                .andExpect(status().isOk());
    }

    @Test
    void gestorTareasNoPuedeConsultarConfiguraciones() throws Exception {
        mockMvc.perform(get("/api/configuracion").with(user("gestor").roles("GESTOR_TAREAS")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(configuracionService);
    }

    @Test
    void voluntarioNoPuedeActualizarConfiguraciones() throws Exception {
        ConfiguracionUpdateRequest request = new ConfiguracionUpdateRequest();
        request.setValor("valor");

        mockMvc.perform(put("/api/configuracion/smtp.host")
                        .with(user("voluntario").roles("VOLUNTARIO"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(configuracionService);
    }

    @Test
    void personalTIPuedeActualizarConfiguraciones() throws Exception {
        ConfiguracionUpdateRequest request = new ConfiguracionUpdateRequest();
        request.setValor("nuevo_valor");

        mockMvc.perform(put("/api/configuracion/smtp.host")
                        .with(user("ti").roles("TI"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    void noAutenticadoRecibe401() throws Exception {
        mockMvc.perform(get("/api/configuracion"))
                .andExpect(status().isUnauthorized());
    }
}