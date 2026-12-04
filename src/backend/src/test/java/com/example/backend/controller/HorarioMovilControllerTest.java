package com.example.backend.controller;

//import com.example.backend.exception.BusinessValidationException;
import com.example.backend.exception.GlobalExceptionHandler;
import com.example.backend.model.AsistenciaVoluntario;
import com.example.backend.model.DiaSemana;
import com.example.backend.model.HorarioVoluntario;
import com.example.backend.model.Usuario;
import com.example.backend.model.Voluntario;
import com.example.backend.repository.AsistenciaVoluntarioRepository;
import com.example.backend.repository.HorarioVoluntarioRepository;
import com.example.backend.repository.UsuarioRepository;
import com.example.backend.repository.VoluntarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class HorarioMovilControllerTest {

    private static final Clock RELOJ_FIJO =
            Clock.fixed(Instant.parse("2026-12-03T15:00:00Z"), ZoneId.of("America/La_Paz"));

    @Mock
    private HorarioVoluntarioRepository horarioRepository;
    @Mock
    private AsistenciaVoluntarioRepository asistenciaRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private VoluntarioRepository voluntarioRepository;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        HorarioMovilController controller = new HorarioMovilController(
                horarioRepository,
                asistenciaRepository,
                usuarioRepository,
                voluntarioRepository,
                RELOJ_FIJO);
        mvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getMisHorarios_devuelveHorariosVigentesEHistorialDelVoluntarioAutenticado() throws Exception {
        Usuario usuario = Usuario.builder().idUsuario(27).email("ricardo.camacho@ucb.edu.bo").build();
        Voluntario voluntario = Voluntario.builder()
                .idVoluntario(12)
                .usuario(usuario)
                .nombre("Tomas")
                .apellido("Montalvo")
                .estado(Voluntario.ESTADO_ACTIVO)
                .fechaIngreso(LocalDate.of(2026, 11, 1))
                .build();

        HorarioVoluntario horarioVigente = HorarioVoluntario.builder()
                .idHorario(50)
                .voluntario(voluntario)
                .diaSemana(DiaSemana.VIERNES)
                .horaInicio(LocalTime.of(9, 30))
                .horaFin(LocalTime.of(12, 0))
                .activo(true)
                .fechaInicioVigencia(LocalDate.of(2026, 11, 1))
                .observaciones("Turno mañana")
                .build();

        HorarioVoluntario horarioInactivo = HorarioVoluntario.builder()
                .idHorario(54)
                .voluntario(voluntario)
                .diaSemana(DiaSemana.SABADO)
                .horaInicio(LocalTime.of(9, 30))
                .horaFin(LocalTime.of(12, 0))
                .activo(false)
                .fechaInicioVigencia(LocalDate.of(2026, 11, 1))
                .fechaFinVigencia(LocalDate.of(2026, 11, 30))
                .build();

        AsistenciaVoluntario asistenciaHistorial = AsistenciaVoluntario.builder()
                .idAsistencia(11)
                .voluntario(voluntario)
                .horario(horarioInactivo)
                .usuarioRegistro(Usuario.builder().idUsuario(21).nombre("Administrador Ricardo").build())
                .fechaAsistencia(LocalDate.of(2026, 11, 28))
                .horaInicioProgramada(LocalTime.of(9, 30))
                .horaFinProgramada(LocalTime.of(12, 0))
                .estadoAsistencia(AsistenciaVoluntario.ESTADO_PRESENTE)
                .horaEntrada(LocalTime.of(9, 30))
                .horaSalida(LocalTime.of(12, 0))
                .finalizada(true)
                .build();

        when(usuarioRepository.findByEmail("ricardo.camacho@ucb.edu.bo")).thenReturn(Optional.of(usuario));
        when(voluntarioRepository.findByUsuarioIdUsuario(27)).thenReturn(Optional.of(voluntario));
        when(horarioRepository.findAllByVoluntarioId(12))
                .thenReturn(List.of(horarioVigente, horarioInactivo));
        when(asistenciaRepository.findHistorialByVoluntario(
                12, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 3)))
                .thenReturn(List.of(asistenciaHistorial));

        mvc.perform(get("/api/movil/horarios/me")
                        .param("desde", "2026-11-01")
                        .param("hasta", "2026-12-03")
                        .principal(new UsernamePasswordAuthenticationToken("ricardo.camacho@ucb.edu.bo", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vigentes.length()").value(1))
                .andExpect(jsonPath("$.vigentes[0].idHorario").value(50))
                .andExpect(jsonPath("$.vigentes[0].diaSemana").value("VIERNES"))
                .andExpect(jsonPath("$.historial.length()").value(1))
                .andExpect(jsonPath("$.historial[0].idAsistencia").value(11))
                .andExpect(jsonPath("$.historial[0].estadoAsistencia").value("PRESENTE"));

        verify(horarioRepository).findAllByVoluntarioId(12);
        verify(asistenciaRepository).findHistorialByVoluntario(
                12, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 3));
    }

    @Test
    void getMisHorarios_rangoInvalido_devuelve400() throws Exception {
        mvc.perform(get("/api/movil/horarios/me")
                        .param("desde", "2026-12-10")
                        .param("hasta", "2026-12-01")
                        .principal(new UsernamePasswordAuthenticationToken("ricardo.camacho@ucb.edu.bo", null)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("hasta")));
    }

    @Test
    void getMisHorarios_sinPerfilVoluntario_devuelve404() throws Exception {
        Usuario usuario = Usuario.builder().idUsuario(27).email("ricardo.camacho@ucb.edu.bo").build();
        when(usuarioRepository.findByEmail("ricardo.camacho@ucb.edu.bo")).thenReturn(Optional.of(usuario));
        when(voluntarioRepository.findByUsuarioIdUsuario(27)).thenReturn(Optional.empty());

        mvc.perform(get("/api/movil/horarios/me")
                        .principal(new UsernamePasswordAuthenticationToken("ricardo.camacho@ucb.edu.bo", null)))
                .andExpect(status().isNotFound());
    }
}