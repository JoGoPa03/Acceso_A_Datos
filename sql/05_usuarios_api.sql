-- 05_usuarios_api.sql — Cuentas de acceso a la API
-- Ejecutar con: sudo mysql biblioteca < ~/sql/05_usuarios_api.sql

CREATE TABLE IF NOT EXISTS usuario (
    id            INT          AUTO_INCREMENT PRIMARY KEY,
    email         VARCHAR(160) NOT NULL UNIQUE,
    password_hash CHAR(60)     NOT NULL,
    rol           VARCHAR(20)  NOT NULL,
    socio_id      INT          NULL UNIQUE,
    CONSTRAINT ck_usuario_rol CHECK (rol IN ('SOCIO', 'BIBLIOTECARIO')),
    CONSTRAINT fk_usuario_socio FOREIGN KEY (socio_id) REFERENCES socio(id) ON DELETE CASCADE
) ENGINE=InnoDB;
