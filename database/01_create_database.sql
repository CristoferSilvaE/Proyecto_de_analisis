-- Canvia ATS
-- Este script es opcional: Connector/J puede crear esta base automáticamente
-- si application-dev.yml usa createDatabaseIfNotExist=true.
-- El usuario de MySQL debe tener permiso CREATE DATABASE.

CREATE DATABASE IF NOT EXISTS gestion_talento_ti
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
