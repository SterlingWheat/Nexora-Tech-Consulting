package com.example.backend.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "voluntario")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Voluntario {

    public static final String ESTADO_ACTIVO = "ACTIVO";
    public static final String ESTADO_INACTIVO = "INACTIVO";
    public static final String ESTADO_FINALIZADO = "FINALIZADO";

    public static final String VINCULACION_VOLUNTARIO = "VOLUNTARIO";
    public static final String VINCULACION_PASANTE = "PASANTE";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_voluntario")
    private Integer idVoluntario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario")
    private Usuario usuario;

    @Column(name = "nombres", nullable = false, length = 100)
    private String nombre;

    @Column(name = "apellido", nullable = false, length = 100)
    private String apellido;

    @Column(unique = true, length = 30)
    private String documento;

    @Column(unique = true, length = 150)
    private String email;

    @Column(length = 20)
    private String telefono;

    @Column(name = "institucion", length = 150)
    private String institucion;

    @Column(name = "carrera_profesion", length = 100)
    private String carreraProfesion;

    @Column(name = "fecha_ingreso", nullable = false)
    private LocalDate fechaIngreso;

    @Column(name = "fecha_conclusion")
    private LocalDate fechaConclusion;

    @Column(name = "tipo_vinculacion", nullable = false, length = 20)
    @Builder.Default
    private String tipoVinculacion = VINCULACION_VOLUNTARIO;

    @Column(name = "estado", nullable = false, length = 20)
    @Builder.Default
    private String estado = ESTADO_ACTIVO;

    @Column(name = "copia_carnet_entregada", nullable = false)
    @Builder.Default
    private Boolean copiaCarnetEntregada = false;

    @Column(name = "acta_compromiso_firmada", nullable = false)
    @Builder.Default
    private Boolean actaCompromisoFirmada = false;

    @Column(name = "fecha_registro", updatable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_modificacion")
    private LocalDateTime fechaModificacion;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "voluntario_habilidad",
        joinColumns = @JoinColumn(name = "voluntario_id", referencedColumnName = "id_voluntario"),
        inverseJoinColumns = @JoinColumn(name = "habilidad_id", referencedColumnName = "id")
    )
    @Builder.Default
    private Set<Habilidad> habilidades = new HashSet<>();

    @OneToMany(mappedBy = "voluntario", fetch = FetchType.LAZY)
    @Builder.Default
    private List<HorarioVoluntario> horarios = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        if (this.fechaCreacion == null) {
            this.fechaCreacion = LocalDateTime.now();
        }
        if (this.fechaIngreso == null) {
            this.fechaIngreso = LocalDate.now();
        }
        if (this.tipoVinculacion == null || this.tipoVinculacion.isBlank()) {
            this.tipoVinculacion = VINCULACION_VOLUNTARIO;
        }
        if (this.estado == null || this.estado.isBlank()) {
            this.estado = ESTADO_ACTIVO;
        }
        if (this.copiaCarnetEntregada == null) {
            this.copiaCarnetEntregada = false;
        }
        if (this.actaCompromisoFirmada == null) {
            this.actaCompromisoFirmada = false;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.fechaModificacion = LocalDateTime.now();
    }

    public Boolean getActivo() {
        return ESTADO_ACTIVO.equalsIgnoreCase(this.estado);
    }

    public void setActivo(Boolean activo) {
        if (activo == null) {
            return;
        }
        if (Boolean.TRUE.equals(activo)) {
            this.estado = ESTADO_ACTIVO;
            this.fechaConclusion = null;
        } else if (!ESTADO_FINALIZADO.equalsIgnoreCase(this.estado)) {
            this.estado = ESTADO_INACTIVO;
        }
    }
}