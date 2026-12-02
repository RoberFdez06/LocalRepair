-- Pone requiere_licencia = TRUE en todas las categorías de una base ya creada.
-- Se puede ejecutar varias veces sin problema. Una base nueva ya nace así con db/seeds/01_categorias.sql.
-- Desde la raíz del proyecto, en PowerShell o cmd:
--   docker cp db/actualizaciones/04_categorias_licencia.sql localrepair-db:/tmp/04_categorias_licencia.sql
--   docker exec -it localrepair-db sh -c "mysql -ulocalrepair -p localrepair_db < /tmp/04_categorias_licencia.sql"
UPDATE categorias_servicio SET requiere_licencia = TRUE;
