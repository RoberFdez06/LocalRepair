-- LocalRepair: esquema inicial (v1 + cambios de la entrega v2, ver docs/entrega-v2/CAMBIOS_V2.md)
SET NAMES utf8mb4;

-- 1. USUARIOS
CREATE TABLE usuarios (
    id_usuario INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    apellidos VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    -- DNI, NIE o CIF; NULL en el administrador y en cuentas antiguas
    nif VARCHAR(15) NULL,
    password_hash VARCHAR(255) NOT NULL,
    rol ENUM('CLIENTE', 'PROFESIONAL', 'ADMINISTRADOR') NOT NULL,
    fecha_registro TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    activo BOOLEAN DEFAULT TRUE,
    CONSTRAINT uk_usuarios_nif UNIQUE (nif),
    INDEX idx_usuarios_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2. CLIENTES
CREATE TABLE clientes (
    id_cliente INT PRIMARY KEY,
    telefono VARCHAR(20) NOT NULL,
    direccion_principal VARCHAR(255),
    CONSTRAINT fk_clientes_usuario FOREIGN KEY (id_cliente)
        REFERENCES usuarios(id_usuario) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3. PROFESIONALES
CREATE TABLE profesionales (
    id_profesional INT PRIMARY KEY,
    tarifa_hora_base DECIMAL(8,2) NOT NULL,
    radio_cobertura_km INT NOT NULL DEFAULT 15,
    codigo_postal_base VARCHAR(10) NOT NULL,
    -- Se pide al registrarse. NULL en cuentas antiguas
    telefono VARCHAR(20) NULL,
    puntuacion_media DECIMAL(3,2) DEFAULT 0.00,
    estado_cuenta ENUM('ACTIVO', 'CONGELADO_REVISION', 'BLOQUEADO') DEFAULT 'ACTIVO',
    cancelaciones_semana INT DEFAULT 0,
    CONSTRAINT fk_profesionales_usuario FOREIGN KEY (id_profesional)
        REFERENCES usuarios(id_usuario) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 4. VIVIENDAS
CREATE TABLE viviendas (
    id_vivienda INT AUTO_INCREMENT PRIMARY KEY,
    id_cliente INT NOT NULL,
    alias VARCHAR(50) NOT NULL,
    direccion VARCHAR(255) NOT NULL,
    codigo_postal VARCHAR(10) NOT NULL,
    poblacion VARCHAR(100) NOT NULL,
    notas_acceso TEXT,
    CONSTRAINT fk_viviendas_cliente FOREIGN KEY (id_cliente)
        REFERENCES clientes(id_cliente) ON DELETE CASCADE,
    INDEX idx_viviendas_cliente (id_cliente)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 5. CATEGORIAS_SERVICIO
CREATE TABLE categorias_servicio (
    id_categoria INT AUTO_INCREMENT PRIMARY KEY,
    nombre_categoria VARCHAR(100) NOT NULL UNIQUE,
    descripcion TEXT,
    porcentaje_comision DECIMAL(5,2) NOT NULL DEFAULT 10.00,
    requiere_licencia BOOLEAN DEFAULT TRUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 6. ACREDITACIONES_PROFESIONAL (cambio v2: motivo, revisor y fecha de revision para CU-21)
CREATE TABLE acreditaciones_profesional (
    id_acreditacion INT AUTO_INCREMENT PRIMARY KEY,
    id_profesional INT NOT NULL,
    id_categoria INT NOT NULL,
    numero_licencia VARCHAR(50) NOT NULL,
    documento_url VARCHAR(255) NOT NULL,
    estado_validacion ENUM('PENDIENTE', 'VALIDADO', 'RECHAZADO') DEFAULT 'PENDIENTE',
    fecha_solicitud TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    motivo_revision VARCHAR(255) NULL,
    id_admin_revisor INT NULL,
    fecha_revision TIMESTAMP NULL,
    CONSTRAINT fk_acred_profesional FOREIGN KEY (id_profesional)
        REFERENCES profesionales(id_profesional) ON DELETE CASCADE,
    CONSTRAINT fk_acred_categoria FOREIGN KEY (id_categoria)
        REFERENCES categorias_servicio(id_categoria) ON DELETE CASCADE,
    CONSTRAINT fk_acred_admin FOREIGN KEY (id_admin_revisor)
        REFERENCES usuarios(id_usuario) ON DELETE SET NULL,
    CONSTRAINT uk_profesional_categoria UNIQUE (id_profesional, id_categoria)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 7. SOLICITUDES_AVERIA (estado final PAGADO, decision de la Fase 0)
CREATE TABLE solicitudes_averia (
    id_solicitud INT AUTO_INCREMENT PRIMARY KEY,
    id_cliente INT NOT NULL,
    id_vivienda INT NOT NULL,
    id_categoria INT NOT NULL,
    titulo VARCHAR(150) NOT NULL,
    descripcion TEXT NOT NULL,
    urgencia ENUM('NORMAL', 'URGENTE_24H', 'EMERGENCIA') NOT NULL DEFAULT 'NORMAL',
    estado_solicitud ENUM(
        'SOLICITUD_ABIERTA', 'PRESUPUESTADA', 'CITA_CONFIRMADA',
        'EN_CAMINO', 'EN_PROCESO', 'PENDIENTE_REPUESTO',
        'FINALIZADO', 'PAGADO', 'CANCELADO_CLIENTE',
        'CANCELADO_PRO', 'EN_DISPUTA'
    ) DEFAULT 'SOLICITUD_ABIERTA',
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    fecha_actualizacion TIMESTAMP NULL DEFAULT NULL,
    CONSTRAINT fk_solicitudes_cliente FOREIGN KEY (id_cliente)
        REFERENCES clientes(id_cliente) ON DELETE RESTRICT,
    CONSTRAINT fk_solicitudes_vivienda FOREIGN KEY (id_vivienda)
        REFERENCES viviendas(id_vivienda) ON DELETE RESTRICT,
    CONSTRAINT fk_solicitudes_categoria FOREIGN KEY (id_categoria)
        REFERENCES categorias_servicio(id_categoria) ON DELETE RESTRICT,
    INDEX idx_solicitudes_estado (estado_solicitud),
    INDEX idx_solicitudes_categoria (id_categoria),
    -- O3: filtros del marketplace (estado + categoria + urgencia)
    INDEX idx_solicitudes_marketplace (estado_solicitud, id_categoria, urgencia)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 7b. Adjuntos de la solicitud (RF-05, RF-32)
CREATE TABLE adjuntos_solicitud (
    id_adjunto INT AUTO_INCREMENT PRIMARY KEY,
    id_solicitud INT NOT NULL,
    ruta_archivo VARCHAR(255) NOT NULL,
    nombre_original VARCHAR(255) NOT NULL,
    fecha_subida TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_adjuntos_solicitud FOREIGN KEY (id_solicitud)
        REFERENCES solicitudes_averia(id_solicitud) ON DELETE CASCADE,
    INDEX idx_adjuntos_solicitud (id_solicitud)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 8. PRESUPUESTOS (comision_plataforma es un importe en euros, RN-03; descripcion para el texto del presupuesto)
CREATE TABLE presupuestos (
    id_presupuesto INT AUTO_INCREMENT PRIMARY KEY,
    id_solicitud INT NOT NULL,
    id_profesional INT NOT NULL,
    horas_estimadas DECIMAL(5,2) NOT NULL,
    tarifa_hora_aplicada DECIMAL(8,2) NOT NULL,
    coste_materiales DECIMAL(8,2) DEFAULT 0.00,
    importe_total DECIMAL(8,2) NOT NULL,
    comision_plataforma DECIMAL(8,2) NOT NULL,
    descripcion TEXT NULL,
    estado_presupuesto ENUM('EMITIDO', 'ACEPTADO', 'RECHAZADO', 'CADUCADO') DEFAULT 'EMITIDO',
    fecha_emision TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    fecha_caducidad TIMESTAMP NOT NULL,
    CONSTRAINT fk_presupuestos_solicitud FOREIGN KEY (id_solicitud)
        REFERENCES solicitudes_averia(id_solicitud) ON DELETE CASCADE,
    CONSTRAINT fk_presupuestos_profesional FOREIGN KEY (id_profesional)
        REFERENCES profesionales(id_profesional) ON DELETE RESTRICT,
    INDEX idx_presupuestos_solicitud (id_solicitud),
    INDEX idx_presupuestos_profesional (id_profesional)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 9. CITAS
CREATE TABLE citas (
    id_cita INT AUTO_INCREMENT PRIMARY KEY,
    id_presupuesto INT NOT NULL UNIQUE,
    id_profesional INT NOT NULL,
    id_cliente INT NOT NULL,
    fecha_intervencion DATE NOT NULL,
    hora_inicio TIME NOT NULL,
    hora_fin TIME NOT NULL,
    estado_cita ENUM('PROGRAMADA', 'EN_EJECUCION', 'COMPLETADA', 'CANCELADA') DEFAULT 'PROGRAMADA',
    CONSTRAINT fk_citas_presupuesto FOREIGN KEY (id_presupuesto)
        REFERENCES presupuestos(id_presupuesto) ON DELETE CASCADE,
    CONSTRAINT fk_citas_profesional FOREIGN KEY (id_profesional)
        REFERENCES profesionales(id_profesional) ON DELETE RESTRICT,
    CONSTRAINT fk_citas_cliente FOREIGN KEY (id_cliente)
        REFERENCES clientes(id_cliente) ON DELETE RESTRICT,
    INDEX idx_citas_agenda (id_profesional, fecha_intervencion, hora_inicio, hora_fin)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 10. VALORACIONES
CREATE TABLE valoraciones (
    id_valoracion INT AUTO_INCREMENT PRIMARY KEY,
    id_solicitud INT NOT NULL UNIQUE,
    id_cliente INT NOT NULL,
    id_profesional INT NOT NULL,
    puntuacion INT NOT NULL CHECK (puntuacion BETWEEN 1 AND 5),
    comentario TEXT,
    fecha_valoracion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_valoraciones_solicitud FOREIGN KEY (id_solicitud)
        REFERENCES solicitudes_averia(id_solicitud) ON DELETE CASCADE,
    CONSTRAINT fk_valoraciones_cliente FOREIGN KEY (id_cliente)
        REFERENCES clientes(id_cliente) ON DELETE RESTRICT,
    CONSTRAINT fk_valoraciones_profesional FOREIGN KEY (id_profesional)
        REFERENCES profesionales(id_profesional) ON DELETE RESTRICT,
    INDEX idx_valoraciones_profesional (id_profesional, fecha_valoracion)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 11. PAGOS
CREATE TABLE pagos (
    id_pago INT AUTO_INCREMENT PRIMARY KEY,
    id_presupuesto INT NOT NULL UNIQUE,
    importe_bruto DECIMAL(8,2) NOT NULL,
    comision_retenida DECIMAL(8,2) NOT NULL,
    importe_neto_profesional DECIMAL(8,2) NOT NULL,
    estado_pago ENUM('RETENIDO', 'LIBERADO', 'REEMBOLSADO', 'EN_DISPUTA') DEFAULT 'RETENIDO',
    -- cambio v2: lo devuelto al cliente al reembolsar (importe_bruto menos la retención de RN-07)
    importe_reembolsado DECIMAL(8,2) NOT NULL DEFAULT 0.00,
    -- cambio v2: adelanto enviado al técnico al empezar la obra (la mitad del neto) y cuándo se envió
    importe_adelanto DECIMAL(8,2) NOT NULL DEFAULT 0.00,
    fecha_adelanto TIMESTAMP NULL DEFAULT NULL,
    fecha_pago TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pagos_presupuesto FOREIGN KEY (id_presupuesto)
        REFERENCES presupuestos(id_presupuesto) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 12. AUDITORIA_IA (cambio v2: latencia_ms)
CREATE TABLE auditoria_ia (
    id_auditoria INT AUTO_INCREMENT PRIMARY KEY,
    id_usuario INT NOT NULL,
    tipo_operacion ENUM('TRIAJE', 'MATCHING', 'REDACCION_PRESUPUESTO', 'SERVIBOT') NOT NULL,
    prompt_anonimizado TEXT NOT NULL,
    respuesta_ia TEXT NOT NULL,
    aceptado_por_usuario BOOLEAN DEFAULT TRUE,
    latencia_ms INT NULL,
    fecha_registro TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_auditoria_usuario FOREIGN KEY (id_usuario)
        REFERENCES usuarios(id_usuario) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ===== Tablas nuevas de la entrega v2 =====

-- 13. CANCELACIONES (RF-10, RF-18, RN-04, politica de retencion escalonada)
CREATE TABLE cancelaciones (
    id_cancelacion INT AUTO_INCREMENT PRIMARY KEY,
    id_solicitud INT NOT NULL,
    id_usuario INT NOT NULL,
    rol_cancela ENUM('CLIENTE', 'PROFESIONAL') NOT NULL,
    justificada BOOLEAN NOT NULL DEFAULT FALSE,
    motivo VARCHAR(255) NOT NULL,
    horas_antelacion DECIMAL(7,2) NULL,
    porcentaje_retencion DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    importe_retenido DECIMAL(8,2) NOT NULL DEFAULT 0.00,
    fecha_cancelacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_cancel_solicitud FOREIGN KEY (id_solicitud)
        REFERENCES solicitudes_averia(id_solicitud) ON DELETE CASCADE,
    CONSTRAINT fk_cancel_usuario FOREIGN KEY (id_usuario)
        REFERENCES usuarios(id_usuario) ON DELETE CASCADE,
    INDEX idx_cancel_usuario_fecha (id_usuario, fecha_cancelacion)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 14. NOTIFICACIONES (RF-30; el envio de email/SMS es simulado en el log)
CREATE TABLE notificaciones (
    id_notificacion INT AUTO_INCREMENT PRIMARY KEY,
    id_usuario INT NOT NULL,
    titulo VARCHAR(150) NOT NULL,
    mensaje VARCHAR(500) NOT NULL,
    leida BOOLEAN NOT NULL DEFAULT FALSE,
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notif_usuario FOREIGN KEY (id_usuario)
        REFERENCES usuarios(id_usuario) ON DELETE CASCADE,
    INDEX idx_notif_usuario (id_usuario, leida)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 15. MENSAJES (RF-31, chat asincrono por solicitud)
CREATE TABLE mensajes (
    id_mensaje INT AUTO_INCREMENT PRIMARY KEY,
    id_solicitud INT NOT NULL,
    id_emisor INT NOT NULL,
    id_receptor INT NOT NULL,
    contenido TEXT NOT NULL,
    leido BOOLEAN NOT NULL DEFAULT FALSE,
    fecha_envio TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_msg_solicitud FOREIGN KEY (id_solicitud)
        REFERENCES solicitudes_averia(id_solicitud) ON DELETE CASCADE,
    CONSTRAINT fk_msg_emisor FOREIGN KEY (id_emisor)
        REFERENCES usuarios(id_usuario) ON DELETE CASCADE,
    CONSTRAINT fk_msg_receptor FOREIGN KEY (id_receptor)
        REFERENCES usuarios(id_usuario) ON DELETE CASCADE,
    INDEX idx_msg_solicitud (id_solicitud, fecha_envio)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 16. TOKENS_RECUPERACION (RF-33; se guarda el hash del token, no el token)
CREATE TABLE tokens_recuperacion (
    id_token INT AUTO_INCREMENT PRIMARY KEY,
    id_usuario INT NOT NULL,
    token_hash VARCHAR(255) NOT NULL,
    fecha_expiracion TIMESTAMP NOT NULL,
    usado BOOLEAN NOT NULL DEFAULT FALSE,
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_token_usuario FOREIGN KEY (id_usuario)
        REFERENCES usuarios(id_usuario) ON DELETE CASCADE,
    INDEX idx_token_usuario (id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 17. AUDITORIA_ADMIN (RF-28, CU-21, CU-23: motivo de cada accion administrativa)
CREATE TABLE auditoria_admin (
    id_auditoria_admin INT AUTO_INCREMENT PRIMARY KEY,
    id_admin INT NULL,
    id_usuario_afectado INT NULL,
    accion VARCHAR(50) NOT NULL,
    motivo VARCHAR(255) NOT NULL,
    fecha_registro TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audadm_admin FOREIGN KEY (id_admin)
        REFERENCES usuarios(id_usuario) ON DELETE SET NULL,
    CONSTRAINT fk_audadm_afectado FOREIGN KEY (id_usuario_afectado)
        REFERENCES usuarios(id_usuario) ON DELETE SET NULL,
    INDEX idx_audadm_fecha (fecha_registro)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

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