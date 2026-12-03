package com.example.backend.repository;

import com.example.backend.dto.CalendarioHorarioResponseDTO;
import com.example.backend.model.DiaSemana;
import com.example.backend.model.Habilidad;
import com.example.backend.model.HorarioVoluntario;
import com.example.backend.model.RolEntity;
import com.example.backend.model.Usuario;
import com.example.backend.model.Voluntario;
import com.example.backend.service.HorarioVoluntarioService;
import com.example.backend.service.impl.HorarioVoluntarioServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class HorarioCalendarioIntegrationTest {

    @Autowired
    private TestEntityManager entityManager;
    @Autowired
    private HorarioVoluntarioRepository horarioRepository;
    @Autowired
    private VoluntarioRepository voluntarioRepository;
    @Autowired
    private HabilidadRepository habilidadRepository;
    @Autowired
    private RolRepository rolRepository;
    @Autowired
    private AsistenciaVoluntarioRepository asistenciaRepository;

    private HorarioVoluntarioService horarioService;

    @BeforeEach
    void setUp() {
        horarioService = new HorarioVoluntarioServiceImpl(
                horarioRepository, voluntarioRepository, asistenciaRepository);
    }

    private Voluntario nuevoVoluntario(String sufijo, String estado, Usuario usuario) {
        LocalDate fechaIngreso = LocalDate.of(2026, 11, 1);
        LocalDate fechaConclusion = Voluntario.ESTADO_FINALIZADO.equals(estado)
                ? LocalDate.of(2026, 11, 15)
                : null;
        return entityManager.persistFlushFind(Voluntario.builder()
                .nombre("IT")
                .apellido("Horario")
                .documento("IT-HOR-" + sufijo)
                .email("it-hor-" + sufijo + "@example.test")
                .institucion("UCB")
                .carreraProfesion("Ingeniería de Sistemas")
                .fechaIngreso(fechaIngreso)
                .fechaConclusion(fechaConclusion)
                .tipoVinculacion(Voluntario.VINCULACION_VOLUNTARIO)
                .estado(estado)
                .copiaCarnetEntregada(false)
                .actaCompromisoFirmada(false)
                .usuario(usuario)
                .build());
    }

    @Test
    void obtenerCalendarioMensual_excluyeInactivosYConservaFinalizadosHastaFechaConclusion() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        Voluntario activo = nuevoVoluntario(sufijo + "-act", Voluntario.ESTADO_ACTIVO, null);
        Voluntario inactivo = nuevoVoluntario(sufijo + "-ina", Voluntario.ESTADO_INACTIVO, null);
        Voluntario finalizado = nuevoVoluntario(sufijo + "-fin", Voluntario.ESTADO_FINALIZADO, null);

        horarioRepository.save(HorarioVoluntario.builder()
                .voluntario(activo)
                .diaSemana(DiaSemana.SABADO)
                .horaInicio(LocalTime.of(9, 30))
                .horaFin(LocalTime.of(12, 0))
                .activo(true)
                .fechaInicioVigencia(LocalDate.of(2026, 11, 1))
                .build());

        horarioRepository.save(HorarioVoluntario.builder()
                .voluntario(inactivo)
                .diaSemana(DiaSemana.SABADO)
                .horaInicio(LocalTime.of(9, 30))
                .horaFin(LocalTime.of(12, 0))
                .activo(true)
                .fechaInicioVigencia(LocalDate.of(2026, 11, 1))
                .build());

        horarioRepository.save(HorarioVoluntario.builder()
                .voluntario(finalizado)
                .diaSemana(DiaSemana.SABADO)
                .horaInicio(LocalTime.of(9, 30))
                .horaFin(LocalTime.of(12, 0))
                .activo(false)
                .fechaInicioVigencia(LocalDate.of(2026, 11, 1))
                .fechaFinVigencia(LocalDate.of(2026, 11, 15))
                .build());

        entityManager.flush();
        entityManager.clear();

        CalendarioHorarioResponseDTO calendario = horarioService.obtenerCalendarioMensual(2026, 11, null, null);

        List<Integer> idsVoluntariosEnCalendario = calendario.getOcurrencias().stream()
                .map(o -> o.getIdVoluntario())
                .distinct()
                .toList();

        assertTrue(idsVoluntariosEnCalendario.contains(activo.getIdVoluntario()));
        assertFalse(idsVoluntariosEnCalendario.contains(inactivo.getIdVoluntario()));
        assertTrue(idsVoluntariosEnCalendario.contains(finalizado.getIdVoluntario()));

        long sabadosActivo = calendario.getOcurrencias().stream()
                .filter(o -> o.getIdVoluntario().equals(activo.getIdVoluntario()))
                .count();
        assertEquals(4, sabadosActivo);

        // Finalizado con límite 2026-11-15 solo debe aparecer en los sábados 7 y 14 de noviembre
        List<LocalDate> fechasFinalizado = calendario.getOcurrencias().stream()
                .filter(o -> o.getIdVoluntario().equals(finalizado.getIdVoluntario()))
                .map(o -> o.getFecha())
                .toList();
        assertEquals(List.of(LocalDate.of(2026, 11, 7), LocalDate.of(2026, 11, 14)), fechasFinalizado);
        assertTrue(calendario.getOcurrencias().stream()
                .filter(o -> o.getIdVoluntario().equals(finalizado.getIdVoluntario()))
                .allMatch(o -> o.isHistorico()));
    }

    @Test
    void obtenerCalendarioMensual_muestraSoloDiasDentroDelPeriodoDeParticipacion() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        Voluntario acotado = entityManager.persistFlushFind(Voluntario.builder()
                .nombre("IT")
                .apellido("Periodo")
                .documento("IT-PER-" + sufijo)
                .email("it-per-" + sufijo + "@example.test")
                .institucion("UCB")
                .carreraProfesion("Ingeniería de Sistemas")
                .fechaIngreso(LocalDate.of(2026, 11, 8))
                .fechaConclusion(LocalDate.of(2026, 11, 21))
                .tipoVinculacion(Voluntario.VINCULACION_VOLUNTARIO)
                .estado(Voluntario.ESTADO_ACTIVO)
                .copiaCarnetEntregada(false)
                .actaCompromisoFirmada(false)
                .build());

        horarioRepository.save(HorarioVoluntario.builder()
                .voluntario(acotado)
                .diaSemana(DiaSemana.SABADO)
                .horaInicio(LocalTime.of(9, 30))
                .horaFin(LocalTime.of(12, 0))
                .activo(true)
                .fechaInicioVigencia(LocalDate.of(2026, 11, 8))
                .build());

        entityManager.flush();
        entityManager.clear();

        CalendarioHorarioResponseDTO calendario =
                horarioService.obtenerCalendarioMensual(2026, 11, acotado.getIdVoluntario(), null);

        // Sábados de noviembre: 7 (fuera antes de ingreso), 14 (dentro), 21 (dentro, igual a fechaConclusion), 28 (fuera)
        List<LocalDate> fechas = calendario.getOcurrencias().stream()
                .map(o -> o.getFecha())
                .toList();
        assertEquals(List.of(LocalDate.of(2026, 11, 14), LocalDate.of(2026, 11, 21)), fechas);
    }

    @Test
    void obtenerCalendarioMensual_excluyeVoluntarioActivoConCuentaDeUsuarioInactiva() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        RolEntity rol = rolRepository.findByNombre("VOLUNTARIO")
                .orElseThrow(() -> new IllegalStateException("No existe el rol VOLUNTARIO"));
        Usuario usuarioInactivo = entityManager.persistFlushFind(Usuario.builder()
                .nombre("Usuario Inactivo")
                .email("it-hor-usr-" + sufijo + "@example.test")
                .password("hash")
                .rol(rol)
                .estado("INACTIVO")
                .build());

        Voluntario voluntario = nuevoVoluntario(sufijo + "-usr", Voluntario.ESTADO_ACTIVO, usuarioInactivo);
        horarioRepository.save(HorarioVoluntario.builder()
                .voluntario(voluntario)
                .diaSemana(DiaSemana.LUNES)
                .horaInicio(LocalTime.of(8, 0))
                .horaFin(LocalTime.of(11, 0))
                .activo(true)
                .fechaInicioVigencia(LocalDate.of(2026, 11, 1))
                .build());
        entityManager.flush();
        entityManager.clear();

        CalendarioHorarioResponseDTO calendario =
                horarioService.obtenerCalendarioMensual(2026, 11, voluntario.getIdVoluntario(), null);

        assertTrue(calendario.getOcurrencias().isEmpty());
    }

    @Test
    void obtenerCalendarioMensual_filtraPorHabilidad() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        Habilidad primerosAuxilios = habilidadRepository.save(
                Habilidad.builder().nombre("Auxilios-" + sufijo).build());

        Voluntario conHabilidad = nuevoVoluntario(sufijo + "-h1", Voluntario.ESTADO_ACTIVO, null);
        conHabilidad.setHabilidades(new HashSet<>(Set.of(primerosAuxilios)));
        voluntarioRepository.saveAndFlush(conHabilidad);

        Voluntario sinHabilidad = nuevoVoluntario(sufijo + "-h2", Voluntario.ESTADO_ACTIVO, null);

        horarioRepository.save(HorarioVoluntario.builder()
                .voluntario(conHabilidad)
                .diaSemana(DiaSemana.VIERNES)
                .horaInicio(LocalTime.of(14, 0))
                .horaFin(LocalTime.of(18, 0))
                .activo(true)
                .fechaInicioVigencia(LocalDate.of(2026, 11, 1))
                .build());
        horarioRepository.save(HorarioVoluntario.builder()
                .voluntario(sinHabilidad)
                .diaSemana(DiaSemana.VIERNES)
                .horaInicio(LocalTime.of(14, 0))
                .horaFin(LocalTime.of(18, 0))
                .activo(true)
                .fechaInicioVigencia(LocalDate.of(2026, 11, 1))
                .build());
        entityManager.flush();
        entityManager.clear();

        CalendarioHorarioResponseDTO calendario =
                horarioService.obtenerCalendarioMensual(2026, 11, null, primerosAuxilios.getId());

        assertFalse(calendario.getOcurrencias().isEmpty());
        assertTrue(calendario.getOcurrencias().stream()
                .allMatch(o -> o.getIdVoluntario().equals(conHabilidad.getIdVoluntario())));
    }
}