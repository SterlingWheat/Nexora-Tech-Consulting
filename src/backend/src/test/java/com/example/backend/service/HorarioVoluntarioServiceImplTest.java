package com.example.backend.service;

import com.example.backend.dto.CalendarioHorarioResponseDTO;
import com.example.backend.dto.HorarioRequestDTO;
import com.example.backend.dto.HorarioResponseDTO;
import com.example.backend.exception.BusinessValidationException;
import com.example.backend.exception.ConflictException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.model.DiaSemana;
import com.example.backend.model.HorarioVoluntario;
import com.example.backend.model.Usuario;
import com.example.backend.model.Voluntario;
import com.example.backend.repository.AsistenciaVoluntarioRepository;
import com.example.backend.repository.HorarioVoluntarioRepository;
import com.example.backend.repository.VoluntarioRepository;
import com.example.backend.service.impl.HorarioVoluntarioServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HorarioVoluntarioServiceImplTest {

    @Mock
    private HorarioVoluntarioRepository horarioRepository;

    @Mock
    private VoluntarioRepository voluntarioRepository;

    @Mock
    private AsistenciaVoluntarioRepository asistenciaRepository;

    private HorarioVoluntarioServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new HorarioVoluntarioServiceImpl(
                horarioRepository, voluntarioRepository, asistenciaRepository);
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

    private HorarioRequestDTO requestValido() {
        return HorarioRequestDTO.builder()
                .idVoluntario(1)
                .diaSemana(DiaSemana.SABADO)
                .horaInicio(LocalTime.of(9, 30))
                .horaFin(LocalTime.of(12, 0))
                .activo(true)
                .observaciones("  Turno mañana  ")
                .build();
    }

    @Test
    void crearHorario_conVoluntarioActivoYSinCruces_guardaYDevuelveDTO() {
        Voluntario ana = voluntarioActivo();
        when(voluntarioRepository.findById(1)).thenReturn(Optional.of(ana));
        when(horarioRepository.findSolapamientos(1, DiaSemana.SABADO, LocalTime.of(9, 30), LocalTime.of(12, 0), null))
                .thenReturn(List.of());
        when(horarioRepository.save(any(HorarioVoluntario.class))).thenAnswer(inv -> {
            HorarioVoluntario h = inv.getArgument(0);
            h.setIdHorario(15);
            return h;
        });

        HorarioResponseDTO resultado = service.crearHorario(requestValido());

        assertEquals(15, resultado.getIdHorario());
        assertEquals(1, resultado.getIdVoluntario());
        assertEquals(DiaSemana.SABADO, resultado.getDiaSemana());
        assertEquals(LocalTime.of(9, 30), resultado.getHoraInicio());
        assertEquals(LocalTime.of(12, 0), resultado.getHoraFin());
        assertEquals(LocalDate.of(2026, 11, 1), resultado.getFechaInicioVigencia());
        assertNull(resultado.getFechaFinVigencia());
        assertEquals("Turno mañana", resultado.getObservaciones());
        assertTrue(resultado.getActivo());
    }

    @Test
    void crearHorario_enDomingo_lanzaBusinessValidationException() {
        HorarioRequestDTO req = requestValido();
        req.setDiaSemana(DiaSemana.DOMINGO);

        assertThrows(BusinessValidationException.class, () -> service.crearHorario(req));
        verify(horarioRepository, never()).save(any());
    }

    @Test
    void actualizarHorario_enDomingo_lanzaBusinessValidationException() {
        HorarioRequestDTO req = requestValido();
        req.setDiaSemana(DiaSemana.DOMINGO);

        assertThrows(BusinessValidationException.class, () -> service.actualizarHorario(10, req));
        verify(horarioRepository, never()).save(any());
    }

    @Test
    void actualizarHorario_horarioFinalizado_lanzaBusinessValidationException() {
        Voluntario ana = voluntarioActivo();
        HorarioVoluntario historico = HorarioVoluntario.builder()
                .idHorario(10)
                .voluntario(ana)
                .diaSemana(DiaSemana.SABADO)
                .horaInicio(LocalTime.of(9, 30))
                .horaFin(LocalTime.of(12, 0))
                .activo(false)
                .fechaInicioVigencia(LocalDate.of(2026, 1, 15))
                .fechaFinVigencia(LocalDate.of(2026, 6, 30))
                .build();

        when(horarioRepository.findByIdWithVoluntario(10)).thenReturn(Optional.of(historico));

        assertThrows(BusinessValidationException.class, () -> service.actualizarHorario(10, requestValido()));
        verify(horarioRepository, never()).save(any());
    }

    @Test
    void cambiarEstadoHorario_horarioFinalizado_lanzaBusinessValidationException() {
        Voluntario ana = voluntarioActivo();
        HorarioVoluntario historico = HorarioVoluntario.builder()
                .idHorario(10)
                .voluntario(ana)
                .diaSemana(DiaSemana.SABADO)
                .horaInicio(LocalTime.of(9, 30))
                .horaFin(LocalTime.of(12, 0))
                .activo(false)
                .fechaInicioVigencia(LocalDate.of(2026, 1, 15))
                .fechaFinVigencia(LocalDate.of(2026, 6, 30))
                .build();

        when(horarioRepository.findByIdWithVoluntario(10)).thenReturn(Optional.of(historico));

        assertThrows(BusinessValidationException.class, () -> service.cambiarEstadoHorario(10, true));
        verify(horarioRepository, never()).save(any());
    }

    @Test
    void crearHorario_voluntarioInactivo_lanzaBusinessValidationException() {
        Voluntario inactivo = Voluntario.builder()
                .idVoluntario(2)
                .nombre("Carlos")
                .apellido("Perez")
                .estado(Voluntario.ESTADO_INACTIVO)
                .build();
        HorarioRequestDTO req = requestValido();
        req.setIdVoluntario(2);

        when(voluntarioRepository.findById(2)).thenReturn(Optional.of(inactivo));

        assertThrows(BusinessValidationException.class, () -> service.crearHorario(req));
        verify(horarioRepository, never()).save(any());
    }

    @Test
    void crearHorario_voluntarioFinalizado_lanzaBusinessValidationException() {
        Voluntario finalizado = Voluntario.builder()
                .idVoluntario(3)
                .nombre("Luis")
                .apellido("Mamani")
                .estado(Voluntario.ESTADO_FINALIZADO)
                .build();
        HorarioRequestDTO req = requestValido();
        req.setIdVoluntario(3);

        when(voluntarioRepository.findById(3)).thenReturn(Optional.of(finalizado));

        assertThrows(BusinessValidationException.class, () -> service.crearHorario(req));
        verify(horarioRepository, never()).save(any());
    }

    @Test
    void crearHorario_usuarioAsociadoInactivo_lanzaBusinessValidationException() {
        Usuario usuarioInactivo = Usuario.builder().idUsuario(9).estado("INACTIVO").build();
        Voluntario voluntario = voluntarioActivo();
        voluntario.setUsuario(usuarioInactivo);

        when(voluntarioRepository.findById(1)).thenReturn(Optional.of(voluntario));

        assertThrows(BusinessValidationException.class, () -> service.crearHorario(requestValido()));
        verify(horarioRepository, never()).save(any());
    }

    @Test
    void crearHorario_horaFinMenorOIgualAInicio_lanzaValidacion() {
        HorarioRequestDTO req = requestValido();
        req.setHoraInicio(LocalTime.of(12, 0));
        req.setHoraFin(LocalTime.of(9, 30));

        assertThrows(BusinessValidationException.class, () -> service.crearHorario(req));
        verifyNoInteractions(voluntarioRepository);
    }

    @Test
    void crearHorario_conSolapamientoActivo_lanzaConflictException() {
        Voluntario ana = voluntarioActivo();
        HorarioVoluntario existente = HorarioVoluntario.builder()
                .idHorario(5)
                .voluntario(ana)
                .diaSemana(DiaSemana.SABADO)
                .horaInicio(LocalTime.of(8, 0))
                .horaFin(LocalTime.of(10, 0))
                .activo(true)
                .build();

        when(voluntarioRepository.findById(1)).thenReturn(Optional.of(ana));
        when(horarioRepository.findSolapamientos(1, DiaSemana.SABADO, LocalTime.of(9, 30), LocalTime.of(12, 0), null))
                .thenReturn(List.of(existente));

        assertThrows(ConflictException.class, () -> service.crearHorario(requestValido()));
        verify(horarioRepository, never()).save(any());
    }

    @Test
    void actualizarHorario_modificaDatosCorrectamente() {
        Voluntario ana = voluntarioActivo();
        HorarioVoluntario existente = HorarioVoluntario.builder()
                .idHorario(10)
                .voluntario(ana)
                .diaSemana(DiaSemana.VIERNES)
                .horaInicio(LocalTime.of(14, 0))
                .horaFin(LocalTime.of(17, 0))
                .activo(true)
                .fechaInicioVigencia(LocalDate.of(2026, 11, 1))
                .build();

        when(horarioRepository.findByIdWithVoluntario(10)).thenReturn(Optional.of(existente));
        when(voluntarioRepository.findById(1)).thenReturn(Optional.of(ana));
        when(horarioRepository.findSolapamientos(1, DiaSemana.SABADO, LocalTime.of(9, 30), LocalTime.of(12, 0), 10))
                .thenReturn(List.of());
        when(horarioRepository.save(any(HorarioVoluntario.class))).thenAnswer(inv -> inv.getArgument(0));

        HorarioResponseDTO actualizado = service.actualizarHorario(10, requestValido());

        assertEquals(DiaSemana.SABADO, actualizado.getDiaSemana());
        assertEquals(LocalTime.of(9, 30), actualizado.getHoraInicio());
        assertEquals(LocalTime.of(12, 0), actualizado.getHoraFin());
    }

    @Test
    void obtenerCalendarioMensual_expandePatronSemanalEnTodosLosSabadosDelMesEIncluyeDiasFinalizados() {
        Voluntario ana = voluntarioActivo();
        HorarioVoluntario sabado = HorarioVoluntario.builder()
                .idHorario(10)
                .voluntario(ana)
                .diaSemana(DiaSemana.SABADO)
                .horaInicio(LocalTime.of(9, 30))
                .horaFin(LocalTime.of(12, 0))
                .activo(true)
                .fechaInicioVigencia(LocalDate.of(2026, 11, 1))
                .build();

        List<LocalDate> finalizados = List.of(LocalDate.of(2026, 11, 21));
        when(horarioRepository.findActivosParaCalendario(isNull(), isNull())).thenReturn(List.of(sabado));
        when(asistenciaRepository.findFechasConAsistenciaFinalizada(
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)))
                .thenReturn(finalizados);

        CalendarioHorarioResponseDTO calendario = service.obtenerCalendarioMensual(2026, 11, null, null);

        assertEquals(LocalDate.of(2026, 11, 1), calendario.getDesde());
        assertEquals(LocalDate.of(2026, 11, 30), calendario.getHasta());
        assertEquals(4, calendario.getOcurrencias().size());
        assertEquals(
                List.of(
                        LocalDate.of(2026, 11, 7),
                        LocalDate.of(2026, 11, 14),
                        LocalDate.of(2026, 11, 21),
                        LocalDate.of(2026, 11, 28)),
                calendario.getOcurrencias().stream().map(o -> o.getFecha()).toList());
        assertFalse(calendario.getOcurrencias().get(0).isHistorico());
        assertEquals(finalizados, calendario.getDiasConAsistenciaFinalizada());
    }

    @Test
    void obtenerCalendarioMensual_marcaComoHistoricoHorarioDeVoluntarioFinalizadoHastaFechaVigencia() {
        Voluntario finalizado = Voluntario.builder()
                .idVoluntario(3)
                .nombre("Luis")
                .apellido("Mamani")
                .fechaIngreso(LocalDate.of(2026, 11, 1))
                .estado(Voluntario.ESTADO_FINALIZADO)
                .fechaConclusion(LocalDate.of(2026, 11, 15))
                .build();
        HorarioVoluntario sabadoHistorico = HorarioVoluntario.builder()
                .idHorario(12)
                .voluntario(finalizado)
                .diaSemana(DiaSemana.SABADO)
                .horaInicio(LocalTime.of(9, 30))
                .horaFin(LocalTime.of(12, 0))
                .activo(false)
                .fechaInicioVigencia(LocalDate.of(2026, 11, 1))
                .fechaFinVigencia(LocalDate.of(2026, 11, 15))
                .build();

        when(horarioRepository.findActivosParaCalendario(isNull(), isNull())).thenReturn(List.of(sabadoHistorico));
        when(asistenciaRepository.findFechasConAsistenciaFinalizada(any(), any())).thenReturn(List.of());

        CalendarioHorarioResponseDTO calendario = service.obtenerCalendarioMensual(2026, 11, null, null);

        assertEquals(
                List.of(LocalDate.of(2026, 11, 7), LocalDate.of(2026, 11, 14)),
                calendario.getOcurrencias().stream().map(o -> o.getFecha()).toList());
        assertTrue(calendario.getOcurrencias().stream().allMatch(o -> o.isHistorico()));
    }

    @Test
    void obtenerCalendarioMensual_mesInvalido_lanzaValidacion() {
        assertThrows(BusinessValidationException.class, () -> service.obtenerCalendarioMensual(2026, 13, null, null));
    }

    @Test
    void cambiarEstadoHorario_horarioInexistente_lanzaNotFound() {
        when(horarioRepository.findByIdWithVoluntario(404)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.cambiarEstadoHorario(404, false));
    }
}