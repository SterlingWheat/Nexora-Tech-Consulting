package com.example.backend.service;

import com.example.backend.dto.ConfiguracionDTO;
import com.example.backend.dto.ConfiguracionUpdateRequest;
import com.example.backend.exception.BusinessValidationException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.model.ConfiguracionSistema;
import com.example.backend.repository.ConfiguracionRepository;
import com.example.backend.service.impl.ConfiguracionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConfiguracionServiceImplTest {

    @Mock
    private ConfiguracionRepository configuracionRepository;

    @InjectMocks
    private ConfiguracionServiceImpl configuracionService;

    private ConfiguracionSistema configSensible;
    private ConfiguracionSistema configNormal;
    private ConfiguracionSistema configBloqueada;

    @BeforeEach
    void setUp() {
        configNormal = ConfiguracionSistema.builder()
                .id(1).clave("smtp.host").valor("smtp.gmail.com")
                .sensible(false).editable(true).fechaModificacion(LocalDateTime.now())
                .build();

        configSensible = ConfiguracionSistema.builder()
                .id(2).clave("smtp.password").valor("secreto123")
                .sensible(true).editable(true).fechaModificacion(LocalDateTime.now())
                .build();

        configBloqueada = ConfiguracionSistema.builder()
                .id(3).clave("sistema.core").valor("fijo")
                .sensible(false).editable(false).fechaModificacion(LocalDateTime.now())
                .build();
    }

    @Test
    void obtenerTodas_enmascaraParametrosSensibles() {
        when(configuracionRepository.findAll()).thenReturn(List.of(configNormal, configSensible));

        List<ConfiguracionDTO> dtos = configuracionService.obtenerTodas();

        assertEquals(2, dtos.size());
        assertEquals("smtp.gmail.com", dtos.get(0).getValor());
        assertEquals("********", dtos.get(1).getValor()); // CA2: Enmascaramiento correcto
    }

    @Test
    void actualizarParametro_exitoAlCambiarValor() {
        when(configuracionRepository.findByClave("smtp.host")).thenReturn(Optional.of(configNormal));
        when(configuracionRepository.save(any(ConfiguracionSistema.class))).thenAnswer(i -> i.getArgument(0));

        ConfiguracionUpdateRequest request = new ConfiguracionUpdateRequest();
        request.setValor("smtp.mailtrap.io");

        ConfiguracionDTO resultado = configuracionService.actualizarParametro("smtp.host", request);

        assertEquals("smtp.mailtrap.io", resultado.getValor());
        verify(configuracionRepository).save(configNormal);
    }

    @Test
    void actualizarParametro_rechazaEdicionSiNoEsEditable() {
        when(configuracionRepository.findByClave("sistema.core")).thenReturn(Optional.of(configBloqueada));

        ConfiguracionUpdateRequest request = new ConfiguracionUpdateRequest();
        request.setValor("nuevo");

        BusinessValidationException exception = assertThrows(BusinessValidationException.class, () ->
                configuracionService.actualizarParametro("sistema.core", request));

        assertTrue(exception.getMessage().contains("no está habilitado para edición"));
        verify(configuracionRepository, never()).save(any());
    }

    @Test
    void actualizarParametro_ignoraCambioSiSeEnviaMascaraSensible() {
        when(configuracionRepository.findByClave("smtp.password")).thenReturn(Optional.of(configSensible));

        ConfiguracionUpdateRequest request = new ConfiguracionUpdateRequest();
        request.setValor("********");

        ConfiguracionDTO resultado = configuracionService.actualizarParametro("smtp.password", request);

        // Verifica que no sobrescribió en la DB pero devuelve la máscara en el DTO (CA2)
        assertEquals("********", resultado.getValor());
        verify(configuracionRepository, never()).save(any());
        assertEquals("secreto123", configSensible.getValor()); // La entidad original no se mutó
    }

    @Test
    void actualizarParametro_lanzaErrorSiClaveNoExiste() {
        when(configuracionRepository.findByClave("invalida")).thenReturn(Optional.empty());

        ConfiguracionUpdateRequest request = new ConfiguracionUpdateRequest();
        request.setValor("x");

        assertThrows(ResourceNotFoundException.class, () ->
                configuracionService.actualizarParametro("invalida", request));
    }
}