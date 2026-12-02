package com.example.backend.service.impl;

import com.example.backend.dto.RegistroAvanceRequestDTO;
import com.example.backend.exception.BusinessValidationException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.model.CategoriaTarea;
import com.example.backend.model.Tarea;
import com.example.backend.repository.AsignacionTareaRepository;
import com.example.backend.repository.CategoriaTareaRepository;
import com.example.backend.repository.TareaRepository;
import com.example.backend.service.HistorialTareaService;
import com.example.backend.service.TareaService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class TareaServiceImpl implements TareaService {

    private final TareaRepository tareaRepository;
    private final CategoriaTareaRepository categoriaTareaRepository;
    private final AsignacionTareaRepository asignacionTareaRepository;
    private final HistorialTareaService historialTareaService;

    public TareaServiceImpl(TareaRepository tareaRepository,
                            CategoriaTareaRepository categoriaTareaRepository,
                            AsignacionTareaRepository asignacionTareaRepository,
                            HistorialTareaService historialTareaService) {
        this.tareaRepository = tareaRepository;
        this.categoriaTareaRepository = categoriaTareaRepository;
        this.asignacionTareaRepository = asignacionTareaRepository;
        this.historialTareaService = historialTareaService;
    }

    @Override
    @Transactional
    public Tarea crearTarea(Tarea tarea) {
        tarea.setEstado(Tarea.ESTADO_PENDIENTE);
        tarea.setAvance((short) 0);

        CategoriaTarea categoria = categoriaTareaRepository.findById(tarea.getCategoria().getIdCategoria())
                .orElseThrow(() -> new ResourceNotFoundException("La categoría seleccionada no existe."));

        tarea.setCategoria(categoria);
        return tareaRepository.save(tarea);
    }

    @Override
    @Transactional
    public Tarea editarTarea(Integer idTarea, Tarea tareaDetalles) {
        Tarea tareaExistente = tareaRepository.findById(idTarea)
                .orElseThrow(() -> new ResourceNotFoundException("Tarea no encontrada con ID: " + idTarea));

        if (Tarea.esEstadoTerminal(tareaExistente.getEstado())) {
            throw new BusinessValidationException("No se puede editar la tarea porque se encuentra " + tareaExistente.getEstado());
        }

        tareaExistente.setTitulo(tareaDetalles.getTitulo());
        tareaExistente.setDescripcion(tareaDetalles.getDescripcion());

        if (tareaDetalles.getCategoria() != null && tareaDetalles.getCategoria().getIdCategoria() != null) {
            CategoriaTarea categoria = categoriaTareaRepository.findById(tareaDetalles.getCategoria().getIdCategoria())
                    .orElseThrow(() -> new ResourceNotFoundException("La categoría seleccionada no existe."));
            tareaExistente.setCategoria(categoria);
        }

        return tareaRepository.save(tareaExistente);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Tarea> listarTareas() {
        return tareaRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Tarea obtenerTareaPorId(Integer idTarea) {
        return tareaRepository.findById(idTarea)
                .orElseThrow(() -> new ResourceNotFoundException("Tarea no encontrada con ID: " + idTarea));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Tarea> filtrarTareas(String estado, Integer idCategoria, Integer idResponsable,
                                     LocalDateTime fechaInicio, LocalDateTime fechaFin, Boolean abierta, Pageable pageable) {
        return tareaRepository.filtrarTareas(estado, idCategoria, idResponsable, fechaInicio, fechaFin, abierta,
                Tarea.ESTADOS_TERMINALES, pageable);
    }

    @Override
    @Transactional
    public Tarea cambiarEstado(Integer idTarea, String nuevoEstado, Integer idUsuario) {
        Tarea tarea = obtenerTareaPorId(idTarea);
        String estadoActual = tarea.getEstado();

        String estadoCanonico = Tarea.ESTADOS_VALIDOS.stream()
                .filter(e -> e.equalsIgnoreCase(nuevoEstado))
                .findFirst()
                .orElseThrow(() -> new BusinessValidationException(
                        "El estado '" + nuevoEstado + "' no es un estado controlado válido."));

        if (Tarea.esEstadoTerminal(estadoActual)) {
            throw new BusinessValidationException("Transición no permitida: La tarea ya se encuentra " + estadoActual + ".");
        }

        if (estadoCanonico.equalsIgnoreCase(estadoActual)) {
            throw new BusinessValidationException("La tarea ya se encuentra en estado '" + estadoCanonico + "'.");
        }

        short avanceActual = tarea.getAvance() != null ? tarea.getAvance() : 0;

        if (Tarea.ESTADO_FINALIZADA.equals(estadoCanonico) && avanceActual < 100) {
            throw new BusinessValidationException(
                    "No se puede marcar como 'Finalizada' manualmente mientras el avance sea menor al 100%.");
        }

        if ((Tarea.ESTADO_PENDIENTE.equals(estadoCanonico) || Tarea.ESTADO_ASIGNADA.equals(estadoCanonico))
                && avanceActual > 0) {
            throw new BusinessValidationException(
                    "No se puede cambiar a '" + estadoCanonico + "' una tarea que ya tiene un avance registrado (" + avanceActual + "%).");
        }

        tarea.setEstado(estadoCanonico);
        Tarea tareaGuardada = tareaRepository.save(tarea);

        String detalle = "El estado cambió de '" + estadoActual + "' a '" + estadoCanonico + "'.";
        historialTareaService.registrarAccionDetallada(idTarea, idUsuario, "ESTADO", detalle, estadoActual, estadoCanonico);

        return tareaGuardada;
    }

    @Override
    @Transactional
    public Tarea registrarAvance(Integer idTarea, RegistroAvanceRequestDTO request, Integer idUsuario) {
        Tarea tarea = obtenerTareaPorId(idTarea);
        String estadoAnterior = tarea.getEstado();

        if (Tarea.ESTADO_CANCELADA.equalsIgnoreCase(estadoAnterior)) {
            throw new BusinessValidationException("No se puede registrar avance en una tarea 'Cancelada'.");
        }

        if (request == null || request.getAvance() == null) {
            throw new BusinessValidationException("El porcentaje de avance es obligatorio.");
        }

        short avanceNuevo = request.getAvance();
        if (avanceNuevo < 0 || avanceNuevo > 100) {
            throw new BusinessValidationException("El porcentaje de avance debe estar entre 0% y 100%.");
        }

        short avanceAnterior = tarea.getAvance() != null ? tarea.getAvance() : 0;
        boolean tieneAsignacionesActivas = asignacionTareaRepository.countActiveByTareaId(idTarea) > 0;

        tarea.actualizarAvance(avanceNuevo, tieneAsignacionesActivas);
        String estadoNuevo = tarea.getEstado();

        Tarea tareaGuardada = tareaRepository.save(tarea);

        StringBuilder detalleBuilder = new StringBuilder();
        detalleBuilder.append("Se actualizó el avance de ").append(avanceAnterior)
                .append("% a ").append(avanceNuevo).append("%.");

        if (request.getObservacion() != null && !request.getObservacion().trim().isEmpty()) {
            detalleBuilder.append(" Observación: ").append(request.getObservacion().trim());
        }

        historialTareaService.registrarAccionDetallada(
                idTarea,
                idUsuario,
                "EDICION",
                detalleBuilder.toString(),
                String.valueOf(avanceAnterior),
                String.valueOf(avanceNuevo)
        );

        if (!Objects.equals(estadoAnterior, estadoNuevo)) {
            String motivoTransicion = Tarea.ESTADO_FINALIZADA.equals(estadoNuevo)
                    ? "Finalización automática al alcanzar el 100% de avance."
                    : (Tarea.ESTADO_FINALIZADA.equalsIgnoreCase(estadoAnterior)
                            ? "Reapertura automática al reducir el avance por debajo del 100%."
                            : "Actualización automática al registrar progreso.");

            String detalleEstado = "El estado cambió automáticamente de '" + estadoAnterior
                    + "' a '" + estadoNuevo + "'. " + motivoTransicion;

            historialTareaService.registrarAccionDetallada(
                    idTarea,
                    idUsuario,
                    "ESTADO",
                    detalleEstado,
                    estadoAnterior,
                    estadoNuevo
            );
        }

        return tareaGuardada;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoriaTarea> listarCategorias() {
        return categoriaTareaRepository.findAll();
    }
}