CREATE TABLE auditoria (
    id BIGSERIAL PRIMARY KEY,
    usuario VARCHAR(255),
    fecha_hora TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    accion VARCHAR(255) NOT NULL,
    ip VARCHAR(45),
    detalle TEXT
);

-- Índices para optimizar las consultas de la HU1 (búsqueda por usuario y rango de fechas)
CREATE INDEX idx_auditoria_usuario ON auditoria(usuario);
CREATE INDEX idx_auditoria_fecha_hora ON auditoria(fecha_hora);

-- Opcional: Revocar permisos de UPDATE y DELETE si el rol de base de datos lo permite
-- para asegurar la inmutabilidad desde la capa de datos (CA3)