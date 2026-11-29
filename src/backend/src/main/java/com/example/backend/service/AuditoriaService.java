package com.example.backend.service;

import com.example.backend.dto.AuditoriaResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.ZonedDateTime;

public interface AuditoriaService {
    void registrar(String usuario, String accion, String ip, String detalle);
    Page<AuditoriaResponseDTO> obtenerAuditorias(String usuario, ZonedDateTime fechaInicio, ZonedDateTime fechaFin, Pageable pageable);
}