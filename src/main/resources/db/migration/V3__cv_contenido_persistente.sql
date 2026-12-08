-- Solo para el perfil dev con MySQL y Flyway.
-- PostgreSQL de Render recibe la columna mediante Hibernate ddl-auto:update.
ALTER TABLE curriculum_vitae ADD COLUMN contenido_pdf LONGBLOB NULL;