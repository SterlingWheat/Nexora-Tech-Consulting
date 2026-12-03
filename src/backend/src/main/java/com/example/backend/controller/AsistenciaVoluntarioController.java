package com.example.backend.controller;

import com.example.backend.dto.AsistenciaDiariaRequestDTO;
import com.example.backend.dto.AsistenciaRequestDTO;
import com.example.backend.dto.AsistenciaResponseDTO;
import com.example.backend.service.AsistenciaVoluntarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/asistencias")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AsistenciaVoluntarioController {

    private final AsistenciaVoluntarioService asistenciaVoluntarioService;

    @GetMapping("/dia/{fecha}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'ADMIN')")
    public ResponseEntity<List<AsistenciaResponseDTO>> obtenerPorDia(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return ResponseEntity.ok(asistenciaVoluntarioService.obtenerAsistenciaPorDia(fecha));
    }

    @PostMapping("/diaria")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'ADMIN')")
    public ResponseEntity<List<AsistenciaResponseDTO>> guardarDiaria(
            @Valid @RequestBody AsistenciaDiariaRequestDTO request,
            Authentication authentication) {
        String emailAdmin = authentication != null ? authentication.getName() : null;
        return ResponseEntity.ok(asistenciaVoluntarioService.guardarAsistenciaDiaria(request, emailAdmin));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'ADMIN')")
    public ResponseEntity<AsistenciaResponseDTO> registrar(
            @Valid @RequestBody AsistenciaRequestDTO request,
            Authentication authentication) {
        String emailAdmin = authentication != null ? authentication.getName() : null;
        AsistenciaResponseDTO registrada = asistenciaVoluntarioService.registrarAsistencia(request, emailAdmin);
        return new ResponseEntity<>(registrada, HttpStatus.CREATED);
    }

    @PutMapping("/{idAsistencia}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'ADMIN')")
    public ResponseEntity<AsistenciaResponseDTO> actualizar(
            @PathVariable Integer idAsistencia,
            @Valid @RequestBody AsistenciaRequestDTO request,
            Authentication authentication) {
        String emailAdmin = authentication != null ? authentication.getName() : null;
        return ResponseEntity.ok(
                asistenciaVoluntarioService.actualizarAsistencia(idAsistencia, request, emailAdmin));
    }

    @GetMapping("/voluntario/{idVoluntario}/historial")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'ADMIN', 'GESTOR_TAREAS', 'TI')")
    public ResponseEntity<List<AsistenciaResponseDTO>> historialPorVoluntario(
            @PathVariable Integer idVoluntario,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return ResponseEntity.ok(
                asistenciaVoluntarioService.obtenerHistorialPorVoluntario(idVoluntario, desde, hasta));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'ADMIN', 'GESTOR_TAREAS', 'TI')")
    public ResponseEntity<List<AsistenciaResponseDTO>> consultarPorRango(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Integer idVoluntario) {
        return ResponseEntity.ok(
                asistenciaVoluntarioService.consultarAsistenciasPorRango(desde, hasta, idVoluntario));
    }
}