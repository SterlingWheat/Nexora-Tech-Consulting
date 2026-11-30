ALTER TABLE voluntario
    ADD COLUMN IF NOT EXISTS institucion VARCHAR(150),
    ADD COLUMN IF NOT EXISTS fecha_ingreso DATE,
    ADD COLUMN IF NOT EXISTS fecha_conclusion DATE,
    ADD COLUMN IF NOT EXISTS tipo_vinculacion VARCHAR(20),
    ADD COLUMN IF NOT EXISTS estado VARCHAR(20),
    ADD COLUMN IF NOT EXISTS copia_carnet_entregada BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS acta_compromiso_firmada BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE voluntario
SET fecha_ingreso = COALESCE(fecha_ingreso, fecha_registro::date, CURRENT_DATE)
WHERE fecha_ingreso IS NULL;

UPDATE voluntario
SET tipo_vinculacion = 'VOLUNTARIO'
WHERE tipo_vinculacion IS NULL OR BTRIM(tipo_vinculacion) = '';

UPDATE voluntario
SET estado = CASE
    WHEN COALESCE(activo, TRUE) = TRUE THEN 'ACTIVO'
    ELSE 'INACTIVO'
END
WHERE estado IS NULL OR BTRIM(estado) = '';

ALTER TABLE voluntario
    ALTER COLUMN fecha_ingreso SET NOT NULL,
    ALTER COLUMN tipo_vinculacion SET NOT NULL,
    ALTER COLUMN estado SET NOT NULL;

ALTER TABLE voluntario
    DROP CONSTRAINT IF EXISTS chk_voluntario_tipo_vinculacion,
    ADD CONSTRAINT chk_voluntario_tipo_vinculacion
        CHECK (tipo_vinculacion IN ('VOLUNTARIO', 'PASANTE'));

ALTER TABLE voluntario
    DROP CONSTRAINT IF EXISTS chk_voluntario_estado,
    ADD CONSTRAINT chk_voluntario_estado
        CHECK (estado IN ('ACTIVO', 'INACTIVO', 'FINALIZADO'));

ALTER TABLE voluntario
    DROP CONSTRAINT IF EXISTS chk_voluntario_fechas_vinculacion,
    ADD CONSTRAINT chk_voluntario_fechas_vinculacion
        CHECK (fecha_conclusion IS NULL OR fecha_conclusion >= fecha_ingreso);

CREATE INDEX IF NOT EXISTS idx_voluntario_estado ON voluntario (estado);
CREATE INDEX IF NOT EXISTS idx_voluntario_tipo_vinculacion ON voluntario (tipo_vinculacion);