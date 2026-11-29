package com.example.backend.service.impl;

import com.example.backend.dto.AuditoriaResponseDTO;
import com.example.backend.model.Auditoria;
import com.example.backend.repository.AuditoriaRepository;
import com.example.backend.service.AuditoriaService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZonedDateTime;

@Service
@RequiredArgsConstructor
public class AuditoriaServiceImpl implements AuditoriaService {

    private final AuditoriaRepository auditoriaRepository;

    @Override
    @Transactional
    public void registrar(String usuario, String accion, String ip, String detalle) {
        Auditoria auditoria = Auditoria.builder()
                .usuario(usuario)
                .accion(accion)
                .ip(ip)
                .detalle(detalle)
                .fechaHora(ZonedDateTime.now())
                .build();

        auditoriaRepository.save(auditoria);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AuditoriaResponseDTO> obtenerAuditorias(
            String usuario,
            ZonedDateTime fechaInicio,
            ZonedDateTime fechaFin,
            Pageable pageable
    ) {
        String usuarioNormalizado = (usuario == null || usuario.isBlank())
                ? null
                : usuario.trim().toLowerCase();

        return auditoriaRepository.findByFiltros(usuarioNormalizado, fechaInicio, fechaFin, pageable)
                .map(a -> AuditoriaResponseDTO.builder()
                        .id(a.getId())
                        .usuario(a.getUsuario())
                        .fechaHora(a.getFechaHora())
                        .accion(a.getAccion())
                        .ip(a.getIp())
                        .detalle(a.getDetalle())
                        .build());
    }
}