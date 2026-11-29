package com.example.backend.service;

import com.example.backend.dto.AuditoriaResponseDTO;
import com.example.backend.model.Auditoria;
import com.example.backend.repository.AuditoriaRepository;
import com.example.backend.service.impl.AuditoriaServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.ZonedDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditoriaServiceImplTest {

    @Mock
    private AuditoriaRepository auditoriaRepository;

    @InjectMocks
    private AuditoriaServiceImpl auditoriaService;

    private Auditoria auditoriaFalsa;

    @BeforeEach
    void setUp() {
        auditoriaFalsa = Auditoria.builder()
                .id(1L)
                .usuario("admin@test.com")
                .accion("EXITO: crearUsuario")
                .ip("127.0.0.1")
                .detalle("Usuario creado exitosamente")
                .fechaHora(ZonedDateTime.now())
                .build();
    }

    @Test
    void registrar_DebeGuardarAuditoriaCorrectamente() {
        // Act
        auditoriaService.registrar("admin@test.com", "EXITO: crearUsuario", "127.0.0.1", "Detalle de prueba");

        // Assert
        ArgumentCaptor<Auditoria> auditoriaCaptor = ArgumentCaptor.forClass(Auditoria.class);
        verify(auditoriaRepository, times(1)).save(auditoriaCaptor.capture());

        Auditoria guardada = auditoriaCaptor.getValue();
        assertEquals("admin@test.com", guardada.getUsuario());
        assertEquals("EXITO: crearUsuario", guardada.getAccion());
        assertEquals("127.0.0.1", guardada.getIp());
        assertEquals("Detalle de prueba", guardada.getDetalle());
        assertNotNull(guardada.getFechaHora());
    }

    @Test
    void obtenerAuditorias_DebeRetornarPaginaDeDTOs() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);
        Page<Auditoria> pageFalsa = new PageImpl<>(List.of(auditoriaFalsa));
        when(auditoriaRepository.findByFiltros(any(), any(), any(), any(Pageable.class)))
                .thenReturn(pageFalsa);

        // Act
        Page<AuditoriaResponseDTO> resultado = auditoriaService.obtenerAuditorias(
                "admin", null, null, pageable);

        // Assert
        assertNotNull(resultado);
        assertEquals(1, resultado.getTotalElements());
        assertEquals("admin@test.com", resultado.getContent().get(0).getUsuario());
        assertEquals("EXITO: crearUsuario", resultado.getContent().get(0).getAccion());
    }
}