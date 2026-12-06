-- Ejecuta este archivo manualmente en MySQL Workbench ANTES de Flyway si deseas revisar
-- si los datos existentes incumplen alguno de los CHECK de V2.
-- Cada consulta debe devolver 0 filas para que el CHECK correspondiente pueda aplicarse.

SELECT 'usuario.rol' AS regla, rol AS valor, COUNT(*) AS cantidad
FROM usuario WHERE rol NOT IN ('CANDIDATO', 'RECLUTADOR') GROUP BY rol;

SELECT 'usuario.estado' AS regla, estado AS valor, COUNT(*) AS cantidad
FROM usuario WHERE estado NOT IN ('ACTIVO', 'INACTIVO') GROUP BY estado;

SELECT 'vacante.estado' AS regla, estado AS valor, COUNT(*) AS cantidad
FROM vacante WHERE estado NOT IN ('BORRADOR', 'PUBLICADA', 'PAUSADA', 'CERRADA') GROUP BY estado;

SELECT 'vacante.modalidad' AS regla, modalidad AS valor, COUNT(*) AS cantidad
FROM vacante
WHERE UPPER(modalidad) NOT IN ('PRESENCIAL', 'REMOTO', 'HÍBRIDO', 'HIBRIDO')
GROUP BY modalidad;

SELECT 'vacante.fechas' AS regla, id_vacante AS valor, COUNT(*) AS cantidad
FROM vacante
WHERE fecha_cierre IS NOT NULL AND fecha_publicacion IS NOT NULL
  AND fecha_cierre < fecha_publicacion
GROUP BY id_vacante;

SELECT 'criterio_vacante.peso' AS regla, id_criterio AS valor, COUNT(*) AS cantidad
FROM criterio_vacante WHERE peso IS NOT NULL AND (peso < 0 OR peso > 100)
GROUP BY id_criterio;

SELECT 'evaluacion_preseleccion.resultado' AS regla, resultado AS valor, COUNT(*) AS cantidad
FROM evaluacion_preseleccion
WHERE resultado NOT IN ('PENDIENTE', 'PRESELECCIONADO', 'DESCARTADO', 'VERIFICACION_MANUAL')
GROUP BY resultado;

SELECT 'evaluacion_preseleccion.puntaje' AS regla, id_evaluacion AS valor, COUNT(*) AS cantidad
FROM evaluacion_preseleccion
WHERE puntaje_total IS NOT NULL AND (puntaje_total < 0 OR puntaje_total > 100)
GROUP BY id_evaluacion;

SELECT 'notificacion.tipo' AS regla, tipo AS valor, COUNT(*) AS cantidad
FROM notificacion WHERE tipo NOT IN ('POSTULACION', 'ATS', 'ENTREVISTA', 'RESULTADO') GROUP BY tipo;

SELECT 'notificacion.canal' AS regla, canal AS valor, COUNT(*) AS cantidad
FROM notificacion WHERE canal NOT IN ('SISTEMA', 'CORREO') GROUP BY canal;

SELECT 'notificacion.estado_envio' AS regla, estado_envio AS valor, COUNT(*) AS cantidad
FROM notificacion WHERE estado_envio NOT IN ('PENDIENTE', 'ENVIADA', 'ERROR') GROUP BY estado_envio;

SELECT 'curriculum_vitae.estado' AS regla, estado AS valor, COUNT(*) AS cantidad
FROM curriculum_vitae WHERE estado NOT IN ('ACTIVO', 'INACTIVO') GROUP BY estado;

SELECT 'detalle_evaluacion.puntaje' AS regla, id_detalle AS valor, COUNT(*) AS cantidad
FROM detalle_evaluacion
WHERE puntaje IS NOT NULL AND (puntaje < 0 OR puntaje > 100)
GROUP BY id_detalle;

SELECT 'entrevista.estado' AS regla, estado AS valor, COUNT(*) AS cantidad
FROM entrevista WHERE estado NOT IN ('PROGRAMADA', 'REPROGRAMADA', 'REALIZADA', 'CANCELADA') GROUP BY estado;

SELECT 'entrevista.modalidad' AS regla, modalidad AS valor, COUNT(*) AS cantidad
FROM entrevista WHERE modalidad NOT IN ('VIRTUAL', 'PRESENCIAL') GROUP BY modalidad;

SELECT 'entrevista.tipo' AS regla, tipo AS valor, COUNT(*) AS cantidad
FROM entrevista WHERE tipo NOT IN ('GENERAL', 'RRHH', 'TECNICA', 'FINAL') GROUP BY tipo;

SELECT 'perfil_candidato.anios_experiencia' AS regla, id_usuario AS valor, COUNT(*) AS cantidad
FROM perfil_candidato WHERE anios_experiencia < 0 GROUP BY id_usuario;

SELECT 'resultado_seleccion.resultado' AS regla, resultado AS valor, COUNT(*) AS cantidad
FROM resultado_seleccion
WHERE resultado NOT IN ('SELECCIONADO', 'NO_SELECCIONADO', 'PENDIENTE')
GROUP BY resultado;
