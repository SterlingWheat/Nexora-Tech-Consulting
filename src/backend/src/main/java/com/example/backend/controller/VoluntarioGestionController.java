package com.example.backend.controller;

import com.example.backend.dto.CambioEstadoVoluntarioRequestDTO;
import com.example.backend.dto.HabilidadDTO;
import com.example.backend.dto.HabilitarAccesoRequestDTO;
import com.example.backend.dto.HistorialUnificadoResponseDTO;
import com.example.backend.dto.VoluntarioRequestDTO;
import com.example.backend.dto.VoluntarioResponseDTO;
import com.example.backend.model.DiaSemana;
import com.example.backend.model.Usuario;
import com.example.backend.model.Voluntario;
import com.example.backend.repository.UsuarioRepository;
import com.example.backend.service.VoluntarioService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/voluntarios")
@CrossOrigin(origins = "*")
public class VoluntarioGestionController {

    private final VoluntarioService voluntarioService;
    private final UsuarioRepository usuarioRepository;

    public VoluntarioGestionController(VoluntarioService voluntarioService, UsuarioRepository usuarioRepository) {
        this.voluntarioService = voluntarioService;
        this.usuarioRepository = usuarioRepository;
    }

    private void verificarPermiso(Integer idVoluntario, Authentication authentication) {
        if (authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_VOLUNTARIO"))) {
            Voluntario v = voluntarioService.obtenerVoluntarioPorId(idVoluntario);
            if (v.getEmail() == null || !v.getEmail().equalsIgnoreCase(authentication.getName())) {
                throw new AccessDeniedException("Acceso denegado: no tienes permiso para ver o editar a otros voluntarios.");
            }
        }
    }

    @PostMapping
    public ResponseEntity<VoluntarioResponseDTO> registrarVoluntario(@Valid @RequestBody VoluntarioRequestDTO request) {
        Voluntario guardado = voluntarioService.registrarVoluntario(
                mapearAEntidadParaRegistro(request),
                request.getCrearCuenta(),
                request.getPassword(),
                request.getHabilidadesIds()
        );
        return new ResponseEntity<>(mapearADTO(guardado), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<VoluntarioResponseDTO> actualizarVoluntario(
            @PathVariable Integer id,
            @Valid @RequestBody VoluntarioRequestDTO request,
            Authentication authentication) {
        verificarPermiso(id, authentication);
        return ResponseEntity.ok(mapearADTO(voluntarioService.actualizarVoluntario(
                id,
                mapearAEntidadParaEdicion(request),
                request.getHabilidadesIds())));
    }

    @PatchMapping("/{id}/estado")
    public ResponseEntity<VoluntarioResponseDTO> cambiarEstadoVoluntario(
            @PathVariable Integer id,
            @Valid @RequestBody CambioEstadoVoluntarioRequestDTO request) {
        Voluntario actualizado = voluntarioService.cambiarEstado(
                id,
                request.getNuevoEstado(),
                request.getFechaConclusion());
        return ResponseEntity.ok(mapearADTO(actualizado));
    }

    @PostMapping("/{id}/habilitar-acceso")
    public ResponseEntity<VoluntarioResponseDTO> habilitarAcceso(
            @PathVariable Integer id,
            @Valid @RequestBody HabilitarAccesoRequestDTO request) {
        Voluntario actualizado = voluntarioService.habilitarAcceso(id, request.getPassword());
        return ResponseEntity.ok(mapearADTO(actualizado));
    }

    @GetMapping
    public ResponseEntity<List<VoluntarioResponseDTO>> listarVoluntarios() {
        List<VoluntarioResponseDTO> voluntarios = voluntarioService.listarVoluntarios().stream()
                .map(this::mapearADTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(voluntarios);
    }

    @GetMapping("/filtrar")
    public ResponseEntity<Page<VoluntarioResponseDTO>> filtrarVoluntarios(
            @RequestParam(required = false) String texto,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) Boolean activo,
            @RequestParam(required = false) DiaSemana diaSemana,
            @RequestParam(required = false) Long habilidadId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "nombre") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {

        int tamanioSeguro = Math.min(Math.max(size, 1), 100);
        Sort sort = sortDir.equalsIgnoreCase("desc") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(Math.max(page, 0), tamanioSeguro, sort);

        String estadoEfectivo = (estado != null && !estado.isBlank())
                ? estado
                : (activo != null ? (activo ? Voluntario.ESTADO_ACTIVO : Voluntario.ESTADO_INACTIVO) : null);

        Page<Voluntario> resultado = voluntarioService.buscarVoluntarios(texto, estadoEfectivo, diaSemana, habilidadId, pageable);
        return ResponseEntity.ok(resultado.map(this::mapearADTO));
    }

    @GetMapping("/{id}/detalle")
    public ResponseEntity<VoluntarioResponseDTO> obtenerVoluntario(@PathVariable Integer id, Authentication authentication) {
        verificarPermiso(id, authentication);
        return ResponseEntity.ok(mapearADTO(voluntarioService.obtenerVoluntarioPorId(id)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerPerfilUsuarioDelVoluntario(@PathVariable Integer id, Authentication authentication) {
        Optional<Usuario> usuarioOpt = usuarioRepository.findById(id);

        if (usuarioOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        Usuario usuario = usuarioOpt.get();

        if (authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_VOLUNTARIO"))) {

            String usernameAutenticado = authentication.getName();

            if (!usuario.getEmail().equals(usernameAutenticado)) {
                return ResponseEntity.status(403).body("Acceso denegado: no puedes ver el perfil de otro voluntario.");
            }
        }
        return ResponseEntity.ok(usuario);
    }

    @GetMapping("/{id}/historial")
    public ResponseEntity<List<HistorialUnificadoResponseDTO>> obtenerHistorialVoluntario(
            @PathVariable Integer id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            Authentication authentication) {
        verificarPermiso(id, authentication);
        List<HistorialUnificadoResponseDTO> historial = voluntarioService.obtenerHistorialUnificado(id, desde, hasta);
        return ResponseEntity.ok(historial);
    }

    private Voluntario mapearAEntidadParaRegistro(VoluntarioRequestDTO request) {
        return Voluntario.builder()
                .nombre(request.getNombre())
                .apellido(request.getApellido())
                .documento(request.getDocumento())
                .email(request.getEmail())
                .telefono(request.getTelefono())
                .institucion(request.getInstitucion())
                .carreraProfesion(request.getCarrera())
                .fechaIngreso(request.getFechaIngreso())
                .fechaConclusion(null)
                .tipoVinculacion(request.getTipoVinculacion())
                .estado(Voluntario.ESTADO_ACTIVO)
                .copiaCarnetEntregada(false)
                .actaCompromisoFirmada(false)
                .build();
    }

    private Voluntario mapearAEntidadParaEdicion(VoluntarioRequestDTO request) {
        return Voluntario.builder()
                .nombre(request.getNombre())
                .apellido(request.getApellido())
                .documento(request.getDocumento())
                .email(request.getEmail())
                .telefono(request.getTelefono())
                .institucion(request.getInstitucion())
                .carreraProfesion(request.getCarrera())
                .fechaIngreso(request.getFechaIngreso())
                .tipoVinculacion(request.getTipoVinculacion())
                .copiaCarnetEntregada(request.getCopiaCarnetEntregada())
                .actaCompromisoFirmada(request.getActaCompromisoFirmada())
                .build();
    }

    private VoluntarioResponseDTO mapearADTO(Voluntario v) {
        VoluntarioResponseDTO dto = new VoluntarioResponseDTO();
        dto.setIdVoluntario(v.getIdVoluntario());
        dto.setIdUsuario(v.getUsuario() != null ? v.getUsuario().getIdUsuario() : null);
        dto.setNombre(v.getNombre());
        dto.setApellido(v.getApellido());
        dto.setDocumento(v.getDocumento());
        dto.setEmail(v.getEmail());
        dto.setTelefono(v.getTelefono());
        dto.setInstitucion(v.getInstitucion());
        dto.setCarrera(v.getCarreraProfesion());
        dto.setFechaIngreso(v.getFechaIngreso());
        dto.setFechaConclusion(v.getFechaConclusion());
        dto.setTipoVinculacion(v.getTipoVinculacion());

        String estadoEfectivo = v.getEstado() != null ? v.getEstado() : Voluntario.ESTADO_ACTIVO;
        boolean esActivo = Voluntario.ESTADO_ACTIVO.equalsIgnoreCase(estadoEfectivo);
        if (v.getUsuario() != null && Boolean.FALSE.equals(v.getUsuario().getActivo())) {
            esActivo = false;
        }
        dto.setEstado(estadoEfectivo);
        dto.setActivo(esActivo);

        dto.setCopiaCarnetEntregada(Boolean.TRUE.equals(v.getCopiaCarnetEntregada()));
        dto.setActaCompromisoFirmada(Boolean.TRUE.equals(v.getActaCompromisoFirmada()));
        dto.setFechaCreacion(v.getFechaCreacion());
        dto.setFechaModificacion(v.getFechaModificacion());

        if (v.getHabilidades() != null && !v.getHabilidades().isEmpty()) {
            dto.setHabilidades(v.getHabilidades().stream()
                    .map(h -> HabilidadDTO.builder()
                            .id(h.getId())
                            .nombre(h.getNombre())
                            .descripcion(h.getDescripcion())
                            .build())
                    .collect(Collectors.toList()));
        } else {
            dto.setHabilidades(List.of());
        }

        return dto;
    }
}