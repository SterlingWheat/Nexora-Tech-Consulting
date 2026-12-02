package com.example.backend.controller;

import com.example.backend.dto.ReporteTablaDTO;
import com.example.backend.exception.GlobalExceptionHandler;
import com.example.backend.service.ExcelExportService;
import com.example.backend.service.PdfExportService;
import com.example.backend.service.ReporteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ReporteControllerTest {

    @Mock
    private ReporteService reporteService;
    @Mock
    private PdfExportService pdfExportService;
    @Mock
    private ExcelExportService excelExportService;

    @InjectMocks
    private ReporteController reporteController;

    private MockMvc mockMvc;

    @BeforeEach
    void configurar() {
        mockMvc = MockMvcBuilders.standaloneSetup(reporteController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void obtenerReporte_voluntarios_devuelveElResumenYLasFilas() throws Exception {
        ReporteTablaDTO reporte = new ReporteTablaDTO(
                "Reporte de voluntarios",
                Map.of("Total", "2", "Activos", "1"),
                List.of("Nombre", "Activo"),
                List.of(List.of("Ana", true))
        );
        when(reporteService.reporteVoluntarios()).thenReturn(reporte);

        mockMvc.perform(get("/api/reportes/voluntarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Reporte de voluntarios"))
                .andExpect(jsonPath("$.resumen.Total").value("2"))
                .andExpect(jsonPath("$.encabezados[0]").value("Nombre"))
                .andExpect(jsonPath("$.filas[0][0]").value("Ana"));
    }

    @Test
    void obtenerReporte_tareas_devuelveElResumenYLasFilas() throws Exception {
        ReporteTablaDTO reporte = new ReporteTablaDTO(
                "Reporte de tareas",
                Map.of("Total", "1", "Pendiente", "1"),
                List.of("Título", "Estado"),
                List.of(List.of("Organizar", "Pendiente"))
        );
        when(reporteService.reporteTareas()).thenReturn(reporte);

        mockMvc.perform(get("/api/reportes/tareas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Reporte de tareas"))
                .andExpect(jsonPath("$.resumen.Total").value("1"));
    }

    @Test
    void obtenerReporte_conTipoInvalido_devuelve400() throws Exception {
        mockMvc.perform(get("/api/reportes/inexistente"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void exportarPdf_devuelveElPdfConLosHeadersCorrectos() throws Exception {
        when(reporteService.reporteVoluntarios()).thenReturn(
                new ReporteTablaDTO("Reporte de voluntarios", Map.of(), List.of(), List.of()));
        when(pdfExportService.exportar(any())).thenReturn(new byte[]{1, 2, 3});

        mockMvc.perform(get("/api/reportes/voluntarios/pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"voluntarios.pdf\""));
    }

    @Test
    void exportarExcel_devuelveElXlsxConLosHeadersCorrectos() throws Exception {
        when(reporteService.reporteTareas()).thenReturn(
                new ReporteTablaDTO("Reporte de tareas", Map.of(), List.of(), List.of()));
        when(excelExportService.exportar(any())).thenReturn(new byte[]{1, 2, 3});

        mockMvc.perform(get("/api/reportes/tareas/excel"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"tareas.xlsx\""));
    }

    @Test
    void exportar_conTipoDeReporteInvalido_devuelve400() throws Exception {
        mockMvc.perform(get("/api/reportes/inexistente/pdf"))
                .andExpect(status().isBadRequest());
    }
}