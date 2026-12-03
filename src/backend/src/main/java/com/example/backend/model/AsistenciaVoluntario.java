package com.example.backend.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(
        name = "asistencia_voluntario",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_asistencia_voluntario_horario_fecha",
                columnNames = {"id_voluntario", "id_horario", "fecha_asistencia"}
        ),
        indexes = {
                @Index(name = "idx_asistencia_voluntario_voluntario_fecha", columnList = "id_voluntario, fecha_asistencia"),
                @Index(name = "idx_asistencia_voluntario_horario_fecha", columnList = "id_horario, fecha_asistencia")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AsistenciaVoluntario {

    public static final String ESTADO_PRESENTE = "PRESENTE";
    public static final String ESTADO_FALTA = "FALTA";
    public static final String ESTADO_JUSTIFICADO = "JUSTIFICADO";

    // Constantes legadas mantenidas para compatibilidad en consultas/mapeos previos
    public static final String ESTADO_AUSENTE = "AUSENTE";
    public static final String ESTADO_TARDANZA = "TARDANZA";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_asistencia")
    private Integer idAsistencia;

    @ToString.Exclude
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_voluntario", nullable = false)
    private Voluntario voluntario;

    @ToString.Exclude
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_horario", nullable = false)
    private HorarioVoluntario horario;

    @ToString.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario_registro")
    private Usuario usuarioRegistro;

    @Column(name = "fecha_asistencia", nullable = false)
    private LocalDate fechaAsistencia;

    @Column(name = "hora_inicio_programada", nullable = false)
    private LocalTime horaInicioProgramada;

    @Column(name = "hora_fin_programada", nullable = false)
    private LocalTime horaFinProgramada;

    @Column(name = "estado_asistencia", nullable = false, length = 30)
    private String estadoAsistencia;

    @Column(name = "hora_entrada")
    private LocalTime horaEntrada;

    @Column(name = "hora_salida")
    private LocalTime horaSalida;

    @Column(name = "observaciones", columnDefinition = "TEXT")
    private String observaciones;

    @Column(name = "finalizada", nullable = false)
    @Builder.Default
    private Boolean finalizada = false;

    @Column(name = "fecha_registro", nullable = false, updatable = false)
    private LocalDateTime fechaRegistro;

    @Column(name = "fecha_modificacion")
    private LocalDateTime fechaModificacion;

    @PrePersist
    protected void onCreate() {
        if (this.finalizada == null) {
            this.finalizada = false;
        }
        if (this.fechaRegistro == null) {
            this.fechaRegistro = LocalDateTime.now();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.fechaModificacion = LocalDateTime.now();
    }
}