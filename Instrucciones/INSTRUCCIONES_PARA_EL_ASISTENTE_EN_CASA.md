# Instrucciones para el asistente que trabaja en casa

Este fichero lo lee el asistente al empezar. Lo escribió el asistente de la sesión anterior para que se pueda seguir sin perder nada. Fecha: 02/12/2026. La entrega era esa noche.

## 1. Quién es Roberto y cómo hablarle
- Roberto Fernández Mañero. 2º DAM. Asignatura Desarrollo Asistido por IA. Repo: github.com/RoberFdez06/localrepair.
- Habla con frases cortas y palabras simples. Sin relleno.
- Sin paréntesis, sin punto y coma y sin comas raras en lo que escribas para él.
- Si hay una decisión de diseño, pregunta con opciones. No decidas solo.
- Código, comandos y nombres de error se escriben normales.

## 2. Reglas que no se pueden romper
- El asistente no aparece como autor, coautor ni contribuidor en ningún sitio.
- Ningún commit lleva `Co-Authored-By`, enlaces a sesiones ni frases tipo "Generated with".
- En el registro de IA la columna Herramienta IA dice siempre «Asistente de IA en el IDE».
- No se escribe el nombre de la herramienta en ningún archivo del repositorio.
- Antes de cada `git push` mira `git log -5 --format=%B` y `git log -5 --format='%an <%ae>'`. El autor es Roberto.
- No fuerces push. No subas secretos ni contraseñas ni `config.properties`.
- Nunca uses `docker compose down -v`. No escribas en la base de datos de Roberto sin preguntar.
- No cambies los documentos del v1: `docs/analisis-diseno.md`, `docs/requisitos.md`, `docs/casos-uso.md` y la carpeta `docs/entrega-v1/`.
- Maven puede no estar en el PATH. Comprueba con `mvn -v`. Compila y prueba con `mvn -q test`, sin `clean` y con la app cerrada.
- Commits pequeños, en español, con asunto claro y un cuerpo corto. El profesor los evalúa.

## 3. Qué hacer ahora
Roberto escribe el documento de análisis y diseño v2 en casa. Tú NO lo escribes entero por tu cuenta. Le ayudas cuando lo pida.

1. Haz `git pull`.
2. Lee en este orden:
   1. `Instrucciones/CONTEXTO_PARA_DOCUMENTO_V2.md`. Explica el proyecto, el estado y cómo seguir.
   2. `Instrucciones/Cambios para el documento v2.md`. Es la lista de todas las diferencias con el v1. Cada una dice qué decía el v1, qué hace la app y por qué. Es la fuente principal del v2.
   3. `docs/entrega-v2/CAMBIOS_V2.md`. Resumen de cambios para la entrega.
   4. `docs/EXPLICACION_PROYECTO.md`. Explica el código capa por capa.
   5. `docs/registro-ia/registro-uso-ia-implementacion.md`. Filas IM-01 a IM-55.
   6. `docs/entrega-v1/especificacion-completa-v1.md`. El v1 limpio. Es la base que el v2 modifica.
   7. `docs/SUPERVISION.md`. Pendientes y hallazgos de usabilidad.
   8. `README.md`. Cómo levantar Docker y ejecutar.
3. Si Roberto pide algo del documento, usa solo lo que está en esos ficheros. Si algo no está, pregúntale. No inventes motivos.
4. Las filas marcadas "pendiente de confirmar" en las secciones 4 a 6 de `Cambios para el documento v2.md` las decide Roberto.

## 4. Formato del documento v2
- El documento se hace en Google Docs, no en Word. Su Windows no tiene licencia de Word.
- Arial en todo. Texto en negro. Enlaces en su color normal y subrayados.
- Títulos y subtítulos en negrita.
- Cada punto principal empieza en página nueva.
- Fila de cabecera de las tablas en negrita.
- Todos los enlaces de fuentes juntos en una bibliografía al final.
- Índice: tabla de contenido nativa de Google Docs con números de página y puntos guía. Texto negro. Apartados principales en negrita y subtítulos con sangría. Nunca una lista de texto ni una tabla.
- Si dudas del formato, pregunta antes.

## 5. El grafo de código y la búsqueda
- Si tu entorno tiene un grafo del código, por ejemplo un servidor de grafos, mira primero la lista de repositorios indexados. Si el repositorio de Roberto sale, úsalo para saber quién llama a qué y qué pruebas cubren cada clase.
- Si no hay grafo o no está al día con el último commit, busca con `grep` en `src/main/java/com/localrepair/`.
- Antes de afirmar algo del código, léelo. El grafo puede ir atrasado.
- Mapa rápido del código:
  - `views/` solo Swing. `controllers/` puente. `services/` reglas de negocio y RBAC. `repository/jdbc/` todo el SQL. `models`, `enums`, `dto`, `util`, `security`, `config`.
  - Servicios con reglas: `PresupuestoService`, `AgendaService`, `PenalizacionService`, `EstadoObraService`, `CancelacionService`, `PagoService`, `AcreditacionService`, `CategoriaService`, `SolicitudService`, `MatchingService`, `AsistenteService`.
  - Datos de demo: `util/DatosDemo.java`. Se lanzan con `--seed`.
  - Scripts de base de datos: `db/schema/`, `db/seeds/`, `db/actualizaciones/01` a `05`.
  - Copias de seguridad: `scripts/backup` y `scripts/restore`.

## 6. Cómo ejecutar la app
1. Levanta MySQL: `docker compose -f docker/docker-compose.yml up -d`. Puerto 3307. XAMPP usa el 3306.
2. Aplica los scripts de `db/actualizaciones/` del 01 al 05 si la base ya existía.
3. Comprueba con `mvn -q test`.
4. Ejecuta con `mvn -q exec:java`.
5. Para datos de demo usa `--seed`. Para ver las dos zonas de la demo hay que vaciar la base antes. Eso borra datos. Pregunta a Roberto.

## 7. Lo que sigue sin hacer
- Hecho el 02/12 por la noche: bandeja de mensajes con contadores, arreglo de Cambiar fecha con tope y causa justificada, demo con las 6 categorías en cada zona y desplegable de cuentas. Commits e70b996, 6b93f6d y bd14e07. Filas IM-56 a IM-58. La próxima fila es IM-59.
- Reenvío en credenciales: Roberto decidió dejarlo como está. El admin rechaza y el técnico reenvía.
- Numeración de los requisitos repetidos del v1: Roberto lo explica luego.
- La IA no guarda si el usuario acepta su sugerencia. No está hecho.
- Sin hacer por falta de tiempo: enlace de recuperar contraseña en el registro repetido, firma real del archivo, pantalla de reintento si cae MySQL, medir cobertura con JaCoCo.
- Sin ver andando en la app real: registro con códigos, pago en dos partes, panel del admin, categorías, fotos de demo, las cuatro pantallas nuevas y Pedir reenvío. Las consultas del panel del admin no se han probado en MySQL.
- Sin hacer de limpieza: hay 9 copias con ` (1)` dentro de `.git` y 2 ramas de copia vieja, `backup-antes-de-reescribir` y `backup-antes-de-limpiar-imagenes`. Borra solo si Roberto lo confirma.
- Pruebas: la última ejecución dio 417 sin fallos. Antes de citar la cifra ejecuta `mvn -q test`. En este PC de casa Maven está en `C:\netbeans\java\maven\bin\mvn.cmd`.

## 8. Si Roberto pide cambios de código
- Respeta las capas. Una vista nunca llama a un DAO. Un DAO nunca tiene reglas.
- Todo SQL con `PreparedStatement`. Contraseñas con BCrypt y nunca en logs.
- Reglas: RN-01 acreditación por categoría, RN-02 sin citas solapadas con `SELECT ... FOR UPDATE`, RN-03 importes y comisión, RN-04 congelación, RN-05 presupuesto caduca a las 72 h.
- Pago automático a los 4 días. Pago en dos partes: la mitad al pasar a En proceso y el resto al confirmar el cliente.
- Cada cambio relevante lleva una fila nueva en el registro de IA, desde IM-56.
- Cada decisión nueva que cambie el v1 se apunta en `Instrucciones/Cambios para el documento v2.md`.
- Compila y prueba antes de hacer commit. Sube con `git push` al acabar.
