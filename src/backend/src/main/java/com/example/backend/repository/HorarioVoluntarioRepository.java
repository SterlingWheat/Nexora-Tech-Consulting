package com.example.backend.repository;

import com.example.backend.model.DiaSemana;
import com.example.backend.model.HorarioVoluntario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface HorarioVoluntarioRepository extends JpaRepository<HorarioVoluntario, Integer> {

    @Query("""
            SELECT h
            FROM HorarioVoluntario h
            JOIN FETCH h.voluntario v
            WHERE h.idHorario = :idHorario
            """)
    Optional<HorarioVoluntario> findByIdWithVoluntario(@Param("idHorario") Integer idHorario);

    @Query("""
            SELECT h
            FROM HorarioVoluntario h
            JOIN FETCH h.voluntario v
            WHERE v.idVoluntario = :idVoluntario
            ORDER BY h.diaSemana ASC, h.horaInicio ASC, h.idHorario ASC
            """)
    List<HorarioVoluntario> findAllByVoluntarioId(@Param("idVoluntario") Integer idVoluntario);

    @Query("""
            SELECT h
            FROM HorarioVoluntario h
            JOIN FETCH h.voluntario v
            LEFT JOIN v.usuario u
            WHERE UPPER(v.estado) = 'ACTIVO'
              AND (u IS NULL OR UPPER(u.estado) = 'ACTIVO')
              AND (:idVoluntario IS NULL OR v.idVoluntario = :idVoluntario)
              AND (:habilidadId IS NULL OR EXISTS (
                  SELECT 1 FROM v.habilidades hab WHERE hab.id = :habilidadId
              ))
            ORDER BY h.diaSemana ASC, h.horaInicio ASC, v.apellido ASC, v.nombre ASC
            """)
    List<HorarioVoluntario> findActivosParaCalendario(
            @Param("idVoluntario") Integer idVoluntario,
            @Param("habilidadId") Long habilidadId);

    @Query("""
            SELECT h
            FROM HorarioVoluntario h
            WHERE h.voluntario.idVoluntario = :idVoluntario
              AND h.diaSemana = :diaSemana
              AND (:excluirIdHorario IS NULL OR h.idHorario <> :excluirIdHorario)
              AND h.horaInicio < :horaFin
              AND h.horaFin > :horaInicio
            """)
    List<HorarioVoluntario> findSolapamientos(
            @Param("idVoluntario") Integer idVoluntario,
            @Param("diaSemana") DiaSemana diaSemana,
            @Param("horaInicio") LocalTime horaInicio,
            @Param("horaFin") LocalTime horaFin,
            @Param("excluirIdHorario") Integer excluirIdHorario);
}