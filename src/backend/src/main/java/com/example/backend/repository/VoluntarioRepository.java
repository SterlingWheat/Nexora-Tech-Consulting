package com.example.backend.repository;

import com.example.backend.model.DiaSemana;
import com.example.backend.model.Voluntario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface VoluntarioRepository extends JpaRepository<Voluntario, Integer> {

    boolean existsByDocumentoIgnoreCase(String documento);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByDocumentoIgnoreCaseAndIdVoluntarioNot(String documento, Integer idVoluntario);

    boolean existsByEmailIgnoreCaseAndIdVoluntarioNot(String email, Integer idVoluntario);

    Optional<Voluntario> findByUsuarioIdUsuario(Integer idUsuario);

    @Query("""
        SELECT DISTINCT v
        FROM Voluntario v
        LEFT JOIN HorarioVoluntario h ON h.voluntario.idVoluntario = v.idVoluntario
        LEFT JOIN v.habilidades hab
        WHERE (:texto IS NULL
               OR LOWER(v.nombre) LIKE LOWER(CONCAT('%', CAST(:texto AS string), '%'))
               OR LOWER(v.apellido) LIKE LOWER(CONCAT('%', CAST(:texto AS string), '%'))
               OR LOWER(v.documento) LIKE LOWER(CONCAT('%', CAST(:texto AS string), '%'))
               OR LOWER(v.institucion) LIKE LOWER(CONCAT('%', CAST(:texto AS string), '%'))
               OR LOWER(v.carreraProfesion) LIKE LOWER(CONCAT('%', CAST(:texto AS string), '%')))
          AND (CAST(:estado AS string) IS NULL OR UPPER(v.estado) = UPPER(CAST(:estado AS string)))
          AND (:diaSemana IS NULL OR (h.diaSemana = :diaSemana AND h.activo = TRUE))
          AND (:habilidadId IS NULL OR hab.id = :habilidadId)
        """)
    Page<Voluntario> buscarVoluntarios(
            @Param("texto") String texto,
            @Param("estado") String estado,
            @Param("diaSemana") DiaSemana diaSemana,
            @Param("habilidadId") Long habilidadId,
            Pageable pageable);

    @Query("SELECT COUNT(v) FROM Voluntario v LEFT JOIN v.usuario u " +
           "WHERE UPPER(v.estado) = 'ACTIVO' AND (u IS NULL OR UPPER(u.estado) = 'ACTIVO')")
    long contarActivos();

    @Query("SELECT COUNT(v) FROM Voluntario v LEFT JOIN v.usuario u " +
           "WHERE UPPER(v.estado) = 'INACTIVO' " +
           "OR (UPPER(v.estado) = 'ACTIVO' AND u IS NOT NULL AND UPPER(u.estado) <> 'ACTIVO')")
    long contarInactivos();

    @Query("SELECT COUNT(v) FROM Voluntario v " +
           "WHERE UPPER(v.estado) = 'FINALIZADO'")
    long contarFinalizados();
}