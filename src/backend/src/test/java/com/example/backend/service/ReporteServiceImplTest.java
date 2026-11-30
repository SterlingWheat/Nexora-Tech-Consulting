package com.example.backend.service;

import com.example.backend.dto.ReporteTablaDTO;
import com.example.backend.model.CategoriaTarea;
import com.example.backend.model.Tarea;
import com.example.backend.model.Turno;
import com.example.backend.model.Voluntario;
import com.example.backend.repository.TareaRepository;
import com.example.backend.service.impl.ReporteServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReporteServiceImplTest {

    @Mock
    private VoluntarioService voluntarioService;
    @Mock
    private TareaRepository tareaRepository;
    @Mock
    private TurnoService turnoService;

    @InjectMocks
    private ReporteServiceImpl reporteService;

    @Test
    void reporteVoluntarios_resumenYFilasReflejanEstadosDocumentacionYFechas() {
        Voluntario ana = Voluntario.builder()
                .nombre("Ana")
                .apellido("Zambrano")
                .documento("111")
                .email("ana@test.com")
                .telefono("70000000")
                .institucion("UCB")
                .carreraProfesion("Ingeniería")
                .tipoVinculacion(Voluntario.VINCULACION_VOLUNTARIO)
                .estado(Voluntario.ESTADO_ACTIVO)
                .copiaCarnetEntregada(true)
                .actaCompromisoFirmada(true)
                .fechaIngreso(LocalDate.of(2026, 1, 10))
                .fechaCreacion(LocalDateTime.of(2026, 1, 10, 9, 0))
                .build();

        Voluntario beto = Voluntario.builder()
                .nombre("Beto")
                .apellido("Alvarez")
                .documento("222")
                .email("beto@test.com")
                .telefono("71111111")
                .institucion("UMSA")
                .carreraProfesion(null)
                .tipoVinculacion(Voluntario.VINCULACION_PASANTE)
                .estado(Voluntario.ESTADO_FINALIZADO)
                .copiaCarnetEntregada(false)
                .actaCompromisoFirmada(false)
                .fechaIngreso(LocalDate.of(2026, 2, 1))
                .fechaConclusion(LocalDate.of(2026, 7, 15))
                .fechaCreacion(LocalDateTime.of(2026, 2, 1, 10, 0))
                .build();

        when(voluntarioService.listarVoluntarios()).thenReturn(List.of(ana, beto));

        ReporteTablaDTO reporte = reporteService.reporteVoluntarios();

        assertEquals("Reporte de voluntarios", reporte.titulo());
        assertEquals("2", reporte.resumen().get("Total"));
        assertEquals("1", reporte.resumen().get("Activos"));
        assertEquals("0", reporte.resumen().get("Inactivos"));
        assertEquals("1", reporte.resumen().get("Finalizados"));
        assertEquals(13, reporte.encabezados().size());
        assertEquals(2, reporte.filas().size());

        // Alvarez antes que Zambrano
        assertEquals("Alvarez", reporte.filas().get(0).get(1));
        assertEquals("UMSA", reporte.filas().get(0).get(5));
        assertEquals(Voluntario.VINCULACION_PASANTE, reporte.filas().get(0).get(7));
        assertEquals(Voluntario.ESTADO_FINALIZADO, reporte.filas().get(0).get(8));
        assertEquals(false, reporte.filas().get(0).get(9));
        assertEquals(false, reporte.filas().get(0).get(10));
        assertEquals(LocalDate.of(2026, 2, 1), reporte.filas().get(0).get(11));
        assertEquals(LocalDate.of(2026, 7, 15), reporte.filas().get(0).get(12));

        assertEquals("Zambrano", reporte.filas().get(1).get(1));
        assertEquals("UCB", reporte.filas().get(1).get(5));
        assertEquals(Voluntario.VINCULACION_VOLUNTARIO, reporte.filas().get(1).get(7));
        assertEquals(Voluntario.ESTADO_ACTIVO, reporte.filas().get(1).get(8));
        assertEquals(true, reporte.filas().get(1).get(9));
        assertEquals(true, reporte.filas().get(1).get(10));
        assertEquals(LocalDate.of(2026, 1, 10), reporte.filas().get(1).get(11));
        assertEquals("", reporte.filas().get(1).get(12));
    }

    @Test
    void reporteTareas_resumenAgrupaPorEstadoYAvanceEsEntero() {
        CategoriaTarea categoria = CategoriaTarea.builder().idCategoria(1).nombre("Logística").build();
        Tarea tareaEnProgreso = Tarea.builder()
                .titulo("Armar kits").categoria(categoria).estado("En progreso")
                .avance((short) 40).fechaCreacion(LocalDateTime.of(2026, 3, 5, 8, 0))
                .build();
        Tarea tareaPendiente = Tarea.builder()
                .titulo("Planificar evento").categoria(categoria).estado("Pendiente")
                .avance((short) 0).fechaCreacion(LocalDateTime.of(2026, 3, 6, 8, 0))
                .build();
        when(tareaRepository.listarParaReporte()).thenReturn(List.of(tareaEnProgreso, tareaPendiente));

        ReporteTablaDTO reporte = reporteService.reporteTareas();

        assertEquals("Reporte de tareas", reporte.titulo());
        assertEquals("2", reporte.resumen().get("Total"));
        assertEquals("1", reporte.resumen().get("En progreso"));
        assertEquals("1", reporte.resumen().get("Pendiente"));

        List<Object> fila = reporte.filas().get(0);
        assertEquals("Planificar evento", fila.get(0));
        assertEquals("Logística", fila.get(1));
        assertEquals("Pendiente", fila.get(2));
        assertEquals(0, fila.get(3));
        assertInstanceOf(Integer.class, fila.get(3));
    }

    @Test
    void reporteTurnos_resumenSumaCuposYCalculaLibresPorFila() {
        Turno turno1 = Turno.builder()
                .fecha(LocalDate.of(2026, 4, 1)).horaInicio(LocalTime.of(9, 0)).horaFin(LocalTime.of(12, 0))
                .actividad("Entrega de alimentos").estado("ACTIVO")
                .cuposTotales(10).cuposOcupados(4)
                .build();
        Turno turno2 = Turno.builder()
                .fecha(LocalDate.of(2026, 4, 2)).horaInicio(LocalTime.of(14, 0)).horaFin(LocalTime.of(17, 0))
                .actividad("Clasificación de donaciones").estado("ACTIVO")
                .cuposTotales(5).cuposOcupados(5)
                .build();
        when(turnoService.listarTurnos()).thenReturn(List.of(turno1, turno2));

        ReporteTablaDTO reporte = reporteService.reporteTurnos();

        assertEquals("Reporte de turnos", reporte.titulo());
        assertEquals("2", reporte.resumen().get("Total turnos"));
        assertEquals("15", reporte.resumen().get("Cupos totales"));
        assertEquals("9", reporte.resumen().get("Cupos ocupados"));
        assertEquals("6", reporte.resumen().get("Cupos libres"));

        List<Object> fila = reporte.filas().get(0);
        assertEquals(LocalDate.of(2026, 4, 1), fila.get(0));
        assertEquals(10, fila.get(5));
        assertEquals(4, fila.get(6));
        assertEquals(6, fila.get(7));
    }
}