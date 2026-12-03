package com.example.backend.dto;

import com.example.backend.model.DiaSemana;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AsistenciaResponseDTO {

    private Integer idAsistencia;
    private Integer idVoluntario;
    private String nombreVoluntario;
    private String apellidoVoluntario;
    private String estadoVoluntario;
    private Integer idHorario;
    private DiaSemana diaSemana;
    private LocalDate fechaAsistencia;
    private LocalTime horaInicioProgramada;
    private LocalTime horaFinProgramada;
    private String estadoAsistencia;
    private LocalTime horaEntrada;
    private LocalTime horaSalida;
    private String observaciones;
    private Boolean finalizada;
    private String registradoPor;
    private LocalDateTime fechaRegistro;
    private LocalDateTime fechaModificacion;
}