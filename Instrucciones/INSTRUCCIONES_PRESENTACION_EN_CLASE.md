# Instrucciones para preparar la presentación en clase

Este fichero lo lee el asistente del ordenador de clase. Su trabajo es dejar LocalRepair abierto y con datos para que Roberto lo enseñe en la exposición. Fecha: 03/12/2026.

## 1. Cómo hablarle a Roberto
- Frases cortas y palabras simples. Sin relleno.
- Sin paréntesis y sin punto y coma en lo que escribas para él.
- Si algo va a borrar o sustituir datos, pregúntale antes.
- Dile en cada paso qué estás haciendo y si ha salido bien.

## 2. Reglas que no se pueden romper
- No hagas commits ni push. En clase solo se prepara la demo.
- Nunca uses `docker compose down -v`. Borra la base entera.
- No subas ni enseñes `config/config.properties`.
- No cambies código ni documentos del repositorio.

## 3. Qué hay que preparar
La base de prueba con todos sus datos está en `db/demo/localrepair_demo.sql`. Tiene 20 usuarios, 34 averías, 24 presupuestos, 24 citas, 24 pagos, mensajes y notificaciones. Sus 68 fotos están en `db/demo/uploads/averias/`. Todos los datos son inventados.

Este volcado ya trae todas las tablas al día. No hace falta ejecutar los scripts de `db/actualizaciones` ni lanzar `--seed`.

## 4. Pasos

### 4.1 Comprobar lo que hay instalado
```powershell
java -version
mvn -v
docker --version
git --version
```
Hace falta JDK 17 o superior, Maven 3.9 o superior y Docker Desktop abierto. Si falta algo, díselo a Roberto y para. Si Maven no está en el PATH, busca si IntelliJ trae uno antes de rendirte.

### 4.2 Bajar el proyecto
Si no está clonado:
```powershell
git clone https://github.com/RoberFdez06/localrepair.git
cd localrepair
```
Si ya está clonado, entra en la carpeta y haz `git pull`.

### 4.3 Arrancar MySQL
```powershell
docker compose -f docker/docker-compose.yml up -d
docker ps
```
Tiene que salir el contenedor `localrepair-db` en el puerto 3307. Si el puerto está ocupado, pregunta a Roberto antes de cambiar nada. Espera unos 20 segundos la primera vez para que MySQL termine de arrancar.

### 4.4 Cargar la base de prueba
Esto sustituye lo que haya en la base `localrepair_db` de ese ordenador. Pregúntale a Roberto antes.

El script `scripts\restore.ps1` pide escribir `SI` y tu terminal no puede contestar. Usa estos comandos, que hacen lo mismo:
```powershell
docker cp db/demo/localrepair_demo.sql localrepair-db:/tmp/demo.sql
docker exec -e MYSQL_PWD=localrepair_dev localrepair-db sh -c "mysql -ulocalrepair localrepair_db < /tmp/demo.sql"
docker exec localrepair-db rm -f /tmp/demo.sql
```
Comprueba que ha entrado:
```powershell
docker exec -e MYSQL_PWD=localrepair_dev localrepair-db mysql -ulocalrepair localrepair_db -e "SELECT COUNT(*) FROM usuarios; SELECT COUNT(*) FROM solicitudes_averia;"
```
Tiene que salir 20 y 34. Si el último comando da error de conexión, espera unos segundos y repite.

### 4.5 Copiar las fotos
```powershell
New-Item -ItemType Directory -Force uploads\averias
Copy-Item db\demo\uploads\averias\* uploads\averias\
(Get-ChildItem uploads\averias\*.png).Count
```
Tiene que salir 68.

### 4.6 Crear la configuración
Si no existe `config\config.properties`:
```powershell
New-Item -ItemType Directory -Force config
Copy-Item src\main\resources\config\config.properties.example config\config.properties
```
Revisa que tenga estos valores:
```
db.url=jdbc:mysql://localhost:3307/localrepair_db?useUnicode=true&characterEncoding=utf8&serverTimezone=Europe/Madrid
db.user=localrepair
db.password=localrepair_dev
ai.provider=mock
uploads.dir=uploads
```
Con `ai.provider=mock` el asistente de la app responde sin internet y sin clave. Así no falla en clase.

### 4.7 Compilar y abrir la app
```powershell
mvn -q compile
mvn -q exec:java
```
Lanza el segundo comando en segundo plano para no quedarte bloqueado. Se abre la ventana de LocalRepair. No uses `mvn clean` con la app abierta.

## 5. Cuentas para la demo
Todas usan la contraseña `Demo1234!`. En la pantalla de inicio las tarjetas Cliente y Profesional abren un desplegable con todas las cuentas.

| Rol | Correo |
| :--- | :--- |
| Cliente | `cliente@localrepair.es` a `cliente7@localrepair.es` |
| Profesional | `profesional@localrepair.es` y de `profesional2@localrepair.es` a `profesional12@localrepair.es` |
| Administrador | `admin@localrepair.es` |

Hay un caso completo ya hecho que sirve para enseñar el flujo entero. El cliente `cliente4@localrepair.es` pidió arreglar una cerradura. El técnico `profesional4@localrepair.es` mandó un presupuesto de 150 EUR. El cliente lo aceptó y pagó, hay una cita y se mandaron mensajes por el chat.

## 6. Al terminar
Dile a Roberto que todo está listo y qué ha salido bien. Si algo ha fallado, dile qué paso y el error exacto. No intentes arreglos que cambien el código.
