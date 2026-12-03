package com.example.backend.repository;

import com.example.backend.model.AsistenciaVoluntario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface AsistenciaVoluntarioRepository extends JpaRepository<AsistenciaVoluntario, Integer> {

    boolean existsByVoluntarioIdVoluntarioAndHorarioIdHorarioAndFechaAsistencia(
            Integer idVoluntario,
            Integer idHorario,
            LocalDate fechaAsistencia);

    Optional<AsistenciaVoluntario> findByVoluntarioIdVoluntarioAndHorarioIdHorarioAndFechaAsistencia(
            Integer idVoluntario,
            Integer idHorario,
            LocalDate fechaAsistencia);

    List<AsistenciaVoluntario> findByFechaAsistencia(LocalDate fechaAsistencia);

    @Query("""
            SELECT DISTINCT a.fechaAsistencia
            FROM AsistenciaVoluntario a
            WHERE a.fechaAsistencia BETWEEN :desde AND :hasta
              AND a.finalizada = TRUE
            ORDER BY a.fechaAsistencia ASC
            """)
    List<LocalDate> findFechasConAsistenciaFinalizada(
            @Param("desde") LocalDate desde,
            @Param("hasta") LocalDate hasta);

    @Query("""
            SELECT a
            FROM AsistenciaVoluntario a
            JOIN FETCH a.voluntario v
            JOIN FETCH a.horario h
            LEFT JOIN FETCH a.usuarioRegistro u
            WHERE v.idVoluntario = :idVoluntario
              AND (CAST(:desde AS date) IS NULL OR a.fechaAsistencia >= :desde)
              AND (CAST(:hasta AS date) IS NULL OR a.fechaAsistencia <= :hasta)
            ORDER BY a.fechaAsistencia DESC, a.horaInicioProgramada DESC, a.idAsistencia DESC
            """)
    List<AsistenciaVoluntario> findHistorialByVoluntario(
            @Param("idVoluntario") Integer idVoluntario,
            @Param("desde") LocalDate desde,
            @Param("hasta") LocalDate hasta);

    @Query("""
            SELECT a
            FROM AsistenciaVoluntario a
            JOIN FETCH a.voluntario v
            JOIN FETCH a.horario h
            LEFT JOIN FETCH a.usuarioRegistro u
            WHERE a.fechaAsistencia BETWEEN :desde AND :hasta
              AND (:idVoluntario IS NULL OR v.idVoluntario = :idVoluntario)
            ORDER BY a.fechaAsistencia DESC, a.horaInicioProgramada ASC, a.idAsistencia DESC
            """)
    List<AsistenciaVoluntario> findByRangoFechas(
            @Param("desde") LocalDate desde,
            @Param("hasta") LocalDate hasta,
            @Param("idVoluntario") Integer idVoluntario);
}