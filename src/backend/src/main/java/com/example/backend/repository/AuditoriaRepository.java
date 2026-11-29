package com.example.backend.repository;

import com.example.backend.model.Auditoria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.ZonedDateTime;

@Repository
public interface AuditoriaRepository extends JpaRepository<Auditoria, Long> {

    @Query("SELECT a FROM Auditoria a WHERE " +
           "(CAST(:usuario AS string) IS NULL OR LOWER(a.usuario) LIKE CONCAT('%', CAST(:usuario AS string), '%')) AND " +
           "(CAST(:fechaInicio AS ZonedDateTime) IS NULL OR a.fechaHora >= :fechaInicio) AND " +
           "(CAST(:fechaFin AS ZonedDateTime) IS NULL OR a.fechaHora <= :fechaFin)")
    Page<Auditoria> findByFiltros(
            @Param("usuario") String usuario,
            @Param("fechaInicio") ZonedDateTime fechaInicio,
            @Param("fechaFin") ZonedDateTime fechaFin,
            Pageable pageable
    );
}