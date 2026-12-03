package com.example.backend.service.impl;

import com.example.backend.dto.ConteoPorEstadoDTO;
import com.example.backend.dto.DashboardMetricsDTO;
import com.example.backend.model.Tarea;
import com.example.backend.repository.AsignacionTareaRepository;
import com.example.backend.repository.HorarioVoluntarioRepository;
import com.example.backend.repository.TareaRepository;
import com.example.backend.repository.VoluntarioRepository;
import com.example.backend.service.DashboardService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class DashboardServiceImpl implements DashboardService {

    private final VoluntarioRepository voluntarioRepository;
    private final TareaRepository tareaRepository;
    private final AsignacionTareaRepository asignacionTareaRepository;
    private final HorarioVoluntarioRepository horarioVoluntarioRepository;

    public DashboardServiceImpl(
            VoluntarioRepository voluntarioRepository,
            TareaRepository tareaRepository,
            AsignacionTareaRepository asignacionTareaRepository,
            HorarioVoluntarioRepository horarioVoluntarioRepository) {
        this.voluntarioRepository = voluntarioRepository;
        this.tareaRepository = tareaRepository;
        this.asignacionTareaRepository = asignacionTareaRepository;
        this.horarioVoluntarioRepository = horarioVoluntarioRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardMetricsDTO obtenerMetricas() {
        long voluntariosActivos = voluntarioRepository.contarActivos();
        long voluntariosInactivos = voluntarioRepository.contarInactivos();
        long voluntariosFinalizados = voluntarioRepository.contarFinalizados();

        List<ConteoPorEstadoDTO> tareasPorEstado = tareaRepository.contarPorEstado().stream()
                .map(fila -> new ConteoPorEstadoDTO(fila.getEstado(), fila.getCantidad()))
                .collect(Collectors.toList());

        long horariosActivos = horarioVoluntarioRepository.findActivosParaCalendario(null, null).stream()
                .filter(h -> Boolean.TRUE.equals(h.getActivo())
                        && com.example.backend.model.Voluntario.ESTADO_ACTIVO.equalsIgnoreCase(h.getVoluntario().getEstado()))
                .count();

        long asignacionesPendientes = asignacionTareaRepository.countPendientes(Tarea.ESTADOS_TERMINALES);

        return new DashboardMetricsDTO(
                voluntariosActivos,
                voluntariosInactivos,
                voluntariosFinalizados,
                tareaRepository.contarAbiertas(Tarea.ESTADOS_TERMINALES),
                tareasPorEstado,
                horariosActivos,
                asignacionesPendientes);
    }
}