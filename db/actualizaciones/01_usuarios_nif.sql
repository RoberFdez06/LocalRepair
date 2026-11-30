-- Añade el NIF a una base ya creada. Se ejecuta a mano y una sola vez.
-- Una base nueva no lo necesita: db/schema/01_schema.sql ya trae la columna.
-- Las cuentas que ya existen quedan con el NIF a NULL.
-- Desde la raíz del proyecto, en PowerShell o cmd:
--   docker cp db/actualizaciones/01_usuarios_nif.sql localrepair-db:/tmp/01_usuarios_nif.sql
--   docker exec -it localrepair-db sh -c "mysql -ulocalrepair -p localrepair_db < /tmp/01_usuarios_nif.sql"
ALTER TABLE usuarios
    ADD COLUMN nif VARCHAR(15) NULL AFTER email,
    ADD CONSTRAINT uk_usuarios_nif UNIQUE (nif);
