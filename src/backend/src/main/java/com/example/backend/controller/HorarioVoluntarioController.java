package com.example.backend.controller;

import com.example.backend.dto.CalendarioHorarioResponseDTO;
import com.example.backend.dto.HorarioRequestDTO;
import com.example.backend.dto.HorarioResponseDTO;
import com.example.backend.service.HorarioVoluntarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/horarios")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class HorarioVoluntarioController {

    private final HorarioVoluntarioService horarioVoluntarioService;

    @GetMapping("/calendario/mensual")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'ADMIN', 'GESTOR_TAREAS', 'TI')")
    public ResponseEntity<CalendarioHorarioResponseDTO> obtenerCalendarioMensual(
            @RequestParam int anio,
            @RequestParam int mes,
            @RequestParam(required = false) Integer idVoluntario,
            @RequestParam(required = false) Long habilidadId) {
        return ResponseEntity.ok(
                horarioVoluntarioService.obtenerCalendarioMensual(anio, mes, idVoluntario, habilidadId));
    }

    @GetMapping("/calendario")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'ADMIN', 'GESTOR_TAREAS', 'TI')")
    public ResponseEntity<CalendarioHorarioResponseDTO> obtenerCalendarioPorRango(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Integer idVoluntario,
            @RequestParam(required = false) Long habilidadId) {
        return ResponseEntity.ok(
                horarioVoluntarioService.obtenerCalendarioPorRango(desde, hasta, idVoluntario, habilidadId));
    }

    @GetMapping("/voluntario/{idVoluntario}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'ADMIN', 'GESTOR_TAREAS', 'TI')")
    public ResponseEntity<List<HorarioResponseDTO>> listarPorVoluntario(@PathVariable Integer idVoluntario) {
        return ResponseEntity.ok(horarioVoluntarioService.listarHorariosPorVoluntario(idVoluntario));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'ADMIN', 'GESTOR_TAREAS')")
    public ResponseEntity<HorarioResponseDTO> crear(@Valid @RequestBody HorarioRequestDTO request) {
        HorarioResponseDTO creado = horarioVoluntarioService.crearHorario(request);
        return new ResponseEntity<>(creado, HttpStatus.CREATED);
    }

    @PutMapping("/{idHorario}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'ADMIN', 'GESTOR_TAREAS')")
    public ResponseEntity<HorarioResponseDTO> actualizar(
            @PathVariable Integer idHorario,
            @Valid @RequestBody HorarioRequestDTO request) {
        return ResponseEntity.ok(horarioVoluntarioService.actualizarHorario(idHorario, request));
    }

    @PatchMapping("/{idHorario}/estado")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'ADMIN', 'GESTOR_TAREAS')")
    public ResponseEntity<HorarioResponseDTO> cambiarEstado(
            @PathVariable Integer idHorario,
            @RequestParam boolean activo) {
        return ResponseEntity.ok(horarioVoluntarioService.cambiarEstadoHorario(idHorario, activo));
    }
}