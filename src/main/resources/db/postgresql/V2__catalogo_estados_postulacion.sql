-- Catálogo completo de estados ATS para PostgreSQL (Neon).
-- Compatible con tablas existentes y también con instalaciones nuevas.
-- ON CONFLICT requiere el UNIQUE(nombre) que ya define la entidad EstadoPostulacion.
INSERT INTO estado_postulacion (nombre, descripcion)
VALUES
    ('RECIBIDA', 'Postulación recibida y pendiente de evaluación.'),
    ('PRESELECCIONADO', 'Candidato preseleccionado por el proceso ATS.'),
    ('DESCARTADO', 'Candidato descartado durante la evaluación.'),
    ('EN_ENTREVISTA', 'Candidato en etapa de entrevistas.'),
    ('SELECCIONADO', 'Candidato seleccionado para la vacante.'),
    ('NO_SELECCIONADO', 'Candidato no seleccionado para la vacante.')
ON CONFLICT (nombre) DO NOTHING;
