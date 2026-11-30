package com.example.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CambioEstadoVoluntarioRequestDTO {

    @NotBlank(message = "El nuevo estado es obligatorio")
    @Pattern(
            regexp = "(?i)^(ACTIVO|INACTIVO|FINALIZADO)$",
            message = "El estado debe ser ACTIVO, INACTIVO o FINALIZADO"
    )
    private String nuevoEstado;

    private LocalDate fechaConclusion;
}