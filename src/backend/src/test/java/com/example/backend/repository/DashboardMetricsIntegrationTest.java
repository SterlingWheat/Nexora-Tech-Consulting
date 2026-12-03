package com.example.backend.repository;

import com.example.backend.model.AsignacionTarea;
import com.example.backend.model.CategoriaTarea;
import com.example.backend.model.DiaSemana;
import com.example.backend.model.HorarioVoluntario;
import com.example.backend.model.Tarea;
import com.example.backend.model.Usuario;
import com.example.backend.model.Voluntario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class DashboardMetricsIntegrationTest {

    @Autowired private TestEntityManager entityManager;
    @Autowired private VoluntarioRepository voluntarioRepository;
    @Autowired private TareaRepository tareaRepository;
    @Autowired private AsignacionTareaRepository asignacionTareaRepository;
    @Autowired private HorarioVoluntarioRepository horarioVoluntarioRepository;
    @Autowired private RolRepository rolRepository;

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

    private Tarea nuevaTarea(String sufijo, CategoriaTarea categoria, String estado, short avance) {
        return entityManager.persistFlushFind(
                Tarea.builder()
                        .titulo("Dash-" + sufijo)
                        .categoria(categoria)
                        .estado(estado)
                        .avance(avance)
                        .build());
    }

    @Test
    void contarActivosInactivosYFinalizados_cuentaCadaEstadoConPrecision() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        long activosAntes = voluntarioRepository.contarActivos();
        long inactivosAntes = voluntarioRepository.contarInactivos();
        long finalizadosAntes = voluntarioRepository.contarFinalizados();

        Voluntario activoSinUsuario = nuevoVoluntario(sufijo + "-a", Voluntario.ESTADO_ACTIVO, null);

        var rol = rolRepository.findByNombre("VOLUNTARIO")
                .orElseThrow(() -> new IllegalStateException("No existe el rol VOLUNTARIO"));
        Usuario usuarioInactivo = entityManager.persistFlushFind(Usuario.builder()
                .nombre("IT").email("it-dash-usr-" + sufijo + "@example.test")
                .password("hash").rol(rol).estado("INACTIVO").build());
        nuevoVoluntario(sufijo + "-b", Voluntario.ESTADO_ACTIVO, usuarioInactivo);
        nuevoVoluntario(sufijo + "-c", Voluntario.ESTADO_INACTIVO, null);
        nuevoVoluntario(sufijo + "-d", Voluntario.ESTADO_FINALIZADO, null);
        entityManager.clear();

        long activosDespues = voluntarioRepository.contarActivos();
        long inactivosDespues = voluntarioRepository.contarInactivos();
        long finalizadosDespues = voluntarioRepository.contarFinalizados();

        assertTrue(voluntarioRepository.findById(activoSinUsuario.getIdVoluntario()).isPresent());
        assertTrue(activosDespues >= activosAntes + 1);
        assertTrue(inactivosDespues >= inactivosAntes + 2);
        assertTrue(finalizadosDespues >= finalizadosAntes + 1);
    }

    @Test
    void contarAbiertasYPorEstado_soloCuentaLasQueNoLlegaronAUnEstadoTerminal() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        CategoriaTarea categoria = nuevaCategoria(sufijo);
        long abiertasAntes = tareaRepository.contarAbiertas(Tarea.ESTADOS_TERMINALES);

        nuevaTarea(sufijo + "-pendiente", categoria, "Pendiente", (short) 0);
        nuevaTarea(sufijo + "-progreso", categoria, "En progreso", (short) 40);
        nuevaTarea(sufijo + "-finalizada", categoria, "Finalizada", (short) 100);
        nuevaTarea(sufijo + "-cancelada", categoria, "Cancelada", (short) 0);
        entityManager.clear();

        long abiertasDespues = tareaRepository.contarAbiertas(Tarea.ESTADOS_TERMINALES);
        assertTrue(abiertasDespues >= abiertasAntes + 2);

        List<ConteoPorEstado> porEstado = tareaRepository.contarPorEstado();
        long pendientes = porEstado.stream()
                .filter(c -> "Pendiente".equals(c.getEstado()))
                .mapToLong(ConteoPorEstado::getCantidad)
                .sum();
        assertTrue(pendientes >= 1);
    }

    @Test
    void contarHorariosActivos_incluyeSoloHorariosActivosDeVoluntariosActivos() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        Voluntario activo = nuevoVoluntario(sufijo + "-act", Voluntario.ESTADO_ACTIVO, null);
        Voluntario inactivo = nuevoVoluntario(sufijo + "-ina", Voluntario.ESTADO_INACTIVO, null);

        int antes = horarioVoluntarioRepository.findActivosParaCalendario(null, null).size();

        HorarioVoluntario horarioValido = horarioVoluntarioRepository.save(HorarioVoluntario.builder()
                .voluntario(activo)
                .diaSemana(DiaSemana.SABADO)
                .horaInicio(LocalTime.of(9, 30))
                .horaFin(LocalTime.of(12, 0))
                .activo(true)
                .build());

        horarioVoluntarioRepository.save(HorarioVoluntario.builder()
                .voluntario(activo)
                .diaSemana(DiaSemana.LUNES)
                .horaInicio(LocalTime.of(8, 0))
                .horaFin(LocalTime.of(10, 0))
                .activo(false)
                .build());

        horarioVoluntarioRepository.save(HorarioVoluntario.builder()
                .voluntario(inactivo)
                .diaSemana(DiaSemana.SABADO)
                .horaInicio(LocalTime.of(9, 30))
                .horaFin(LocalTime.of(12, 0))
                .activo(true)
                .build());

        entityManager.flush();
        entityManager.clear();

        List<HorarioVoluntario> activosEnCalendario = horarioVoluntarioRepository.findActivosParaCalendario(null, null);
        assertTrue(activosEnCalendario.size() >= antes + 1);
        assertTrue(activosEnCalendario.stream().anyMatch(h -> h.getIdHorario().equals(horarioValido.getIdHorario())));
        assertTrue(activosEnCalendario.stream().noneMatch(h -> h.getVoluntario().getIdVoluntario().equals(inactivo.getIdVoluntario())));
    }

    @Test
    void contarAsignacionesDeTareaPendientes_soloCuentaLasSinRespuestaConfirmada() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        CategoriaTarea categoria = nuevaCategoria(sufijo);
        Tarea tareaPendiente = nuevaTarea(sufijo + "-pend", categoria, "Asignada", (short) 0);
        Tarea tareaConfirmada = nuevaTarea(sufijo + "-conf", categoria, "Asignada", (short) 0);
        Voluntario voluntario = nuevoVoluntario(sufijo, Voluntario.ESTADO_ACTIVO, null);

        long antes = asignacionTareaRepository.countPendientes(Tarea.ESTADOS_TERMINALES);

        entityManager.persistFlushFind(AsignacionTarea.builder()
                .tarea(tareaPendiente).voluntario(voluntario).estadoRespuesta("Pendiente").build());
        entityManager.persistFlushFind(AsignacionTarea.builder()
                .tarea(tareaConfirmada).voluntario(voluntario).estadoRespuesta("Confirmada").build());
        entityManager.clear();

        long despues = asignacionTareaRepository.countPendientes(Tarea.ESTADOS_TERMINALES);
        assertTrue(despues >= antes + 1);
    }

    @Test
    void contarAsignacionesDeTareaPendientes_excluyeLasDeTareasCanceladas() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        CategoriaTarea categoria = nuevaCategoria(sufijo);
        Tarea tareaCancelada = nuevaTarea(sufijo + "-cancelada-pend", categoria, "Cancelada", (short) 0);
        Voluntario voluntario = nuevoVoluntario(sufijo, Voluntario.ESTADO_ACTIVO, null);

        long antes = asignacionTareaRepository.countPendientes(Tarea.ESTADOS_TERMINALES);

        entityManager.persistFlushFind(AsignacionTarea.builder()
                .tarea(tareaCancelada).voluntario(voluntario).estadoRespuesta("Asignado").build());
        entityManager.clear();

        long despues = asignacionTareaRepository.countPendientes(Tarea.ESTADOS_TERMINALES);
        assertEquals(antes, despues);
    }
}