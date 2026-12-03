package com.example.backend.controller;

import com.example.backend.dto.CalendarioHorarioFranjaDTO;
import com.example.backend.dto.CalendarioHorarioResponseDTO;
import com.example.backend.dto.HorarioRequestDTO;
import com.example.backend.dto.HorarioResponseDTO;
import com.example.backend.exception.BusinessValidationException;
import com.example.backend.exception.ConflictException;
import com.example.backend.exception.GlobalExceptionHandler;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.model.DiaSemana;
import com.example.backend.service.HorarioVoluntarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class HorarioVoluntarioControllerTest {

    private static final String VALIDO_JSON = """
            {
              "idVoluntario": 1,
              "diaSemana": "SABADO",
              "horaInicio": "09:30",
              "horaFin": "12:00",
              "activo": true,
              "observaciones": "Apoyo en recepción"
            }
            """;

    @Mock
    private HorarioVoluntarioService service;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new HorarioVoluntarioController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private HorarioResponseDTO respuestaHorario() {
        return HorarioResponseDTO.builder()
                .idHorario(10)
                .idVoluntario(1)
                .nombreVoluntario("Ana")
                .apellidoVoluntario("Quispe")
                .estadoVoluntario("ACTIVO")
                .diaSemana(DiaSemana.SABADO)
                .horaInicio(LocalTime.of(9, 30))
                .horaFin(LocalTime.of(12, 0))
                .activo(true)
                .fechaInicioVigencia(LocalDate.of(2026, 11, 1))
                .fechaFinVigencia(null)
                .observaciones("Apoyo en recepción")
                .build();
    }

    @Test
    void getCalendarioMensual_devuelve200ConOcurrenciasYDiasFinalizados() throws Exception {
        CalendarioHorarioResponseDTO calendario = CalendarioHorarioResponseDTO.builder()
                .desde(LocalDate.of(2026, 11, 1))
                .hasta(LocalDate.of(2026, 11, 30))
                .ocurrencias(List.of(
                        CalendarioHorarioFranjaDTO.builder()
                                .idHorario(10)
                                .idVoluntario(1)
                                .nombreVoluntario("Ana")
                                .apellidoVoluntario("Quispe")
                                .fecha(LocalDate.of(2026, 11, 7))
                                .diaSemana(DiaSemana.SABADO)
                                .horaInicio(LocalTime.of(9, 30))
                                .horaFin(LocalTime.of(12, 0))
                                .historico(false)
                                .build()))
                .diasConAsistenciaFinalizada(List.of(LocalDate.of(2026, 11, 7)))
                .build();

        when(service.obtenerCalendarioMensual(eq(2026), eq(11), isNull(), isNull()))
                .thenReturn(calendario);

        mvc.perform(get("/api/horarios/calendario/mensual")
                        .param("anio", "2026")
                        .param("mes", "11"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.desde").value("2026-11-01"))
                .andExpect(jsonPath("$.hasta").value("2026-11-30"))
                .andExpect(jsonPath("$.ocurrencias[0].idHorario").value(10))
                .andExpect(jsonPath("$.ocurrencias[0].diaSemana").value("SABADO"))
                .andExpect(jsonPath("$.ocurrencias[0].historico").value(false))
                .andExpect(jsonPath("$.diasConAsistenciaFinalizada[0]").value("2026-11-07"));
    }

    @Test
    void getCalendarioPorRango_conFiltros_propagaParametrosAlServicio() throws Exception {
        CalendarioHorarioResponseDTO vacio = CalendarioHorarioResponseDTO.builder()
                .desde(LocalDate.of(2026, 11, 1))
                .hasta(LocalDate.of(2026, 11, 30))
                .ocurrencias(List.of())
                .diasConAsistenciaFinalizada(List.of())
                .build();

        when(service.obtenerCalendarioPorRango(
                eq(LocalDate.of(2026, 11, 1)),
                eq(LocalDate.of(2026, 11, 30)),
                eq(1),
                eq(3L)))
                .thenReturn(vacio);

        mvc.perform(get("/api/horarios/calendario")
                        .param("desde", "2026-11-01")
                        .param("hasta", "2026-11-30")
                        .param("idVoluntario", "1")
                        .param("habilidadId", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ocurrencias").isEmpty());
    }

    @Test
    void getPorVoluntario_devuelve200ConListaEIncluyeFechasDeVigencia() throws Exception {
        when(service.listarHorariosPorVoluntario(1)).thenReturn(List.of(respuestaHorario()));

        mvc.perform(get("/api/horarios/voluntario/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idHorario").value(10))
                .andExpect(jsonPath("$[0].diaSemana").value("SABADO"))
                .andExpect(jsonPath("$[0].fechaInicioVigencia").value("2026-11-01"));
    }

    @Test
    void postCrear_valido_devuelve201() throws Exception {
        when(service.crearHorario(any(HorarioRequestDTO.class))).thenReturn(respuestaHorario());

        mvc.perform(post("/api/horarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALIDO_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idHorario").value(10))
                .andExpect(jsonPath("$.idVoluntario").value(1))
                .andExpect(jsonPath("$.diaSemana").value("SABADO"))
                .andExpect(jsonPath("$.fechaInicioVigencia").value("2026-11-01"));
    }

    @Test
    void postCrear_enDomingo_devuelve400() throws Exception {
        when(service.crearHorario(any(HorarioRequestDTO.class)))
                .thenThrow(new BusinessValidationException("No se permiten asignar horarios los días domingo."));

        String domingoJson = VALIDO_JSON.replace("SABADO", "DOMINGO");
        mvc.perform(post("/api/horarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(domingoJson))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("domingo")));
    }

    @Test
    void postCrear_camposFaltantes_devuelve400SinLlamarAlServicio() throws Exception {
        mvc.perform(post("/api/horarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("voluntario es obligatorio")));

        verifyNoInteractions(service);
    }

    @Test
    void postCrear_voluntarioInactivo_devuelve400() throws Exception {
        when(service.crearHorario(any(HorarioRequestDTO.class)))
                .thenThrow(new BusinessValidationException("Solo se pueden asignar o gestionar horarios para voluntarios en estado ACTIVO."));

        mvc.perform(post("/api/horarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALIDO_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("ACTIVO")));
    }

    @Test
    void postCrear_cruceDeHorario_devuelve409() throws Exception {
        when(service.crearHorario(any(HorarioRequestDTO.class)))
                .thenThrow(new ConflictException("El voluntario ya tiene un horario activo que se cruza en el día SABADO."));

        mvc.perform(post("/api/horarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALIDO_JSON))
                .andExpect(status().isConflict())
                .andExpect(content().string(containsString("cruza")));
    }

    @Test
    void putActualizar_valido_devuelve200() throws Exception {
        when(service.actualizarHorario(eq(10), any(HorarioRequestDTO.class))).thenReturn(respuestaHorario());

        mvc.perform(put("/api/horarios/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALIDO_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idHorario").value(10));
    }

    @Test
    void putActualizar_horarioFinalizado_devuelve400() throws Exception {
        when(service.actualizarHorario(eq(10), any(HorarioRequestDTO.class)))
                .thenThrow(new BusinessValidationException("El horario pertenece a un periodo finalizado y es únicamente histórico."));

        mvc.perform(put("/api/horarios/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALIDO_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("histórico")));
    }

    @Test
    void putActualizar_horarioInexistente_devuelve404() throws Exception {
        when(service.actualizarHorario(eq(99), any(HorarioRequestDTO.class)))
                .thenThrow(new ResourceNotFoundException("Horario no encontrado con ID: 99"));

        mvc.perform(put("/api/horarios/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALIDO_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void patchEstado_cambiaEstadoYDevuelve200() throws Exception {
        HorarioResponseDTO desactivado = respuestaHorario();
        desactivado.setActivo(false);
        when(service.cambiarEstadoHorario(10, false)).thenReturn(desactivado);

        mvc.perform(patch("/api/horarios/10/estado").param("activo", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));

        verify(service).cambiarEstadoHorario(10, false);
    }

    @Test
    void patchEstado_horarioFinalizado_devuelve400() throws Exception {
        when(service.cambiarEstadoHorario(10, true))
                .thenThrow(new BusinessValidationException("El horario pertenece a un periodo finalizado y es únicamente histórico."));

        mvc.perform(patch("/api/horarios/10/estado").param("activo", "true"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("histórico")));
    }
}