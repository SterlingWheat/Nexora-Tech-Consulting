package com.example.backend.controller;

import com.example.backend.dto.AsistenciaResponseDTO;
import com.example.backend.dto.HorarioResponseDTO;
import com.example.backend.exception.BusinessValidationException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.model.AsistenciaVoluntario;
import com.example.backend.model.HorarioVoluntario;
import com.example.backend.model.Usuario;
import com.example.backend.model.Voluntario;
import com.example.backend.repository.AsistenciaVoluntarioRepository;
import com.example.backend.repository.HorarioVoluntarioRepository;
import com.example.backend.repository.UsuarioRepository;
import com.example.backend.repository.VoluntarioRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/movil/horarios")
public class HorarioMovilController {

    private final HorarioVoluntarioRepository horarioRepository;
    private final AsistenciaVoluntarioRepository asistenciaRepository;
    private final UsuarioRepository usuarioRepository;
    private final VoluntarioRepository voluntarioRepository;
    private final Clock clock;

    public HorarioMovilController(
            HorarioVoluntarioRepository horarioRepository,
            AsistenciaVoluntarioRepository asistenciaRepository,
            UsuarioRepository usuarioRepository,
            VoluntarioRepository voluntarioRepository,
            Clock clock) {
        this.horarioRepository = horarioRepository;
        this.asistenciaRepository = asistenciaRepository;
        this.usuarioRepository = usuarioRepository;
        this.voluntarioRepository = voluntarioRepository;
        this.clock = clock;
    }

    @GetMapping("/me")
    public ResponseEntity<HorariosMovilResponse> obtenerMisHorarios(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            Authentication authentication) {
        if (desde != null && hasta != null && hasta.isBefore(desde)) {
            throw new BusinessValidationException(
                    "La fecha 'hasta' (" + hasta + ") debe ser igual o posterior a 'desde' (" + desde + ").");
        }

        Voluntario voluntario = voluntarioAutenticado(authentication);
        LocalDate hoy = LocalDate.now(clock);

        List<HorarioResponseDTO> vigentes = horarioRepository
                .findAllByVoluntarioId(voluntario.getIdVoluntario())
                .stream()
                .filter(h -> esVigente(h, hoy))
                .map(this::aHorarioDTO)
                .toList();

        List<AsistenciaResponseDTO> historial = asistenciaRepository
                .findHistorialByVoluntario(voluntario.getIdVoluntario(), desde, hasta)
                .stream()
                .map(this::aAsistenciaDTO)
                .toList();

        return ResponseEntity.ok(new HorariosMovilResponse(vigentes, historial));
    }

    private boolean esVigente(HorarioVoluntario horario, LocalDate hoy) {
        if (!Boolean.TRUE.equals(horario.getActivo())) {
            return false;
        }
        if (horario.getFechaInicioVigencia() != null && hoy.isBefore(horario.getFechaInicioVigencia())) {
            return false;
        }
        if (horario.getFechaFinVigencia() != null && hoy.isAfter(horario.getFechaFinVigencia())) {
            return false;
        }
        Voluntario voluntario = horario.getVoluntario();
        if (voluntario != null && voluntario.getFechaConclusion() != null && hoy.isAfter(voluntario.getFechaConclusion())) {
            return false;
        }
        return true;
    }

    private Voluntario voluntarioAutenticado(Authentication authentication) {
        if (authentication == null || authentication.getName() == null || authentication.getName().isBlank()) {
            throw new ResourceNotFoundException("Usuario autenticado no encontrado en el sistema.");
        }
        Usuario usuario = usuarioRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Usuario autenticado no encontrado en el sistema."));
        return voluntarioRepository.findByUsuarioIdUsuario(usuario.getIdUsuario())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No se encontró el perfil de voluntario para el usuario autenticado."));
    }

    private HorarioResponseDTO aHorarioDTO(HorarioVoluntario h) {
        Voluntario v = h.getVoluntario();
        LocalDate inicioEfectivo = h.getFechaInicioVigencia() != null
                ? h.getFechaInicioVigencia()
                : (v != null ? v.getFechaIngreso() : null);
        LocalDate finEfectivo = h.getFechaFinVigencia() != null
                ? h.getFechaFinVigencia()
                : (v != null && Voluntario.ESTADO_FINALIZADO.equalsIgnoreCase(v.getEstado())
                        ? v.getFechaConclusion()
                        : null);

        return HorarioResponseDTO.builder()
                .idHorario(h.getIdHorario())
                .idVoluntario(v != null ? v.getIdVoluntario() : null)
                .nombreVoluntario(v != null ? v.getNombre() : null)
                .apellidoVoluntario(v != null ? v.getApellido() : null)
                .estadoVoluntario(v != null ? v.getEstado() : null)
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

    private AsistenciaResponseDTO aAsistenciaDTO(AsistenciaVoluntario a) {
        Voluntario v = a.getVoluntario();
        HorarioVoluntario h = a.getHorario();
        Usuario u = a.getUsuarioRegistro();

        return AsistenciaResponseDTO.builder()
                .idAsistencia(a.getIdAsistencia())
                .idVoluntario(v != null ? v.getIdVoluntario() : null)
                .nombreVoluntario(v != null ? v.getNombre() : null)
                .apellidoVoluntario(v != null ? v.getApellido() : null)
                .estadoVoluntario(v != null ? v.getEstado() : null)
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

    public record HorariosMovilResponse(
            List<HorarioResponseDTO> vigentes,
            List<AsistenciaResponseDTO> historial) {
    }
}