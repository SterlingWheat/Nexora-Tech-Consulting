-- V14: Delimitar el periodo de vigencia (inicio y fin) de los horarios de voluntarios

ALTER TABLE horario_voluntario
    ADD COLUMN IF NOT EXISTS fecha_inicio_vigencia DATE;

ALTER TABLE horario_voluntario
    ADD COLUMN IF NOT EXISTS fecha_fin_vigencia DATE;

-- Inicializar fecha_inicio_vigencia para registros existentes usando la fecha de ingreso del voluntario (o fecha de creación como respaldo)
UPDATE horario_voluntario h
SET fecha_inicio_vigencia = COALESCE(v.fecha_ingreso, DATE(h.fecha_creacion))
FROM voluntario v
WHERE h.id_voluntario = v.id_voluntario
  AND h.fecha_inicio_vigencia IS NULL;

-- Sincronizar fecha_fin_vigencia en registros de voluntarios ya finalizados que aún no la tenían registrada
UPDATE horario_voluntario h
SET fecha_fin_vigencia = v.fecha_conclusion,
    activo = FALSE
FROM voluntario v
WHERE h.id_voluntario = v.id_voluntario
  AND UPPER(v.estado) = 'FINALIZADO'
  AND v.fecha_conclusion IS NOT NULL
  AND h.fecha_fin_vigencia IS NULL;

-- Índice compuesto para optimizar consultas por rango de vigencia en calendario y asistencia
CREATE INDEX IF NOT EXISTS idx_horario_voluntario_vigencia
    ON horario_voluntario (fecha_inicio_vigencia, fecha_fin_vigencia);