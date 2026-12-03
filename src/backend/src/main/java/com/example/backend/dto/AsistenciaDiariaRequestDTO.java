package com.example.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AsistenciaDiariaRequestDTO {

    @NotNull(message = "La fecha de asistencia es obligatoria")
    private LocalDate fecha;

    @NotNull(message = "Debe especificar si el registro se finaliza o se guarda como borrador")
    private Boolean finalizar;

    @NotEmpty(message = "La lista de registros de asistencia no puede estar vacÃ­a")
    @Valid
    private List<RegistroAsistenciaDTO> registros;
}