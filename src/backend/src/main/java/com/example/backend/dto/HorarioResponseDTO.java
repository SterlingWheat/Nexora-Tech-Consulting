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
public class HorarioResponseDTO {

    private Integer idHorario;
    private Integer idVoluntario;
    private String nombreVoluntario;
    private String apellidoVoluntario;
    private String estadoVoluntario;
    private DiaSemana diaSemana;
    private LocalTime horaInicio;
    private LocalTime horaFin;
    private Boolean activo;
    private LocalDate fechaInicioVigencia;
    private LocalDate fechaFinVigencia;
    private String observaciones;
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaModificacion;
}