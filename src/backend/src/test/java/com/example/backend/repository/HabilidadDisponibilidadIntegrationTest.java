package com.example.backend.repository;

import com.example.backend.model.DiaSemana;
import com.example.backend.model.Disponibilidad;
import com.example.backend.model.Habilidad;
import com.example.backend.model.Voluntario;
import com.example.backend.service.DisponibilidadService;
import com.example.backend.service.impl.DisponibilidadServiceImpl;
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
class HabilidadDisponibilidadIntegrationTest {

    @Autowired
    private TestEntityManager entityManager;
    @Autowired
    private HabilidadRepository habilidadRepository;
    @Autowired
    private VoluntarioRepository voluntarioRepository;
    @Autowired
    private DisponibilidadRepository disponibilidadRepository;

    private DisponibilidadService disponibilidadService;

    @BeforeEach
    void setUp() {
        disponibilidadService = new DisponibilidadServiceImpl(disponibilidadRepository, voluntarioRepository);
    }

    private Voluntario nuevoVoluntario(String sufijo) {
        return entityManager.persistFlushFind(Voluntario.builder()
                .nombre("IT")
                .apellido("Voluntario")
                .documento("IT-DOC-" + sufijo)
                .email("it-" + sufijo + "@example.test")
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
    void habilidadRepository_existsByNombreIgnoreCase_esInsensibleAMayusculasContraLaBdReal() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        habilidadRepository.save(Habilidad.builder().nombre("Cocina-" + sufijo).build());
        entityManager.flush();

        assertTrue(habilidadRepository.existsByNombreIgnoreCase("cocina-" + sufijo));
        assertFalse(habilidadRepository.existsByNombreIgnoreCase("no-existe-" + sufijo));
    }

    @Test
    void voluntarioHabilidad_sePersisteEnLaTablaIntermediaYSeConsultaAlRecargar() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        Habilidad cocina = habilidadRepository.save(Habilidad.builder().nombre("Cocina-" + sufijo).build());
        Voluntario voluntario = nuevoVoluntario(sufijo);

        voluntario.setHabilidades(new HashSet<>(Set.of(cocina)));
        voluntarioRepository.saveAndFlush(voluntario);
        entityManager.clear();

        Voluntario recargado = voluntarioRepository.findById(voluntario.getIdVoluntario()).orElseThrow();
        assertEquals(1, recargado.getHabilidades().size());
        assertEquals(cocina.getId(), recargado.getHabilidades().iterator().next().getId());
    }

    @Test
    void disponibilidadRepository_findByVoluntarioHabilidadesId_soloDevuelveFranjasDeEsaHabilidad() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        Habilidad logistica = habilidadRepository.save(Habilidad.builder().nombre("Logistica-" + sufijo).build());

        Voluntario conHabilidad = nuevoVoluntario(sufijo + "-a");
        conHabilidad.setHabilidades(new HashSet<>(Set.of(logistica)));
        voluntarioRepository.saveAndFlush(conHabilidad);

        Voluntario sinHabilidad = nuevoVoluntario(sufijo + "-b");

        disponibilidadRepository.save(Disponibilidad.builder().voluntario(conHabilidad)
                .diaSemana(DiaSemana.LUNES).horaInicio(LocalTime.of(8, 0)).horaFin(LocalTime.of(12, 0)).build());
        disponibilidadRepository.save(Disponibilidad.builder().voluntario(sinHabilidad)
                .diaSemana(DiaSemana.LUNES).horaInicio(LocalTime.of(8, 0)).horaFin(LocalTime.of(12, 0)).build());
        entityManager.flush();
        entityManager.clear();

        List<Disponibilidad> resultado = disponibilidadRepository.findByVoluntarioHabilidadesId(logistica.getId());

        assertEquals(1, resultado.size());
        assertEquals(conHabilidad.getIdVoluntario(), resultado.get(0).getVoluntario().getIdVoluntario());
    }

    @Test
    void obtenerCalendario_contraLaBdReal_expandeLaFranjaSemanalEnLaFechaCorrecta() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        Voluntario voluntario = nuevoVoluntario(sufijo);
        disponibilidadRepository.save(Disponibilidad.builder().voluntario(voluntario)
                .diaSemana(DiaSemana.LUNES).horaInicio(LocalTime.of(8, 0)).horaFin(LocalTime.of(12, 0)).build());
        entityManager.flush();
        entityManager.clear();

        var resultado = disponibilidadService.obtenerCalendario(
                LocalDate.of(2026, 11, 23), LocalDate.of(2026, 11, 29), voluntario.getIdVoluntario(), null);

        assertEquals(1, resultado.size());
        assertEquals(LocalDate.of(2026, 11, 23), resultado.get(0).fecha());
        assertEquals(voluntario.getIdVoluntario(), resultado.get(0).idVoluntario());
    }

    @Test
    void obtenerCalendario_voluntarioInactivo_noApareceEnElCalendarioGeneral() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        Voluntario inactivo = entityManager.persistFlushFind(Voluntario.builder()
                .nombre("IT")
                .apellido("Inactivo")
                .documento("IT-DOC-" + sufijo)
                .email("it-" + sufijo + "@example.test")
                .institucion("UCB")
                .carreraProfesion("Ingeniería de Sistemas")
                .fechaIngreso(LocalDate.of(2026, 1, 15))
                .tipoVinculacion(Voluntario.VINCULACION_VOLUNTARIO)
                .estado(Voluntario.ESTADO_INACTIVO)
                .copiaCarnetEntregada(false)
                .actaCompromisoFirmada(false)
                .build());
        disponibilidadRepository.save(Disponibilidad.builder().voluntario(inactivo)
                .diaSemana(DiaSemana.MARTES).horaInicio(LocalTime.of(9, 0)).horaFin(LocalTime.of(10, 0)).build());
        entityManager.flush();
        entityManager.clear();

        var resultado = disponibilidadService.obtenerCalendario(
                LocalDate.of(2026, 11, 23), LocalDate.of(2026, 11, 29), inactivo.getIdVoluntario(), null);

        assertTrue(resultado.isEmpty());
    }
}