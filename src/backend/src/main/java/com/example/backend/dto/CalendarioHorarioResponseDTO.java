package com.example.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CalendarioHorarioResponseDTO {

    private LocalDate desde;
    private LocalDate hasta;
    private List<CalendarioHorarioFranjaDTO> ocurrencias;

    @Builder.Default
    private List<LocalDate> diasConAsistenciaFinalizada = new ArrayList<>();
}