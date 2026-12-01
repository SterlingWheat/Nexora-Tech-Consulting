package com.example.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AsistenciaRequestDTO {

    @NotNull(message = "El ID del voluntario es obligatorio")
    @Positive(message = "El ID del voluntario debe ser positivo")
    private Integer idVoluntario;

    @NotNull(message = "El ID del horario es obligatorio")
    @Positive(message = "El ID del horario debe ser positivo")
    private Integer idHorario;

    @NotNull(message = "La fecha de asistencia es obligatoria")
    private LocalDate fechaAsistencia;

    @NotBlank(message = "El estado de asistencia es obligatorio")
    @Size(max = 30, message = "El estado de asistencia no puede superar los 30 caracteres")
    private String estadoAsistencia;

    private LocalTime horaEntrada;

    private LocalTime horaSalida;

    @Size(max = 1000, message = "Las observaciones no pueden superar los 1000 caracteres")
    private String observaciones;
}