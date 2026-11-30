package com.example.backend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ConfiguracionUpdateRequest {

    @NotNull(message = "El valor no puede ser nulo")
    private String valor;
}