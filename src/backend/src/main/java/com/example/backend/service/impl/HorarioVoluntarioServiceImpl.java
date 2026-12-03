package com.example.backend.service.impl;

import com.example.backend.dto.CalendarioHorarioFranjaDTO;
import com.example.backend.dto.CalendarioHorarioResponseDTO;
import com.example.backend.dto.HorarioRequestDTO;
import com.example.backend.dto.HorarioResponseDTO;
import com.example.backend.exception.BusinessValidationException;
import com.example.backend.exception.ConflictException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.model.DiaSemana;
import com.example.backend.model.HorarioVoluntario;
import com.example.backend.model.Voluntario;
import com.example.backend.repository.AsistenciaVoluntarioRepository;
import com.example.backend.repository.HorarioVoluntarioRepository;
import com.example.backend.repository.VoluntarioRepository;
import com.example.backend.service.HorarioVoluntarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class HorarioVoluntarioServiceImpl implements HorarioVoluntarioService {

    private static final long RANGO_MAXIMO_DIAS = 93;

    private final HorarioVoluntarioRepository horarioRepository;
    private final VoluntarioRepository voluntarioRepository;
    private final AsistenciaVoluntarioRepository asistenciaRepository;

    public HorarioVoluntarioServiceImpl(
            HorarioVoluntarioRepository horarioRepository,
            VoluntarioRepository voluntarioRepository) {
        this(horarioRepository, voluntarioRepository, null);
    }

    @Autowired
    public HorarioVoluntarioServiceImpl(
            HorarioVoluntarioRepository horarioRepository,
            VoluntarioRepository voluntarioRepository,
            AsistenciaVoluntarioRepository asistenciaRepository) {
        this.horarioRepository = horarioRepository;
        this.voluntarioRepository = voluntarioRepository;
        this.asistenciaRepository = asistenciaRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public CalendarioHorarioResponseDTO obtenerCalendarioMensual(
            int anio,
            int mes,
            Integer idVoluntario,
            Long habilidadId) {
        if (mes < 1 || mes > 12) {
            throw new BusinessValidationException("El mes debe estar entre 1 y 12.");
        }
        YearMonth yearMonth = YearMonth.of(anio, mes);
        return obtenerCalendarioPorRango(yearMonth.atDay(1), yearMonth.atEndOfMonth(), idVoluntario, habilidadId);
    }

    @Override
    @Transactional(readOnly = true)
    public CalendarioHorarioResponseDTO obtenerCalendarioPorRango(
            LocalDate desde,
            LocalDate hasta,
            Integer idVoluntario,
            Long habilidadId) {
        if (desde == null || hasta == null) {
            throw new BusinessValidationException("Las fechas 'desde' y 'hasta' son obligatorias.");
        }
        if (hasta.isBefore(desde)) {
            throw new BusinessValidationException(
                    "La fecha 'hasta' (" + hasta + ") debe ser igual o posterior a 'desde' (" + desde + ").");
        }
        if (ChronoUnit.DAYS.between(desde, hasta) > RANGO_MAXIMO_DIAS) {
            throw new BusinessValidationException(
                    "El rango del calendario no puede superar los " + RANGO_MAXIMO_DIAS + " días.");
        }
        if (idVoluntario != null) {
            exigirVoluntario(idVoluntario);
        }

        List<HorarioVoluntario> horariosCandidatos =
                horarioRepository.findActivosParaCalendario(idVoluntario, habilidadId);

        List<CalendarioHorarioFranjaDTO> ocurrencias = new ArrayList<>();
        for (LocalDate fecha = desde; !fecha.isAfter(hasta); fecha = fecha.plusDays(1)) {
            DiaSemana dia = DiaSemana.desdeNumero((short) fecha.getDayOfWeek().getValue());
            for (HorarioVoluntario horario : horariosCandidatos) {
                if (horario.getDiaSemana() != dia) {
                    continue;
                }

                Voluntario voluntario = horario.getVoluntario();
                String estadoVol = voluntario.getEstado() != null
                        ? voluntario.getEstado().trim().toUpperCase()
                        : Voluntario.ESTADO_ACTIVO;

                if (Voluntario.ESTADO_INACTIVO.equals(estadoVol)) {
                    continue;
                }

                LocalDate inicioEfectivo = resolverFechaInicioEfectiva(horario, voluntario);
                if (inicioEfectivo != null && fecha.isBefore(inicioEfectivo)) {
                    continue;
                }

                boolean esFinalizado = Voluntario.ESTADO_FINALIZADO.equals(estadoVol);
                if (esFinalizado) {
                    if (!Boolean.TRUE.equals(horario.getActivo()) && horario.getFechaFinVigencia() == null) {
                        continue;
                    }
                    LocalDate limiteFin = horario.getFechaFinVigencia() != null
                            ? horario.getFechaFinVigencia()
                            : voluntario.getFechaConclusion();
                    if (limiteFin != null && fecha.isAfter(limiteFin)) {
                        continue;
                    }
                    ocurrencias.add(CalendarioHorarioFranjaDTO.builder()
                            .idHorario(horario.getIdHorario())
                            .idVoluntario(voluntario.getIdVoluntario())
                            .nombreVoluntario(voluntario.getNombre())
                            .apellidoVoluntario(voluntario.getApellido())
                            .fecha(fecha)
                            .diaSemana(dia)
                            .horaInicio(horario.getHoraInicio())
                            .horaFin(horario.getHoraFin())
                            .observaciones(horario.getObservaciones())
                            .historico(true)
                            .build());
                } else {
                    if (!Boolean.TRUE.equals(horario.getActivo())) {
                        continue;
                    }
                    LocalDate limiteFin = horario.getFechaFinVigencia() != null
                            ? horario.getFechaFinVigencia()
                            : voluntario.getFechaConclusion();
                    if (limiteFin != null && fecha.isAfter(limiteFin)) {
                        continue;
                    }
                    ocurrencias.add(CalendarioHorarioFranjaDTO.builder()
                            .idHorario(horario.getIdHorario())
                            .idVoluntario(voluntario.getIdVoluntario())
                            .nombreVoluntario(voluntario.getNombre())
                            .apellidoVoluntario(voluntario.getApellido())
                            .fecha(fecha)
                            .diaSemana(dia)
                            .horaInicio(horario.getHoraInicio())
                            .horaFin(horario.getHoraFin())
                            .observaciones(horario.getObservaciones())
                            .historico(false)
                            .build());
                }
            }
        }

        ocurrencias.sort(Comparator.comparing(CalendarioHorarioFranjaDTO::getFecha)
                .thenComparing(CalendarioHorarioFranjaDTO::getHoraInicio)
                .thenComparing(CalendarioHorarioFranjaDTO::getIdVoluntario));

        List<LocalDate> diasFinalizados = asistenciaRepository != null
                ? asistenciaRepository.findFechasConAsistenciaFinalizada(desde, hasta)
                : List.of();

        return CalendarioHorarioResponseDTO.builder()
                .desde(desde)
                .hasta(hasta)
                .ocurrencias(ocurrencias)
                .diasConAsistenciaFinalizada(diasFinalizados)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<HorarioResponseDTO> listarHorariosPorVoluntario(Integer idVoluntario) {
        exigirVoluntario(idVoluntario);
        return horarioRepository.findAllByVoluntarioId(idVoluntario).stream()
                .map(this::aDTO)
                .toList();
    }

    @Override
    @Transactional
    public HorarioResponseDTO crearHorario(HorarioRequestDTO request) {
        validarRequest(request);
        Voluntario voluntario = exigirVoluntario(request.getIdVoluntario());
        validarVoluntarioActivoParaHorario(voluntario);
        validarSinSolapamientos(
                voluntario.getIdVoluntario(),
                request.getDiaSemana(),
                request.getHoraInicio(),
                request.getHoraFin(),
                null);

        LocalDate inicioVigencia = voluntario.getFechaIngreso() != null
                ? voluntario.getFechaIngreso()
                : LocalDate.now();

        HorarioVoluntario entidad = HorarioVoluntario.builder()
                .voluntario(voluntario)
                .diaSemana(request.getDiaSemana())
                .horaInicio(request.getHoraInicio())
                .horaFin(request.getHoraFin())
                .activo(request.getActivo() != null ? request.getActivo() : Boolean.TRUE)
                .fechaInicioVigencia(inicioVigencia)
                .observaciones(normalizarObservaciones(request.getObservaciones()))
                .build();

        return aDTO(horarioRepository.save(entidad));
    }

    @Override
    @Transactional
    public HorarioResponseDTO actualizarHorario(Integer idHorario, HorarioRequestDTO request) {
        validarRequest(request);
        HorarioVoluntario existente = horarioRepository.findByIdWithVoluntario(idHorario)
                .orElseThrow(() -> new ResourceNotFoundException("Horario no encontrado con ID: " + idHorario));

        validarHorarioNoFinalizado(existente);

        Voluntario voluntarioDestino = request.getIdVoluntario() != null
                ? exigirVoluntario(request.getIdVoluntario())
                : existente.getVoluntario();

        validarVoluntarioActivoParaHorario(voluntarioDestino);
        validarSinSolapamientos(
                voluntarioDestino.getIdVoluntario(),
                request.getDiaSemana(),
                request.getHoraInicio(),
                request.getHoraFin(),
                idHorario);

        existente.setVoluntario(voluntarioDestino);
        existente.setDiaSemana(request.getDiaSemana());
        existente.setHoraInicio(request.getHoraInicio());
        existente.setHoraFin(request.getHoraFin());
        if (request.getActivo() != null) {
            existente.setActivo(request.getActivo());
        }
        if (existente.getFechaInicioVigencia() == null && voluntarioDestino.getFechaIngreso() != null) {
            existente.setFechaInicioVigencia(voluntarioDestino.getFechaIngreso());
        }
        existente.setObservaciones(normalizarObservaciones(request.getObservaciones()));

        return aDTO(horarioRepository.save(existente));
    }

    @Override
    @Transactional
    public HorarioResponseDTO cambiarEstadoHorario(Integer idHorario, boolean activo) {
        HorarioVoluntario existente = horarioRepository.findByIdWithVoluntario(idHorario)
                .orElseThrow(() -> new ResourceNotFoundException("Horario no encontrado con ID: " + idHorario));

        if (existente.getFechaFinVigencia() != null) {
            throw new BusinessValidationException(
                    "El horario pertenece a un periodo finalizado y es únicamente histórico.");
        }

        if (activo) {
            validarVoluntarioActivoParaHorario(existente.getVoluntario());
            validarSinSolapamientos(
                    existente.getVoluntario().getIdVoluntario(),
                    existente.getDiaSemana(),
                    existente.getHoraInicio(),
                    existente.getHoraFin(),
                    idHorario);
        }

        existente.setActivo(activo);
        return aDTO(horarioRepository.save(existente));
    }

    @Override
    @Transactional
    public int cerrarHorariosVigentesPorVoluntario(Integer idVoluntario, LocalDate fechaFinVigencia) {
        return horarioRepository.cerrarHorariosVigentesPorVoluntario(idVoluntario, fechaFinVigencia);
    }

    private LocalDate resolverFechaInicioEfectiva(HorarioVoluntario horario, Voluntario voluntario) {
        if (horario.getFechaInicioVigencia() != null) {
            return horario.getFechaInicioVigencia();
        }
        if (voluntario != null && voluntario.getFechaIngreso() != null) {
            return voluntario.getFechaIngreso();
        }
        return horario.getFechaCreacion() != null ? horario.getFechaCreacion().toLocalDate() : null;
    }

    private void validarHorarioNoFinalizado(HorarioVoluntario horario) {
        if (horario.getFechaFinVigencia() != null) {
            throw new BusinessValidationException(
                    "El horario pertenece a un periodo finalizado y es únicamente histórico.");
        }
        Voluntario v = horario.getVoluntario();
        if (v != null && Voluntario.ESTADO_FINALIZADO.equalsIgnoreCase(v.getEstado())) {
            throw new BusinessValidationException(
                    "El horario pertenece a un voluntario finalizado y es únicamente histórico.");
        }
    }

    private Voluntario exigirVoluntario(Integer idVoluntario) {
        return voluntarioRepository.findById(idVoluntario)
                .orElseThrow(() -> new ResourceNotFoundException("Voluntario no encontrado con ID: " + idVoluntario));
    }

    private void validarVoluntarioActivoParaHorario(Voluntario voluntario) {
        if (!Boolean.TRUE.equals(voluntario.getActivo())) {
            throw new BusinessValidationException(
                    "Solo se pueden asignar o gestionar horarios para voluntarios en estado ACTIVO.");
        }
        if (voluntario.getUsuario() != null && Boolean.FALSE.equals(voluntario.getUsuario().getActivo())) {
            throw new BusinessValidationException(
                    "El voluntario tiene su cuenta de usuario inactiva y no puede tener horarios activos.");
        }
    }

    private void validarRequest(HorarioRequestDTO request) {
        if (request == null) {
            throw new BusinessValidationException("Los datos del horario son obligatorios.");
        }
        if (request.getIdVoluntario() == null) {
            throw new BusinessValidationException("El voluntario es obligatorio.");
        }
        if (request.getDiaSemana() == null) {
            throw new BusinessValidationException("El día de la semana es obligatorio.");
        }
        if (request.getDiaSemana() == DiaSemana.DOMINGO) {
            throw new BusinessValidationException("No se permiten asignar horarios los días domingo.");
        }
        if (request.getHoraInicio() == null || request.getHoraFin() == null) {
            throw new BusinessValidationException("La hora de inicio y la hora de fin son obligatorias.");
        }
        if (!request.getHoraFin().isAfter(request.getHoraInicio())) {
            throw new BusinessValidationException(
                    "La hora de fin (" + request.getHoraFin() + ") debe ser posterior a la hora de inicio ("
                            + request.getHoraInicio() + ").");
        }
    }

    private void validarSinSolapamientos(
            Integer idVoluntario,
            DiaSemana diaSemana,
            java.time.LocalTime horaInicio,
            java.time.LocalTime horaFin,
            Integer excluirIdHorario) {
        List<HorarioVoluntario> solapados = horarioRepository.findSolapamientos(
                idVoluntario, diaSemana, horaInicio, horaFin, excluirIdHorario);
        boolean haySolapamientoActivo = solapados.stream().anyMatch(h -> Boolean.TRUE.equals(h.getActivo()));
        if (haySolapamientoActivo) {
            throw new ConflictException(
                    "El voluntario ya tiene un horario activo que se cruza en el día " + diaSemana + ".");
        }
    }

    private String normalizarObservaciones(String observaciones) {
        if (observaciones == null) {
            return null;
        }
        String limpio = observaciones.trim();
        return limpio.isEmpty() ? null : limpio;
    }

    private HorarioResponseDTO aDTO(HorarioVoluntario h) {
        Voluntario v = h.getVoluntario();
        LocalDate inicioEfectivo = resolverFechaInicioEfectiva(h, v);
        LocalDate finEfectivo = h.getFechaFinVigencia() != null
                ? h.getFechaFinVigencia()
                : (v != null && Voluntario.ESTADO_FINALIZADO.equalsIgnoreCase(v.getEstado())
                        ? v.getFechaConclusion()
                        : null);
        return HorarioResponseDTO.builder()
                .idHorario(h.getIdHorario())
                .idVoluntario(v.getIdVoluntario())
                .nombreVoluntario(v.getNombre())
                .apellidoVoluntario(v.getApellido())
                .estadoVoluntario(v.getEstado())
                .diaSemana(h.getDiaSemana())
                .horaInicio(h.getHoraInicio())
                .horaFin(h.getHoraFin())
                .activo(Boolean.TRUE.equals(h.getActivo()))
                .fechaInicioVigencia(inicioEfectivo)
                .fechaFinVigencia(finEfectivo)
                .observaciones(h.getObservaciones())
                .fechaCreacion(h.getFechaCreacion())
                .fechaModificacion(h.getFechaModificacion())
                .build();
    }
}