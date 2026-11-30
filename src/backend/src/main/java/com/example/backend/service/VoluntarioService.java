package com.example.backend.service;

import com.example.backend.dto.HistorialUnificadoResponseDTO;
import com.example.backend.model.DiaSemana;
import com.example.backend.model.Voluntario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

public interface VoluntarioService {

    Voluntario registrarVoluntario(Voluntario voluntario, Boolean crearCuenta, String password, List<Long> habilidadesIds);

    Voluntario actualizarVoluntario(Integer idVoluntario, Voluntario detalles, List<Long> habilidadesIds);

    Voluntario actualizarPerfil(Integer idUsuario, String telefono);

    Voluntario habilitarAcceso(Integer idVoluntario, String password);

    Voluntario cambiarEstado(Integer idVoluntario, String nuevoEstado, LocalDate fechaConclusion);

    List<Voluntario> listarVoluntarios();

    Voluntario obtenerVoluntarioPorId(Integer idVoluntario);

    Page<Voluntario> buscarVoluntarios(String texto, String estado, DiaSemana diaSemana, Long habilidadId, Pageable pageable);

    List<HistorialUnificadoResponseDTO> obtenerHistorialUnificado(Integer idVoluntario, LocalDate desde, LocalDate hasta);
}