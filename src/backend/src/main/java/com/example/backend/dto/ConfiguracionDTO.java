package com.example.backend.dto;

import com.example.backend.model.ConfiguracionSistema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConfiguracionDTO {

    private Integer id;
    private String clave;
    private String valor;
    private String descripcion;
    private Boolean sensible;
    private Boolean editable;
    private LocalDateTime fechaModificacion;

    /**
     * Convierte la entidad a DTO aplicando la regla de negocio de enmascaramiento (HU2 - CA2).
     */
    public static ConfiguracionDTO fromEntity(ConfiguracionSistema entidad) {
        String valorMostrar = entidad.getValor();
        
        // Si el parámetro es sensible y tiene un valor, se enmascara para no exponerlo en el JSON
        if (Boolean.TRUE.equals(entidad.getSensible()) && valorMostrar != null && !valorMostrar.isBlank()) {
            valorMostrar = "********";
        }

        return ConfiguracionDTO.builder()
                .id(entidad.getId())
                .clave(entidad.getClave())
                .valor(valorMostrar)
                .descripcion(entidad.getDescripcion())
                .sensible(entidad.getSensible())
                .editable(entidad.getEditable())
                .fechaModificacion(entidad.getFechaModificacion())
                .build();
    }
}