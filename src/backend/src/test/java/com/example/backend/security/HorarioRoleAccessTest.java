package com.example.backend.security;

import com.example.backend.controller.HorarioVoluntarioController;
import com.example.backend.dto.CalendarioHorarioResponseDTO;
import com.example.backend.dto.HorarioResponseDTO;
import com.example.backend.service.HorarioVoluntarioService;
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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HorarioVoluntarioController.class)
@Import({com.example.backend.SecurityConfig.class, JwtAuthenticationFilter.class})
class HorarioRoleAccessTest {

    private static final String BODY_HORARIO = """
            {
              "idVoluntario": 1,
              "diaSemana": "SABADO",
              "horaInicio": "09:30",
              "horaFin": "12:00"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HorarioVoluntarioService horarioVoluntarioService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void administradorPuedeConsultarCalendarioMensualYRegistrarHorario() throws Exception {
        when(horarioVoluntarioService.obtenerCalendarioMensual(2026, 11, null, null))
                .thenReturn(CalendarioHorarioResponseDTO.builder()
                        .desde(LocalDate.of(2026, 11, 1))
                        .hasta(LocalDate.of(2026, 11, 30))
                        .ocurrencias(List.of())
                        .build());
        when(horarioVoluntarioService.crearHorario(any()))
                .thenReturn(HorarioResponseDTO.builder().idHorario(1).build());

        mockMvc.perform(get("/api/horarios/calendario/mensual")
                        .param("anio", "2026")
                        .param("mes", "11")
                        .with(user("admin").roles("ADMINISTRADOR")))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/horarios")
                        .with(user("admin").roles("ADMINISTRADOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY_HORARIO))
                .andExpect(status().isCreated());
    }

    @Test
    void gestorTareasPuedeConsultarYRegistrarHorario() throws Exception {
        when(horarioVoluntarioService.crearHorario(any()))
                .thenReturn(HorarioResponseDTO.builder().idHorario(1).build());

        mockMvc.perform(post("/api/horarios")
                        .with(user("gestor").roles("GESTOR_TAREAS"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY_HORARIO))
                .andExpect(status().isCreated());
    }

    @Test
    void tiPuedeConsultarCalendarioPeroNoRegistrarHorarios() throws Exception {
        when(horarioVoluntarioService.obtenerCalendarioMensual(2026, 11, null, null))
                .thenReturn(CalendarioHorarioResponseDTO.builder()
                        .desde(LocalDate.of(2026, 11, 1))
                        .hasta(LocalDate.of(2026, 11, 30))
                        .ocurrencias(List.of())
                        .build());

        mockMvc.perform(get("/api/horarios/calendario/mensual")
                        .param("anio", "2026")
                        .param("mes", "11")
                        .with(user("ti").roles("TI")))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/horarios")
                        .with(user("ti").roles("TI"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY_HORARIO))
                .andExpect(status().isForbidden());
    }

    @Test
    void voluntarioNoPuedeConsultarNiRegistrarHorarios() throws Exception {
        mockMvc.perform(get("/api/horarios/calendario/mensual")
                        .param("anio", "2026")
                        .param("mes", "11")
                        .with(user("voluntario").roles("VOLUNTARIO")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/horarios")
                        .with(user("voluntario").roles("VOLUNTARIO"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY_HORARIO))
                .andExpect(status().isForbidden());

        verifyNoInteractions(horarioVoluntarioService);
    }

    @Test
    void noAutenticado_recibe401() throws Exception {
        mockMvc.perform(get("/api/horarios/calendario/mensual")
                        .param("anio", "2026")
                        .param("mes", "11"))
                .andExpect(status().isUnauthorized());
    }
}