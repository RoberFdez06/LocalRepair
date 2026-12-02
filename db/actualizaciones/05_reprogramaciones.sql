-- Añade la tabla de reprogramaciones a una base ya creada. Se ejecuta a mano y una sola vez.
-- Una base nueva no lo necesita: db/schema/01_schema.sql ya trae la tabla.
-- Guarda cada cambio de fecha de una cita. Sirve para el tope de 2 cambios por cita y para que el
-- administrador vea las reprogramaciones urgentes con causa justificada del técnico.
-- Desde la raíz del proyecto, en PowerShell o cmd:
--   docker cp db/actualizaciones/05_reprogramaciones.sql localrepair-db:/tmp/05_reprogramaciones.sql
--   docker exec -it localrepair-db sh -c "mysql -ulocalrepair -p localrepair_db < /tmp/05_reprogramaciones.sql"
SET NAMES utf8mb4;
-- 18. REPROGRAMACIONES (CU-11, RF-18: cada cambio de fecha de una cita, con tope y causa justificada)
CREATE TABLE reprogramaciones (
    id_reprogramacion INT AUTO_INCREMENT PRIMARY KEY,
    id_cita INT NOT NULL,
    id_solicitud INT NOT NULL,
    id_usuario INT NOT NULL,
    rol_reprograma ENUM('CLIENTE', 'PROFESIONAL') NOT NULL,
    justificada BOOLEAN NOT NULL DEFAULT FALSE,
    motivo VARCHAR(255) NULL,
    horas_antelacion DECIMAL(7,2) NULL,
    fecha_anterior DATE NOT NULL,
    hora_inicio_anterior TIME NOT NULL,
    fecha_reprogramacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reprog_cita FOREIGN KEY (id_cita)
        REFERENCES citas(id_cita) ON DELETE CASCADE,
    CONSTRAINT fk_reprog_solicitud FOREIGN KEY (id_solicitud)
        REFERENCES solicitudes_averia(id_solicitud) ON DELETE CASCADE,
    CONSTRAINT fk_reprog_usuario FOREIGN KEY (id_usuario)
        REFERENCES usuarios(id_usuario) ON DELETE CASCADE,
    INDEX idx_reprog_cita (id_cita),
    INDEX idx_reprog_usuario_fecha (id_usuario, fecha_reprogramacion)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;