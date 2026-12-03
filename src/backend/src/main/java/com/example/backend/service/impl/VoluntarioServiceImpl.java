package com.example.backend.service.impl;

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
import com.example.backend.service.VoluntarioService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@Service
public class VoluntarioServiceImpl implements VoluntarioService {

    private static final Set<String> ESTADOS_VALIDOS = Set.of(
            Voluntario.ESTADO_ACTIVO,
            Voluntario.ESTADO_INACTIVO,
            Voluntario.ESTADO_FINALIZADO
    );

    private static final Set<String> TIPOS_VINCULACION_VALIDOS = Set.of(
            Voluntario.VINCULACION_VOLUNTARIO,
            Voluntario.VINCULACION_PASANTE
    );

    private final VoluntarioRepository voluntarioRepository;
    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher eventPublisher;
    private final HabilidadRepository habilidadRepository;
    private final HorarioVoluntarioRepository horarioVoluntarioRepository;

    public VoluntarioServiceImpl(VoluntarioRepository voluntarioRepository,
                                 UsuarioRepository usuarioRepository,
                                 RolRepository rolRepository,
                                 PasswordEncoder passwordEncoder,
                                 ApplicationEventPublisher eventPublisher,
                                 HabilidadRepository habilidadRepository,
                                 HorarioVoluntarioRepository horarioVoluntarioRepository) {
        this.voluntarioRepository = voluntarioRepository;
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
        this.eventPublisher = eventPublisher;
        this.habilidadRepository = habilidadRepository;
        this.horarioVoluntarioRepository = horarioVoluntarioRepository;
    }

    @Override
    @Transactional
    public Voluntario registrarVoluntario(Voluntario voluntario, Boolean crearCuenta, String password, List<Long> habilidadesIds) {
        normalizarYValidarDatos(voluntario);

        if (voluntarioRepository.existsByDocumentoIgnoreCase(voluntario.getDocumento())) {
            throw new ConflictException("Ya existe un voluntario registrado con el documento " + voluntario.getDocumento());
        }
        if (voluntarioRepository.existsByEmailIgnoreCase(voluntario.getEmail())) {
            throw new ConflictException("Ya existe un voluntario registrado con el correo " + voluntario.getEmail());
        }

        voluntario.setEstado(Voluntario.ESTADO_ACTIVO);
        voluntario.setFechaConclusion(null);
        if (voluntario.getFechaIngreso() == null) {
            voluntario.setFechaIngreso(LocalDate.now());
        }
        if (voluntario.getCopiaCarnetEntregada() == null) {
            voluntario.setCopiaCarnetEntregada(false);
        }
        if (voluntario.getActaCompromisoFirmada() == null) {
            voluntario.setActaCompromisoFirmada(false);
        }

        if (Boolean.TRUE.equals(crearCuenta)) {
            crearCuentaAcceso(voluntario, password);
        }

        if (habilidadesIds != null && !habilidadesIds.isEmpty()) {
            List<Habilidad> habilidades = habilidadRepository.findAllById(habilidadesIds);
            voluntario.setHabilidades(new HashSet<>(habilidades));
        } else {
            voluntario.setHabilidades(new HashSet<>());
        }

        Voluntario guardado = voluntarioRepository.save(voluntario);

        if (Boolean.TRUE.equals(crearCuenta)) {
            publicarBienvenida(guardado.getUsuario());
        }

        return guardado;
    }

    @Override
    @Transactional
    public Voluntario actualizarVoluntario(Integer idVoluntario, Voluntario detalles, List<Long> habilidadesIds) {
        Voluntario existente = obtenerVoluntarioPorId(idVoluntario);
        normalizarYValidarDatos(detalles);

        if (voluntarioRepository.existsByDocumentoIgnoreCaseAndIdVoluntarioNot(detalles.getDocumento(), idVoluntario)) {
            throw new ConflictException("Ya existe un voluntario registrado con el documento " + detalles.getDocumento());
        }
        if (voluntarioRepository.existsByEmailIgnoreCaseAndIdVoluntarioNot(detalles.getEmail(), idVoluntario)) {
            throw new ConflictException("Ya existe un voluntario registrado con el correo " + detalles.getEmail());
        }

        LocalDate fechaIngresoAnterior = existente.getFechaIngreso();
        LocalDate fechaIngresoEfectiva = detalles.getFechaIngreso() != null
                ? detalles.getFechaIngreso()
                : fechaIngresoAnterior;

        if (fechaIngresoEfectiva != null
                && existente.getFechaConclusion() != null
                && existente.getFechaConclusion().isBefore(fechaIngresoEfectiva)) {
            throw new BusinessValidationException(
                    "La fecha de ingreso no puede ser posterior a la fecha de conclusión registrada.");
        }

        existente.setNombre(detalles.getNombre());
        existente.setApellido(detalles.getApellido());
        existente.setDocumento(detalles.getDocumento());
        existente.setEmail(detalles.getEmail());
        existente.setTelefono(detalles.getTelefono());
        existente.setInstitucion(detalles.getInstitucion());
        existente.setCarreraProfesion(detalles.getCarreraProfesion());
        if (fechaIngresoEfectiva != null) {
            existente.setFechaIngreso(fechaIngresoEfectiva);
        }
        existente.setTipoVinculacion(detalles.getTipoVinculacion());

        if (detalles.getCopiaCarnetEntregada() != null) {
            existente.setCopiaCarnetEntregada(detalles.getCopiaCarnetEntregada());
        }
        if (detalles.getActaCompromisoFirmada() != null) {
            existente.setActaCompromisoFirmada(detalles.getActaCompromisoFirmada());
        }

        if (habilidadesIds != null) {
            List<Habilidad> habilidades = habilidadRepository.findAllById(habilidadesIds);
            existente.setHabilidades(new HashSet<>(habilidades));
        } else {
            existente.getHabilidades().clear();
        }

        Voluntario guardado = voluntarioRepository.save(existente);

        if (horarioVoluntarioRepository != null
                && fechaIngresoEfectiva != null
                && !Objects.equals(fechaIngresoAnterior, fechaIngresoEfectiva)) {
            List<HorarioVoluntario> horarios = horarioVoluntarioRepository.findAllByVoluntarioId(idVoluntario);
            for (HorarioVoluntario h : horarios) {
                if (Boolean.TRUE.equals(h.getActivo())
                        && h.getFechaFinVigencia() == null
                        && (h.getFechaInicioVigencia() == null || Objects.equals(h.getFechaInicioVigencia(), fechaIngresoAnterior))) {
                    h.setFechaInicioVigencia(fechaIngresoEfectiva);
                    horarioVoluntarioRepository.save(h);
                }
            }
        }

        return guardado;
    }

    @Override
    @Transactional
    public Voluntario actualizarPerfil(Integer idUsuario, String telefono) {
        Voluntario existente = voluntarioRepository.findByUsuarioIdUsuario(idUsuario)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No se encontró el perfil de voluntario para el usuario autenticado."));

        Usuario usuario = existente.getUsuario();
        if (usuario == null || !Objects.equals(usuario.getIdUsuario(), idUsuario)) {
            throw new ResourceNotFoundException(
                    "No se encontró la cuenta de acceso del voluntario autenticado.");
        }

        String telefonoNormalizado = (telefono == null || telefono.isBlank()) ? null : telefono.trim();
        existente.setTelefono(telefonoNormalizado);
        return voluntarioRepository.save(existente);
    }

    @Override
    @Transactional
    public Voluntario habilitarAcceso(Integer idVoluntario, String password) {
        Voluntario voluntario = obtenerVoluntarioPorId(idVoluntario);

        if (voluntario.getUsuario() != null) {
            throw new ConflictException("Este voluntario ya tiene una cuenta de acceso al sistema.");
        }

        crearCuentaAcceso(voluntario, password);
        Voluntario actualizado = voluntarioRepository.save(voluntario);
        publicarBienvenida(actualizado.getUsuario());

        return actualizado;
    }

    @Override
    @Transactional
    public Voluntario cambiarEstado(Integer idVoluntario, String nuevoEstado, LocalDate fechaConclusion) {
        if (nuevoEstado == null || nuevoEstado.isBlank()) {
            throw new BusinessValidationException("El nuevo estado es obligatorio.");
        }

        String estadoNormalizado = nuevoEstado.trim().toUpperCase(Locale.ROOT);
        if (!ESTADOS_VALIDOS.contains(estadoNormalizado)) {
            throw new BusinessValidationException(
                    "Estado no válido: " + nuevoEstado + ". Debe ser ACTIVO, INACTIVO o FINALIZADO.");
        }

        Voluntario voluntario = obtenerVoluntarioPorId(idVoluntario);
        String estadoAnterior = voluntario.getEstado() != null
                ? voluntario.getEstado().trim().toUpperCase(Locale.ROOT)
                : Voluntario.ESTADO_ACTIVO;

        if (Voluntario.ESTADO_FINALIZADO.equals(estadoNormalizado)) {
            if (fechaConclusion == null) {
                throw new BusinessValidationException(
                        "Debes ingresar la fecha de salida/conclusión para finalizar el voluntariado.");
            }
            if (voluntario.getFechaIngreso() != null && fechaConclusion.isBefore(voluntario.getFechaIngreso())) {
                throw new BusinessValidationException(
                        "La fecha de salida/conclusión no puede ser anterior a la fecha de ingreso.");
            }
            voluntario.setFechaConclusion(fechaConclusion);
            if (horarioVoluntarioRepository != null) {
                List<HorarioVoluntario> horarios = horarioVoluntarioRepository.findAllByVoluntarioId(idVoluntario);
                for (HorarioVoluntario h : horarios) {
                    if (h.getFechaFinVigencia() == null) {
                        if (h.getFechaInicioVigencia() == null) {
                            LocalDate inicioBase = voluntario.getFechaIngreso() != null
                                    ? voluntario.getFechaIngreso()
                                    : (h.getFechaCreacion() != null ? h.getFechaCreacion().toLocalDate() : fechaConclusion);
                            h.setFechaInicioVigencia(inicioBase.isAfter(fechaConclusion) ? fechaConclusion : inicioBase);
                        }
                        h.setFechaFinVigencia(fechaConclusion);
                        h.setActivo(false);
                        horarioVoluntarioRepository.save(h);
                    }
                }
            }
        } else {
            voluntario.setFechaConclusion(null);
            if (Voluntario.ESTADO_ACTIVO.equals(estadoNormalizado)
                    && Voluntario.ESTADO_FINALIZADO.equals(estadoAnterior)
                    && horarioVoluntarioRepository != null) {
                LocalDate fechaReactivacion = LocalDate.now();
                List<HorarioVoluntario> horarios = horarioVoluntarioRepository.findAllByVoluntarioId(idVoluntario);
                for (HorarioVoluntario h : horarios) {
                    if (Boolean.TRUE.equals(h.getActivo()) && h.getFechaFinVigencia() == null) {
                        h.setFechaInicioVigencia(fechaReactivacion);
                        horarioVoluntarioRepository.save(h);
                    }
                }
            }
        }

        voluntario.setEstado(estadoNormalizado);

        boolean accesoHabilitado = Voluntario.ESTADO_ACTIVO.equals(estadoNormalizado);
        if (voluntario.getUsuario() != null) {
            Usuario usuario = voluntario.getUsuario();
            boolean cambioAcceso = !Objects.equals(usuario.getActivo(), accesoHabilitado);
            usuario.setActivo(accesoHabilitado);
            usuarioRepository.save(usuario);

            if (cambioAcceso || !Objects.equals(estadoAnterior, estadoNormalizado)) {
                String detalleNotificacion = switch (estadoNormalizado) {
                    case Voluntario.ESTADO_ACTIVO ->
                            "Tu estado como voluntario fue establecido como ACTIVO y tu acceso al sistema está habilitado.";
                    case Voluntario.ESTADO_INACTIVO ->
                            "Tu estado como voluntario cambió a INACTIVO y tu acceso al sistema fue deshabilitado.";
                    case Voluntario.ESTADO_FINALIZADO ->
                            "Tu periodo de voluntariado fue marcado como FINALIZADO y tu acceso al sistema fue deshabilitado.";
                    default -> "El estado de tu cuenta fue actualizado.";
                };
                eventPublisher.publishEvent(new AccountEmailNotificationEvent(
                        AccountEmailNotificationEvent.Kind.ACCOUNT_CHANGE,
                        usuario.getEmail(),
                        usuario.getNombre(),
                        detalleNotificacion));
            }
        }

        return voluntarioRepository.save(voluntario);
    }

    private void publicarBienvenida(Usuario usuario) {
        eventPublisher.publishEvent(new AccountEmailNotificationEvent(
                AccountEmailNotificationEvent.Kind.WELCOME,
                usuario.getEmail(),
                usuario.getNombre(),
                "Tu cuenta de acceso ha sido creada."));
    }

    private void crearCuentaAcceso(Voluntario voluntario, String password) {
        if (password == null || password.trim().length() < 8) {
            throw new BusinessValidationException("La contraseña es obligatoria y debe tener al menos 8 caracteres.");
        }
        if (usuarioRepository.existsByEmailIgnoreCase(voluntario.getEmail())) {
            throw new ConflictException("El correo del voluntario ya está siendo usado por otro usuario del sistema.");
        }

        RolEntity rol = rolRepository.findByNombre("VOLUNTARIO")
                .orElseThrow(() -> new BusinessValidationException("El rol VOLUNTARIO no está configurado en la base de datos."));

        Usuario nuevoUsuario = Usuario.builder()
                .nombre(voluntario.getNombre() + " " + voluntario.getApellido())
                .email(voluntario.getEmail())
                .password(passwordEncoder.encode(password))
                .rol(rol)
                .estado("ACTIVO")
                .build();

        nuevoUsuario = usuarioRepository.save(nuevoUsuario);
        voluntario.setUsuario(nuevoUsuario);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Voluntario> listarVoluntarios() {
        return voluntarioRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Voluntario obtenerVoluntarioPorId(Integer idVoluntario) {
        return voluntarioRepository.findById(idVoluntario)
                .orElseThrow(() -> new ResourceNotFoundException("Voluntario no encontrado con ID: " + idVoluntario));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Voluntario> buscarVoluntarios(String texto, String estado, DiaSemana diaSemana, Long habilidadId, Pageable pageable) {
        String textoNormalizado = (texto == null || texto.isBlank()) ? null : texto.trim();
        String patron = textoNormalizado == null ? null : "%" + textoNormalizado.toLowerCase(Locale.ROOT) + "%";
        String estadoNormalizado = (estado == null || estado.isBlank() || "TODOS".equalsIgnoreCase(estado.trim()))
                ? null
                : estado.trim().toUpperCase(Locale.ROOT);
        return voluntarioRepository.buscarVoluntarios(patron, estadoNormalizado, diaSemana, habilidadId, pageable);
    }

    private void normalizarYValidarDatos(Voluntario v) {
        if (v.getNombre() != null) {
            v.setNombre(v.getNombre().trim());
        }
        if (v.getApellido() != null) {
            v.setApellido(v.getApellido().trim());
        }
        if (v.getDocumento() != null) {
            v.setDocumento(v.getDocumento().trim());
        }
        if (v.getEmail() != null) {
            v.setEmail(v.getEmail().trim().toLowerCase(Locale.ROOT));
        }
        if (v.getTelefono() != null) {
            String tel = v.getTelefono().trim();
            v.setTelefono(tel.isEmpty() ? null : tel);
        }
        if (v.getInstitucion() != null) {
            String inst = v.getInstitucion().trim();
            v.setInstitucion(inst.isEmpty() ? null : inst);
        }
        if (v.getCarreraProfesion() != null) {
            String carrera = v.getCarreraProfesion().trim();
            v.setCarreraProfesion(carrera.isEmpty() ? null : carrera);
        }

        if (v.getTipoVinculacion() == null || v.getTipoVinculacion().isBlank()) {
            v.setTipoVinculacion(Voluntario.VINCULACION_VOLUNTARIO);
        } else {
            String tipoNormalizado = v.getTipoVinculacion().trim().toUpperCase(Locale.ROOT);
            if (!TIPOS_VINCULACION_VALIDOS.contains(tipoNormalizado)) {
                throw new BusinessValidationException(
                        "Tipo de vinculación institucional no válido: " + v.getTipoVinculacion()
                                + ". Debe ser VOLUNTARIO o PASANTE.");
            }
            v.setTipoVinculacion(tipoNormalizado);
        }
    }
}