# Restaura localrepair_db desde un archivo .sql (RNF-15).
# Uso: .\scripts\restore.ps1 backups\localrepair_2026-12-02_1030.sql
param([Parameter(Mandatory = $true)][string]$Archivo)
$ErrorActionPreference = 'Stop'
$contenedor = 'localrepair-db'
$base = 'localrepair_db'
$usuario = if ($env:MYSQL_USER) { $env:MYSQL_USER } else { 'localrepair' }
$clave = if ($env:MYSQL_PASSWORD) { $env:MYSQL_PASSWORD } else { 'localrepair_dev' }

if (-not (Test-Path -PathType Leaf $Archivo)) {
    Write-Error "El archivo $Archivo no existe."
    exit 1
}

Write-Host "Se va a SOBRESCRIBIR la base $base con el contenido de $Archivo."
$respuesta = Read-Host 'Escribe SI para continuar'
if ($respuesta -cne 'SI') {
    Write-Host 'Cancelado. No se ha cambiado nada.'
    exit 1
}

# Se copia el archivo al contenedor para no pasar el texto por la tubería de PowerShell
docker cp (Resolve-Path $Archivo).Path "${contenedor}:/tmp/restore.sql"
docker exec -e "MYSQL_PWD=$clave" $contenedor sh -c "mysql -u$usuario $base < /tmp/restore.sql"
$codigo = $LASTEXITCODE
docker exec $contenedor rm -f /tmp/restore.sql
if ($codigo -ne 0) {
    Write-Error 'La restauración ha fallado.'
    exit 1
}
Write-Host "Restauración completada desde $Archivo"
