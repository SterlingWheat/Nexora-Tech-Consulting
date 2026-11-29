package com.example.backend.controller;

import com.example.backend.dto.LogEntryDTO;
import com.example.backend.service.LogOperativoService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/logs")
@RequiredArgsConstructor
public class LogOperativoController {

    private final LogOperativoService logOperativoService;

    // Exclusivo para el personal de TI (HU2 - CA2)
    @GetMapping
    @PreAuthorize("hasRole('TI')")
    public ResponseEntity<Page<LogEntryDTO>> obtenerLogs(
            @RequestParam(name = "nivel", required = false) String nivel,
            @RequestParam(name = "fecha", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @PageableDefault(size = 100) Pageable pageable) {

        Page<LogEntryDTO> logs = logOperativoService.obtenerLogs(nivel, fecha, pageable);
        return ResponseEntity.ok(logs);
    }
}