package com.example.backend.security;

import com.example.backend.controller.AsistenciaVoluntarioController;
import com.example.backend.dto.AsistenciaResponseDTO;
import com.example.backend.service.AsistenciaVoluntarioService;
import com.example.backend.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AsistenciaVoluntarioController.class)
@Import({com.example.backend.SecurityConfig.class, JwtAuthenticationFilter.class})
class AsistenciaRoleAccessTest {

    private static final String BODY_ASISTENCIA = """
            {
              "idVoluntario": 1,
              "idHorario": 10,
              "fechaAsistencia": "2026-11-28",
              "estadoAsistencia": "PRESENTE"
            }
            """;

    private static final String BODY_DIARIA = """
            {
              "fecha": "2026-11-28",
              "finalizar": false,
              "registros": [
                {
                  "idVoluntario": 1,
                  "idHorario": 10,
                  "estadoAsistencia": "PRESENTE"
                }
              ]
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AsistenciaVoluntarioService asistenciaVoluntarioService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void administradorPuedeConsultarDiaGuardarDiariaRegistrarYActualizarAsistencia() throws Exception {
        when(asistenciaVoluntarioService.obtenerAsistenciaPorDia(LocalDate.of(2026, 11, 28)))
                .thenReturn(List.of());
        when(asistenciaVoluntarioService.guardarAsistenciaDiaria(any(), eq("admin")))
                .thenReturn(List.of());
        when(asistenciaVoluntarioService.registrarAsistencia(any(), eq("admin")))
                .thenReturn(AsistenciaResponseDTO.builder().idAsistencia(1).build());
        when(asistenciaVoluntarioService.actualizarAsistencia(eq(1), any(), eq("admin")))
                .thenReturn(AsistenciaResponseDTO.builder().idAsistencia(1).build());

        mockMvc.perform(get("/api/asistencias/dia/2026-11-28")
                        .with(user("admin").roles("ADMINISTRADOR")))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/asistencias/diaria")
                        .with(user("admin").roles("ADMINISTRADOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY_DIARIA))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/asistencias")
                        .with(user("admin").roles("ADMINISTRADOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY_ASISTENCIA))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/asistencias/1")
                        .with(user("admin").roles("ADMINISTRADOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY_ASISTENCIA))
                .andExpect(status().isOk());
    }

    @Test
    void gestorTareasNoPuedeConsultarDiaGuardarDiariaRegistrarNiActualizarAsistencia() throws Exception {
        mockMvc.perform(get("/api/asistencias/dia/2026-11-28")
                        .with(user("gestor").roles("GESTOR_TAREAS")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/asistencias/diaria")
                        .with(user("gestor").roles("GESTOR_TAREAS"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY_DIARIA))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/asistencias")
                        .with(user("gestor").roles("GESTOR_TAREAS"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY_ASISTENCIA))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/asistencias/1")
                        .with(user("gestor").roles("GESTOR_TAREAS"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY_ASISTENCIA))
                .andExpect(status().isForbidden());

        verifyNoInteractions(asistenciaVoluntarioService);
    }

    @Test
    void tiNoPuedeRegistrarAsistencia() throws Exception {
        mockMvc.perform(post("/api/asistencias")
                        .with(user("ti").roles("TI"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY_ASISTENCIA))
                .andExpect(status().isForbidden());

        verifyNoInteractions(asistenciaVoluntarioService);
    }

    @Test
    void voluntarioNoPuedeRegistrarNiConsultarHistorialPorEsteEndpoint() throws Exception {
        mockMvc.perform(post("/api/asistencias")
                        .with(user("voluntario").roles("VOLUNTARIO"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY_ASISTENCIA))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/asistencias/voluntario/1/historial")
                        .with(user("voluntario").roles("VOLUNTARIO")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(asistenciaVoluntarioService);
    }

    @Test
    void gestorTareasPuedeConsultarHistorialDeAsistenciaDeVoluntario() throws Exception {
        when(asistenciaVoluntarioService.obtenerHistorialPorVoluntario(1, null, null))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/asistencias/voluntario/1/historial")
                        .with(user("gestor").roles("GESTOR_TAREAS")))
                .andExpect(status().isOk());
    }

    @Test
    void noAutenticado_recibe401() throws Exception {
        mockMvc.perform(post("/api/asistencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY_ASISTENCIA))
                .andExpect(status().isUnauthorized());
    }
}