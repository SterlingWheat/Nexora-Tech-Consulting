package com.example.backend.repository;

import com.example.backend.model.AsignacionTarea;
import com.example.backend.model.CategoriaTarea;
import com.example.backend.model.Tarea;
import com.example.backend.model.Turno;
import com.example.backend.model.Usuario;
import com.example.backend.model.Voluntario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(AsignacionTurnoRepository.class)
class DashboardMetricsIntegrationTest {

    @Autowired private TestEntityManager entityManager;
    @Autowired private VoluntarioRepository voluntarioRepository;
    @Autowired private TareaRepository tareaRepository;
    @Autowired private AsignacionTareaRepository asignacionTareaRepository;
    @Autowired private TurnoRepository turnoRepository;
    @Autowired private AsignacionTurnoRepository asignacionTurnoRepository;
    @Autowired private RolRepository rolRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    private Voluntario nuevoVoluntario(String sufijo, String estado, Usuario usuario) {
        LocalDate fechaIngreso = LocalDate.of(2026, 1, 15);
        LocalDate fechaConclusion = Voluntario.ESTADO_FINALIZADO.equals(estado)
                ? LocalDate.of(2026, 6, 30)
                : null;
        return entityManager.persistFlushFind(Voluntario.builder()
                .nombre("IT")
                .apellido("Dashboard")
                .documento("IT-DASH-" + sufijo)
                .email("it-dash-" + sufijo + "@example.test")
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

    private CategoriaTarea nuevaCategoria(String sufijo) {
        return entityManager.persistFlushFind(CategoriaTarea.builder().nombre("Dash-" + sufijo).build());
    }

    private Tarea nuevaTarea(String sufijo, CategoriaTarea categoria, String estado) {
        return entityManager.persistFlushFind(
                Tarea.builder().titulo("Dash-" + sufijo).categoria(categoria).estado(estado).build());
    }

    private Turno nuevoTurno(LocalDate fecha, String estado) {
        Turno turno = Turno.builder()
                .fecha(fecha).horaInicio(LocalTime.of(8, 0)).horaFin(LocalTime.of(12, 0))
                .actividad("Dashboard-IT").cuposTotales(3).build();
        Turno guardado = entityManager.persistFlushFind(turno);
        if (!"ACTIVO".equals(estado)) {
            jdbcTemplate.update("update turno set estado = ? where id_turno = ?", estado, guardado.getIdTurno());
        }
        return guardado;
    }

    @Test
    void contarActivos_cuentaSoloLosRealmenteActivos() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        long antes = voluntarioRepository.contarActivos();

        nuevoVoluntario(sufijo + "-a", Voluntario.ESTADO_ACTIVO, null);

        var rol = rolRepository.findByNombre("VOLUNTARIO")
                .orElseThrow(() -> new IllegalStateException("No existe el rol VOLUNTARIO"));
        Usuario usuarioInactivo = entityManager.persistFlushFind(Usuario.builder()
                .nombre("IT").email("it-dash-usr-" + sufijo + "@example.test")
                .password("hash").rol(rol).estado("INACTIVO").build());
        nuevoVoluntario(sufijo + "-b", Voluntario.ESTADO_ACTIVO, usuarioInactivo);
        nuevoVoluntario(sufijo + "-c", Voluntario.ESTADO_INACTIVO, null);
        nuevoVoluntario(sufijo + "-d", Voluntario.ESTADO_FINALIZADO, null);
        entityManager.clear();

        long despues = voluntarioRepository.contarActivos();

        assertEquals(antes + 1, despues);
    }

    @Test
    void contarAbiertasYPorEstado_soloCuentaLasQueNoLlegaronAUnEstadoTerminal() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        CategoriaTarea categoria = nuevaCategoria(sufijo);
        long abiertasAntes = tareaRepository.contarAbiertas(Tarea.ESTADOS_TERMINALES);

        nuevaTarea(sufijo + "-pendiente", categoria, "Pendiente");
        nuevaTarea(sufijo + "-progreso", categoria, "En progreso");
        nuevaTarea(sufijo + "-finalizada", categoria, "Finalizada");
        nuevaTarea(sufijo + "-cancelada", categoria, "Cancelada");
        entityManager.clear();

        long abiertasDespues = tareaRepository.contarAbiertas(Tarea.ESTADOS_TERMINALES);
        assertEquals(abiertasAntes + 2, abiertasDespues);

        List<ConteoPorEstado> porEstado = tareaRepository.contarPorEstado();
        long pendientes = porEstado.stream()
                .filter(c -> "Pendiente".equals(c.getEstado()))
                .mapToLong(c -> c.getCantidad())
                .sum();
        assertEquals(true, pendientes >= 1);
    }

    @Test
    void contarTurnosProximos_excluyePasadosYCancelados() {
        long antes = turnoRepository.countByFechaGreaterThanEqualAndEstadoNot(LocalDate.now(), "CANCELADO");

        nuevoTurno(LocalDate.now().plusDays(5), "ACTIVO");
        nuevoTurno(LocalDate.now().minusDays(5), "ACTIVO");
        nuevoTurno(LocalDate.now().plusDays(5), "CANCELADO");
        entityManager.clear();

        long despues = turnoRepository.countByFechaGreaterThanEqualAndEstadoNot(LocalDate.now(), "CANCELADO");
        assertEquals(antes + 1, despues);
    }

    @Test
    void contarAsignacionesDeTareaPendientes_soloCuentaLasSinRespuestaConfirmada() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        CategoriaTarea categoria = nuevaCategoria(sufijo);
        Tarea tareaPendiente = nuevaTarea(sufijo + "-pend", categoria, "Asignada");
        Tarea tareaConfirmada = nuevaTarea(sufijo + "-conf", categoria, "Asignada");
        Voluntario voluntario = nuevoVoluntario(sufijo, Voluntario.ESTADO_ACTIVO, null);

        long antes = asignacionTareaRepository.countPendientes(Tarea.ESTADOS_TERMINALES);

        entityManager.persistFlushFind(AsignacionTarea.builder()
                .tarea(tareaPendiente).voluntario(voluntario).estadoRespuesta("Pendiente").build());
        entityManager.persistFlushFind(AsignacionTarea.builder()
                .tarea(tareaConfirmada).voluntario(voluntario).estadoRespuesta("Confirmada").build());
        entityManager.clear();

        long despues = asignacionTareaRepository.countPendientes(Tarea.ESTADOS_TERMINALES);
        assertEquals(antes + 1, despues);
    }

    @Test
    void contarAsignacionesDeTareaPendientes_excluyeLasDeTareasCanceladas() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        CategoriaTarea categoria = nuevaCategoria(sufijo);
        Tarea tareaCancelada = nuevaTarea(sufijo + "-cancelada-pend", categoria, "Cancelada");
        Voluntario voluntario = nuevoVoluntario(sufijo, Voluntario.ESTADO_ACTIVO, null);

        long antes = asignacionTareaRepository.countPendientes(Tarea.ESTADOS_TERMINALES);

        entityManager.persistFlushFind(AsignacionTarea.builder()
                .tarea(tareaCancelada).voluntario(voluntario).estadoRespuesta("Asignado").build());
        entityManager.clear();

        long despues = asignacionTareaRepository.countPendientes(Tarea.ESTADOS_TERMINALES);
        assertEquals(antes, despues);
    }

    @Test
    void contarAsignacionesDeTurnoPendientes_soloCuentaLasSinRespuestaConfirmada() {
        Turno turno = nuevoTurno(LocalDate.now().plusDays(2), "ACTIVO");
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        Voluntario voluntarioA = nuevoVoluntario(sufijo + "-a", Voluntario.ESTADO_ACTIVO, null);
        Voluntario voluntarioB = nuevoVoluntario(sufijo + "-b", Voluntario.ESTADO_ACTIVO, null);

        int antes = asignacionTurnoRepository.countPendientes();

        jdbcTemplate.update("insert into asignacion_turno (id_turno, id_voluntario, estado) values (?, ?, ?)",
                turno.getIdTurno(), voluntarioA.getIdVoluntario(), "Pendiente");
        jdbcTemplate.update("insert into asignacion_turno (id_turno, id_voluntario, estado) values (?, ?, ?)",
                turno.getIdTurno(), voluntarioB.getIdVoluntario(), "Confirmada");

        int despues = asignacionTurnoRepository.countPendientes();
        assertEquals(antes + 1, despues);
    }
}