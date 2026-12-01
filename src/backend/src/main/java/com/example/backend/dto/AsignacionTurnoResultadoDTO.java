package com.example.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AsignacionTurnoResultadoDTO {
    private List<AsignacionTurnoResponseDTO> asignaciones;
    private List<String> advertencias;
}