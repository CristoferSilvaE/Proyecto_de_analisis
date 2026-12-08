-- Actualización segura para bases existentes.
-- Flyway marca una base no vacía en versión 1 y ejecuta esta V2.
-- No elimina tablas ni registros. Las PK/FK/UNIQUE existentes se conservan.
-- Requiere MySQL 8.0.16 o superior.

-- Normaliza los valores predeterminados definidos por las entidades JPA.
ALTER TABLE criterio_vacante
    ALTER COLUMN obligatorio SET DEFAULT 1;

ALTER TABLE curriculum_vitae
    ALTER COLUMN fecha_registro SET DEFAULT (CURRENT_TIMESTAMP),
    ALTER COLUMN estado SET DEFAULT 'ACTIVO';

ALTER TABLE entrevista
    ALTER COLUMN tipo SET DEFAULT 'GENERAL',
    ALTER COLUMN estado SET DEFAULT 'PROGRAMADA';

ALTER TABLE evaluacion_preseleccion
    ALTER COLUMN fecha_evaluacion SET DEFAULT (CURRENT_TIMESTAMP),
    ALTER COLUMN resultado SET DEFAULT 'PENDIENTE';

ALTER TABLE historial_estado_postulacion
    ALTER COLUMN fecha_cambio SET DEFAULT (CURRENT_TIMESTAMP);

ALTER TABLE notificacion
    ALTER COLUMN canal SET DEFAULT 'SISTEMA',
    ALTER COLUMN estado_envio SET DEFAULT 'PENDIENTE',
    ALTER COLUMN fecha_envio SET DEFAULT (CURRENT_TIMESTAMP);

ALTER TABLE perfil_candidato
    ALTER COLUMN anios_experiencia SET DEFAULT 0;

ALTER TABLE postulacion
    ALTER COLUMN fecha_postulacion SET DEFAULT (CURRENT_TIMESTAMP),
    ALTER COLUMN fecha_actualizacion SET DEFAULT (CURRENT_TIMESTAMP);

ALTER TABLE resultado_seleccion
    ALTER COLUMN fecha_resultado SET DEFAULT (CURRENT_TIMESTAMP);

ALTER TABLE usuario
    ALTER COLUMN estado SET DEFAULT 'ACTIVO',
    ALTER COLUMN fecha_registro SET DEFAULT (CURRENT_TIMESTAMP);

ALTER TABLE vacante
    ALTER COLUMN estado SET DEFAULT 'BORRADOR',
    ALTER COLUMN fecha_registro SET DEFAULT (CURRENT_TIMESTAMP);

-- Reemplaza cada CHECK con un nombre estable. Si no existe, simplemente lo crea.
SET @ats_ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.TABLE_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE()
          AND TABLE_NAME = 'criterio_vacante'
          AND CONSTRAINT_NAME = 'chk_criterio_peso'
          AND CONSTRAINT_TYPE = 'CHECK'
    ),
    'ALTER TABLE criterio_vacante DROP CHECK chk_criterio_peso',
    'SELECT 1'
);
PREPARE ats_stmt FROM @ats_ddl;
EXECUTE ats_stmt;
DEALLOCATE PREPARE ats_stmt;
ALTER TABLE criterio_vacante ADD CONSTRAINT chk_criterio_peso CHECK (peso IS NULL OR (peso >= 0 AND peso <= 100));

SET @ats_ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.TABLE_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE()
          AND TABLE_NAME = 'curriculum_vitae'
          AND CONSTRAINT_NAME = 'chk_curriculum_estado'
          AND CONSTRAINT_TYPE = 'CHECK'
    ),
    'ALTER TABLE curriculum_vitae DROP CHECK chk_curriculum_estado',
    'SELECT 1'
);
PREPARE ats_stmt FROM @ats_ddl;
EXECUTE ats_stmt;
DEALLOCATE PREPARE ats_stmt;
ALTER TABLE curriculum_vitae ADD CONSTRAINT chk_curriculum_estado CHECK (estado IN ('ACTIVO', 'INACTIVO'));

SET @ats_ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.TABLE_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE()
          AND TABLE_NAME = 'detalle_evaluacion'
          AND CONSTRAINT_NAME = 'chk_detalle_puntaje'
          AND CONSTRAINT_TYPE = 'CHECK'
    ),
    'ALTER TABLE detalle_evaluacion DROP CHECK chk_detalle_puntaje',
    'SELECT 1'
);
PREPARE ats_stmt FROM @ats_ddl;
EXECUTE ats_stmt;
DEALLOCATE PREPARE ats_stmt;
ALTER TABLE detalle_evaluacion ADD CONSTRAINT chk_detalle_puntaje CHECK (puntaje IS NULL OR (puntaje >= 0 AND puntaje <= 100));

SET @ats_ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.TABLE_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE()
          AND TABLE_NAME = 'entrevista'
          AND CONSTRAINT_NAME = 'chk_entrevista_estado'
          AND CONSTRAINT_TYPE = 'CHECK'
    ),
    'ALTER TABLE entrevista DROP CHECK chk_entrevista_estado',
    'SELECT 1'
);
PREPARE ats_stmt FROM @ats_ddl;
EXECUTE ats_stmt;
DEALLOCATE PREPARE ats_stmt;
ALTER TABLE entrevista ADD CONSTRAINT chk_entrevista_estado CHECK (estado IN ('PROGRAMADA', 'REPROGRAMADA', 'REALIZADA', 'CANCELADA'));

SET @ats_ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.TABLE_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE()
          AND TABLE_NAME = 'entrevista'
          AND CONSTRAINT_NAME = 'chk_entrevista_modalidad'
          AND CONSTRAINT_TYPE = 'CHECK'
    ),
    'ALTER TABLE entrevista DROP CHECK chk_entrevista_modalidad',
    'SELECT 1'
);
PREPARE ats_stmt FROM @ats_ddl;
EXECUTE ats_stmt;
DEALLOCATE PREPARE ats_stmt;
ALTER TABLE entrevista ADD CONSTRAINT chk_entrevista_modalidad CHECK (modalidad IN ('VIRTUAL', 'PRESENCIAL'));

SET @ats_ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.TABLE_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE()
          AND TABLE_NAME = 'entrevista'
          AND CONSTRAINT_NAME = 'chk_entrevista_tipo'
          AND CONSTRAINT_TYPE = 'CHECK'
    ),
    'ALTER TABLE entrevista DROP CHECK chk_entrevista_tipo',
    'SELECT 1'
);
PREPARE ats_stmt FROM @ats_ddl;
EXECUTE ats_stmt;
DEALLOCATE PREPARE ats_stmt;
ALTER TABLE entrevista ADD CONSTRAINT chk_entrevista_tipo CHECK (tipo IN ('GENERAL', 'RRHH', 'TECNICA', 'FINAL'));

SET @ats_ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.TABLE_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE()
          AND TABLE_NAME = 'evaluacion_preseleccion'
          AND CONSTRAINT_NAME = 'chk_evaluacion_puntaje'
          AND CONSTRAINT_TYPE = 'CHECK'
    ),
    'ALTER TABLE evaluacion_preseleccion DROP CHECK chk_evaluacion_puntaje',
    'SELECT 1'
);
PREPARE ats_stmt FROM @ats_ddl;
EXECUTE ats_stmt;
DEALLOCATE PREPARE ats_stmt;
ALTER TABLE evaluacion_preseleccion ADD CONSTRAINT chk_evaluacion_puntaje CHECK (puntaje_total IS NULL OR (puntaje_total >= 0 AND puntaje_total <= 100));

SET @ats_ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.TABLE_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE()
          AND TABLE_NAME = 'evaluacion_preseleccion'
          AND CONSTRAINT_NAME = 'chk_evaluacion_resultado'
          AND CONSTRAINT_TYPE = 'CHECK'
    ),
    'ALTER TABLE evaluacion_preseleccion DROP CHECK chk_evaluacion_resultado',
    'SELECT 1'
);
PREPARE ats_stmt FROM @ats_ddl;
EXECUTE ats_stmt;
DEALLOCATE PREPARE ats_stmt;
ALTER TABLE evaluacion_preseleccion ADD CONSTRAINT chk_evaluacion_resultado CHECK (resultado IN ('PENDIENTE', 'PRESELECCIONADO', 'DESCARTADO', 'VERIFICACION_MANUAL'));

SET @ats_ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.TABLE_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE()
          AND TABLE_NAME = 'notificacion'
          AND CONSTRAINT_NAME = 'chk_notificacion_canal'
          AND CONSTRAINT_TYPE = 'CHECK'
    ),
    'ALTER TABLE notificacion DROP CHECK chk_notificacion_canal',
    'SELECT 1'
);
PREPARE ats_stmt FROM @ats_ddl;
EXECUTE ats_stmt;
DEALLOCATE PREPARE ats_stmt;
ALTER TABLE notificacion ADD CONSTRAINT chk_notificacion_canal CHECK (canal IN ('SISTEMA', 'CORREO'));

SET @ats_ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.TABLE_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE()
          AND TABLE_NAME = 'notificacion'
          AND CONSTRAINT_NAME = 'chk_notificacion_estado'
          AND CONSTRAINT_TYPE = 'CHECK'
    ),
    'ALTER TABLE notificacion DROP CHECK chk_notificacion_estado',
    'SELECT 1'
);
PREPARE ats_stmt FROM @ats_ddl;
EXECUTE ats_stmt;
DEALLOCATE PREPARE ats_stmt;
ALTER TABLE notificacion ADD CONSTRAINT chk_notificacion_estado CHECK (estado_envio IN ('PENDIENTE', 'ENVIADA', 'ERROR'));

SET @ats_ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.TABLE_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE()
          AND TABLE_NAME = 'notificacion'
          AND CONSTRAINT_NAME = 'chk_notificacion_tipo'
          AND CONSTRAINT_TYPE = 'CHECK'
    ),
    'ALTER TABLE notificacion DROP CHECK chk_notificacion_tipo',
    'SELECT 1'
);
PREPARE ats_stmt FROM @ats_ddl;
EXECUTE ats_stmt;
DEALLOCATE PREPARE ats_stmt;
ALTER TABLE notificacion ADD CONSTRAINT chk_notificacion_tipo CHECK (tipo IN ('POSTULACION', 'ATS', 'ENTREVISTA', 'RESULTADO'));

SET @ats_ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.TABLE_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE()
          AND TABLE_NAME = 'perfil_candidato'
          AND CONSTRAINT_NAME = 'chk_perfil_experiencia'
          AND CONSTRAINT_TYPE = 'CHECK'
    ),
    'ALTER TABLE perfil_candidato DROP CHECK chk_perfil_experiencia',
    'SELECT 1'
);
PREPARE ats_stmt FROM @ats_ddl;
EXECUTE ats_stmt;
DEALLOCATE PREPARE ats_stmt;
ALTER TABLE perfil_candidato ADD CONSTRAINT chk_perfil_experiencia CHECK (anios_experiencia >= 0);

SET @ats_ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.TABLE_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE()
          AND TABLE_NAME = 'resultado_seleccion'
          AND CONSTRAINT_NAME = 'chk_resultado_seleccion'
          AND CONSTRAINT_TYPE = 'CHECK'
    ),
    'ALTER TABLE resultado_seleccion DROP CHECK chk_resultado_seleccion',
    'SELECT 1'
);
PREPARE ats_stmt FROM @ats_ddl;
EXECUTE ats_stmt;
DEALLOCATE PREPARE ats_stmt;
ALTER TABLE resultado_seleccion ADD CONSTRAINT chk_resultado_seleccion CHECK (resultado IN ('SELECCIONADO', 'NO_SELECCIONADO', 'PENDIENTE'));

SET @ats_ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.TABLE_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE()
          AND TABLE_NAME = 'usuario'
          AND CONSTRAINT_NAME = 'chk_usuario_estado'
          AND CONSTRAINT_TYPE = 'CHECK'
    ),
    'ALTER TABLE usuario DROP CHECK chk_usuario_estado',
    'SELECT 1'
);
PREPARE ats_stmt FROM @ats_ddl;
EXECUTE ats_stmt;
DEALLOCATE PREPARE ats_stmt;
ALTER TABLE usuario ADD CONSTRAINT chk_usuario_estado CHECK (estado IN ('ACTIVO', 'INACTIVO'));

SET @ats_ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.TABLE_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE()
          AND TABLE_NAME = 'usuario'
          AND CONSTRAINT_NAME = 'chk_usuario_rol'
          AND CONSTRAINT_TYPE = 'CHECK'
    ),
    'ALTER TABLE usuario DROP CHECK chk_usuario_rol',
    'SELECT 1'
);
PREPARE ats_stmt FROM @ats_ddl;
EXECUTE ats_stmt;
DEALLOCATE PREPARE ats_stmt;
ALTER TABLE usuario ADD CONSTRAINT chk_usuario_rol CHECK (rol IN ('CANDIDATO', 'RECLUTADOR'));

SET @ats_ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.TABLE_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE()
          AND TABLE_NAME = 'vacante'
          AND CONSTRAINT_NAME = 'chk_vacante_estado'
          AND CONSTRAINT_TYPE = 'CHECK'
    ),
    'ALTER TABLE vacante DROP CHECK chk_vacante_estado',
    'SELECT 1'
);
PREPARE ats_stmt FROM @ats_ddl;
EXECUTE ats_stmt;
DEALLOCATE PREPARE ats_stmt;
ALTER TABLE vacante ADD CONSTRAINT chk_vacante_estado CHECK (estado IN ('BORRADOR', 'PUBLICADA', 'PAUSADA', 'CERRADA'));

SET @ats_ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.TABLE_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE()
          AND TABLE_NAME = 'vacante'
          AND CONSTRAINT_NAME = 'chk_vacante_fechas'
          AND CONSTRAINT_TYPE = 'CHECK'
    ),
    'ALTER TABLE vacante DROP CHECK chk_vacante_fechas',
    'SELECT 1'
);
PREPARE ats_stmt FROM @ats_ddl;
EXECUTE ats_stmt;
DEALLOCATE PREPARE ats_stmt;
ALTER TABLE vacante ADD CONSTRAINT chk_vacante_fechas CHECK (fecha_cierre IS NULL OR fecha_publicacion IS NULL OR fecha_cierre >= fecha_publicacion);

SET @ats_ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.TABLE_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE()
          AND TABLE_NAME = 'vacante'
          AND CONSTRAINT_NAME = 'chk_vacante_modalidad'
          AND CONSTRAINT_TYPE = 'CHECK'
    ),
    'ALTER TABLE vacante DROP CHECK chk_vacante_modalidad',
    'SELECT 1'
);
PREPARE ats_stmt FROM @ats_ddl;
EXECUTE ats_stmt;
DEALLOCATE PREPARE ats_stmt;
ALTER TABLE vacante ADD CONSTRAINT chk_vacante_modalidad CHECK (UPPER(modalidad) IN ('PRESENCIAL', 'REMOTO', 'HÍBRIDO', 'HIBRIDO'));

-- Asegura que el catálogo de estados exista también en bases antiguas.
INSERT IGNORE INTO estado_postulacion (nombre, descripcion) VALUES
    ('RECIBIDA', 'Postulación recibida y pendiente de evaluación.'),
    ('PRESELECCIONADO', 'Candidato preseleccionado por el proceso ATS.'),
    ('DESCARTADO', 'Candidato descartado durante la evaluación.'),
    ('EN_ENTREVISTA', 'Candidato en etapa de entrevistas.'),
    ('SELECCIONADO', 'Candidato seleccionado para la vacante.'),
    ('NO_SELECCIONADO', 'Candidato no seleccionado para la vacante.');
