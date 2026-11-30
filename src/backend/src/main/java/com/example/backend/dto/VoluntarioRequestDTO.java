package com.example.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class VoluntarioRequestDTO {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
    private String nombre;

    @NotBlank(message = "El apellido es obligatorio")
    @Size(max = 100, message = "El apellido no puede superar los 100 caracteres")
    private String apellido;

    @NotBlank(message = "El documento es obligatorio")
    @Size(max = 30, message = "El documento no puede superar los 30 caracteres")
    private String documento;

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El correo no tiene un formato válido")
    @Size(max = 150, message = "El correo no puede superar los 150 caracteres")
    private String email;

    @Pattern(regexp = "^$|^[0-9+()\\-\\s]{6,20}$", message = "El teléfono no tiene un formato válido")
    private String telefono;

    @NotBlank(message = "La universidad o instituto es obligatoria")
    @Size(max = 150, message = "La universidad o instituto no puede superar los 150 caracteres")
    private String institucion;

    @NotBlank(message = "La carrera es obligatoria")
    @Size(max = 100, message = "La carrera no puede superar los 100 caracteres")
    private String carrera;

    @NotNull(message = "La fecha de ingreso es obligatoria")
    private LocalDate fechaIngreso;

    @NotBlank(message = "El tipo de vinculación institucional es obligatorio")
    @Pattern(
            regexp = "(?i)^(VOLUNTARIO|PASANTE)$",
            message = "El tipo de vinculación debe ser VOLUNTARIO o PASANTE"
    )
    private String tipoVinculacion;

    private Boolean copiaCarnetEntregada;

    private Boolean actaCompromisoFirmada;

    // Campos opcionales para fusionar la creación de usuario
    private Boolean crearCuenta;
    private String password;

    // Campo añadido para HU2: IDs de las habilidades asignadas al voluntario
    private List<Long> habilidadesIds;
}