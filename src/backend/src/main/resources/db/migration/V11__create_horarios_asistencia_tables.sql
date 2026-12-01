CREATE TABLE IF NOT EXISTS horario_voluntario (
    id_horario SERIAL PRIMARY KEY,
    id_voluntario INTEGER NOT NULL REFERENCES voluntario (id_voluntario) ON DELETE RESTRICT,
    dia_semana SMALLINT NOT NULL CHECK (dia_semana BETWEEN 1 AND 7),
    hora_inicio TIME NOT NULL,
    hora_fin TIME NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    observaciones TEXT,
    fecha_creacion TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion TIMESTAMP WITHOUT TIME ZONE,
    CONSTRAINT chk_horario_voluntario_rango_horas CHECK (hora_inicio < hora_fin)
);

CREATE INDEX IF NOT EXISTS idx_horario_voluntario_voluntario_activo
    ON horario_voluntario (id_voluntario, activo);

CREATE INDEX IF NOT EXISTS idx_horario_voluntario_dia_activo
    ON horario_voluntario (dia_semana, activo);

CREATE TABLE IF NOT EXISTS asistencia_voluntario (
    id_asistencia SERIAL PRIMARY KEY,
    id_voluntario INTEGER NOT NULL REFERENCES voluntario (id_voluntario) ON DELETE RESTRICT,
    id_horario INTEGER NOT NULL REFERENCES horario_voluntario (id_horario) ON DELETE RESTRICT,
    id_usuario_registro INTEGER REFERENCES usuario (id_usuario) ON DELETE SET NULL,
    fecha_asistencia DATE NOT NULL,
    hora_inicio_programada TIME NOT NULL,
    hora_fin_programada TIME NOT NULL,
    estado_asistencia VARCHAR(30) NOT NULL,
    hora_entrada TIME,
    hora_salida TIME,
    observaciones TEXT,
    fecha_registro TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion TIMESTAMP WITHOUT TIME ZONE,
    CONSTRAINT chk_asistencia_voluntario_rango_programado CHECK (hora_inicio_programada < hora_fin_programada),
    CONSTRAINT uq_asistencia_voluntario_horario_fecha UNIQUE (id_voluntario, id_horario, fecha_asistencia)
);

CREATE INDEX IF NOT EXISTS idx_asistencia_voluntario_voluntario_fecha
    ON asistencia_voluntario (id_voluntario, fecha_asistencia DESC);

CREATE INDEX IF NOT EXISTS idx_asistencia_voluntario_horario_fecha
    ON asistencia_voluntario (id_horario, fecha_asistencia);