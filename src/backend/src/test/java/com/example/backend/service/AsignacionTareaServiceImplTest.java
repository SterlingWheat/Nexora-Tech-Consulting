package com.example.backend.service;

import com.example.backend.exception.BusinessValidationException;
import com.example.backend.exception.ConflictException;
import com.example.backend.model.AsignacionTarea;
import com.example.backend.model.Tarea;
import com.example.backend.model.Voluntario;
import com.example.backend.mail.NotificationTemplateType;
import com.example.backend.notification.NotificationOutboxService;
import com.example.backend.repository.AsignacionTareaRepository;
import com.example.backend.repository.TareaRepository;
import com.example.backend.repository.VoluntarioRepository;
import com.example.backend.service.impl.AsignacionTareaServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.argThat;

@ExtendWith(MockitoExtension.class)
class AsignacionTareaServiceImplTest {

    @Mock
    private AsignacionTareaRepository asignacionTareaRepository;

    @Mock
    private TareaRepository tareaRepository;

    @Mock
    private VoluntarioRepository voluntarioRepository;

    @Mock
    private HistorialTareaService historialTareaService;

    @Mock
    private NotificationOutboxService notificationOutboxService;

    @InjectMocks
    private AsignacionTareaServiceImpl asignacionService;

    @Test
    void asignarVoluntarios_CambiaEstadoAAsignadaYRegistraHistorial() {
        Tarea tarea = new Tarea();
        tarea.setIdTarea(10);
        tarea.setEstado("Pendiente");
        tarea.setTitulo("Limpieza de sala");

        Voluntario voluntario = Voluntario.builder()
                .idVoluntario(5)
                .estado(Voluntario.ESTADO_ACTIVO)
                .nombre("Ana")
                .apellido("Quispe")
                .email("ana@example.com")
                .build();

        when(tareaRepository.findById(10)).thenReturn(Optional.of(tarea));
        when(voluntarioRepository.findById(5)).thenReturn(Optional.of(voluntario));
        when(asignacionTareaRepository.existsActiveByTareaAndVoluntario(10, 5)).thenReturn(false);
        when(asignacionTareaRepository.saveAll(any())).thenAnswer(invocation -> {
            List<AsignacionTarea> assignments = invocation.getArgument(0);
            assignments.get(0).setIdAsignacion(101);
            return assignments;
        });

        List<AsignacionTarea> resultado = asignacionService.asignarVoluntarios(10, List.of(5), 1);

        assertEquals(1, resultado.size());
        assertEquals("Asignada", tarea.getEstado());
        verify(tareaRepository).save(tarea);
        verify(historialTareaService).registrarAccion(eq(10), eq(1), contains("Ana Quispe"));
        verify(notificationOutboxService).enqueue(
                eq("task-assignment:101"),
                eq(NotificationTemplateType.ASIGNACION),
                eq("ana@example.com"),
                eq("Ana Quispe"),
                eq("Limpieza de sala"),
                argThat(date -> date != null && !date.isBlank()));
    }

    @Test
    void asignarVoluntarios_LanzaExcepcionSiVoluntarioEstaInactivo() {
        Tarea tarea = new Tarea();
        tarea.setIdTarea(10);
        tarea.setEstado("Pendiente");

        Voluntario voluntarioInactivo = Voluntario.builder()
                .idVoluntario(5)
                .estado(Voluntario.ESTADO_INACTIVO)
                .nombre("Carlos")
                .apellido("Perez")
                .build();

        when(tareaRepository.findById(10)).thenReturn(Optional.of(tarea));
        when(voluntarioRepository.findById(5)).thenReturn(Optional.of(voluntarioInactivo));

        BusinessValidationException ex = assertThrows(BusinessValidationException.class, () -> {
            asignacionService.asignarVoluntarios(10, List.of(5), 1);
        });

        assertTrue(ex.getMessage().contains("activo") && ex.getMessage().contains("no puede ser asignado"));
        verify(asignacionTareaRepository, never()).saveAll(any());
    }

    @Test
    void cancelarAsignacionConservaRegistroNotificaYDevuelveTareaSinAsignadosAPendiente() {
        Tarea tarea = new Tarea();
        tarea.setIdTarea(10);
        tarea.setEstado("Asignada");
        tarea.setTitulo("Limpieza de sala");
        Voluntario voluntario = Voluntario.builder()
                .idVoluntario(5)
                .estado(Voluntario.ESTADO_ACTIVO)
                .nombre("Ana")
                .apellido("Quispe")
                .email("ana@example.com")
                .build();
        AsignacionTarea asignacion = AsignacionTarea.builder()
                .idAsignacion(101)
                .tarea(tarea)
                .voluntario(voluntario)
                .estadoRespuesta("Asignado")
                .build();

        when(tareaRepository.findById(10)).thenReturn(Optional.of(tarea));
        when(asignacionTareaRepository.findById(101)).thenReturn(Optional.of(asignacion));
        when(asignacionTareaRepository.countActiveByTareaId(10)).thenReturn(0L);

        asignacionService.cancelarAsignacion(10, 101, 2);

        assertEquals("Cancelada", asignacion.getEstadoRespuesta());
        assertEquals("Pendiente", tarea.getEstado());
        verify(asignacionTareaRepository).save(asignacion);
        verify(asignacionTareaRepository, never()).delete(any());
        verify(notificationOutboxService).enqueue(
                eq("task-assignment-cancellation:101"),
                eq(NotificationTemplateType.CANCELACION_ASIGNACION),
                eq("ana@example.com"),
                eq("Ana Quispe"),
                eq("Limpieza de sala"),
                argThat(date -> date != null && !date.isBlank()));
        verify(historialTareaService).registrarAccion(
                eq(10), eq(2), contains("Ana Quispe"));
    }

    @Test
    void cancelarAsignacionRechazaUnRegistroYaCancelado() {
        Tarea tarea = new Tarea();
        tarea.setIdTarea(10);
        Voluntario voluntario = Voluntario.builder()
                .idVoluntario(5)
                .estado(Voluntario.ESTADO_ACTIVO)
                .nombre("Ana")
                .apellido("Quispe")
                .email("ana@example.com")
                .build();
        AsignacionTarea asignacion = AsignacionTarea.builder()
                .idAsignacion(101)
                .tarea(tarea)
                .voluntario(voluntario)
                .estadoRespuesta("Cancelada")
                .build();
        when(tareaRepository.findById(10)).thenReturn(Optional.of(tarea));
        when(asignacionTareaRepository.findById(101)).thenReturn(Optional.of(asignacion));

        assertThrows(ConflictException.class, () -> asignacionService.cancelarAsignacion(10, 101, 2));
        verify(asignacionTareaRepository, never()).save(any());
        verifyNoInteractions(notificationOutboxService);
    }

    @Test
    void responderAsignacionConfirmaSoloLaAsignacionDelVoluntario() {
        Tarea tarea = new Tarea();
        tarea.setIdTarea(10);
        Voluntario voluntario = Voluntario.builder()
                .idVoluntario(5)
                .estado(Voluntario.ESTADO_ACTIVO)
                .nombre("Ana")
                .apellido("Quispe")
                .build();
        AsignacionTarea asignacion = AsignacionTarea.builder()
                .idAsignacion(101)
                .tarea(tarea)
                .voluntario(voluntario)
                .estadoRespuesta("Asignado")
                .build();
        when(tareaRepository.findById(10)).thenReturn(Optional.of(tarea));
        when(asignacionTareaRepository.findById(101)).thenReturn(Optional.of(asignacion));

        asignacionService.responderAsignacion(10, 101, 5, 15, true);

        assertEquals("Confirmada", asignacion.getEstadoRespuesta());
        verify(asignacionTareaRepository).save(asignacion);
        verify(historialTareaService).registrarAccion(eq(10), eq(15), contains("confirmó"));
    }

    @Test
    void responderAsignacionRechazaLiberandoCupoDeLaTarea() {
        Tarea tarea = new Tarea();
        tarea.setIdTarea(10);
        tarea.setEstado("Asignada");
        Voluntario voluntario = Voluntario.builder()
                .idVoluntario(5)
                .estado(Voluntario.ESTADO_ACTIVO)
                .nombre("Ana")
                .apellido("Quispe")
                .build();
        AsignacionTarea asignacion = AsignacionTarea.builder()
                .idAsignacion(101)
                .tarea(tarea)
                .voluntario(voluntario)
                .estadoRespuesta("Asignado")
                .build();
        when(tareaRepository.findById(10)).thenReturn(Optional.of(tarea));
        when(asignacionTareaRepository.findById(101)).thenReturn(Optional.of(asignacion));
        when(asignacionTareaRepository.countActiveByTareaId(10)).thenReturn(0L);

        asignacionService.responderAsignacion(10, 101, 5, 15, false);

        assertEquals("Rechazada", asignacion.getEstadoRespuesta());
        assertEquals("Pendiente", tarea.getEstado());
        verify(tareaRepository).save(tarea);
        verify(historialTareaService).registrarAccion(eq(10), eq(15), contains("rechazó"));
    }

    @Test
    void responderAsignacionNoPermiteResponderLaAsignacionDeOtroVoluntario() {
        Tarea tarea = new Tarea();
        tarea.setIdTarea(10);
        AsignacionTarea asignacion = AsignacionTarea.builder()
                .idAsignacion(101)
                .tarea(tarea)
                .voluntario(Voluntario.builder().idVoluntario(5).estado(Voluntario.ESTADO_ACTIVO).build())
                .estadoRespuesta("Asignado")
                .build();
        when(tareaRepository.findById(10)).thenReturn(Optional.of(tarea));
        when(asignacionTareaRepository.findById(101)).thenReturn(Optional.of(asignacion));

        assertThrows(com.example.backend.exception.ResourceNotFoundException.class,
                () -> asignacionService.responderAsignacion(10, 101, 6, 16, false));

        verify(asignacionTareaRepository, never()).save(any());
        verifyNoInteractions(historialTareaService);
    }

    @Test
    void responderAsignacionNoPermiteCambiarUnaRespuestaAnterior() {
        Tarea tarea = new Tarea();
        tarea.setIdTarea(10);
        AsignacionTarea asignacion = AsignacionTarea.builder()
                .idAsignacion(101)
                .tarea(tarea)
                .voluntario(Voluntario.builder().idVoluntario(5).estado(Voluntario.ESTADO_ACTIVO).build())
                .estadoRespuesta("Confirmada")
                .build();
        when(tareaRepository.findById(10)).thenReturn(Optional.of(tarea));
        when(asignacionTareaRepository.findById(101)).thenReturn(Optional.of(asignacion));

        assertThrows(ConflictException.class,
                () -> asignacionService.responderAsignacion(10, 101, 5, 15, false));

        verify(asignacionTareaRepository, never()).save(any());
    }

    @Test
    void asignarVoluntarios_LanzaExcepcionSiTareaEstaFinalizada() {
        Tarea tarea = new Tarea();
        tarea.setIdTarea(10);
        tarea.setEstado("Finalizada");

        when(tareaRepository.findById(10)).thenReturn(Optional.of(tarea));

        BusinessValidationException ex = assertThrows(BusinessValidationException.class, () -> {
            asignacionService.asignarVoluntarios(10, List.of(5), 1);
        });

        assertTrue(ex.getMessage().contains("No se pueden asignar voluntarios a una tarea Finalizada o Cancelada"));
        verify(voluntarioRepository, never()).findById(any());
    }

    @Test
    void obtenerAsignacionesDelVoluntario_devuelveTituloDescripcionEstadoYFecha() {
        Tarea tarea = new Tarea();
        tarea.setIdTarea(10);
        tarea.setTitulo("Limpieza de sala");
        tarea.setDescripcion("Barrer y trapear");

        java.time.LocalDateTime fecha = java.time.LocalDateTime.of(2026, 11, 20, 9, 0);
        AsignacionTarea asignacion = AsignacionTarea.builder()
                .idAsignacion(101)
                .tarea(tarea)
                .estadoRespuesta("Pendiente")
                .fechaAsignacion(fecha)
                .build();
        when(asignacionTareaRepository.findByVoluntarioIdVoluntario(5)).thenReturn(List.of(asignacion));

        var resultado = asignacionService.obtenerAsignacionesDelVoluntario(5);

        assertEquals(1, resultado.size());
        assertEquals("Limpieza de sala", resultado.get(0).titulo());
        assertEquals("Barrer y trapear", resultado.get(0).descripcion());
        assertEquals("Pendiente", resultado.get(0).estado());
        assertEquals(fecha, resultado.get(0).fechaAsignacion());
    }

    @Test
    void obtenerAsignacionesDelVoluntario_lasOrdenaPorFechaDeAsignacionAscendente() {
        Tarea tarea = new Tarea();
        tarea.setIdTarea(10);
        tarea.setTitulo("Tarea");

        AsignacionTarea masReciente = AsignacionTarea.builder().idAsignacion(2).tarea(tarea)
                .fechaAsignacion(java.time.LocalDateTime.of(2026, 12, 1, 0, 0)).build();
        AsignacionTarea masAntigua = AsignacionTarea.builder().idAsignacion(1).tarea(tarea)
                .fechaAsignacion(java.time.LocalDateTime.of(2026, 11, 1, 0, 0)).build();
        AsignacionTarea sinFecha = AsignacionTarea.builder().idAsignacion(3).tarea(tarea)
                .fechaAsignacion(null).build();
        when(asignacionTareaRepository.findByVoluntarioIdVoluntario(5))
                .thenReturn(List.of(masReciente, masAntigua, sinFecha));

        var resultado = asignacionService.obtenerAsignacionesDelVoluntario(5);

        assertEquals(List.of(1, 2, 3), resultado.stream().map(dto -> dto.idAsignacion()).toList());
    }
}