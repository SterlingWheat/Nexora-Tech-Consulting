package com.example.backend.controller;

import com.example.backend.dto.ConfiguracionDTO;
import com.example.backend.dto.ConfiguracionUpdateRequest;
import com.example.backend.service.ConfiguracionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/configuracion")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ConfiguracionController {

    private final ConfiguracionService configuracionService;

    // HU2 - CA1: Acceso restringido a personal de TI y Administradores
    @GetMapping
    @PreAuthorize("hasAnyRole('TI', 'ADMINISTRADOR')")
    public ResponseEntity<List<ConfiguracionDTO>> obtenerConfiguraciones() {
        return ResponseEntity.ok(configuracionService.obtenerTodas());
    }

    // HU2 - CA3: Al usar @PutMapping en este controlador, AuditoriaAspect
    // interceptará automáticamente la petición y registrará el cambio de configuración en BD.
    @PutMapping("/{clave}")
    @PreAuthorize("hasAnyRole('TI', 'ADMINISTRADOR')")
    public ResponseEntity<ConfiguracionDTO> actualizarConfiguracion(
            @PathVariable String clave,
            @Valid @RequestBody ConfiguracionUpdateRequest request) {
        
        ConfiguracionDTO actualizada = configuracionService.actualizarParametro(clave, request);
        return ResponseEntity.ok(actualizada);
    }
}