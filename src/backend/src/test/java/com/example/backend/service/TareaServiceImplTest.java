package com.example.backend.service;

import com.example.backend.dto.RegistroAvanceRequestDTO;
import com.example.backend.exception.BusinessValidationException;
import com.example.backend.model.CategoriaTarea;
import com.example.backend.model.Tarea;
import com.example.backend.repository.AsignacionTareaRepository;
import com.example.backend.repository.CategoriaTareaRepository;
import com.example.backend.repository.TareaRepository;
import com.example.backend.service.impl.TareaServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TareaServiceImplTest {

    @Mock
    private TareaRepository tareaRepository;

    @Mock
    private CategoriaTareaRepository categoriaTareaRepository;

    @Mock
    private AsignacionTareaRepository asignacionTareaRepository;

    @Mock
    private HistorialTareaService historialTareaService;

    @InjectMocks
    private TareaServiceImpl tareaService;

    private CategoriaTarea categoriaMock;

    @BeforeEach
    void setUp() {
        categoriaMock = CategoriaTarea.builder()
                .idCategoria(1)
                .nombre("Logística")
                .build();
    }

    @Test
    void crearTarea_DebeInicializarEnEstadoPendienteYAvanceCero() {
        Tarea tarea = new Tarea();
        tarea.setTitulo("Organizar donaciones");
        tarea.setCategoria(categoriaMock);

        when(categoriaTareaRepository.findById(1)).thenReturn(Optional.of(categoriaMock));
        when(tareaRepository.save(any(Tarea.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Tarea resultado = tareaService.crearTarea(tarea);

        assertNotNull(resultado);
        assertEquals("Pendiente", resultado.getEstado());
        assertEquals((short) 0, resultado.getAvance());
        verify(tareaRepository).save(any(Tarea.class));
    }

    @Test
    void cambiarEstado_LanzaExcepcionSiTareaEstaEnEstadoTerminal() {
        Tarea tarea = new Tarea();
        tarea.setIdTarea(1);
        tarea.setEstado("Finalizada");
        tarea.setAvance((short) 100);

        when(tareaRepository.findById(1)).thenReturn(Optional.of(tarea));

        BusinessValidationException ex = assertThrows(BusinessValidationException.class, () -> {
            tareaService.cambiarEstado(1, "En progreso", 99);
        });

        assertTrue(ex.getMessage().contains("Transición no permitida"));
        verify(historialTareaService, never()).registrarAccion(any(), any(), any());
        verify(historialTareaService, never()).registrarAccionDetallada(any(), any(), any(), any(), any(), any());
    }

    @Test
    void cambiarEstado_ActualizaEstadoYRegistraHistorial() {
        Tarea tarea = new Tarea();
        tarea.setIdTarea(2);
        tarea.setEstado("Pendiente");
        tarea.setAvance((short) 0);

        when(tareaRepository.findById(2)).thenReturn(Optional.of(tarea));
        when(tareaRepository.save(any(Tarea.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Tarea resultado = tareaService.cambiarEstado(2, "En progreso", 10);

        assertEquals("En progreso", resultado.getEstado());
        verify(tareaRepository).save(tarea);
        verify(historialTareaService).registrarAccionDetallada(
                eq(2),
                eq(10),
                eq("ESTADO"),
                contains("En progreso"),
                eq("Pendiente"),
                eq("En progreso"));
    }

    @Test
    void cambiarEstado_RechazaFinalizadaManualSiAvanceEsMenorA100() {
        Tarea tarea = new Tarea();
        tarea.setIdTarea(21);
        tarea.setEstado("En progreso");
        tarea.setAvance((short) 50);

        when(tareaRepository.findById(21)).thenReturn(Optional.of(tarea));

        assertThrows(BusinessValidationException.class, () ->
                tareaService.cambiarEstado(21, "Finalizada", 10));

        verify(tareaRepository, never()).save(any());
        verify(historialTareaService, never()).registrarAccionDetallada(any(), any(), any(), any(), any(), any());
    }

    @Test
    void registrarAvance_ActualizaAvanceYRegistraHistorialSiEstaEnProgreso() {
        Tarea tarea = new Tarea();
        tarea.setIdTarea(3);
        tarea.setEstado("En progreso");
        tarea.setAvance((short) 10);

        RegistroAvanceRequestDTO request = new RegistroAvanceRequestDTO();
        request.setAvance((short) 60);
        request.setObservacion("Lote clasificado");

        when(tareaRepository.findById(3)).thenReturn(Optional.of(tarea));
        when(asignacionTareaRepository.countActiveByTareaId(3)).thenReturn(1L);
        when(tareaRepository.save(any(Tarea.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Tarea resultado = tareaService.registrarAvance(3, request, 10);

        assertEquals((short) 60, resultado.getAvance());
        assertEquals("En progreso", resultado.getEstado());
        verify(tareaRepository).save(tarea);
        verify(historialTareaService).registrarAccionDetallada(
                eq(3),
                eq(10),
                eq("EDICION"),
                argThat(detalle -> detalle.contains("60%") && detalle.contains("Lote clasificado")),
                eq("10"),
                eq("60"));
        verify(historialTareaService, times(1)).registrarAccionDetallada(any(), any(), any(), any(), any(), any());
    }

    @Test
    void registrarAvance_AlCienPorCiento_CambiaEstadoAFinalizadaYRegistraHistorial() {
        Tarea tarea = new Tarea();
        tarea.setIdTarea(4);
        tarea.setEstado("En progreso");
        tarea.setAvance((short) 80);

        RegistroAvanceRequestDTO request = new RegistroAvanceRequestDTO();
        request.setAvance((short) 100);
        request.setObservacion("Entrega completa");

        when(tareaRepository.findById(4)).thenReturn(Optional.of(tarea));
        when(asignacionTareaRepository.countActiveByTareaId(4)).thenReturn(1L);
        when(tareaRepository.save(any(Tarea.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Tarea resultado = tareaService.registrarAvance(4, request, 10);

        assertEquals((short) 100, resultado.getAvance());
        assertEquals("Finalizada", resultado.getEstado());
        verify(historialTareaService).registrarAccionDetallada(
                eq(4),
                eq(10),
                eq("EDICION"),
                argThat(detalle -> detalle.contains("100%") && detalle.contains("Entrega completa")),
                eq("80"),
                eq("100"));
        verify(historialTareaService).registrarAccionDetallada(
                eq(4),
                eq(10),
                eq("ESTADO"),
                contains("Finalizada"),
                eq("En progreso"),
                eq("Finalizada"));
    }

    @Test
    void registrarAvance_MenorACienEnTareaFinalizada_ReabreEnProgreso() {
        Tarea tarea = new Tarea();
        tarea.setIdTarea(5);
        tarea.setEstado("Finalizada");
        tarea.setAvance((short) 100);

        RegistroAvanceRequestDTO request = new RegistroAvanceRequestDTO();
        request.setAvance((short) 75);
        request.setObservacion("Observación pendiente de corregir");

        when(tareaRepository.findById(5)).thenReturn(Optional.of(tarea));
        when(asignacionTareaRepository.countActiveByTareaId(5)).thenReturn(1L);
        when(tareaRepository.save(any(Tarea.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Tarea resultado = tareaService.registrarAvance(5, request, 10);

        assertEquals((short) 75, resultado.getAvance());
        assertEquals("En progreso", resultado.getEstado());
        verify(historialTareaService).registrarAccionDetallada(
                eq(5),
                eq(10),
                eq("EDICION"),
                argThat(detalle -> detalle.contains("75%")),
                eq("100"),
                eq("75"));
        verify(historialTareaService).registrarAccionDetallada(
                eq(5),
                eq(10),
                eq("ESTADO"),
                contains("En progreso"),
                eq("Finalizada"),
                eq("En progreso"));
    }

    @Test
    void registrarAvance_CeroEnTareaFinalizadaConAsignaciones_VuelveAAsignada() {
        Tarea tarea = new Tarea();
        tarea.setIdTarea(6);
        tarea.setEstado("Finalizada");
        tarea.setAvance((short) 100);

        RegistroAvanceRequestDTO request = new RegistroAvanceRequestDTO();
        request.setAvance((short) 0);

        when(tareaRepository.findById(6)).thenReturn(Optional.of(tarea));
        when(asignacionTareaRepository.countActiveByTareaId(6)).thenReturn(2L);
        when(tareaRepository.save(any(Tarea.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Tarea resultado = tareaService.registrarAvance(6, request, 10);

        assertEquals((short) 0, resultado.getAvance());
        assertEquals("Asignada", resultado.getEstado());
    }

    @Test
    void registrarAvance_LanzaExcepcionSiEstaCancelada() {
        Tarea tarea = new Tarea();
        tarea.setIdTarea(7);
        tarea.setEstado("Cancelada");
        tarea.setAvance((short) 10);

        RegistroAvanceRequestDTO request = new RegistroAvanceRequestDTO();
        request.setAvance((short) 50);

        when(tareaRepository.findById(7)).thenReturn(Optional.of(tarea));

        BusinessValidationException ex = assertThrows(BusinessValidationException.class, () -> {
            tareaService.registrarAvance(7, request, 10);
        });

        assertTrue(ex.getMessage().contains("Cancelada"));
        verify(historialTareaService, never()).registrarAccion(any(), any(), any());
        verify(historialTareaService, never()).registrarAccionDetallada(any(), any(), any(), any(), any(), any());
    }

    @Test
    void filtrarTareas_reenviaElFiltroAbiertaAlRepositorio() {
        tareaService.filtrarTareas(null, null, null, null, null, true, null);

        verify(tareaRepository).filtrarTareas(null, null, null, null, null, true, Tarea.ESTADOS_TERMINALES, null);
    }
}