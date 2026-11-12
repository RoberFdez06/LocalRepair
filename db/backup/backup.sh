#!/bin/sh
# Copia de seguridad y restauración de la BD (RNF-15).
# Uso: ./backup.sh backup            -> crea db/backup/localrepair_AAAAMMDD_HHMMSS.sql
#      ./backup.sh restore archivo   -> restaura ese archivo
CONTENEDOR=localrepair-db
BASE=localrepair_db
USUARIO=${MYSQL_USER:-localrepair}
CLAVE=${MYSQL_PASSWORD:-localrepair_dev}
DIR=$(dirname "$0")

case "$1" in
  backup)
    ARCHIVO="$DIR/localrepair_$(date +%Y%m%d_%H%M%S).sql"
    docker exec "$CONTENEDOR" mysqldump -u"$USUARIO" -p"$CLAVE" --single-transaction --routines "$BASE" > "$ARCHIVO"
    echo "Copia creada: $ARCHIVO"
    ;;
  restore)
    [ -f "$2" ] || { echo "Indica un archivo .sql existente"; exit 1; }
    docker exec -i "$CONTENEDOR" mysql -u"$USUARIO" -p"$CLAVE" "$BASE" < "$2"
    echo "Restauración completada desde $2"
    ;;
  *)
    echo "Uso: $0 backup | restore archivo.sql"
    exit 1
    ;;
esac
