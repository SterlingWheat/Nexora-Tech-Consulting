package com.example.backend.service;

import com.example.backend.dto.LogEntryDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;

public interface LogOperativoService {
    Page<LogEntryDTO> obtenerLogs(String nivel, LocalDate fecha, Pageable pageable);
}