package com.example.backend.service;

import com.example.backend.dto.ReporteTablaDTO;
import com.example.backend.service.impl.PdfExportServiceImpl;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PdfExportServiceImplTest {

    private final PdfExportServiceImpl exportador = new PdfExportServiceImpl();

    @Test
    void exportar_generaUnPdfValidoConElMismoContenidoDelReporte() throws IOException {
        ReporteTablaDTO reporte = new ReporteTablaDTO(
                "Reporte de voluntarios",
                Map.of(),
                List.of("Nombre", "Estado", "Copia CI", "Fecha de ingreso"),
                List.of(List.of("Ana Pérez", "ACTIVO", true, LocalDate.of(2026, 1, 15)))
        );

        byte[] contenido = exportador.exportar(reporte);
        assertTrue(contenido.length > 0);

        try (PDDocument documento = Loader.loadPDF(contenido)) {
            assertEquals(1, documento.getNumberOfPages());

            String texto = new PDFTextStripper().getText(documento);
            assertTrue(texto.contains("Reporte de voluntarios"));
            assertTrue(texto.contains("Nombre"));
            assertTrue(texto.contains("Ana Pérez"));
            assertTrue(texto.contains("ACTIVO"));
            assertTrue(texto.contains("Sí"));
            assertTrue(texto.contains("2026-01-15"));
        }
    }

    @Test
    void exportar_conEmojiUOtroCaracterNoSoportado_noFallaYSustituyeElCaracter() throws IOException {
        ReporteTablaDTO reporte = new ReporteTablaDTO(
                "Reporte de tareas",
                Map.of(),
                List.of("Título", "Estado"),
                List.of(
                        List.of("Entrega de donaciones 😀", "Pendiente"),
                        List.of("Siguiente tarea", "Finalizada")
                )
        );

        byte[] contenido = exportador.exportar(reporte);
        assertTrue(contenido.length > 0);

        try (PDDocument documento = Loader.loadPDF(contenido)) {
            String texto = new PDFTextStripper().getText(documento);
            assertTrue(texto.contains("Entrega de donaciones ?"));
            assertTrue(texto.contains("Siguiente tarea"));
            assertTrue(texto.contains("Finalizada"));
        }
    }

    @Test
    void exportar_conMuchasFilas_generaVariasPaginas() throws IOException {
        List<List<Object>> filas = new ArrayList<>();
        for (int i = 0; i < 80; i++) {
            filas.add(List.of("Voluntario " + i, i % 2 == 0 ? "ACTIVO" : "INACTIVO"));
        }
        ReporteTablaDTO reporte = new ReporteTablaDTO("Reporte de voluntarios", Map.of(), List.of("Nombre", "Estado"), filas);

        byte[] contenido = exportador.exportar(reporte);

        try (PDDocument documento = Loader.loadPDF(contenido)) {
            assertTrue(documento.getNumberOfPages() > 1);

            String texto = new PDFTextStripper().getText(documento);
            assertTrue(texto.contains("Voluntario 0"));
            assertTrue(texto.contains("Voluntario 79"));
        }
    }
}