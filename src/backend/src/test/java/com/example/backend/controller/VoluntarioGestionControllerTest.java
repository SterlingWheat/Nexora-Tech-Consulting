package com.example.backend.controller;

import com.example.backend.dto.HistorialUnificadoResponseDTO;
import com.example.backend.exception.BusinessValidationException;
import com.example.backend.exception.ConflictException;
import com.example.backend.exception.GlobalExceptionHandler;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.model.DiaSemana;
import com.example.backend.model.Voluntario;
import com.example.backend.repository.UsuarioRepository;
import com.example.backend.service.VoluntarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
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
class VoluntarioGestionControllerTest {

    private static final String VALIDO = """
            {
              "nombre":"Ana",
              "apellido":"Quispe",
              "documento":"1234567",
              "email":"ana@correo.com",
              "telefono":"70012345",
              "institucion":"UCB",
              "carrera":"IngenierÃ­a de Sistemas",
              "fechaIngreso":"2026-03-01",
              "tipoVinculacion":"VOLUNTARIO",
              "habilidadesIds":[1, 2]
            }
            """;

    @Mock
    private VoluntarioService service;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new VoluntarioGestionController(service, mock(UsuarioRepository.class)))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private Voluntario guardado() {
        return Voluntario.builder()
                .idVoluntario(1)
                .nombre("Ana")
                .apellido("Quispe")
                .documento("1234567")
                .email("ana@correo.com")
                .telefono("70012345")
                .institucion("UCB")
                .carreraProfesion("IngenierÃ­a de Sistemas")
                .fechaIngreso(LocalDate.of(2026, 3, 1))
                .tipoVinculacion(Voluntario.VINCULACION_VOLUNTARIO)
                .estado(Voluntario.ESTADO_ACTIVO)
                .copiaCarnetEntregada(false)
                .actaCompromisoFirmada(false)
                .fechaCreacion(LocalDateTime.now())
                .build();
    }

    @Test
    void post_valido_devuelve201ConVoluntarioActivo() throws Exception {
        when(service.registrarVoluntario(any(), any(), any(), any())).thenReturn(guardado());

        mvc.perform(post("/api/voluntarios").contentType(MediaType.APPLICATION_JSON).content(VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idVoluntario").value(1))
                .andExpect(jsonPath("$.estado").value("ACTIVO"))
                .andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.institucion").value("UCB"))
                .andExpect(jsonPath("$.carrera").value("IngenierÃ­a de Sistemas"))
                .andExpect(jsonPath("$.fechaIngreso").value("2026-03-01"))
                .andExpect(jsonPath("$.tipoVinculacion").value("VOLUNTARIO"))
                .andExpect(jsonPath("$.copiaCarnetEntregada").value(false))
                .andExpect(jsonPath("$.actaCompromisoFirmada").value(false));
    }

    @Test
    void post_duplicado_devuelve409ConMensajeClaro() throws Exception {
        when(service.registrarVoluntario(any(), any(), any(), any()))
                .thenThrow(new ConflictException("Ya existe un voluntario registrado con el documento 1234567"));

        mvc.perform(post("/api/voluntarios").contentType(MediaType.APPLICATION_JSON).content(VALIDO))
                .andExpect(status().isConflict())
                .andExpect(content().string(containsString("Ya existe un voluntario")));
    }

    @Test
    void post_camposObligatoriosFaltantes_devuelve400ConMensajes() throws Exception {
        String invalido = "{\"nombre\":\"\",\"apellido\":\"\",\"documento\":\"\",\"email\":\"\"}";

        mvc.perform(post("/api/voluntarios").contentType(MediaType.APPLICATION_JSON).content(invalido))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("El nombre es obligatorio")))
                .andExpect(content().string(containsString("El documento es obligatorio")));

        verify(service, never()).registrarVoluntario(any(), any(), any(), any());
    }

    @Test
    void post_correoConFormatoInvalido_devuelve400() throws Exception {
        String invalido = VALIDO.replace("ana@correo.com", "no-es-correo");

        mvc.perform(post("/api/voluntarios").contentType(MediaType.APPLICATION_JSON).content(invalido))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("formato")));
    }

    @Test
    void post_telefonoInvalido_devuelve400() throws Exception {
        String invalido = VALIDO.replace("70012345", "abc");

        mvc.perform(post("/api/voluntarios").contentType(MediaType.APPLICATION_JSON).content(invalido))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("formato")));
    }

    @Test
    void post_telefonoDeMasDe20Caracteres_devuelve400() throws Exception {
        String invalido = VALIDO.replace("70012345", "1234567890123456789012");

        mvc.perform(post("/api/voluntarios").contentType(MediaType.APPLICATION_JSON).content(invalido))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("formato")));

        verify(service, never()).registrarVoluntario(any(), any(), any(), any());
    }

    @Test
    void post_telefonoDeExactamente20Caracteres_esValido() throws Exception {
        when(service.registrarVoluntario(any(), any(), any(), any())).thenReturn(guardado());

        String limite = VALIDO.replace("70012345", "12345678901234567890");

        mvc.perform(post("/api/voluntarios").contentType(MediaType.APPLICATION_JSON).content(limite))
                .andExpect(status().isCreated());
    }

    @Test
    void put_valido_devuelve200ConFechaModificacion() throws Exception {
        Voluntario actualizado = guardado();
        actualizado.setCopiaCarnetEntregada(true);
        actualizado.setActaCompromisoFirmada(true);
        actualizado.setFechaModificacion(LocalDateTime.now());

        when(service.actualizarVoluntario(eq(1), any(), any())).thenReturn(actualizado);

        mvc.perform(put("/api/voluntarios/1").contentType(MediaType.APPLICATION_JSON).content(VALIDO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fechaModificacion").exists())
                .andExpect(jsonPath("$.copiaCarnetEntregada").value(true))
                .andExpect(jsonPath("$.actaCompromisoFirmada").value(true));
    }

    @Test
    void put_inexistente_devuelve404() throws Exception {
        when(service.actualizarVoluntario(eq(99), any(), any()))
                .thenThrow(new ResourceNotFoundException("Voluntario no encontrado con ID: 99"));

        mvc.perform(put("/api/voluntarios/99").contentType(MediaType.APPLICATION_JSON).content(VALIDO))
                .andExpect(status().isNotFound());
    }

    @Test
    void put_duplicado_devuelve409() throws Exception {
        when(service.actualizarVoluntario(eq(1), any(), any()))
                .thenThrow(new ConflictException("Ya existe un voluntario registrado con el correo ana@correo.com"));

        mvc.perform(put("/api/voluntarios/1").contentType(MediaType.APPLICATION_JSON).content(VALIDO))
                .andExpect(status().isConflict());
    }

    @Test
    void get_lista_devuelve200() throws Exception {
        when(service.listarVoluntarios()).thenReturn(List.of(guardado()));

        mvc.perform(get("/api/voluntarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].documento").value("1234567"));
    }

    @Test
    void get_porIdInexistente_devuelve404() throws Exception {
        when(service.obtenerVoluntarioPorId(99)).thenThrow(new ResourceNotFoundException("no existe"));

        mvc.perform(get("/api/voluntarios/99/detalle")).andExpect(status().isNotFound());
    }

    @Test
    void patch_estado_aInactivo_devuelve200ConVoluntarioInactivo() throws Exception {
        Voluntario inactivo = guardado();
        inactivo.setEstado(Voluntario.ESTADO_INACTIVO);
        when(service.cambiarEstado(1, "INACTIVO", null)).thenReturn(inactivo);

        mvc.perform(patch("/api/voluntarios/1/estado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nuevoEstado\":\"INACTIVO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idVoluntario").value(1))
                .andExpect(jsonPath("$.estado").value("INACTIVO"))
                .andExpect(jsonPath("$.activo").value(false));

        verify(service).cambiarEstado(1, "INACTIVO", null);
    }

    @Test
    void patch_estado_aFinalizadoConFechaConclusion_devuelve200() throws Exception {
        Voluntario finalizado = guardado();
        finalizado.setEstado(Voluntario.ESTADO_FINALIZADO);
        finalizado.setFechaConclusion(LocalDate.of(2026, 11, 30));
        when(service.cambiarEstado(1, "FINALIZADO", LocalDate.of(2026, 11, 30))).thenReturn(finalizado);

        mvc.perform(patch("/api/voluntarios/1/estado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nuevoEstado\":\"FINALIZADO\",\"fechaConclusion\":\"2026-11-30\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("FINALIZADO"))
                .andExpect(jsonPath("$.fechaConclusion").value("2026-11-30"));

        verify(service).cambiarEstado(1, "FINALIZADO", LocalDate.of(2026, 11, 30));
    }

    @Test
    void patch_estado_aFinalizadoSinFechaConclusion_devuelve400() throws Exception {
        when(service.cambiarEstado(1, "FINALIZADO", null))
                .thenThrow(new BusinessValidationException("Debes ingresar la fecha de salida/conclusiÃ³n para finalizar el voluntariado."));

        mvc.perform(patch("/api/voluntarios/1/estado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nuevoEstado\":\"FINALIZADO\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("fecha de salida/conclusiÃ³n")));
    }

    @Test
    void patch_estado_inexistente_devuelve404() throws Exception {
        when(service.cambiarEstado(99, "INACTIVO", null))
                .thenThrow(new ResourceNotFoundException("Voluntario no encontrado con ID: 99"));

        mvc.perform(patch("/api/voluntarios/99/estado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nuevoEstado\":\"INACTIVO\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getFiltrar_conTexto_devuelve200ConResultadosPaginados() throws Exception {
        Pageable pageable = PageRequest.of(0, 10, Sort.by("nombre").ascending());
        when(service.buscarVoluntarios(eq("ana"), isNull(), isNull(), isNull(), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(guardado()), pageable, 1));

        mvc.perform(get("/api/voluntarios/filtrar").param("texto", "ana"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].documento").value("1234567"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void getFiltrar_conEstadoDiaHorarioYHabilidad_propagaTodosLosFiltros() throws Exception {
        Pageable pageable = PageRequest.of(0, 10, Sort.by("nombre").ascending());
        when(service.buscarVoluntarios(isNull(), eq("ACTIVO"), eq(DiaSemana.SABADO), eq(1L), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        mvc.perform(get("/api/voluntarios/filtrar")
                        .param("estado", "ACTIVO")
                        .param("diaSemana", "SABADO")
                        .param("habilidadId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());

        verify(service).buscarVoluntarios(null, "ACTIVO", DiaSemana.SABADO, 1L, pageable);
    }

    @Test
    void getFiltrar_conPageYSize_losUsaParaPaginar() throws Exception {
        Pageable pageable = PageRequest.of(2, 5, Sort.by("nombre").ascending());
        when(service.buscarVoluntarios(any(), any(), any(), any(), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(), pageable, 37));

        mvc.perform(get("/api/voluntarios/filtrar").param("page", "2").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(37))
                .andExpect(jsonPath("$.number").value(2));
    }

    @Test
    void getFiltrar_conSizeExcesivo_loAcotaA100() throws Exception {
        Pageable pageable = PageRequest.of(0, 100, Sort.by("nombre").ascending());
        when(service.buscarVoluntarios(any(), any(), any(), any(), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        mvc.perform(get("/api/voluntarios/filtrar").param("size", "5000"))
                .andExpect(status().isOk());

        verify(service).buscarVoluntarios(null, null, null, null, pageable);
    }

    @Test
    void getFiltrar_conDiaSemanaInvalido_devuelve400() throws Exception {
        mvc.perform(get("/api/voluntarios/filtrar").param("diaSemana", "NOEXISTE"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void obtenerHistorial_valido_devuelveLista() throws Exception {
        HistorialUnificadoResponseDTO dto = HistorialUnificadoResponseDTO.builder()
                .participacionId(1L)
                .tipo("TAREA")
                .nombre("Mantenimiento")
                .fecha(LocalDate.now())
                .estado("COMPLETADA")
                .build();

        when(service.obtenerHistorialUnificado(eq(1), isNull(), isNull())).thenReturn(List.of(dto));

        mvc.perform(get("/api/voluntarios/1/historial"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size()").value(1))
                .andExpect(jsonPath("$[0].tipo").value("TAREA"));
    }
}