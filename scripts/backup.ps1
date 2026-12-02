# Copia de seguridad completa de localrepair_db (RNF-15).
# Uso: .\scripts\backup.ps1
# Usuario y clave: variables MYSQL_USER y MYSQL_PASSWORD. Si no existen, valores de desarrollo
# (los mismos de config.properties.example).
$ErrorActionPreference = 'Stop'
$contenedor = 'localrepair-db'
$base = 'localrepair_db'
$usuario = if ($env:MYSQL_USER) { $env:MYSQL_USER } else { 'localrepair' }
$clave = if ($env:MYSQL_PASSWORD) { $env:MYSQL_PASSWORD } else { 'localrepair_dev' }

$raiz = Split-Path -Parent $PSScriptRoot
$destino = Join-Path $raiz 'backups'
New-Item -ItemType Directory -Force $destino | Out-Null
$archivo = Join-Path $destino ("localrepair_{0}.sql" -f (Get-Date -Format 'yyyy-MM-dd_HHmm'))

# El volcado se crea dentro del contenedor y se copia después.
# Así PowerShell no toca la codificación del archivo.
docker exec -e "MYSQL_PWD=$clave" $contenedor sh -c "mysqldump -u$usuario --single-transaction --routines $base > /tmp/backup.sql"
if ($LASTEXITCODE -ne 0) {
    Write-Error "No se pudo crear la copia. Comprueba que el contenedor $contenedor está en marcha."
    exit 1
}
docker cp "${contenedor}:/tmp/backup.sql" $archivo
docker exec $contenedor rm -f /tmp/backup.sql
Write-Host "Copia creada: $archivo"
