package com.example.backend.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.ZonedDateTime;

@Entity
@Table(name = "auditoria")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Auditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario", length = 255, updatable = false)
    private String usuario;

    @Column(name = "fecha_hora", nullable = false, updatable = false)
    private ZonedDateTime fechaHora;

    @Column(name = "accion", length = 255, nullable = false, updatable = false)
    private String accion;

    @Column(name = "ip", length = 45, updatable = false)
    private String ip;

    @Column(name = "detalle", columnDefinition = "TEXT", updatable = false)
    private String detalle;

    // Asignación automática de la fecha si no viene seteada
    @PrePersist
    protected void onCreate() {
        if (this.fechaHora == null) {
            this.fechaHora = ZonedDateTime.now();
        }
    }
}