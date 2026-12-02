#!/bin/sh
# Restaura localrepair_db desde un archivo .sql (RNF-15).
# Uso: ./scripts/restore.sh backups/localrepair_2026-12-02_1030.sql
CONTENEDOR=localrepair-db
BASE=localrepair_db
USUARIO=${MYSQL_USER:-localrepair}
CLAVE=${MYSQL_PASSWORD:-localrepair_dev}

if [ -z "$1" ] || [ ! -f "$1" ]; then
  echo "Uso: $0 archivo.sql (el archivo debe existir)" >&2
  exit 1
fi

echo "Se va a SOBRESCRIBIR la base $BASE con el contenido de $1."
printf "Escribe SI para continuar: "
read -r RESPUESTA
if [ "$RESPUESTA" != "SI" ]; then
  echo "Cancelado. No se ha cambiado nada."
  exit 1
fi

if docker exec -i -e MYSQL_PWD="$CLAVE" "$CONTENEDOR" mysql -u"$USUARIO" "$BASE" < "$1"; then
  echo "Restauración completada desde $1"
else
  echo "Error: la restauración ha fallado." >&2
  exit 1
fi
