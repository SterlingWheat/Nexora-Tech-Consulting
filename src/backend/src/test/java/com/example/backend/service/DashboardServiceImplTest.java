package com.example.backend.service;

import com.example.backend.dto.DashboardMetricsDTO;
import com.example.backend.model.HorarioVoluntario;
import com.example.backend.model.Tarea;
import com.example.backend.repository.AsignacionTareaRepository;
import com.example.backend.repository.ConteoPorEstado;
import com.example.backend.repository.HorarioVoluntarioRepository;
import com.example.backend.repository.TareaRepository;
import com.example.backend.repository.VoluntarioRepository;
import com.example.backend.service.impl.DashboardServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceImplTest {

    @Mock
    private VoluntarioRepository voluntarioRepository;
    @Mock
    private TareaRepository tareaRepository;
    @Mock
    private AsignacionTareaRepository asignacionTareaRepository;
    @Mock
    private HorarioVoluntarioRepository horarioVoluntarioRepository;

    private DashboardServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new DashboardServiceImpl(
                voluntarioRepository,
                tareaRepository,
                asignacionTareaRepository,
                horarioVoluntarioRepository);
    }

    private static ConteoPorEstado conteo(String estado, long cantidad) {
        return new ConteoPorEstado() {
            @Override public String getEstado() { return estado; }
            @Override public Long getCantidad() { return cantidad; }
        };
    }

    @Test
    void obtenerMetricas_devuelveLosIndicadoresClaveDeVoluntariosTareasYHorarios() {
        when(voluntarioRepository.count()).thenReturn(20L);
        when(voluntarioRepository.contarActivos()).thenReturn(15L);
        when(tareaRepository.contarAbiertas(Tarea.ESTADOS_TERMINALES)).thenReturn(7L);
        when(tareaRepository.contarPorEstado()).thenReturn(List.of(
                conteo("Pendiente", 3L), conteo("En progreso", 4L), conteo("Finalizada", 10L)));
        when(horarioVoluntarioRepository.findActivosParaCalendario(null, null))
                .thenReturn(List.of(new HorarioVoluntario(), new HorarioVoluntario(), new HorarioVoluntario()));
        when(asignacionTareaRepository.countPendientes(Tarea.ESTADOS_TERMINALES)).thenReturn(2L);

        DashboardMetricsDTO metricas = service.obtenerMetricas();

        assertEquals(15L, metricas.voluntariosActivos());
        assertEquals(5L, metricas.voluntariosInactivos());
        assertEquals(7L, metricas.tareasAbiertas());
        assertEquals(3L, metricas.horariosActivos());
        assertEquals(2L, metricas.asignacionesPendientes());
    }

    @Test
    void obtenerMetricas_incluyeElDesglosePorEstadoParaElGrafico() {
        when(voluntarioRepository.count()).thenReturn(1L);
        when(voluntarioRepository.contarActivos()).thenReturn(1L);
        when(tareaRepository.contarPorEstado()).thenReturn(List.of(conteo("Pendiente", 3L)));
        when(horarioVoluntarioRepository.findActivosParaCalendario(null, null)).thenReturn(List.of());

        DashboardMetricsDTO metricas = service.obtenerMetricas();

        assertEquals(1, metricas.tareasPorEstado().size());
        assertEquals("Pendiente", metricas.tareasPorEstado().get(0).estado());
        assertEquals(3L, metricas.tareasPorEstado().get(0).cantidad());
    }

    @Test
    void obtenerMetricas_sinVoluntariosInactivos_noQuedaNegativo() {
        when(voluntarioRepository.count()).thenReturn(5L);
        when(voluntarioRepository.contarActivos()).thenReturn(5L);
        when(tareaRepository.contarPorEstado()).thenReturn(List.of());
        when(horarioVoluntarioRepository.findActivosParaCalendario(null, null)).thenReturn(List.of());

        DashboardMetricsDTO metricas = service.obtenerMetricas();

        assertEquals(0L, metricas.voluntariosInactivos());
    }
}