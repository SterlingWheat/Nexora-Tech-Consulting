package com.example.backend.service;

import com.example.backend.dto.CalendarioHorarioResponseDTO;
import com.example.backend.dto.HorarioRequestDTO;
import com.example.backend.dto.HorarioResponseDTO;

import java.time.LocalDate;
import java.util.List;

public interface HorarioVoluntarioService {

    CalendarioHorarioResponseDTO obtenerCalendarioMensual(
            int anio,
            int mes,
            Integer idVoluntario,
            Long habilidadId);

    CalendarioHorarioResponseDTO obtenerCalendarioPorRango(
            LocalDate desde,
            LocalDate hasta,
            Integer idVoluntario,
            Long habilidadId);

    List<HorarioResponseDTO> listarHorariosPorVoluntario(Integer idVoluntario);

    HorarioResponseDTO crearHorario(HorarioRequestDTO request);

    HorarioResponseDTO actualizarHorario(Integer idHorario, HorarioRequestDTO request);

    HorarioResponseDTO cambiarEstadoHorario(Integer idHorario, boolean activo);

    int cerrarHorariosVigentesPorVoluntario(Integer idVoluntario, LocalDate fechaFinVigencia);
}