-- Aplicar una vez en la base elegida antes de iniciar el perfil mysql.
CREATE TABLE IF NOT EXISTS usuario (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(255),
    apellidos VARCHAR(255),
    nif VARCHAR(255),
    correo VARCHAR(255)
) CHARACTER SET utf8mb4;

CREATE TABLE IF NOT EXISTS solicitud_prueba (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(60) NOT NULL,
    apellidos VARCHAR(60) NOT NULL,
    correo VARCHAR(150) NOT NULL,
    modelo VARCHAR(40) NOT NULL,
    fecha DATE NOT NULL
) CHARACTER SET utf8mb4;
