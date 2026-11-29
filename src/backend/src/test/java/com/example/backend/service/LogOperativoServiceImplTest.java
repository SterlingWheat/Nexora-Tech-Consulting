package com.example.backend.service;

import com.example.backend.dto.LogEntryDTO;
import com.example.backend.service.impl.LogOperativoServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LogOperativoServiceImplTest {

    private LogOperativoServiceImpl logOperativoService;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() throws IOException {
        logOperativoService = new LogOperativoServiceImpl();
        // Inyectamos el directorio temporal en la propiedad @Value
        ReflectionTestUtils.setField(logOperativoService, "logsDir", tempDir.toString());

        // Crear un archivo de log simulado
        Path logFile = tempDir.resolve("spring-boot-logger.log");
        List<String> lineasLog = List.of(
                "2026-11-29 10:15:30.123 [http-nio-8080-exec-1] INFO  com.example.backend.TestClass - Inicio de proceso",
                "2026-11-29 10:15:31.456 [http-nio-8080-exec-1] ERROR com.example.backend.TestClass - Fallo de conexión",
                "2026-11-29 10:15:32.789 [http-nio-8080-exec-2] WARN  com.example.backend.AuthClass - Intento sospechoso"
        );
        Files.write(logFile, lineasLog);
    }

    @Test
    void obtenerLogs_SinFiltros_DebeRetornarTodosLosLogsParseados() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);

        // Act
        Page<LogEntryDTO> resultado = logOperativoService.obtenerLogs(null, LocalDate.now(), pageable);

        // Assert
        assertNotNull(resultado);
        assertEquals(3, resultado.getTotalElements());
        assertEquals("INFO", resultado.getContent().get(0).getLevel());
        assertEquals("ERROR", resultado.getContent().get(1).getLevel());
        assertEquals("WARN", resultado.getContent().get(2).getLevel());
    }

    @Test
    void obtenerLogs_ConFiltroNivel_DebeRetornarSoloCoincidencias() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);

        // Act
        Page<LogEntryDTO> resultado = logOperativoService.obtenerLogs("ERROR", LocalDate.now(), pageable);

        // Assert
        assertNotNull(resultado);
        assertEquals(1, resultado.getTotalElements());
        assertEquals("ERROR", resultado.getContent().get(0).getLevel());
        assertEquals("Fallo de conexión", resultado.getContent().get(0).getMessage());
    }

    @Test
    void obtenerLogs_ArchivoInexistente_DebeRetornarPaginaVacia() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);
        LocalDate fechaPasada = LocalDate.now().minusDays(5); // Forzará a buscar en /archived/ que no existe

        // Act
        Page<LogEntryDTO> resultado = logOperativoService.obtenerLogs(null, fechaPasada, pageable);

        // Assert
        assertNotNull(resultado);
        assertEquals(0, resultado.getTotalElements());
        assertTrue(resultado.getContent().isEmpty());
    }
}