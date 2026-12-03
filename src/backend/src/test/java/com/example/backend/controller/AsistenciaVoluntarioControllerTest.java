package com.example.backend.controller;

import com.example.backend.dto.AsistenciaDiariaRequestDTO;
import com.example.backend.dto.AsistenciaRequestDTO;
import com.example.backend.dto.AsistenciaResponseDTO;
import com.example.backend.exception.BusinessValidationException;
import com.example.backend.exception.ConflictException;
import com.example.backend.exception.GlobalExceptionHandler;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.model.DiaSemana;
import com.example.backend.service.AsistenciaVoluntarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AsistenciaVoluntarioControllerTest {

    private static final String VALIDO_JSON = """
            {
              "idVoluntario": 1,
              "idHorario": 10,
              "fechaAsistencia": "2026-11-28",
              "estadoAsistencia": "PRESENTE",
              "horaEntrada": "09:30",
              "horaSalida": "12:00",
              "observaciones": "Asistió puntualmente"
            }
            """;

    private static final String DIARIA_VALIDO_JSON = """
            {
              "fecha": "2026-11-28",
              "finalizar": false,
              "registros": [
                {
                  "idVoluntario": 1,
                  "idHorario": 10,
                  "estadoAsistencia": "PRESENTE",
                  "horaEntrada": "09:30",
                  "horaSalida": "12:00",
                  "observaciones": null
                }
              ]
            }
            """;

    @Mock
    private AsistenciaVoluntarioService service;

    private MockMvc mvc;
    private UsernamePasswordAuthenticationToken authAdmin;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new AsistenciaVoluntarioController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        authAdmin = new UsernamePasswordAuthenticationToken("admin@casaamandita.org", null);
    }

    private AsistenciaResponseDTO respuestaAsistencia() {
        return AsistenciaResponseDTO.builder()
                .idAsistencia(50)
                .idVoluntario(1)
                .nombreVoluntario("Ana")
                .apellidoVoluntario("Quispe")
                .estadoVoluntario("ACTIVO")
                .idHorario(10)
                .diaSemana(DiaSemana.SABADO)
                .fechaAsistencia(LocalDate.of(2026, 11, 28))
                .horaInicioProgramada(LocalTime.of(9, 30))
                .horaFinProgramada(LocalTime.of(12, 0))
                .estadoAsistencia("PRESENTE")
                .horaEntrada(LocalTime.of(9, 30))
                .horaSalida(LocalTime.of(12, 0))
                .observaciones("Asistió puntualmente")
                .finalizada(false)
                .registradoPor("Administrador")
                .build();
    }

    @Test
    void getPorDia_devuelve200ConVoluntariosProgramados() throws Exception {
        when(service.obtenerAsistenciaPorDia(LocalDate.of(2026, 11, 28)))
                .thenReturn(List.of(respuestaAsistencia()));

        mvc.perform(get("/api/asistencias/dia/2026-11-28")
                        .principal(authAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idVoluntario").value(1))
                .andExpect(jsonPath("$[0].estadoAsistencia").value("PRESENTE"))
                .andExpect(jsonPath("$[0].finalizada").value(false));
    }

    @Test
    void postGuardarDiaria_valido_devuelve200YPropagaUsuarioAutenticado() throws Exception {
        when(service.guardarAsistenciaDiaria(any(AsistenciaDiariaRequestDTO.class), eq("admin@casaamandita.org")))
                .thenReturn(List.of(respuestaAsistencia()));

        mvc.perform(post("/api/asistencias/diaria")
                        .principal(authAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(DIARIA_VALIDO_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idAsistencia").value(50));

        verify(service).guardarAsistenciaDiaria(any(AsistenciaDiariaRequestDTO.class), eq("admin@casaamandita.org"));
    }

    @Test
    void postRegistrar_valido_devuelve201YPropagaUsuarioAutenticado() throws Exception {
        when(service.registrarAsistencia(any(AsistenciaRequestDTO.class), eq("admin@casaamandita.org")))
                .thenReturn(respuestaAsistencia());

        mvc.perform(post("/api/asistencias")
                        .principal(authAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALIDO_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idAsistencia").value(50))
                .andExpect(jsonPath("$.estadoAsistencia").value("PRESENTE"))
                .andExpect(jsonPath("$.registradoPor").value("Administrador"));

        verify(service).registrarAsistencia(any(AsistenciaRequestDTO.class), eq("admin@casaamandita.org"));
    }

    @Test
    void postRegistrar_camposFaltantes_devuelve400SinLlamarAlServicio() throws Exception {
        mvc.perform(post("/api/asistencias")
                        .principal(authAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("voluntario es obligatorio")));

        verifyNoInteractions(service);
    }

    @Test
    void postRegistrar_duplicada_devuelve409() throws Exception {
        when(service.registrarAsistencia(any(AsistenciaRequestDTO.class), eq("admin@casaamandita.org")))
                .thenThrow(new ConflictException("Ya existe un registro de asistencia para este voluntario, horario y fecha."));

        mvc.perform(post("/api/asistencias")
                        .principal(authAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALIDO_JSON))
                .andExpect(status().isConflict())
                .andExpect(content().string(containsString("Ya existe un registro")));
    }

    @Test
    void postRegistrar_fechaNoCoincideConHorario_devuelve400() throws Exception {
        when(service.registrarAsistencia(any(AsistenciaRequestDTO.class), eq("admin@casaamandita.org")))
                .thenThrow(new BusinessValidationException("La fecha no corresponde al día del horario."));

        mvc.perform(post("/api/asistencias")
                        .principal(authAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALIDO_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("no corresponde")));
    }

    @Test
    void postRegistrar_posteriorAFechaDeSalida_devuelve400() throws Exception {
        when(service.registrarAsistencia(any(AsistenciaRequestDTO.class), eq("admin@casaamandita.org")))
                .thenThrow(new BusinessValidationException("La fecha de asistencia supera la fecha de salida."));

        mvc.perform(post("/api/asistencias")
                        .principal(authAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALIDO_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("fecha de salida")));
    }

    @Test
    void putActualizar_valido_devuelve200() throws Exception {
        when(service.actualizarAsistencia(eq(50), any(AsistenciaRequestDTO.class), eq("admin@casaamandita.org")))
                .thenReturn(respuestaAsistencia());

        mvc.perform(put("/api/asistencias/50")
                        .principal(authAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALIDO_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idAsistencia").value(50));
    }

    @Test
    void putActualizar_finalizada_devuelve400() throws Exception {
        when(service.actualizarAsistencia(eq(50), any(AsistenciaRequestDTO.class), eq("admin@casaamandita.org")))
                .thenThrow(new BusinessValidationException("La asistencia ya fue registrada y finalizada y no puede modificarse."));

        mvc.perform(put("/api/asistencias/50")
                        .principal(authAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALIDO_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("finalizada")));
    }

    @Test
    void putActualizar_inexistente_devuelve404() throws Exception {
        when(service.actualizarAsistencia(eq(999), any(AsistenciaRequestDTO.class), eq("admin@casaamandita.org")))
                .thenThrow(new ResourceNotFoundException("Asistencia no encontrada con ID: 999"));

        mvc.perform(put("/api/asistencias/999")
                        .principal(authAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALIDO_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void getHistorialPorVoluntario_devuelve200ConRegistros() throws Exception {
        when(service.obtenerHistorialPorVoluntario(
                eq(1),
                eq(LocalDate.of(2026, 11, 1)),
                eq(LocalDate.of(2026, 11, 30))))
                .thenReturn(List.of(respuestaAsistencia()));

        mvc.perform(get("/api/asistencias/voluntario/1/historial")
                        .param("desde", "2026-11-01")
                        .param("hasta", "2026-11-30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idAsistencia").value(50))
                .andExpect(jsonPath("$[0].estadoAsistencia").value("PRESENTE"));
    }

    @Test
    void getConsultarPorRango_devuelve200() throws Exception {
        when(service.consultarAsistenciasPorRango(
                eq(LocalDate.of(2026, 11, 1)),
                eq(LocalDate.of(2026, 11, 30)),
                eq(1)))
                .thenReturn(List.of(respuestaAsistencia()));

        mvc.perform(get("/api/asistencias")
                        .param("desde", "2026-11-01")
                        .param("hasta", "2026-11-30")
                        .param("idVoluntario", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size()").value(1));
    }
}