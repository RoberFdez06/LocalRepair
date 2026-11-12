@echo off
rem Copia de seguridad y restauracion de la BD (RNF-15).
rem Uso: backup.bat backup            -> crea localrepair_AAAAMMDD_HHMMSS.sql en esta carpeta
rem      backup.bat restore archivo   -> restaura ese archivo
setlocal
set CONTENEDOR=localrepair-db
set BASE=localrepair_db
if "%MYSQL_USER%"=="" (set USUARIO=localrepair) else (set USUARIO=%MYSQL_USER%)
if "%MYSQL_PASSWORD%"=="" (set CLAVE=localrepair_dev) else (set CLAVE=%MYSQL_PASSWORD%)

if "%1"=="backup" goto backup
if "%1"=="restore" goto restore
echo Uso: backup.bat backup ^| restore archivo.sql
exit /b 1

:backup
for /f %%i in ('powershell -NoProfile -Command "Get-Date -Format yyyyMMdd_HHmmss"') do set SELLO=%%i
set ARCHIVO=%~dp0localrepair_%SELLO%.sql
docker exec %CONTENEDOR% mysqldump -u%USUARIO% -p%CLAVE% --single-transaction --routines %BASE% > "%ARCHIVO%"
echo Copia creada: %ARCHIVO%
exit /b 0

:restore
if not exist "%2" (echo Indica un archivo .sql existente & exit /b 1)
docker exec -i %CONTENEDOR% mysql -u%USUARIO% -p%CLAVE% %BASE% < "%2"
echo Restauracion completada desde %2
exit /b 0
