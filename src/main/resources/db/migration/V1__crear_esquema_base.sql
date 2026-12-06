-- Canvia ATS - esquema inicial
-- Requiere MySQL 8.0.16 o superior para que CHECK sea aplicado por el motor.

CREATE TABLE IF NOT EXISTS usuario (
    id_usuario INT NOT NULL AUTO_INCREMENT,
    nombres VARCHAR(80) NOT NULL,
    apellidos VARCHAR(80) NOT NULL,
    correo VARCHAR(150) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    rol VARCHAR(20) NOT NULL,
    estado VARCHAR(20) NOT NULL DEFAULT 'ACTIVO',
    fecha_registro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_usuario PRIMARY KEY (id_usuario),
    CONSTRAINT uq_usuario_correo UNIQUE (correo),
    CONSTRAINT chk_usuario_rol CHECK (rol IN ('CANDIDATO', 'RECLUTADOR')),
    CONSTRAINT chk_usuario_estado CHECK (estado IN ('ACTIVO', 'INACTIVO'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS estado_postulacion (
    id_estado INT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(50) NOT NULL,
    descripcion VARCHAR(250) NULL,
    CONSTRAINT pk_estado_postulacion PRIMARY KEY (id_estado),
    CONSTRAINT uq_estado_postulacion_nombre UNIQUE (nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS vacante (
    id_vacante INT NOT NULL AUTO_INCREMENT,
    id_reclutador INT NOT NULL,
    titulo VARCHAR(150) NOT NULL,
    descripcion TEXT NOT NULL,
    area VARCHAR(100) NULL,
    ubicacion VARCHAR(150) NULL,
    modalidad VARCHAR(20) NOT NULL,
    estado VARCHAR(20) NOT NULL DEFAULT 'BORRADOR',
    fecha_publicacion DATE NULL,
    fecha_cierre DATE NULL,
    fecha_registro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_vacante PRIMARY KEY (id_vacante),
    CONSTRAINT fk_vacante_reclutador FOREIGN KEY (id_reclutador)
        REFERENCES usuario (id_usuario),
    CONSTRAINT chk_vacante_estado CHECK (estado IN ('BORRADOR', 'PUBLICADA', 'PAUSADA', 'CERRADA')),
    CONSTRAINT chk_vacante_fechas CHECK (
        fecha_cierre IS NULL OR fecha_publicacion IS NULL OR fecha_cierre >= fecha_publicacion
    ),
    CONSTRAINT chk_vacante_modalidad CHECK (
        UPPER(modalidad) IN ('PRESENCIAL', 'REMOTO', 'HÍBRIDO', 'HIBRIDO')
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS criterio_vacante (
    id_criterio INT NOT NULL AUTO_INCREMENT,
    id_vacante INT NOT NULL,
    nombre VARCHAR(100) NOT NULL,
    descripcion VARCHAR(300) NULL,
    obligatorio TINYINT(1) NOT NULL DEFAULT 1,
    peso DECIMAL(5,2) NULL,
    CONSTRAINT pk_criterio_vacante PRIMARY KEY (id_criterio),
    CONSTRAINT fk_criterio_vacante FOREIGN KEY (id_vacante)
        REFERENCES vacante (id_vacante),
    CONSTRAINT chk_criterio_peso CHECK (peso IS NULL OR (peso >= 0 AND peso <= 100))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS curriculum_vitae (
    id_curriculum INT NOT NULL AUTO_INCREMENT,
    id_candidato INT NOT NULL,
    nombre_archivo VARCHAR(200) NOT NULL,
    archivo_url VARCHAR(500) NOT NULL,
    fecha_registro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado VARCHAR(20) NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT pk_curriculum_vitae PRIMARY KEY (id_curriculum),
    CONSTRAINT fk_curriculum_candidato FOREIGN KEY (id_candidato)
        REFERENCES usuario (id_usuario),
    CONSTRAINT chk_curriculum_estado CHECK (estado IN ('ACTIVO', 'INACTIVO'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS perfil_candidato (
    id_usuario INT NOT NULL,
    telefono VARCHAR(20) NULL,
    linkedin_url VARCHAR(255) NULL,
    github_url VARCHAR(255) NULL,
    resumen_profesional TEXT NULL,
    anios_experiencia INT NOT NULL DEFAULT 0,
    CONSTRAINT pk_perfil_candidato PRIMARY KEY (id_usuario),
    CONSTRAINT fk_perfil_candidato_usuario FOREIGN KEY (id_usuario)
        REFERENCES usuario (id_usuario),
    CONSTRAINT chk_perfil_experiencia CHECK (anios_experiencia >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS postulacion (
    id_postulacion INT NOT NULL AUTO_INCREMENT,
    id_candidato INT NOT NULL,
    id_vacante INT NOT NULL,
    id_curriculum INT NOT NULL,
    id_estado INT NOT NULL,
    fecha_postulacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_actualizacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_postulacion PRIMARY KEY (id_postulacion),
    CONSTRAINT uq_postulacion_candidato_vacante UNIQUE (id_candidato, id_vacante),
    CONSTRAINT fk_postulacion_candidato FOREIGN KEY (id_candidato)
        REFERENCES usuario (id_usuario),
    CONSTRAINT fk_postulacion_vacante FOREIGN KEY (id_vacante)
        REFERENCES vacante (id_vacante),
    CONSTRAINT fk_postulacion_curriculum FOREIGN KEY (id_curriculum)
        REFERENCES curriculum_vitae (id_curriculum),
    CONSTRAINT fk_postulacion_estado FOREIGN KEY (id_estado)
        REFERENCES estado_postulacion (id_estado)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS evaluacion_preseleccion (
    id_evaluacion INT NOT NULL AUTO_INCREMENT,
    id_postulacion INT NOT NULL,
    id_reclutador INT NOT NULL,
    fecha_evaluacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    puntaje_total DECIMAL(5,2) NULL,
    resultado VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
    observaciones TEXT NULL,
    CONSTRAINT pk_evaluacion_preseleccion PRIMARY KEY (id_evaluacion),
    CONSTRAINT uq_evaluacion_postulacion UNIQUE (id_postulacion),
    CONSTRAINT fk_evaluacion_postulacion FOREIGN KEY (id_postulacion)
        REFERENCES postulacion (id_postulacion),
    CONSTRAINT fk_evaluacion_reclutador FOREIGN KEY (id_reclutador)
        REFERENCES usuario (id_usuario),
    CONSTRAINT chk_evaluacion_puntaje CHECK (
        puntaje_total IS NULL OR (puntaje_total >= 0 AND puntaje_total <= 100)
    ),
    CONSTRAINT chk_evaluacion_resultado CHECK (
        resultado IN ('PENDIENTE', 'PRESELECCIONADO', 'DESCARTADO', 'VERIFICACION_MANUAL')
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS detalle_evaluacion (
    id_detalle INT NOT NULL AUTO_INCREMENT,
    id_evaluacion INT NOT NULL,
    id_criterio INT NOT NULL,
    cumple TINYINT(1) NOT NULL,
    puntaje DECIMAL(5,2) NULL,
    observacion VARCHAR(500) NULL,
    CONSTRAINT pk_detalle_evaluacion PRIMARY KEY (id_detalle),
    CONSTRAINT uq_detalle_evaluacion_criterio UNIQUE (id_evaluacion, id_criterio),
    CONSTRAINT fk_detalle_evaluacion_evaluacion FOREIGN KEY (id_evaluacion)
        REFERENCES evaluacion_preseleccion (id_evaluacion),
    CONSTRAINT fk_detalle_evaluacion_criterio FOREIGN KEY (id_criterio)
        REFERENCES criterio_vacante (id_criterio),
    CONSTRAINT chk_detalle_puntaje CHECK (puntaje IS NULL OR (puntaje >= 0 AND puntaje <= 100))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS entrevista (
    id_entrevista INT NOT NULL AUTO_INCREMENT,
    id_postulacion INT NOT NULL,
    id_reclutador INT NOT NULL,
    tipo VARCHAR(30) NOT NULL DEFAULT 'GENERAL',
    fecha_hora DATETIME NOT NULL,
    modalidad VARCHAR(20) NOT NULL,
    enlace_reunion VARCHAR(500) NULL,
    estado VARCHAR(20) NOT NULL DEFAULT 'PROGRAMADA',
    observaciones TEXT NULL,
    CONSTRAINT pk_entrevista PRIMARY KEY (id_entrevista),
    CONSTRAINT fk_entrevista_postulacion FOREIGN KEY (id_postulacion)
        REFERENCES postulacion (id_postulacion),
    CONSTRAINT fk_entrevista_reclutador FOREIGN KEY (id_reclutador)
        REFERENCES usuario (id_usuario),
    CONSTRAINT chk_entrevista_estado CHECK (estado IN ('PROGRAMADA', 'REPROGRAMADA', 'REALIZADA', 'CANCELADA')),
    CONSTRAINT chk_entrevista_modalidad CHECK (modalidad IN ('VIRTUAL', 'PRESENCIAL')),
    CONSTRAINT chk_entrevista_tipo CHECK (tipo IN ('GENERAL', 'RRHH', 'TECNICA', 'FINAL'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS historial_estado_postulacion (
    id_historial INT NOT NULL AUTO_INCREMENT,
    id_postulacion INT NOT NULL,
    id_estado INT NOT NULL,
    id_usuario_cambio INT NULL,
    fecha_cambio DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    observacion VARCHAR(500) NULL,
    CONSTRAINT pk_historial_estado_postulacion PRIMARY KEY (id_historial),
    CONSTRAINT fk_historial_postulacion FOREIGN KEY (id_postulacion)
        REFERENCES postulacion (id_postulacion),
    CONSTRAINT fk_historial_estado FOREIGN KEY (id_estado)
        REFERENCES estado_postulacion (id_estado),
    CONSTRAINT fk_historial_usuario FOREIGN KEY (id_usuario_cambio)
        REFERENCES usuario (id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS notificacion (
    id_notificacion INT NOT NULL AUTO_INCREMENT,
    id_usuario INT NOT NULL,
    id_postulacion INT NULL,
    tipo VARCHAR(30) NOT NULL,
    asunto VARCHAR(150) NOT NULL,
    mensaje TEXT NOT NULL,
    canal VARCHAR(20) NOT NULL DEFAULT 'SISTEMA',
    estado_envio VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
    fecha_envio DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_notificacion PRIMARY KEY (id_notificacion),
    CONSTRAINT fk_notificacion_usuario FOREIGN KEY (id_usuario)
        REFERENCES usuario (id_usuario),
    CONSTRAINT fk_notificacion_postulacion FOREIGN KEY (id_postulacion)
        REFERENCES postulacion (id_postulacion),
    CONSTRAINT chk_notificacion_canal CHECK (canal IN ('SISTEMA', 'CORREO')),
    CONSTRAINT chk_notificacion_estado CHECK (estado_envio IN ('PENDIENTE', 'ENVIADA', 'ERROR')),
    CONSTRAINT chk_notificacion_tipo CHECK (tipo IN ('POSTULACION', 'ATS', 'ENTREVISTA', 'RESULTADO'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS resultado_seleccion (
    id_resultado INT NOT NULL AUTO_INCREMENT,
    id_postulacion INT NOT NULL,
    id_reclutador INT NOT NULL,
    resultado VARCHAR(30) NOT NULL,
    fecha_resultado DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    observaciones TEXT NULL,
    CONSTRAINT pk_resultado_seleccion PRIMARY KEY (id_resultado),
    CONSTRAINT uq_resultado_postulacion UNIQUE (id_postulacion),
    CONSTRAINT fk_resultado_postulacion FOREIGN KEY (id_postulacion)
        REFERENCES postulacion (id_postulacion),
    CONSTRAINT fk_resultado_reclutador FOREIGN KEY (id_reclutador)
        REFERENCES usuario (id_usuario),
    CONSTRAINT chk_resultado_seleccion CHECK (resultado IN ('SELECCIONADO', 'NO_SELECCIONADO', 'PENDIENTE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Catálogo de estados utilizado por PostulacionService y los flujos ATS/selección.
INSERT IGNORE INTO estado_postulacion (nombre, descripcion) VALUES
    ('RECIBIDA', 'Postulación recibida y pendiente de evaluación.'),
    ('PRESELECCIONADO', 'Candidato preseleccionado por el proceso ATS.'),
    ('DESCARTADO', 'Candidato descartado durante la evaluación.'),
    ('EN_ENTREVISTA', 'Candidato en etapa de entrevistas.'),
    ('SELECCIONADO', 'Candidato seleccionado para la vacante.'),
    ('NO_SELECCIONADO', 'Candidato no seleccionado para la vacante.');
