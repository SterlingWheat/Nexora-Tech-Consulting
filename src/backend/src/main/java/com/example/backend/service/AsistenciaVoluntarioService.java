package com.example.backend.service;

import com.example.backend.dto.AsistenciaDiariaRequestDTO;
import com.example.backend.dto.AsistenciaRequestDTO;
import com.example.backend.dto.AsistenciaResponseDTO;

import java.time.LocalDate;
import java.util.List;

public interface AsistenciaVoluntarioService {

    AsistenciaResponseDTO registrarAsistencia(AsistenciaRequestDTO request, String emailAdministrador);

    AsistenciaResponseDTO actualizarAsistencia(Integer idAsistencia, AsistenciaRequestDTO request, String emailAdministrador);

    List<AsistenciaResponseDTO> obtenerAsistenciaPorDia(LocalDate fecha);

    List<AsistenciaResponseDTO> guardarAsistenciaDiaria(AsistenciaDiariaRequestDTO request, String emailAdministrador);

    List<AsistenciaResponseDTO> obtenerHistorialPorVoluntario(
            Integer idVoluntario,
            LocalDate desde,
            LocalDate hasta);

    List<AsistenciaResponseDTO> consultarAsistenciasPorRango(
            LocalDate desde,
            LocalDate hasta,
            Integer idVoluntario);
}