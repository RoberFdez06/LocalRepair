-- Añade el teléfono del profesional a una base ya creada. Se ejecuta a mano y una sola vez.
-- Una base nueva no lo necesita: db/schema/01_schema.sql ya trae la columna.
-- Los profesionales que ya existen quedan con el teléfono a NULL.
-- Desde la raíz del proyecto, en PowerShell o cmd:
--   docker cp db/actualizaciones/02_profesionales_telefono.sql localrepair-db:/tmp/02_profesionales_telefono.sql
--   docker exec -it localrepair-db sh -c "mysql -ulocalrepair -p localrepair_db < /tmp/02_profesionales_telefono.sql"
ALTER TABLE profesionales
    ADD COLUMN telefono VARCHAR(20) NULL AFTER codigo_postal_base;
