package com.example.backend.service;

import com.example.backend.dto.AsistenciaDiariaRequestDTO;
import com.example.backend.dto.AsistenciaRequestDTO;
import com.example.backend.dto.AsistenciaResponseDTO;
import com.example.backend.dto.RegistroAsistenciaDTO;
import com.example.backend.exception.BusinessValidationException;
import com.example.backend.exception.ConflictException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.model.AsistenciaVoluntario;
import com.example.backend.model.DiaSemana;
import com.example.backend.model.HorarioVoluntario;
import com.example.backend.model.Usuario;
import com.example.backend.model.Voluntario;
import com.example.backend.repository.AsistenciaVoluntarioRepository;
import com.example.backend.repository.HorarioVoluntarioRepository;
import com.example.backend.repository.UsuarioRepository;
import com.example.backend.repository.VoluntarioRepository;
import com.example.backend.service.impl.AsistenciaVoluntarioServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AsistenciaVoluntarioServiceImplTest {

    private static final ZoneId ZONA = ZoneId.of("America/La_Paz");
    // Lunes 2026-11-30 14:00 en La Paz
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-11-30T18:00:00Z"), ZONA);

    @Mock
    private AsistenciaVoluntarioRepository asistenciaRepository;
    @Mock
    private HorarioVoluntarioRepository horarioRepository;
    @Mock
    private VoluntarioRepository voluntarioRepository;
    @Mock
    private UsuarioRepository usuarioRepository;

    private AsistenciaVoluntarioServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AsistenciaVoluntarioServiceImpl(
                asistenciaRepository,
                horarioRepository,
                voluntarioRepository,
                usuarioRepository,
                RELOJ);
    }

    private Voluntario voluntarioActivo() {
        return Voluntario.builder()
                .idVoluntario(1)
                .nombre("Ana")
                .apellido("Quispe")
                .fechaIngreso(LocalDate.of(2026, 11, 1))
                .estado(Voluntario.ESTADO_ACTIVO)
                .build();
    }

    private HorarioVoluntario horarioSabado(Voluntario voluntario) {
        return HorarioVoluntario.builder()
                .idHorario(10)
                .voluntario(voluntario)
                .diaSemana(DiaSemana.SABADO)
                .horaInicio(LocalTime.of(9, 30))
                .horaFin(LocalTime.of(12, 0))
                .activo(true)
                .fechaInicioVigencia(LocalDate.of(2026, 11, 1))
                .build();
    }

    private AsistenciaRequestDTO requestSabadoValido() {
        return AsistenciaRequestDTO.builder()
                .idVoluntario(1)
                .idHorario(10)
                .fechaAsistencia(LocalDate.of(2026, 11, 28))
                .estadoAsistencia("presente")
                .horaEntrada(LocalTime.of(9, 32))
                .horaSalida(LocalTime.of(12, 0))
                .observaciones("  Sin novedad  ")
                .build();
    }

    @Test
    void registrarAsistencia_valida_guardaSnapshotDeHorarioYDevuelveDTO() {
        Voluntario ana = voluntarioActivo();
        HorarioVoluntario horario = horarioSabado(ana);
        Usuario admin = Usuario.builder().idUsuario(99).nombre("Admin Principal").email("admin@test.com").build();

        when(voluntarioRepository.findById(1)).thenReturn(Optional.of(ana));
        when(horarioRepository.findByIdWithVoluntario(10)).thenReturn(Optional.of(horario));
        when(asistenciaRepository.existsByVoluntarioIdVoluntarioAndHorarioIdHorarioAndFechaAsistencia(
                1, 10, LocalDate.of(2026, 11, 28))).thenReturn(false);
        when(usuarioRepository.findByEmailIgnoreCase("admin@test.com")).thenReturn(Optional.of(admin));
        when(asistenciaRepository.save(any(AsistenciaVoluntario.class))).thenAnswer(inv -> {
            AsistenciaVoluntario a = inv.getArgument(0);
            a.setIdAsistencia(77);
            return a;
        });

        AsistenciaResponseDTO resultado = service.registrarAsistencia(requestSabadoValido(), "admin@test.com");

        assertEquals(77, resultado.getIdAsistencia());
        assertEquals("PRESENTE", resultado.getEstadoAsistencia());
        assertEquals(LocalTime.of(9, 30), resultado.getHoraInicioProgramada());
        assertEquals(LocalTime.of(12, 0), resultado.getHoraFinProgramada());
        assertEquals("Admin Principal", resultado.getRegistradoPor());
        assertEquals("Sin novedad", resultado.getObservaciones());
        assertFalse(resultado.getFinalizada());
    }

    @Test
    void registrarAsistencia_hastaFechaDeSalidaInclusive_permiteRegistro() {
        LocalDate fechaSalida = LocalDate.of(2026, 11, 28);
        Voluntario finalizado = Voluntario.builder()
                .idVoluntario(1)
                .nombre("Ana")
                .apellido("Quispe")
                .fechaIngreso(LocalDate.of(2026, 11, 1))
                .fechaConclusion(fechaSalida)
                .estado(Voluntario.ESTADO_FINALIZADO)
                .build();
        HorarioVoluntario horario = HorarioVoluntario.builder()
                .idHorario(10)
                .voluntario(finalizado)
                .diaSemana(DiaSemana.SABADO)
                .horaInicio(LocalTime.of(9, 30))
                .horaFin(LocalTime.of(12, 0))
                .activo(false)
                .fechaInicioVigencia(LocalDate.of(2026, 11, 1))
                .fechaFinVigencia(fechaSalida)
                .build();

        when(voluntarioRepository.findById(1)).thenReturn(Optional.of(finalizado));
        when(horarioRepository.findByIdWithVoluntario(10)).thenReturn(Optional.of(horario));
        when(asistenciaRepository.existsByVoluntarioIdVoluntarioAndHorarioIdHorarioAndFechaAsistencia(
                1, 10, fechaSalida)).thenReturn(false);
        when(asistenciaRepository.save(any(AsistenciaVoluntario.class))).thenAnswer(inv -> inv.getArgument(0));

        AsistenciaResponseDTO res = service.registrarAsistencia(requestSabadoValido(), null);

        assertEquals(fechaSalida, res.getFechaAsistencia());
        assertEquals("PRESENTE", res.getEstadoAsistencia());
    }

    @Test
    void registrarAsistencia_posteriorAFechaDeSalida_lanzaValidacion() {
        Voluntario finalizado = Voluntario.builder()
                .idVoluntario(1)
                .nombre("Ana")
                .apellido("Quispe")
                .fechaIngreso(LocalDate.of(2026, 11, 1))
                .fechaConclusion(LocalDate.of(2026, 11, 21))
                .estado(Voluntario.ESTADO_FINALIZADO)
                .build();
        HorarioVoluntario horario = HorarioVoluntario.builder()
                .idHorario(10)
                .voluntario(finalizado)
                .diaSemana(DiaSemana.SABADO)
                .horaInicio(LocalTime.of(9, 30))
                .horaFin(LocalTime.of(12, 0))
                .activo(false)
                .fechaInicioVigencia(LocalDate.of(2026, 11, 1))
                .fechaFinVigencia(LocalDate.of(2026, 11, 21))
                .build();

        when(voluntarioRepository.findById(1)).thenReturn(Optional.of(finalizado));
        when(horarioRepository.findByIdWithVoluntario(10)).thenReturn(Optional.of(horario));

        assertThrows(BusinessValidationException.class,
                () -> service.registrarAsistencia(requestSabadoValido(), null));
        verify(asistenciaRepository, never()).save(any());
    }

    @Test
    void actualizarAsistencia_cuandoEstaFinalizada_lanzaBusinessValidationException() {
        Voluntario ana = voluntarioActivo();
        HorarioVoluntario horario = horarioSabado(ana);
        AsistenciaVoluntario yaFinalizada = AsistenciaVoluntario.builder()
                .idAsistencia(50)
                .voluntario(ana)
                .horario(horario)
                .fechaAsistencia(LocalDate.of(2026, 11, 28))
                .estadoAsistencia(AsistenciaVoluntario.ESTADO_PRESENTE)
                .finalizada(true)
                .build();

        when(asistenciaRepository.findById(50)).thenReturn(Optional.of(yaFinalizada));

        assertThrows(BusinessValidationException.class,
                () -> service.actualizarAsistencia(50, requestSabadoValido(), "admin@test.com"));
        verify(asistenciaRepository, never()).save(any());
    }

    @Test
    void guardarAsistenciaDiaria_borradorYPosteriorFinalizacion_funcionaYBloqueaEdicion() {
        Voluntario ana = voluntarioActivo();
        HorarioVoluntario horario = horarioSabado(ana);
        LocalDate sabado = LocalDate.of(2026, 11, 28);

        when(voluntarioRepository.findById(1)).thenReturn(Optional.of(ana));
        when(horarioRepository.findByIdWithVoluntario(10)).thenReturn(Optional.of(horario));
        when(asistenciaRepository.findByVoluntarioIdVoluntarioAndHorarioIdHorarioAndFechaAsistencia(1, 10, sabado))
                .thenReturn(Optional.empty());
        when(asistenciaRepository.save(any(AsistenciaVoluntario.class))).thenAnswer(inv -> {
            AsistenciaVoluntario a = inv.getArgument(0);
            if (a.getIdAsistencia() == null) a.setIdAsistencia(80);
            return a;
        });

        AsistenciaDiariaRequestDTO borradorReq = AsistenciaDiariaRequestDTO.builder()
                .fecha(sabado)
                .finalizar(false)
                .registros(List.of(RegistroAsistenciaDTO.builder()
                        .idVoluntario(1)
                        .idHorario(10)
                        .estadoAsistencia(AsistenciaVoluntario.ESTADO_JUSTIFICADO)
                        .build()))
                .build();

        List<AsistenciaResponseDTO> resBorrador = service.guardarAsistenciaDiaria(borradorReq, null);
        assertEquals(1, resBorrador.size());
        assertEquals("JUSTIFICADO", resBorrador.get(0).getEstadoAsistencia());
        assertFalse(resBorrador.get(0).getFinalizada());

        AsistenciaVoluntario guardadoBorrador = AsistenciaVoluntario.builder()
                .idAsistencia(80)
                .voluntario(ana)
                .horario(horario)
                .fechaAsistencia(sabado)
                .horaInicioProgramada(horario.getHoraInicio())
                .horaFinProgramada(horario.getHoraFin())
                .estadoAsistencia(AsistenciaVoluntario.ESTADO_JUSTIFICADO)
                .finalizada(false)
                .build();

        when(asistenciaRepository.findByVoluntarioIdVoluntarioAndHorarioIdHorarioAndFechaAsistencia(1, 10, sabado))
                .thenReturn(Optional.of(guardadoBorrador));

        AsistenciaDiariaRequestDTO finalizarReq = AsistenciaDiariaRequestDTO.builder()
                .fecha(sabado)
                .finalizar(true)
                .registros(List.of(RegistroAsistenciaDTO.builder()
                        .idVoluntario(1)
                        .idHorario(10)
                        .estadoAsistencia(AsistenciaVoluntario.ESTADO_FALTA)
                        .build()))
                .build();

        List<AsistenciaResponseDTO> resFinal = service.guardarAsistenciaDiaria(finalizarReq, null);
        assertEquals("FALTA", resFinal.get(0).getEstadoAsistencia());
        assertTrue(resFinal.get(0).getFinalizada());
    }

    @Test
    void registrarAsistencia_diaNoCoincideConHorario_lanzaValidacion() {
        Voluntario ana = voluntarioActivo();
        HorarioVoluntario horario = horarioSabado(ana);
        AsistenciaRequestDTO req = requestSabadoValido();
        req.setFechaAsistencia(LocalDate.of(2026, 11, 27));

        when(voluntarioRepository.findById(1)).thenReturn(Optional.of(ana));
        when(horarioRepository.findByIdWithVoluntario(10)).thenReturn(Optional.of(horario));

        BusinessValidationException ex = assertThrows(
                BusinessValidationException.class,
                () -> service.registrarAsistencia(req, "admin@test.com"));

        assertTrue(ex.getMessage().contains("SABADO"));
        verify(asistenciaRepository, never()).save(any());
    }

    @Test
    void registrarAsistencia_horarioDeOtroVoluntario_lanzaValidacion() {
        Voluntario ana = voluntarioActivo();
        Voluntario otro = Voluntario.builder().idVoluntario(2).nombre("Luis").apellido("Paz").estado("ACTIVO").build();
        HorarioVoluntario horarioDeOtro = horarioSabado(otro);

        when(voluntarioRepository.findById(1)).thenReturn(Optional.of(ana));
        when(horarioRepository.findByIdWithVoluntario(10)).thenReturn(Optional.of(horarioDeOtro));

        assertThrows(
                BusinessValidationException.class,
                () -> service.registrarAsistencia(requestSabadoValido(), "admin@test.com"));
        verify(asistenciaRepository, never()).save(any());
    }

    @Test
    void registrarAsistencia_fechaFutura_lanzaValidacion() {
        Voluntario ana = voluntarioActivo();
        HorarioVoluntario horario = horarioSabado(ana);
        AsistenciaRequestDTO req = requestSabadoValido();
        req.setFechaAsistencia(LocalDate.of(2026, 12, 5));

        when(voluntarioRepository.findById(1)).thenReturn(Optional.of(ana));
        when(horarioRepository.findByIdWithVoluntario(10)).thenReturn(Optional.of(horario));

        BusinessValidationException ex = assertThrows(
                BusinessValidationException.class,
                () -> service.registrarAsistencia(req, "admin@test.com"));

        assertTrue(ex.getMessage().contains("futura"));
        verify(asistenciaRepository, never()).save(any());
    }

    @Test
    void registrarAsistencia_duplicadaEnMismaFechaYHorario_lanzaConflictException() {
        Voluntario ana = voluntarioActivo();
        HorarioVoluntario horario = horarioSabado(ana);

        when(voluntarioRepository.findById(1)).thenReturn(Optional.of(ana));
        when(horarioRepository.findByIdWithVoluntario(10)).thenReturn(Optional.of(horario));
        when(asistenciaRepository.existsByVoluntarioIdVoluntarioAndHorarioIdHorarioAndFechaAsistencia(
                1, 10, LocalDate.of(2026, 11, 28))).thenReturn(true);

        assertThrows(
                ConflictException.class,
                () -> service.registrarAsistencia(requestSabadoValido(), "admin@test.com"));
        verify(asistenciaRepository, never()).save(any());
    }

    @Test
    void obtenerHistorialPorVoluntario_conservaRegistrosAunqueEsteFinalizadoOInactivo() {
        Voluntario finalizado = Voluntario.builder()
                .idVoluntario(1)
                .nombre("Ana")
                .apellido("Quispe")
                .estado(Voluntario.ESTADO_FINALIZADO)
                .build();
        HorarioVoluntario horario = horarioSabado(finalizado);
        AsistenciaVoluntario registro = AsistenciaVoluntario.builder()
                .idAsistencia(12)
                .voluntario(finalizado)
                .horario(horario)
                .fechaAsistencia(LocalDate.of(2026, 10, 10))
                .horaInicioProgramada(LocalTime.of(9, 30))
                .horaFinProgramada(LocalTime.of(12, 0))
                .estadoAsistencia(AsistenciaVoluntario.ESTADO_PRESENTE)
                .finalizada(true)
                .build();

        when(voluntarioRepository.findById(1)).thenReturn(Optional.of(finalizado));
        when(asistenciaRepository.findHistorialByVoluntario(1, null, null)).thenReturn(List.of(registro));

        List<AsistenciaResponseDTO> historial = service.obtenerHistorialPorVoluntario(1, null, null);

        assertEquals(1, historial.size());
        assertEquals("FINALIZADO", historial.get(0).getEstadoVoluntario());
        assertEquals("PRESENTE", historial.get(0).getEstadoAsistencia());
        assertTrue(historial.get(0).getFinalizada());
    }

    @Test
    void obtenerHistorialPorVoluntario_voluntarioInexistente_lanzaNotFound() {
        when(voluntarioRepository.findById(999)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.obtenerHistorialPorVoluntario(999, null, null));
    }
}