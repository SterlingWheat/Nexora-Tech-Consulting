package com.example.backend.service;

import com.example.backend.exception.BusinessValidationException;
import com.example.backend.exception.ConflictException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.model.DiaSemana;
import com.example.backend.model.Habilidad;
import com.example.backend.model.HorarioVoluntario;
import com.example.backend.model.RolEntity;
import com.example.backend.model.Usuario;
import com.example.backend.model.Voluntario;
import com.example.backend.notification.AccountEmailNotificationEvent;
import com.example.backend.repository.HabilidadRepository;
import com.example.backend.repository.HorarioVoluntarioRepository;
import com.example.backend.repository.RolRepository;
import com.example.backend.repository.UsuarioRepository;
import com.example.backend.repository.VoluntarioRepository;
import com.example.backend.service.impl.VoluntarioServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VoluntarioServiceImplTest {

    @Mock
    private VoluntarioRepository repository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private RolRepository rolRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @Mock
    private HabilidadRepository habilidadRepository;
    @Mock
    private HorarioVoluntarioRepository horarioVoluntarioRepository;

    private VoluntarioServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new VoluntarioServiceImpl(
                repository,
                usuarioRepository,
                rolRepository,
                passwordEncoder,
                eventPublisher,
                habilidadRepository,
                horarioVoluntarioRepository);
    }

    private Voluntario nuevo() {
        Voluntario v = new Voluntario();
        v.setNombre("  Ana ");
        v.setApellido("Quispe");
        v.setDocumento(" 1234567 ");
        v.setEmail(" ANA@Correo.com ");
        v.setTelefono("   ");
        v.setInstitucion("  UCB ");
        v.setCarreraProfesion("  Ingeniería de Sistemas ");
        v.setFechaIngreso(LocalDate.of(2026, 3, 1));
        v.setFechaConclusion(LocalDate.of(2026, 12, 31));
        v.setTipoVinculacion("pasante");
        return v;
    }

    @Test
    void registrar_conDatosValidosYHabilidades_quedaActivoSinFechaConclusionYConDocumentacionFalsa() {
        when(repository.save(any(Voluntario.class))).thenAnswer(i -> i.getArgument(0));
        Habilidad habilidad = Habilidad.builder().id(1L).nombre("Primeros Auxilios").build();
        when(habilidadRepository.findAllById(List.of(1L))).thenReturn(List.of(habilidad));

        Voluntario guardado = service.registrarVoluntario(nuevo(), false, null, List.of(1L));

        assertEquals(Voluntario.ESTADO_ACTIVO, guardado.getEstado());
        assertTrue(guardado.getActivo());
        assertEquals("Ana", guardado.getNombre());
        assertEquals("1234567", guardado.getDocumento());
        assertEquals("ana@correo.com", guardado.getEmail());
        assertNull(guardado.getTelefono());
        assertEquals("UCB", guardado.getInstitucion());
        assertEquals("Ingeniería de Sistemas", guardado.getCarreraProfesion());
        assertEquals(LocalDate.of(2026, 3, 1), guardado.getFechaIngreso());
        assertNull(guardado.getFechaConclusion());
        assertEquals(Voluntario.VINCULACION_PASANTE, guardado.getTipoVinculacion());
        assertFalse(guardado.getCopiaCarnetEntregada());
        assertFalse(guardado.getActaCompromisoFirmada());
        assertEquals(1, guardado.getHabilidades().size());
        assertTrue(guardado.getHabilidades().contains(habilidad));
    }

    @Test
    void registrar_documentoDuplicado_lanzaConflictoYNoGuarda() {
        when(repository.existsByDocumentoIgnoreCase("1234567")).thenReturn(true);

        ConflictException ex = assertThrows(ConflictException.class,
                () -> service.registrarVoluntario(nuevo(), false, null, null));

        assertTrue(ex.getMessage().contains("documento"));
        verify(repository, never()).save(any());
    }

    @Test
    void registrar_correoDuplicado_lanzaConflictoYNoGuarda() {
        when(repository.existsByDocumentoIgnoreCase(any())).thenReturn(false);
        when(repository.existsByEmailIgnoreCase("ana@correo.com")).thenReturn(true);

        ConflictException ex = assertThrows(ConflictException.class,
                () -> service.registrarVoluntario(nuevo(), false, null, null));

        assertTrue(ex.getMessage().contains("correo"));
        verify(repository, never()).save(any());
    }

    @Test
    void actualizarPerfil_soloActualizaElTelefonoSinTocarNombreApellidoNiCorreo() {
        Usuario usuario = Usuario.builder()
                .idUsuario(15)
                .nombre("Nombre anterior")
                .email("ana@correo.com")
                .rol(new RolEntity(4, "VOLUNTARIO"))
                .build();
        Voluntario voluntario = Voluntario.builder()
                .idVoluntario(7)
                .usuario(usuario)
                .nombre("Ana")
                .apellido("Quispe")
                .documento("DOC-123")
                .email("ana@correo.com")
                .estado(Voluntario.ESTADO_ACTIVO)
                .build();

        when(repository.findByUsuarioIdUsuario(15)).thenReturn(Optional.of(voluntario));
        when(repository.save(any(Voluntario.class))).thenAnswer(i -> i.getArgument(0));

        Voluntario actualizado = service.actualizarPerfil(15, "  12345678  ");

        assertEquals("Ana", actualizado.getNombre());
        assertEquals("Quispe", actualizado.getApellido());
        assertEquals("DOC-123", actualizado.getDocumento());
        assertEquals("ana@correo.com", actualizado.getEmail());
        assertEquals("12345678", actualizado.getTelefono());
        assertEquals("Nombre anterior", usuario.getNombre());
        assertEquals("ana@correo.com", usuario.getEmail());
        verify(usuarioRepository, never()).save(any());
        verify(repository).save(voluntario);
    }

    @Test
    void actualizarPerfil_telefonoVacio_loGuardaComoNulo() {
        Usuario usuario = Usuario.builder().idUsuario(15).rol(new RolEntity(4, "VOLUNTARIO")).build();
        Voluntario voluntario = Voluntario.builder().idVoluntario(7).usuario(usuario)
                .nombre("Ana").apellido("Quispe").documento("DOC-123").email("ana@correo.com")
                .telefono("00000000").estado(Voluntario.ESTADO_ACTIVO).build();

        when(repository.findByUsuarioIdUsuario(15)).thenReturn(Optional.of(voluntario));
        when(repository.save(any(Voluntario.class))).thenAnswer(i -> i.getArgument(0));

        Voluntario actualizado = service.actualizarPerfil(15, "   ");

        assertNull(actualizado.getTelefono());
    }

    @Test
    void actualizar_conDatosValidosYDocumentacion_guardaCambios() {
        Voluntario existente = Voluntario.builder()
                .idVoluntario(1)
                .nombre("Viejo")
                .apellido("Apellido")
                .documento("111")
                .email("viejo@correo.com")
                .estado(Voluntario.ESTADO_ACTIVO)
                .fechaIngreso(LocalDate.of(2026, 1, 10))
                .copiaCarnetEntregada(false)
                .actaCompromisoFirmada(false)
                .build();

        Voluntario detalles = nuevo();
        detalles.setCopiaCarnetEntregada(true);
        detalles.setActaCompromisoFirmada(true);

        when(repository.findById(1)).thenReturn(Optional.of(existente));
        when(horarioVoluntarioRepository.findAllByVoluntarioId(1)).thenReturn(List.of());
        when(repository.save(any(Voluntario.class))).thenAnswer(i -> i.getArgument(0));

        Voluntario resultado = service.actualizarVoluntario(1, detalles, null);

        assertEquals("Ana", resultado.getNombre());
        assertEquals("ana@correo.com", resultado.getEmail());
        assertEquals("UCB", resultado.getInstitucion());
        assertEquals("Ingeniería de Sistemas", resultado.getCarreraProfesion());
        assertEquals(LocalDate.of(2026, 3, 1), resultado.getFechaIngreso());
        assertEquals(Voluntario.VINCULACION_PASANTE, resultado.getTipoVinculacion());
        assertTrue(resultado.getCopiaCarnetEntregada());
        assertTrue(resultado.getActaCompromisoFirmada());
        assertEquals(1, resultado.getIdVoluntario());
        assertEquals(Voluntario.ESTADO_ACTIVO, resultado.getEstado());
    }

    @Test
    void actualizar_inexistente_lanzaNoEncontrado() {
        when(repository.findById(99)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.actualizarVoluntario(99, nuevo(), null));
        verify(repository, never()).save(any());
    }

    @Test
    void actualizar_conDocumentoDeOtroVoluntario_lanzaConflicto() {
        Voluntario existente = Voluntario.builder().idVoluntario(1).nombre("X").apellido("Y")
                .documento("111").email("x@correo.com").estado(Voluntario.ESTADO_ACTIVO).build();

        when(repository.findById(1)).thenReturn(Optional.of(existente));
        when(repository.existsByDocumentoIgnoreCaseAndIdVoluntarioNot("1234567", 1)).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.actualizarVoluntario(1, nuevo(), null));
        verify(repository, never()).save(any());
    }

    @Test
    void actualizar_conCorreoDeOtroVoluntario_lanzaConflicto() {
        Voluntario existente = Voluntario.builder().idVoluntario(1).nombre("X").apellido("Y")
                .documento("111").email("x@correo.com").estado(Voluntario.ESTADO_ACTIVO).build();

        when(repository.findById(1)).thenReturn(Optional.of(existente));
        when(repository.existsByEmailIgnoreCaseAndIdVoluntarioNot("ana@correo.com", 1)).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.actualizarVoluntario(1, nuevo(), null));
        verify(repository, never()).save(any());
    }

    @Test
    void cambiarEstado_aInactivo_conservaElRegistroYSoloActualizaElEstado() {
        Voluntario voluntario = Voluntario.builder().idVoluntario(1).nombre("Ana").apellido("Quispe")
                .documento("111").email("ana@correo.com").estado(Voluntario.ESTADO_ACTIVO).build();

        when(repository.findById(1)).thenReturn(Optional.of(voluntario));
        when(repository.save(any(Voluntario.class))).thenAnswer(i -> i.getArgument(0));

        Voluntario resultado = service.cambiarEstado(1, Voluntario.ESTADO_INACTIVO, null);

        assertEquals(Voluntario.ESTADO_INACTIVO, resultado.getEstado());
        assertFalse(resultado.getActivo());
        assertNull(resultado.getFechaConclusion());
        assertEquals(1, resultado.getIdVoluntario());
        assertEquals("Ana", resultado.getNombre());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void cambiarEstado_aFinalizadoConFechaSalidaValida_guardaFechaConclusionYCierraHorariosVigentes() {
        LocalDate fechaIngreso = LocalDate.of(2026, 2, 1);
        LocalDate fechaSalida = LocalDate.of(2026, 11, 30);
        Voluntario voluntario = Voluntario.builder().idVoluntario(1).nombre("Ana").apellido("Quispe")
                .documento("111").email("ana@correo.com")
                .fechaIngreso(fechaIngreso)
                .estado(Voluntario.ESTADO_ACTIVO).build();
        HorarioVoluntario horario = HorarioVoluntario.builder()
                .idHorario(10)
                .voluntario(voluntario)
                .diaSemana(DiaSemana.SABADO)
                .horaInicio(LocalTime.of(9, 30))
                .horaFin(LocalTime.of(12, 0))
                .activo(true)
                .fechaInicioVigencia(fechaIngreso)
                .build();

        when(repository.findById(1)).thenReturn(Optional.of(voluntario));
        when(horarioVoluntarioRepository.findAllByVoluntarioId(1)).thenReturn(List.of(horario));
        when(repository.save(any(Voluntario.class))).thenAnswer(i -> i.getArgument(0));

        Voluntario resultado = service.cambiarEstado(1, Voluntario.ESTADO_FINALIZADO, fechaSalida);

        assertEquals(Voluntario.ESTADO_FINALIZADO, resultado.getEstado());
        assertFalse(resultado.getActivo());
        assertEquals(fechaSalida, resultado.getFechaConclusion());
        assertFalse(horario.getActivo());
        assertEquals(fechaIngreso, horario.getFechaInicioVigencia());
        assertEquals(fechaSalida, horario.getFechaFinVigencia());
        verify(horarioVoluntarioRepository).save(horario);
    }

    @Test
    void cambiarEstado_aFinalizadoSinFechaSalida_lanzaValidacion() {
        Voluntario voluntario = Voluntario.builder().idVoluntario(1).nombre("Ana").apellido("Quispe")
                .documento("111").email("ana@correo.com")
                .fechaIngreso(LocalDate.of(2026, 2, 1))
                .estado(Voluntario.ESTADO_ACTIVO).build();

        when(repository.findById(1)).thenReturn(Optional.of(voluntario));

        assertThrows(BusinessValidationException.class,
                () -> service.cambiarEstado(1, Voluntario.ESTADO_FINALIZADO, null));
        verify(repository, never()).save(any());
    }

    @Test
    void cambiarEstado_aFinalizadoConFechaAnteriorAIngreso_lanzaValidacion() {
        Voluntario voluntario = Voluntario.builder().idVoluntario(1).nombre("Ana").apellido("Quispe")
                .documento("111").email("ana@correo.com")
                .fechaIngreso(LocalDate.of(2026, 5, 10))
                .estado(Voluntario.ESTADO_ACTIVO).build();

        when(repository.findById(1)).thenReturn(Optional.of(voluntario));

        assertThrows(BusinessValidationException.class,
                () -> service.cambiarEstado(1, Voluntario.ESTADO_FINALIZADO, LocalDate.of(2026, 5, 1)));
        verify(repository, never()).save(any());
    }

    @Test
    void cambiarEstado_reactivacionDesdeFinalizado_vuelveAActivoYLimpiaFechaConclusion() {
        Usuario usuario = Usuario.builder().idUsuario(9).nombre("Ana Quispe").email("ana@correo.com")
                .estado("INACTIVO").build();
        Voluntario voluntario = Voluntario.builder().idVoluntario(1).nombre("Ana").apellido("Quispe")
                .documento("111").email("ana@correo.com")
                .fechaIngreso(LocalDate.of(2026, 1, 15))
                .fechaConclusion(LocalDate.of(2026, 6, 30))
                .estado(Voluntario.ESTADO_FINALIZADO)
                .usuario(usuario).build();

        when(repository.findById(1)).thenReturn(Optional.of(voluntario));
        when(horarioVoluntarioRepository.findAllByVoluntarioId(1)).thenReturn(List.of());
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
        when(repository.save(any(Voluntario.class))).thenAnswer(i -> i.getArgument(0));

        Voluntario resultado = service.cambiarEstado(1, Voluntario.ESTADO_ACTIVO, null);

        assertEquals(1, resultado.getIdVoluntario());
        assertEquals(Voluntario.ESTADO_ACTIVO, resultado.getEstado());
        assertTrue(resultado.getActivo());
        assertNull(resultado.getFechaConclusion());
        assertTrue(usuario.getActivo());
        verify(usuarioRepository).save(usuario);
        verify(eventPublisher).publishEvent(any(AccountEmailNotificationEvent.class));
    }

    @Test
    void cambiarEstado_conUsuarioAsociado_sincronizaElAccesoYPublicaNotificacion() {
        Usuario usuario = Usuario.builder().idUsuario(9).nombre("Ana Quispe").email("ana@correo.com")
                .estado("ACTIVO").build();
        Voluntario voluntario = Voluntario.builder().idVoluntario(1).nombre("Ana").apellido("Quispe")
                .documento("111").email("ana@correo.com").estado(Voluntario.ESTADO_ACTIVO).usuario(usuario).build();

        when(repository.findById(1)).thenReturn(Optional.of(voluntario));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
        when(repository.save(any(Voluntario.class))).thenAnswer(i -> i.getArgument(0));

        Voluntario resultado = service.cambiarEstado(1, Voluntario.ESTADO_INACTIVO, null);

        assertEquals(Voluntario.ESTADO_INACTIVO, resultado.getEstado());
        assertFalse(resultado.getActivo());
        assertFalse(usuario.getActivo());
        verify(usuarioRepository).save(usuario);
        verify(eventPublisher).publishEvent(any(AccountEmailNotificationEvent.class));
    }

    @Test
    void cambiarEstado_inexistente_lanzaNoEncontrado() {
        when(repository.findById(99)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.cambiarEstado(99, Voluntario.ESTADO_INACTIVO, null));
        verify(repository, never()).save(any());
    }

    @Test
    void buscarVoluntarios_conTextoConEspacios_armaElPatronLikeEnMinusculas() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Voluntario> pagina = new PageImpl<>(List.of(nuevo()), pageable, 1);
        when(repository.buscarVoluntarios(eq("%ana%"), isNull(), isNull(), isNull(), eq(pageable))).thenReturn(pagina);

        Page<Voluntario> resultado = service.buscarVoluntarios("  Ana  ", null, null, null, pageable);

        assertEquals(1, resultado.getTotalElements());
        verify(repository).buscarVoluntarios("%ana%", null, null, null, pageable);
    }

    @Test
    void buscarVoluntarios_conTextoEnBlanco_envianNullAlRepositorio() {
        Pageable pageable = PageRequest.of(0, 10);
        when(repository.buscarVoluntarios(isNull(), isNull(), isNull(), isNull(), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        service.buscarVoluntarios("   ", null, null, null, pageable);

        verify(repository).buscarVoluntarios(null, null, null, null, pageable);
    }

    @Test
    void buscarVoluntarios_conFiltrosDeEstadoYDisponibilidadYCatologo_losPropagaAlRepositorio() {
        Pageable pageable = PageRequest.of(0, 10);
        when(repository.buscarVoluntarios(isNull(), eq("ACTIVO"), eq(DiaSemana.LUNES), eq(1L), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        service.buscarVoluntarios(null, "activo", DiaSemana.LUNES, 1L, pageable);

        verify(repository).buscarVoluntarios(null, "ACTIVO", DiaSemana.LUNES, 1L, pageable);
    }

    @Test
    void buscarVoluntarios_devuelveLaPaginaTalComoLaEntregaElRepositorio() {
        Pageable pageable = PageRequest.of(2, 10);
        Page<Voluntario> pagina = new PageImpl<>(List.of(nuevo(), nuevo()), pageable, 37);
        when(repository.buscarVoluntarios(any(), any(), any(), any(), eq(pageable))).thenReturn(pagina);

        Page<Voluntario> resultado = service.buscarVoluntarios(null, null, null, null, pageable);

        assertEquals(37, resultado.getTotalElements());
        assertEquals(4, resultado.getTotalPages());
        assertEquals(2, resultado.getNumber());
    }
}