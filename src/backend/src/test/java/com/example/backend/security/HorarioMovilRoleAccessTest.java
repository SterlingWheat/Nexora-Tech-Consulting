package com.example.backend.security;

import com.example.backend.controller.HorarioMovilController;
import com.example.backend.model.Usuario;
import com.example.backend.model.Voluntario;
import com.example.backend.repository.AsistenciaVoluntarioRepository;
import com.example.backend.repository.HorarioVoluntarioRepository;
import com.example.backend.repository.UsuarioRepository;
import com.example.backend.repository.VoluntarioRepository;
import com.example.backend.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HorarioMovilController.class)
@Import({com.example.backend.SecurityConfig.class, JwtAuthenticationFilter.class})
class HorarioMovilRoleAccessTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HorarioVoluntarioRepository horarioRepository;
    @MockitoBean
    private AsistenciaVoluntarioRepository asistenciaRepository;
    @MockitoBean
    private UsuarioRepository usuarioRepository;
    @MockitoBean
    private VoluntarioRepository voluntarioRepository;
    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private Clock clock;

    @Test
    void voluntarioPuedeConsultarSusPropiosHorarios() throws Exception {
        Usuario usuario = Usuario.builder().idUsuario(27).email("voluntario@example.com").build();
        Voluntario voluntario = Voluntario.builder().idVoluntario(12).usuario(usuario).build();

        when(clock.instant()).thenReturn(java.time.Instant.parse("2026-12-03T15:00:00Z"));
        when(clock.getZone()).thenReturn(java.time.ZoneOffset.UTC);
        when(usuarioRepository.findByEmail("voluntario@example.com")).thenReturn(Optional.of(usuario));
        when(voluntarioRepository.findByUsuarioIdUsuario(27)).thenReturn(Optional.of(voluntario));
        when(horarioRepository.findAllByVoluntarioId(12)).thenReturn(List.of());
        when(asistenciaRepository.findHistorialByVoluntario(12, null, null)).thenReturn(List.of());

        mockMvc.perform(get("/api/movil/horarios/me")
                        .with(user("voluntario@example.com").roles("VOLUNTARIO")))
                .andExpect(status().isOk());
    }

    @Test
    void administradorNoPuedeConsultarEndpointMovilDeHorarios() throws Exception {
        mockMvc.perform(get("/api/movil/horarios/me")
                        .with(user("admin").roles("ADMINISTRADOR")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(horarioRepository, asistenciaRepository);
    }

    @Test
    void gestorTareasNoPuedeConsultarEndpointMovilDeHorarios() throws Exception {
        mockMvc.perform(get("/api/movil/horarios/me")
                        .with(user("gestor").roles("GESTOR_TAREAS")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(horarioRepository, asistenciaRepository);
    }

    @Test
    void tiNoPuedeConsultarEndpointMovilDeHorarios() throws Exception {
        mockMvc.perform(get("/api/movil/horarios/me")
                        .with(user("ti").roles("TI")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(horarioRepository, asistenciaRepository);
    }

    @Test
    void noAutenticadoRecibe401() throws Exception {
        mockMvc.perform(get("/api/movil/horarios/me"))
                .andExpect(status().isUnauthorized());
    }
}