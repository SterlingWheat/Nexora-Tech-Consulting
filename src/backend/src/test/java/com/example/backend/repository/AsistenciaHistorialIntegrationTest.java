package com.example.backend.repository;

import com.example.backend.dto.AsistenciaRequestDTO;
import com.example.backend.dto.AsistenciaResponseDTO;
import com.example.backend.model.AsistenciaVoluntario;
import com.example.backend.model.DiaSemana;
import com.example.backend.model.HorarioVoluntario;
import com.example.backend.model.Voluntario;
import com.example.backend.service.AsistenciaVoluntarioService;
import com.example.backend.service.HorarioVoluntarioService;
import com.example.backend.service.impl.AsistenciaVoluntarioServiceImpl;
import com.example.backend.service.impl.HorarioVoluntarioServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class AsistenciaHistorialIntegrationTest {

    private static final Clock RELOJ =
            Clock.fixed(Instant.parse("2026-11-30T18:00:00Z"), ZoneId.of("America/La_Paz"));

    @Autowired
    private TestEntityManager entityManager;
    @Autowired
    private AsistenciaVoluntarioRepository asistenciaRepository;
    @Autowired
    private HorarioVoluntarioRepository horarioRepository;
    @Autowired
    private VoluntarioRepository voluntarioRepository;
    @Autowired
    private UsuarioRepository usuarioRepository;

    private AsistenciaVoluntarioService asistenciaService;
    private HorarioVoluntarioService horarioService;

    @BeforeEach
    void setUp() {
        asistenciaService = new AsistenciaVoluntarioServiceImpl(
                asistenciaRepository,
                horarioRepository,
                voluntarioRepository,
                usuarioRepository,
                RELOJ);
        horarioService = new HorarioVoluntarioServiceImpl(horarioRepository, voluntarioRepository);
    }

    private Voluntario nuevoVoluntarioActivo(String sufijo) {
        return entityManager.persistFlushFind(Voluntario.builder()
                .nombre("IT")
                .apellido("Asistencia")
                .documento("IT-ASI-" + sufijo)
                .email("it-asi-" + sufijo + "@example.test")
                .institucion("UCB")
                .carreraProfesion("Ingeniería de Sistemas")
                .fechaIngreso(LocalDate.of(2026, 1, 15))
                .tipoVinculacion(Voluntario.VINCULACION_VOLUNTARIO)
                .estado(Voluntario.ESTADO_ACTIVO)
                .copiaCarnetEntregada(false)
                .actaCompromisoFirmada(false)
                .build());
    }

    @Test
    void historialDeAsistencia_seConservaIntegroCuandoVoluntarioPasaAInactivoOFinalizadoYHorarioSeDesactiva() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        Voluntario voluntario = nuevoVoluntarioActivo(sufijo);

        HorarioVoluntario horario = horarioRepository.saveAndFlush(HorarioVoluntario.builder()
                .voluntario(voluntario)
                .diaSemana(DiaSemana.SABADO)
                .horaInicio(LocalTime.of(9, 30))
                .horaFin(LocalTime.of(12, 0))
                .activo(true)
                .build());

        asistenciaService.registrarAsistencia(AsistenciaRequestDTO.builder()
                .idVoluntario(voluntario.getIdVoluntario())
                .idHorario(horario.getIdHorario())
                .fechaAsistencia(LocalDate.of(2026, 11, 21))
                .estadoAsistencia(AsistenciaVoluntario.ESTADO_PRESENTE)
                .horaEntrada(LocalTime.of(9, 30))
                .horaSalida(LocalTime.of(12, 0))
                .observaciones("Jornada completa")
                .build(), null);

        asistenciaService.registrarAsistencia(AsistenciaRequestDTO.builder()
                .idVoluntario(voluntario.getIdVoluntario())
                .idHorario(horario.getIdHorario())
                .fechaAsistencia(LocalDate.of(2026, 11, 28))
                .estadoAsistencia(AsistenciaVoluntario.ESTADO_TARDANZA)
                .horaEntrada(LocalTime.of(9, 45))
                .horaSalida(LocalTime.of(12, 0))
                .observaciones("Llegó 15 min tarde")
                .build(), null);

        // Desactivar horario y finalizar voluntariado
        horarioService.cambiarEstadoHorario(horario.getIdHorario(), false);
        voluntario.setEstado(Voluntario.ESTADO_FINALIZADO);
        voluntario.setFechaConclusion(LocalDate.of(2026, 11, 30));
        voluntarioRepository.saveAndFlush(voluntario);
        entityManager.clear();

        List<AsistenciaResponseDTO> historial =
                asistenciaService.obtenerHistorialPorVoluntario(voluntario.getIdVoluntario(), null, null);

        assertEquals(2, historial.size());
        assertEquals(LocalDate.of(2026, 11, 28), historial.get(0).getFechaAsistencia());
        assertEquals(AsistenciaVoluntario.ESTADO_TARDANZA, historial.get(0).getEstadoAsistencia());
        assertEquals(LocalDate.of(2026, 11, 21), historial.get(1).getFechaAsistencia());
        assertEquals(AsistenciaVoluntario.ESTADO_PRESENTE, historial.get(1).getEstadoAsistencia());
        assertEquals(LocalTime.of(9, 30), historial.get(1).getHoraInicioProgramada());
        assertEquals(LocalTime.of(12, 0), historial.get(1).getHoraFinProgramada());
    }
}