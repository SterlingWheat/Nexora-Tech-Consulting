-- Eliminación de tablas y secuencias obsoletas de disponibilidad,
-- reemplazadas por horario_voluntario y asistencia_voluntario.

DROP TABLE IF EXISTS public.disponibilidad_horaria CASCADE;
DROP TABLE IF EXISTS public.disponibilidad CASCADE;

DROP SEQUENCE IF EXISTS public.disponibilidad_horaria_id_disponibilidad_seq;
DROP SEQUENCE IF EXISTS public.disponibilidad_id_disponibilidad_seq;