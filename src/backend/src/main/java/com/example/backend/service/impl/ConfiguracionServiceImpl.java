package com.example.backend.service.impl;

import com.example.backend.dto.ConfiguracionDTO;
import com.example.backend.dto.ConfiguracionUpdateRequest;
import com.example.backend.exception.BusinessValidationException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.model.ConfiguracionSistema;
import com.example.backend.repository.ConfiguracionRepository;
import com.example.backend.service.ConfiguracionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ConfiguracionServiceImpl implements ConfiguracionService {

    private final ConfiguracionRepository configuracionRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ConfiguracionDTO> obtenerTodas() {
        return configuracionRepository.findAll().stream()
                .map(ConfiguracionDTO::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ConfiguracionDTO actualizarParametro(String clave, ConfiguracionUpdateRequest request) {
        ConfiguracionSistema config = configuracionRepository.findByClave(clave)
                .orElseThrow(() -> new ResourceNotFoundException("Parámetro de configuración no encontrado: " + clave));

        // HU2 - CA1: Impedir edición de parámetros bloqueados
        if (!Boolean.TRUE.equals(config.getEditable())) {
            throw new BusinessValidationException("El parámetro '" + clave + "' no está habilitado para edición.");
        }

        String nuevoValor = request.getValor();

        // HU2 - CA2: Si la credencial es sensible y el frontend envía la máscara, ignoramos la actualización
        // para no sobreescribir la contraseña real con los asteriscos.
        if (Boolean.TRUE.equals(config.getSensible()) && "********".equals(nuevoValor)) {
            return ConfiguracionDTO.fromEntity(config);
        }

        config.setValor(nuevoValor);
        ConfiguracionSistema guardado = configuracionRepository.save(config);
        
        return ConfiguracionDTO.fromEntity(guardado);
    }
}