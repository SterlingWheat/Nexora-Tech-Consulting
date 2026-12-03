package com.example.backend.service.impl;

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
import com.example.backend.service.AsistenciaVoluntarioService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class AsistenciaVoluntarioServiceImpl implements AsistenciaVoluntarioService {

    private static final Set<String> ESTADOS_ASISTENCIA_VALIDOS = Set.of(
            AsistenciaVoluntario.ESTADO_PRESENTE,
            AsistenciaVoluntario.ESTADO_FALTA,
            AsistenciaVoluntario.ESTADO_JUSTIFICADO
    );

    private final AsistenciaVoluntarioRepository asistenciaRepository;
    private final HorarioVoluntarioRepository horarioRepository;
    private final VoluntarioRepository voluntarioRepository;
    private final UsuarioRepository usuarioRepository;
    private final Clock clock;

    public AsistenciaVoluntarioServiceImpl(
            AsistenciaVoluntarioRepository asistenciaRepository,
            HorarioVoluntarioRepository horarioRepository,
            VoluntarioRepository voluntarioRepository,
            UsuarioRepository usuarioRepository,
            Clock clock) {
        this.asistenciaRepository = asistenciaRepository;
        this.horarioRepository = horarioRepository;
        this.voluntarioRepository = voluntarioRepository;
        this.usuarioRepository = usuarioRepository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public AsistenciaResponseDTO registrarAsistencia(AsistenciaRequestDTO request, String emailAdministrador) {
        validarRequest(request);
        String estadoNormalizado = normalizarEstado(request.getEstadoAsistencia());
        validarHorasReales(request.getHoraEntrada(), request.getHoraSalida());

        Voluntario voluntario = voluntarioRepository.findById(request.getIdVoluntario())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Voluntario no encontrado con ID: " + request.getIdVoluntario()));

        HorarioVoluntario horario = horarioRepository.findByIdWithVoluntario(request.getIdHorario())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Horario no encontrado con ID: " + request.getIdHorario()));

        validarCorrespondenciaConHorario(voluntario, horario, request.getFechaAsistencia(), true);

        if (asistenciaRepository.existsByVoluntarioIdVoluntarioAndHorarioIdHorarioAndFechaAsistencia(
                voluntario.getIdVoluntario(), horario.getIdHorario(), request.getFechaAsistencia())) {
            throw new ConflictException(
                    "Ya existe un registro de asistencia para este voluntario, horario y fecha.");
        }

        Usuario administrador = resolverUsuarioRegistro(emailAdministrador);

        AsistenciaVoluntario entidad = AsistenciaVoluntario.builder()
                .voluntario(voluntario)
                .horario(horario)
                .usuarioRegistro(administrador)
                .fechaAsistencia(request.getFechaAsistencia())
                .horaInicioProgramada(horario.getHoraInicio())
                .horaFinProgramada(horario.getHoraFin())
                .estadoAsistencia(estadoNormalizado)
                .horaEntrada(request.getHoraEntrada())
                .horaSalida(request.getHoraSalida())
                .observaciones(normalizarObservaciones(request.getObservaciones()))
                .finalizada(false)
                .build();

        return aDTO(asistenciaRepository.save(entidad));
    }

    @Override
    @Transactional
    public AsistenciaResponseDTO actualizarAsistencia(
            Integer idAsistencia,
            AsistenciaRequestDTO request,
            String emailAdministrador) {
        validarRequest(request);
        String estadoNormalizado = normalizarEstado(request.getEstadoAsistencia());
        validarHorasReales(request.getHoraEntrada(), request.getHoraSalida());

        AsistenciaVoluntario existente = asistenciaRepository.findById(idAsistencia)
                .orElseThrow(() -> new ResourceNotFoundException("Asistencia no encontrada con ID: " + idAsistencia));

        if (Boolean.TRUE.equals(existente.getFinalizada())) {
            throw new BusinessValidationException(
                    "La asistencia ya fue registrada y finalizada y no puede modificarse.");
        }

        Voluntario voluntario = voluntarioRepository.findById(request.getIdVoluntario())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Voluntario no encontrado con ID: " + request.getIdVoluntario()));

        HorarioVoluntario horario = horarioRepository.findByIdWithVoluntario(request.getIdHorario())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Horario no encontrado con ID: " + request.getIdHorario()));

        validarCorrespondenciaConHorario(voluntario, horario, request.getFechaAsistencia(), false);

        asistenciaRepository.findByVoluntarioIdVoluntarioAndHorarioIdHorarioAndFechaAsistencia(
                        voluntario.getIdVoluntario(), horario.getIdHorario(), request.getFechaAsistencia())
                .ifPresent(duplicada -> {
                    if (!duplicada.getIdAsistencia().equals(idAsistencia)) {
                        throw new ConflictException(
                                "Ya existe otro registro de asistencia para este voluntario, horario y fecha.");
                    }
                });

        Usuario administrador = resolverUsuarioRegistro(emailAdministrador);

        existente.setVoluntario(voluntario);
        existente.setHorario(horario);
        if (administrador != null) {
            existente.setUsuarioRegistro(administrador);
        }
        existente.setFechaAsistencia(request.getFechaAsistencia());
        existente.setHoraInicioProgramada(horario.getHoraInicio());
        existente.setHoraFinProgramada(horario.getHoraFin());
        existente.setEstadoAsistencia(estadoNormalizado);
        existente.setHoraEntrada(request.getHoraEntrada());
        existente.setHoraSalida(request.getHoraSalida());
        existente.setObservaciones(normalizarObservaciones(request.getObservaciones()));

        return aDTO(asistenciaRepository.save(existente));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AsistenciaResponseDTO> obtenerAsistenciaPorDia(LocalDate fecha) {
        if (fecha == null) {
            throw new BusinessValidationException("La fecha de asistencia es obligatoria.");
        }

        DiaSemana dia = DiaSemana.desdeNumero((short) fecha.getDayOfWeek().getValue());
        List<HorarioVoluntario> programados = horarioRepository.findProgramadosParaFecha(dia, fecha);
        List<AsistenciaVoluntario> existentesDia = asistenciaRepository.findByFechaAsistencia(fecha);

        Map<String, AsistenciaVoluntario> mapaExistentes = new HashMap<>();
        for (AsistenciaVoluntario a : existentesDia) {
            String key = a.getVoluntario().getIdVoluntario() + ":" + a.getHorario().getIdHorario();
            mapaExistentes.put(key, a);
        }

        List<AsistenciaResponseDTO> resultado = new ArrayList<>();
        for (HorarioVoluntario h : programados) {
            Voluntario v = h.getVoluntario();
            String key = v.getIdVoluntario() + ":" + h.getIdHorario();
            AsistenciaVoluntario guardada = mapaExistentes.get(key);

            if (guardada != null) {
                resultado.add(aDTO(guardada));
            } else {
                resultado.add(AsistenciaResponseDTO.builder()
                        .idAsistencia(null)
                        .idVoluntario(v.getIdVoluntario())
                        .nombreVoluntario(v.getNombre())
                        .apellidoVoluntario(v.getApellido())
                        .estadoVoluntario(v.getEstado())
                        .idHorario(h.getIdHorario())
                        .diaSemana(h.getDiaSemana())
                        .fechaAsistencia(fecha)
                        .horaInicioProgramada(h.getHoraInicio())
                        .horaFinProgramada(h.getHoraFin())
                        .estadoAsistencia(AsistenciaVoluntario.ESTADO_PRESENTE)
                        .horaEntrada(h.getHoraInicio())
                        .horaSalida(h.getHoraFin())
                        .observaciones(null)
                        .finalizada(false)
                        .build());
            }
        }

        return resultado;
    }

    @Override
    @Transactional
    public List<AsistenciaResponseDTO> guardarAsistenciaDiaria(
            AsistenciaDiariaRequestDTO request,
            String emailAdministrador) {
        if (request == null || request.getFecha() == null) {
            throw new BusinessValidationException("La fecha de asistencia es obligatoria.");
        }
        if (request.getFecha().isAfter(LocalDate.now(clock))) {
            throw new BusinessValidationException("No se puede registrar asistencia para una fecha futura.");
        }
        if (request.getRegistros() == null || request.getRegistros().isEmpty()) {
            throw new BusinessValidationException("Debe enviar al menos un registro de asistencia.");
        }

        boolean finalizar = Boolean.TRUE.equals(request.getFinalizar());
        Usuario administrador = resolverUsuarioRegistro(emailAdministrador);
        List<AsistenciaResponseDTO> guardadas = new ArrayList<>();

        for (RegistroAsistenciaDTO item : request.getRegistros()) {
            if (item == null || item.getIdVoluntario() == null || item.getIdHorario() == null) {
                throw new BusinessValidationException("Cada registro debe incluir voluntario y horario.");
            }
            String estadoNormalizado = normalizarEstado(item.getEstadoAsistencia());
            validarHorasReales(item.getHoraEntrada(), item.getHoraSalida());

            Voluntario voluntario = voluntarioRepository.findById(item.getIdVoluntario())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Voluntario no encontrado con ID: " + item.getIdVoluntario()));

            HorarioVoluntario horario = horarioRepository.findByIdWithVoluntario(item.getIdHorario())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Horario no encontrado con ID: " + item.getIdHorario()));

            AsistenciaVoluntario existente = asistenciaRepository
                    .findByVoluntarioIdVoluntarioAndHorarioIdHorarioAndFechaAsistencia(
                            voluntario.getIdVoluntario(), horario.getIdHorario(), request.getFecha())
                    .orElse(null);

            if (existente != null && Boolean.TRUE.equals(existente.getFinalizada())) {
                throw new BusinessValidationException(
                        "La asistencia ya fue registrada y finalizada y no puede modificarse.");
            }

            if (existente == null) {
                validarCorrespondenciaConHorario(voluntario, horario, request.getFecha(), true);
                existente = AsistenciaVoluntario.builder()
                        .voluntario(voluntario)
                        .horario(horario)
                        .fechaAsistencia(request.getFecha())
                        .horaInicioProgramada(horario.getHoraInicio())
                        .horaFinProgramada(horario.getHoraFin())
                        .build();
            } else {
                validarCorrespondenciaConHorario(voluntario, horario, request.getFecha(), false);
            }

            if (administrador != null) {
                existente.setUsuarioRegistro(administrador);
            }
            existente.setEstadoAsistencia(estadoNormalizado);
            existente.setHoraEntrada(item.getHoraEntrada());
            existente.setHoraSalida(item.getHoraSalida());
            existente.setObservaciones(normalizarObservaciones(item.getObservaciones()));
            existente.setFinalizada(finalizar);

            guardadas.add(aDTO(asistenciaRepository.save(existente)));
        }

        return guardadas;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AsistenciaResponseDTO> obtenerHistorialPorVoluntario(
            Integer idVoluntario,
            LocalDate desde,
            LocalDate hasta) {
        voluntarioRepository.findById(idVoluntario)
                .orElseThrow(() -> new ResourceNotFoundException("Voluntario no encontrado con ID: " + idVoluntario));

        validarRangoFechas(desde, hasta);

        return asistenciaRepository.findHistorialByVoluntario(idVoluntario, desde, hasta).stream()
                .map(this::aDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AsistenciaResponseDTO> consultarAsistenciasPorRango(
            LocalDate desde,
            LocalDate hasta,
            Integer idVoluntario) {
        if (desde == null || hasta == null) {
            throw new BusinessValidationException("Las fechas 'desde' y 'hasta' son obligatorias.");
        }
        validarRangoFechas(desde, hasta);
        if (idVoluntario != null) {
            voluntarioRepository.findById(idVoluntario)
                    .orElseThrow(() -> new ResourceNotFoundException("Voluntario no encontrado con ID: " + idVoluntario));
        }
        return asistenciaRepository.findByRangoFechas(desde, hasta, idVoluntario).stream()
                .map(this::aDTO)
                .toList();
    }

    private void validarRequest(AsistenciaRequestDTO request) {
        if (request == null) {
            throw new BusinessValidationException("Los datos de asistencia son obligatorios.");
        }
        if (request.getIdVoluntario() == null) {
            throw new BusinessValidationException("El voluntario es obligatorio.");
        }
        if (request.getIdHorario() == null) {
            throw new BusinessValidationException("El horario de referencia es obligatorio.");
        }
        if (request.getFechaAsistencia() == null) {
            throw new BusinessValidationException("La fecha de asistencia es obligatoria.");
        }
    }

    private String normalizarEstado(String estado) {
        if (estado == null || estado.isBlank()) {
            throw new BusinessValidationException("El estado de asistencia es obligatorio.");
        }
        String normalizado = estado.trim().toUpperCase(Locale.ROOT);
        if (!ESTADOS_ASISTENCIA_VALIDOS.contains(normalizado)) {
            throw new BusinessValidationException(
                    "Estado de asistencia no válido: " + estado
                            + ". Valores permitidos: PRESENTE, FALTA, JUSTIFICADO.");
        }
        return normalizado;
    }

    private void validarHorasReales(LocalTime horaEntrada, LocalTime horaSalida) {
        if (horaEntrada != null && horaSalida != null && !horaSalida.isAfter(horaEntrada)) {
            throw new BusinessValidationException(
                    "La hora de salida debe ser posterior a la hora de entrada.");
        }
    }

    private void validarCorrespondenciaConHorario(
            Voluntario voluntario,
            HorarioVoluntario horario,
            LocalDate fechaAsistencia,
            boolean exigirHorarioVigente) {
        if (!horario.getVoluntario().getIdVoluntario().equals(voluntario.getIdVoluntario())) {
            throw new BusinessValidationException(
                    "El horario seleccionado no pertenece al voluntario indicado.");
        }
        DiaSemana diaFecha = DiaSemana.desdeNumero((short) fechaAsistencia.getDayOfWeek().getValue());
        if (horario.getDiaSemana() != diaFecha) {
            throw new BusinessValidationException(
                    "La fecha " + fechaAsistencia + " corresponde a " + diaFecha
                            + ", pero el horario pertenece a " + horario.getDiaSemana() + ".");
        }
        if (fechaAsistencia.isAfter(LocalDate.now(clock))) {
            throw new BusinessValidationException(
                    "No se puede registrar asistencia para una fecha futura.");
        }

        LocalDate inicioEfectivo = horario.getFechaInicioVigencia() != null
                ? horario.getFechaInicioVigencia()
                : voluntario.getFechaIngreso();
        if (inicioEfectivo != null && fechaAsistencia.isBefore(inicioEfectivo)) {
            throw new BusinessValidationException(
                    "La fecha de asistencia (" + fechaAsistencia + ") es anterior al inicio del periodo (" + inicioEfectivo + ").");
        }

        LocalDate limiteSalida = voluntario.getFechaConclusion() != null
                ? voluntario.getFechaConclusion()
                : horario.getFechaFinVigencia();
        if (limiteSalida != null && fechaAsistencia.isAfter(limiteSalida)) {
            throw new BusinessValidationException(
                    "La fecha de asistencia (" + fechaAsistencia + ") supera la fecha de salida (" + limiteSalida + ").");
        }

        boolean dentroDeFechaSalida = limiteSalida != null && !fechaAsistencia.isAfter(limiteSalida);
        if (exigirHorarioVigente && !Boolean.TRUE.equals(horario.getActivo()) && !dentroDeFechaSalida) {
            throw new BusinessValidationException(
                    "No se puede registrar asistencia sobre un horario inactivo.");
        }
    }

    private void validarRangoFechas(LocalDate desde, LocalDate hasta) {
        if (desde != null && hasta != null && hasta.isBefore(desde)) {
            throw new BusinessValidationException(
                    "La fecha 'hasta' (" + hasta + ") debe ser igual o posterior a 'desde' (" + desde + ").");
        }
    }

    private Usuario resolverUsuarioRegistro(String emailAdministrador) {
        if (emailAdministrador == null || emailAdministrador.isBlank()) {
            return null;
        }
        return usuarioRepository.findByEmailIgnoreCase(emailAdministrador.trim()).orElse(null);
    }

    private String normalizarObservaciones(String observaciones) {
        if (observaciones == null) {
            return null;
        }
        String limpio = observaciones.trim();
        return limpio.isEmpty() ? null : limpio;
    }

    private AsistenciaResponseDTO aDTO(AsistenciaVoluntario a) {
        Voluntario v = a.getVoluntario();
        HorarioVoluntario h = a.getHorario();
        Usuario u = a.getUsuarioRegistro();
        return AsistenciaResponseDTO.builder()
                .idAsistencia(a.getIdAsistencia())
                .idVoluntario(v.getIdVoluntario())
                .nombreVoluntario(v.getNombre())
                .apellidoVoluntario(v.getApellido())
                .estadoVoluntario(v.getEstado())
                .idHorario(h != null ? h.getIdHorario() : null)
                .diaSemana(h != null ? h.getDiaSemana() : null)
                .fechaAsistencia(a.getFechaAsistencia())
                .horaInicioProgramada(a.getHoraInicioProgramada())
                .horaFinProgramada(a.getHoraFinProgramada())
                .estadoAsistencia(a.getEstadoAsistencia())
                .horaEntrada(a.getHoraEntrada())
                .horaSalida(a.getHoraSalida())
                .observaciones(a.getObservaciones())
                .finalizada(Boolean.TRUE.equals(a.getFinalizada()))
                .registradoPor(u != null ? u.getNombre() : null)
                .fechaRegistro(a.getFechaRegistro())
                .fechaModificacion(a.getFechaModificacion())
                .build();
    }
}