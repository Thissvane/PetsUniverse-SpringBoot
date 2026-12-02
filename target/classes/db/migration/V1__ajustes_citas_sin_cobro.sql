-- Ajustes necesarios para guardar citas desde Spring Boot.
-- Las columnas históricas de caja/tesorería se conservan por compatibilidad con instalaciones existentes,
-- pero la aplicación no las muestra ni las usa.

ALTER TABLE cita
    MODIFY COLUMN id_cita INT NOT NULL AUTO_INCREMENT,
    MODIFY COLUMN status_autorizacion TINYINT NULL DEFAULT NULL,
    MODIFY COLUMN observaciones_tesoreria VARCHAR(200) NULL DEFAULT NULL;
