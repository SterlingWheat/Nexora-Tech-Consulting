package com.example.backend.controller;

import com.example.backend.dto.AuditoriaResponseDTO;
import com.example.backend.service.AuditoriaService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.ZonedDateTime;

@RestController
@RequestMapping("/api/auditoria")
@RequiredArgsConstructor
public class AuditoriaController {

    private final AuditoriaService auditoriaService;

    // Solo roles administrativos pueden consultar la auditoría (HU1 - CA2)
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'ADMIN')")
    public ResponseEntity<Page<AuditoriaResponseDTO>> obtenerAuditorias(
            @RequestParam(name = "usuario", required = false) String usuario,
            @RequestParam(name = "fechaInicio", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime fechaInicio,
            @RequestParam(name = "fechaFin", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime fechaFin,
            @PageableDefault(sort = "fechaHora", direction = Sort.Direction.DESC) Pageable pageable) {

        Page<AuditoriaResponseDTO> auditorias = auditoriaService.obtenerAuditorias(usuario, fechaInicio, fechaFin, pageable);
        return ResponseEntity.ok(auditorias);
    }
}