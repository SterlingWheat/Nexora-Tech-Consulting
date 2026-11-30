DROP TABLE configuracion_sistema;

CREATE TABLE configuracion_sistema (
    id SERIAL PRIMARY KEY,
    clave VARCHAR(100) NOT NULL UNIQUE,
    valor TEXT,
    descripcion VARCHAR(255),
    sensible BOOLEAN DEFAULT FALSE NOT NULL,
    editable BOOLEAN DEFAULT TRUE NOT NULL,
    fecha_modificacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO configuracion_sistema (clave, valor, descripcion, sensible, editable) VALUES
('smtp.host', 'smtp-relay.brevo.com', 'Host del servidor SMTP para el envío de correos', false, true),
('smtp.port', '587', 'Puerto del servidor SMTP (ej. 465 o 587)', false, true),
('smtp.secure', 'false', 'Indica si usa conexión segura SSL/TLS (true/false)', false, true),
('smtp.username', '', 'Usuario de autenticación del servicio SMTP', false, true),
('smtp.password', '', 'Contraseña o App Password del servicio SMTP', true, true),
('smtp.from', 'no-reply@nexora-tech.com', 'Dirección de correo remitente por defecto', false, true);