package com.example.backend.service;

import com.example.backend.dto.DashboardMetricsDTO;
import com.example.backend.model.HorarioVoluntario;
import com.example.backend.model.Tarea;
import com.example.backend.model.Voluntario;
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
        Voluntario volActivo = Voluntario.builder().estado(Voluntario.ESTADO_ACTIVO).build();
        HorarioVoluntario h1 = HorarioVoluntario.builder().voluntario(volActivo).activo(true).build();
        HorarioVoluntario h2 = HorarioVoluntario.builder().voluntario(volActivo).activo(true).build();
        HorarioVoluntario h3 = HorarioVoluntario.builder().voluntario(volActivo).activo(true).build();

        when(voluntarioRepository.contarActivos()).thenReturn(15L);
        when(voluntarioRepository.contarInactivos()).thenReturn(3L);
        when(voluntarioRepository.contarFinalizados()).thenReturn(2L);
        when(tareaRepository.contarAbiertas(Tarea.ESTADOS_TERMINALES)).thenReturn(7L);
        when(tareaRepository.contarPorEstado()).thenReturn(List.of(
                conteo("Pendiente", 3L), conteo("En progreso", 4L), conteo("Finalizada", 10L)));
        when(horarioVoluntarioRepository.findActivosParaCalendario(null, null))
                .thenReturn(List.of(h1, h2, h3));
        when(asignacionTareaRepository.countPendientes(Tarea.ESTADOS_TERMINALES)).thenReturn(2L);

        DashboardMetricsDTO metricas = service.obtenerMetricas();

        assertEquals(15L, metricas.voluntariosActivos());
        assertEquals(3L, metricas.voluntariosInactivos());
        assertEquals(2L, metricas.voluntariosFinalizados());
        assertEquals(7L, metricas.tareasAbiertas());
        assertEquals(3L, metricas.horariosActivos());
        assertEquals(2L, metricas.asignacionesPendientes());
    }

    @Test
    void obtenerMetricas_incluyeElDesglosePorEstadoParaElGrafico() {
        when(voluntarioRepository.contarActivos()).thenReturn(1L);
        when(voluntarioRepository.contarInactivos()).thenReturn(0L);
        when(voluntarioRepository.contarFinalizados()).thenReturn(0L);
        when(tareaRepository.contarPorEstado()).thenReturn(List.of(conteo("Pendiente", 3L)));
        when(horarioVoluntarioRepository.findActivosParaCalendario(null, null)).thenReturn(List.of());

        DashboardMetricsDTO metricas = service.obtenerMetricas();

        assertEquals(1, metricas.tareasPorEstado().size());
        assertEquals("Pendiente", metricas.tareasPorEstado().get(0).estado());
        assertEquals(3L, metricas.tareasPorEstado().get(0).cantidad());
    }

    @Test
    void obtenerMetricas_sinVoluntariosInactivosNiFinalizados_devuelveCero() {
        when(voluntarioRepository.contarActivos()).thenReturn(5L);
        when(voluntarioRepository.contarInactivos()).thenReturn(0L);
        when(voluntarioRepository.contarFinalizados()).thenReturn(0L);
        when(tareaRepository.contarPorEstado()).thenReturn(List.of());
        when(horarioVoluntarioRepository.findActivosParaCalendario(null, null)).thenReturn(List.of());

        DashboardMetricsDTO metricas = service.obtenerMetricas();

        assertEquals(0L, metricas.voluntariosInactivos());
        assertEquals(0L, metricas.voluntariosFinalizados());
    }
}