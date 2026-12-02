#!/bin/sh
# Copia de seguridad completa de localrepair_db (RNF-15).
# Uso: ./scripts/backup.sh
# Usuario y clave: variables MYSQL_USER y MYSQL_PASSWORD. Si no existen, valores de desarrollo
# (los mismos de config.properties.example).
CONTENEDOR=localrepair-db
BASE=localrepair_db
USUARIO=${MYSQL_USER:-localrepair}
CLAVE=${MYSQL_PASSWORD:-localrepair_dev}
RAIZ=$(cd "$(dirname "$0")/.." && pwd)
DESTINO="$RAIZ/backups"
ARCHIVO="$DESTINO/localrepair_$(date +%Y-%m-%d_%H%M).sql"

mkdir -p "$DESTINO"
# La clave va por variable de entorno para que no salga en la lista de procesos
if docker exec -e MYSQL_PWD="$CLAVE" "$CONTENEDOR" \
    mysqldump -u"$USUARIO" --single-transaction --routines "$BASE" > "$ARCHIVO"; then
  echo "Copia creada: $ARCHIVO"
else
  rm -f "$ARCHIVO"
  echo "Error: no se pudo crear la copia. Comprueba que el contenedor $CONTENEDOR está en marcha." >&2
  exit 1
fi
