package com.example.backend.service;

import com.example.backend.dto.ConfiguracionDTO;
import com.example.backend.dto.ConfiguracionUpdateRequest;

import java.util.List;

public interface ConfiguracionService {
    List<ConfiguracionDTO> obtenerTodas();
    ConfiguracionDTO actualizarParametro(String clave, ConfiguracionUpdateRequest request);
}