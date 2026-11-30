-- Añade el adelanto al técnico a una base ya creada. Se ejecuta a mano y una sola vez.
-- Una base nueva no lo necesita: db/schema/01_schema.sql ya trae las columnas.
-- Los pagos que ya existen quedan sin adelanto. Al liberarse el técnico cobra todo el neto.
-- Desde la raíz del proyecto, en PowerShell o cmd:
--   docker cp db/actualizaciones/03_pagos_adelanto.sql localrepair-db:/tmp/03_pagos_adelanto.sql
--   docker exec -it localrepair-db sh -c "mysql -ulocalrepair -p localrepair_db < /tmp/03_pagos_adelanto.sql"
ALTER TABLE pagos
    ADD COLUMN importe_adelanto DECIMAL(8,2) NOT NULL DEFAULT 0.00 AFTER importe_reembolsado,
    ADD COLUMN fecha_adelanto TIMESTAMP NULL DEFAULT NULL AFTER importe_adelanto;
