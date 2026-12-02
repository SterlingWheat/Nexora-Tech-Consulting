package com.example.backend.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "tarea")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Tarea {

    public static final String ESTADO_PENDIENTE = "Pendiente";
    public static final String ESTADO_ASIGNADA = "Asignada";
    public static final String ESTADO_EN_PROGRESO = "En progreso";
    public static final String ESTADO_FINALIZADA = "Finalizada";
    public static final String ESTADO_CANCELADA = "Cancelada";

    public static final List<String> ESTADOS_VALIDOS = List.of(
            ESTADO_PENDIENTE,
            ESTADO_ASIGNADA,
            ESTADO_EN_PROGRESO,
            ESTADO_FINALIZADA,
            ESTADO_CANCELADA
    );

    public static final List<String> ESTADOS_TERMINALES = List.of(ESTADO_FINALIZADA, ESTADO_CANCELADA);

    public static boolean esEstadoTerminal(String estado) {
        return ESTADOS_TERMINALES.stream().anyMatch(e -> e.equalsIgnoreCase(estado));
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tarea")
    private Integer idTarea;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(name = "descripcion", columnDefinition = "TEXT")
    private String descripcion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_categoria", nullable = false)
    private CategoriaTarea categoria;

    @Column(length = 30, nullable = false)
    private String estado;

    @Column(name = "avance", nullable = false)
    private Short avance;

    @Column(name = "fecha_creacion", updatable = false)
    private LocalDateTime fechaCreacion;

    @PrePersist
    protected void onCreate() {
        if (this.fechaCreacion == null) {
            this.fechaCreacion = LocalDateTime.now();
        }
        if (this.estado == null || this.estado.isBlank()) {
            this.estado = ESTADO_PENDIENTE;
        }
        if (this.avance == null) {
            this.avance = 0;
        }
        sincronizarEstadoConAvance(false);
    }

    /**
     * Aplica un nuevo porcentaje de avance y sincroniza automáticamente el estado de la tarea:
     * - 100% -> Finalizada
     * - < 100% estando Finalizada -> En progreso (reapertura automática)
     * - > 0% y < 100% estando Pendiente o Asignada -> En progreso
     *
     * @param nuevoAvance porcentaje entre 0 y 100
     * @param tieneAsignacionesActivas indica si al bajar a 0% desde un estado activo debe volver a Asignada o Pendiente
     */
    public void actualizarAvance(short nuevoAvance, boolean tieneAsignacionesActivas) {
        if (nuevoAvance < 0 || nuevoAvance > 100) {
            throw new IllegalArgumentException("El porcentaje de avance debe estar entre 0 y 100.");
        }
        if (ESTADO_CANCELADA.equalsIgnoreCase(this.estado)) {
            throw new IllegalStateException("No se puede registrar avance en una tarea Cancelada.");
        }

        this.avance = nuevoAvance;
        sincronizarEstadoConAvance(tieneAsignacionesActivas);
    }

    private void sincronizarEstadoConAvance(boolean tieneAsignacionesActivas) {
        if (ESTADO_CANCELADA.equalsIgnoreCase(this.estado)) {
            return;
        }

        if (this.avance != null && this.avance == 100) {
            this.estado = ESTADO_FINALIZADA;
            return;
        }

        if (ESTADO_FINALIZADA.equalsIgnoreCase(this.estado)) {
            if (this.avance != null && this.avance == 0) {
                this.estado = tieneAsignacionesActivas ? ESTADO_ASIGNADA : ESTADO_PENDIENTE;
            } else {
                this.estado = ESTADO_EN_PROGRESO;
            }
            return;
        }

        if (this.avance != null && this.avance > 0
                && (ESTADO_PENDIENTE.equalsIgnoreCase(this.estado) || ESTADO_ASIGNADA.equalsIgnoreCase(this.estado))) {
            this.estado = ESTADO_EN_PROGRESO;
        }
    }
}