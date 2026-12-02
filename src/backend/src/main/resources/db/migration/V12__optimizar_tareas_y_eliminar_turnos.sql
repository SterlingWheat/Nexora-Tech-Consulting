-- 1. Migración y limpieza de columna con error tipográfico en 'tarea'
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = 'public'
          AND table_name = 'tarea'
          AND column_name = 'descripcior'
    ) THEN
        IF EXISTS (
            SELECT 1
            FROM information_schema.columns
            WHERE table_schema = 'public'
              AND table_name = 'tarea'
              AND column_name = 'descripcion'
        ) THEN
            UPDATE public.tarea
            SET descripcion = COALESCE(NULLIF(BTRIM(descripcion), ''), descripcior)
            WHERE descripcior IS NOT NULL;

            ALTER TABLE public.tarea DROP COLUMN descripcior;
        ELSE
            ALTER TABLE public.tarea RENAME COLUMN descripcior TO descripcion;
        END IF;
    END IF;
END $$;

-- 2. Saneamiento de estados y coherencia entre avance (0-100) y estado
UPDATE public.tarea
SET estado = 'En progreso'
WHERE LOWER(BTRIM(estado)) = 'en progreso'
  AND estado <> 'En progreso';

UPDATE public.tarea
SET estado = 'Finalizada'
WHERE avance = 100
  AND LOWER(BTRIM(COALESCE(estado, ''))) NOT IN ('finalizada', 'cancelada');

UPDATE public.tarea
SET avance = 100
WHERE LOWER(BTRIM(estado)) = 'finalizada'
  AND COALESCE(avance, 0) < 100;

UPDATE public.tarea
SET avance = 1
WHERE LOWER(BTRIM(estado)) = 'en progreso'
  AND COALESCE(avance, 0) = 0;

UPDATE public.tarea
SET estado = 'En progreso'
WHERE COALESCE(avance, 0) > 0
  AND COALESCE(avance, 0) < 100
  AND LOWER(BTRIM(COALESCE(estado, ''))) IN ('pendiente', 'asignada');

ALTER TABLE public.tarea
    ALTER COLUMN estado SET DEFAULT 'Pendiente',
    ALTER COLUMN estado SET NOT NULL,
    ALTER COLUMN avance SET DEFAULT 0,
    ALTER COLUMN avance SET NOT NULL;

ALTER TABLE public.tarea
    DROP CONSTRAINT IF EXISTS chk_tarea_estado_valido,
    ADD CONSTRAINT chk_tarea_estado_valido
        CHECK (estado IN ('Pendiente', 'Asignada', 'En progreso', 'Finalizada', 'Cancelada'));

ALTER TABLE public.tarea
    DROP CONSTRAINT IF EXISTS chk_tarea_coherencia_avance_estado,
    ADD CONSTRAINT chk_tarea_coherencia_avance_estado
        CHECK (
            (estado = 'Finalizada' AND avance = 100)
            OR (estado <> 'Finalizada' AND avance >= 0 AND avance < 100)
        );

-- 3. Eliminación de tablas obsoletas del sistema de turnos
DROP TABLE IF EXISTS public.historial_turno CASCADE;
DROP TABLE IF EXISTS public.asignacion_turno CASCADE;
DROP TABLE IF EXISTS public.turno CASCADE;