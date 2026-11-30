package com.example.backend.controller;

import com.example.backend.dto.ConfiguracionDTO;
import com.example.backend.dto.ConfiguracionUpdateRequest;
import com.example.backend.exception.BusinessValidationException;
import com.example.backend.exception.GlobalExceptionHandler;
import com.example.backend.service.ConfiguracionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ConfiguracionControllerTest {

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @Mock
    private ConfiguracionService configuracionService;

    @InjectMocks
    private ConfiguracionController configuracionController;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        mockMvc = MockMvcBuilders.standaloneSetup(configuracionController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void obtenerConfiguraciones_devuelveLista200() throws Exception {
        ConfiguracionDTO dto = ConfiguracionDTO.builder()
                .id(1)
                .clave("smtp.host")
                .valor("smtp.gmail.com")
                .descripcion("Host SMTP")
                .sensible(false)
                .editable(true)
                .fechaModificacion(LocalDateTime.now())
                .build();

        when(configuracionService.obtenerTodas()).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/configuracion")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].clave").value("smtp.host"))
                .andExpect(jsonPath("$[0].valor").value("smtp.gmail.com"));
    }

    @Test
    void actualizarConfiguracion_conValorValido_devuelve200() throws Exception {
        ConfiguracionUpdateRequest request = new ConfiguracionUpdateRequest();
        request.setValor("smtp.mailtrap.io");

        ConfiguracionDTO actualizado = ConfiguracionDTO.builder()
                .id(1)
                .clave("smtp.host")
                .valor("smtp.mailtrap.io")
                .build();

        when(configuracionService.actualizarParametro(eq("smtp.host"), any(ConfiguracionUpdateRequest.class)))
                .thenReturn(actualizado);

        mockMvc.perform(put("/api/configuracion/smtp.host")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valor").value("smtp.mailtrap.io"));
    }

    @Test
    void actualizarConfiguracion_fallaSiParametroNoEsEditable() throws Exception {
        ConfiguracionUpdateRequest request = new ConfiguracionUpdateRequest();
        request.setValor("nuevo_valor");

        when(configuracionService.actualizarParametro(eq("param.bloqueado"), any(ConfiguracionUpdateRequest.class)))
                .thenThrow(new BusinessValidationException("El parámetro 'param.bloqueado' no está habilitado para edición."));

        mockMvc.perform(put("/api/configuracion/param.bloqueado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$").value("El parámetro 'param.bloqueado' no está habilitado para edición."));
    }
}