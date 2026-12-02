# Contexto para escribir el documento de análisis y diseño v2

Este archivo es para quien escriba el documento v2 de LocalRepair. Léelo entero antes de empezar.

Estado a 02/12/2026 por la noche. El código está terminado salvo los pendientes de la sección 7. El documento v2 aún no está escrito.

## 0. Qué leer primero y en qué orden

1. Este archivo.
2. `Instrucciones/Cambios para el documento v2.md`. Empieza por las secciones 12, 13 y 14. Después las 4, 5, 6, 9 y 10.
3. `docs/entrega-v1/especificacion-completa-v1.md`. Es la base del v2.
4. `docs/entrega-v2/CAMBIOS_V2.md`. Decisiones anotadas durante la programación.
5. `docs/registro-ia/registro-uso-ia-implementacion.md`.
6. `docs/refactorizacion/` y `docs/optimizacion/`.
7. `db/schema/01_schema.sql` y `docs/wireframes/`.
8. `docs/EXPLICACION_PROYECTO.md` y `README.md` si hace falta más contexto.

## 0.1. Estado del proyecto a 02/12/2026

Hecho y con commit.
- NIF obligatorio con dígito de control.
- Verificación simulada de correo y teléfono con dos códigos.
- Pago en dos partes. El técnico recibe el 50 % al empezar la obra.
- Panel del administrador con selector de 30 días y 6 meses.
- Fotos de ejemplo en los datos de demo.
- Pantalla de Categorías y comisiones del administrador, commit 87f5ad2.
- Arreglo de la disputa sin pago, commit c5488eb. Si no hay pago, la disputa solo se cierra cancelando la obra sin reembolso.
- Comprobación de la zona del técnico al emitir un presupuesto, CU-14, mismo commit.
- Cambiar contraseña para los tres roles y Mi perfil del cliente, RF-03, commit 02db490. `AuthService.cambiarPassword` ahora lanza `ValidationException` con el campo `actual` o `nueva` y ya no `AccessDeniedException`.
- Cambiar la fecha de una cita, RF-10, RF-18 y CU-11, commit b1fc000.
- Mensajes entre cliente y técnico, RF-31, commit a1a3657.
- Copias de seguridad, RNF-15. Scripts en `scripts/backup` y `scripts/restore` para Windows y Linux, con guía en el README.
- Script `db/actualizaciones/04_categorias_licencia.sql`. Todas las categorías piden licencia.
- Pedir reenvío de un documento, CU-21 E-01. Motivo obligatorio de hasta 200 caracteres, aviso al técnico y auditoría. La acreditación sigue PENDIENTE. El técnico no puede resubir mientras esté pendiente.
- Aviso de avería con el título "Nueva avería en tu zona y categoría".
- Demo con dos zonas, 417 y 410. Manuel vive en 41010. En la zona 410 solo hay fontanero. Para verlo hay que vaciar la base y volver a crear con `--seed`.
- Los datos de demo ya se han cargado con el modo `--seed`.
- Según la última ejecución pasan 401 pruebas. Vuelve a comprobarlo con `mvn -q test` antes de escribir una cifra en el documento.
- Las 4 pantallas nuevas del día están hechas. Categorías, cambiar contraseña con Mi perfil del cliente, cambiar fecha y mensajes.

Todas las pantallas que faltaban ya están programadas. La aplicación no se ha visto andando en pantalla. Nada de lo nuevo se ha visto en la aplicación real.

Límites y pendientes de las pantallas nuevas. Detalle en la sección 14 del archivo de cambios.
- Cambiar fecha. Las franjas son de 1 hora. Una cita de 2 horas puede verse libre y el servicio la rechaza al guardar. El técnico no puede dar causa justificada al reprogramar. No hay límite de veces. No tiene pruebas nuevas.
- Mensajes. El técnico solo entra desde Mis obras. Si el cliente le escribe antes de aceptar su presupuesto, no puede leerlo ni contestar. El servicio no restringe por estado de la solicitud ni del presupuesto. No hay contador de no leídos ni refresco automático.
- El administrador no tiene pantalla de perfil.

## 0.2. Cómo seguir en casa

1. En casa haz `git pull`. Si no tienes el repositorio, clónalo con `git clone https://github.com/RoberFdez06/localrepair.git`.
2. Pon Docker en marcha y levanta MySQL con `docker compose -f docker/docker-compose.yml up -d`.
3. Si la base ya existía, aplica los scripts de `db/actualizaciones`. Son 01 a 05. El 05 es `05_reprogramaciones.sql`. Los comandos exactos están en `README.md`.
4. Copia `src/main/resources/config/config.properties.example` a `config/config.properties`. Ese archivo no se sube a git.
5. Ejecuta las pruebas con `mvn -q test`.
   - Para ver las dos zonas de la demo vacía la base y vuelve a crearla con `--seed`.
6. Ejecuta la app con `mvn -q exec:java`. Para cargar los datos de demo usa `mvn -q exec:java -Dexec.args="--seed"`.
7. En el PC de Roberto Maven no está en el PATH. La ruta es `C:\Users\PC-08\tools\apache-maven-3.9.9\bin\mvn.cmd`.
8. Antes de escribir el documento mira `git log --oneline -10` para ver si hay commits nuevos.
9. Empieza por las secciones 12, 13 y 14 de `Cambios para el documento v2.md`. Los pendientes de decidir con Roberto están en la 14.

## 1. Qué hay que hacer

Escribir el documento de análisis y diseño v2 de LocalRepair. Es la segunda versión del documento v1 de Roberto Fernández Mañero. El v1 estaba escrito antes de programar. El v2 refleja lo que hace la aplicación ya terminada.

- Parte del v1 y corrige lo que cambió.
- Cada cambio tiene su motivo en `Cambios para el documento v2.md`.
- No inventes datos ni motivos. Donde ponga motivo por confirmar con Roberto, déjalo marcado y pregúntale.
- No escribas el nombre de ninguna herramienta o modelo de IA. En el registro de IA la herramienta se llama «Asistente de IA en el IDE».

## 2. Archivos que tienes que leer

| Archivo | Para qué sirve |
|---|---|
| `Instrucciones/Cambios para el documento v2.md` | Lista de todo lo distinto del v1. Es la fuente principal |
| `docs/entrega-v1/especificacion-completa-v1.md` | El v1 completo y limpio. Es la base del v2 |
| `docs/entrega-v1/documento-analisis-diseno-v1.0.md` | El v1 original. No se toca |
| `docs/entrega-v2/CAMBIOS_V2.md` | Decisiones y cambios anotados durante la programación |
| `docs/registro-ia/registro-uso-ia-implementacion.md` | Registro de uso de IA de la implementación |
| `docs/refactorizacion/` y `docs/optimizacion/` | Tres refactorizaciones y tres optimizaciones |
| `docs/EXPLICACION_PROYECTO.md` | Explicación del proyecto para Roberto |
| `docs/wireframes/` | Capturas de pantalla V-01 a V-14 y su README |
| `db/schema/01_schema.sql` | Base de datos actual con 19 tablas |
| `db/actualizaciones/` | Scripts 01 a 05 para bases antiguas |

Todos los ficheros de código están en `src/main/java/com/localrepair`.

## 3. Cómo está organizado el archivo de cambios

`Cambios para el documento v2.md` tiene 14 secciones.

1. Cómo usar el documento.
2. Resumen y los fallos más graves.
3. Lo que no se cumple o se cumple a medias, punto por punto.
4. Lo cambiado respecto al v1.
5. Lo añadido.
6. Lo eliminado o sustituido.
7. Lo que no se ha comprobado.
8. Problemas en los entregables.
9. Las 36 respuestas de Roberto a los motivos.
10. Texto del v1 que hay que corregir en el v2.
11. Anexo con los puntos que sí cumplen.
12. Cambios programados tras las respuestas. NIF, verificación, pago en dos partes, 4 días, zona, matching, licencias, panel, fotos de demo, Categorías, fotos mínimas, disputa sin pago, cambiar contraseña, Mi perfil, cambiar fecha, mensajes, pedir reenvío, copias de seguridad, script de licencias y demo con dos zonas.
13. Diferencias frente al v1. Una tabla por apartado con tres columnas. Qué dice el v1, qué hace la app y por qué.
14. Pendiente y límites conocidos.

Para el v2 usa sobre todo las secciones 4, 5, 6, 9, 10, 12, 13 y 14.

## 4. Orden y formato del documento v2

Mantén el mismo orden de apartados que el v1. Es un documento de entrega de una asignatura.

1. Identificación del proyecto. El nombre es LocalRepair. ChapuApp era el nombre del borrador.
2. Problema y objetivos, usuarios y alcance.
3. Requisitos funcionales.
4. Requisitos no funcionales.
5. Restricciones tecnológicas.
6. Actores y casos de uso, y las seis especificaciones detalladas.
7. Casos límite.
8. Modelo de datos y esquema SQL.
9. Arquitectura y diseño de clases.
10. Diseño de la interfaz.
11. Tecnologías.
12. Registro del uso de IA.
13. Evaluación crítica del uso de IA.
14. Un apartado nuevo con el resumen de cambios frente al v1.
15. Bibliografía con todos los enlaces juntos.

Formato.
- Se entrega en Google Docs. El Windows de Roberto no tiene Word.
- Fuente Arial en todo. Texto en negro. Enlaces con su color normal y subrayados.
- Títulos y subtítulos en negrita.
- Cada punto principal empieza en página nueva.
- La primera fila de cada tabla va en negrita.
- Índice con la tabla de contenido nativa de Google Docs. Con números de página y puntos guía. Apartados principales en negrita y subtítulos con sangría. Nunca una lista de texto ni una tabla.
- El documento no menciona herramientas ni modelos de IA como autores.

## 5. Estilo de escritura

- Frases cortas y simples.
- Sin paréntesis. Sin punto y coma.
- Sin relleno.
- Nombres de dominio en español como en el diseño. `SolicitudAveria`, `Presupuesto`.
- Los números de requisito del v1 se mantienen. Si el v1 repite un número, como RNF-08 y RNF-09, explícalo y propón una numeración nueva.

## 6. Lo más importante que cambió respecto al v1

Todo está detallado en las secciones 12 y 13 del archivo de cambios. Resumen.

- El nombre pasa de ChapuApp a LocalRepair.
- El estado final de la obra es PAGADO y no COBRADO. La cuenta bloqueada es BLOQUEADO y no BLOQUEADO_DEFINITIVO.
- Hay 18 tablas en vez de 12. Se añaden adjuntos, cancelaciones, notificaciones, mensajes, tokens de recuperación y auditoría de administración.
- Columnas nuevas. `nif` en `usuarios`. `telefono` en `profesionales`. `importe_adelanto`, `fecha_adelanto` e `importe_reembolsado` en `pagos`.
- El NIF es obligatorio para cliente y técnico. DNI, NIE o CIF con dígito de control. Único.
- Al registrarse se verifican correo y teléfono con dos códigos simulados.
- El pago se hace en dos partes. El técnico recibe la mitad al empezar la obra. La comisión sale en dos mitades.
- El pago se libera solo a los 4 días si el cliente no confirma ni reclama.
- Cada avería necesita al menos 2 fotos JPG o PNG. El PDF no cuenta como foto.
- El aviso de avería nueva llega solo a técnicos de la categoría y de la zona. La zona es el código postal por los 3 primeros dígitos. No hay radio real en km.
- El matching se calcula en local. El éxito sale de los trabajos reales.
- Todas las categorías piden licencia.
- El panel del administrador tiene selector de 30 días y 6 meses y un gráfico de facturación por meses.
- Hay pantalla de Categorías y comisiones para el administrador.
- Hay cambiar contraseña para los tres roles, Mi perfil del cliente, cambiar fecha de cita y mensajes entre cliente y técnico.
- La IA tiene un simulador para la demo y un modo manual cuando falla.
- Importes en `BigDecimal`. Maven como sistema de build. BCrypt, OpenPDF y `maven-shade` añadidos.
- Controladores agrupados por rol. Conexión con `DriverManager` en vez de un pool.

## 7. Lo que sigue pendiente

Debe aparecer en el v2 como pendiente o como trabajo futuro. El detalle está en la sección 14 del archivo de cambios.
- Mensajes. El técnico solo entra desde Mis obras y no ve lo que el cliente escribe antes de aceptar su presupuesto. El servicio no mira el estado de la solicitud ni del presupuesto. No hay contador de no leídos ni refresco automático. Decisión de Roberto pendiente.
- Cambiar fecha. Franjas de 1 hora, sin causa justificada del técnico y sin límite de reprogramaciones. Decisión de Roberto pendiente.
- El administrador no tiene pantalla de perfil.
- La aceptación de las respuestas de la IA no se guarda.
- Pedir reenvío. El técnico no puede resubir el documento mientras la acreditación esté pendiente. Dos salidas. Dejar cambiar el documento pendiente, o que el administrador rechace y el técnico reenvíe.
- Sin programar. Enlace de recuperar contraseña en el registro repetido, comprobar la firma real del archivo, pantalla de reintento si se pierde MySQL y medida de cobertura con JaCoCo.
- No hay diagrama de clases ni medida de cobertura de pruebas. El diagrama entidad relación está en `docs/modelo-datos/diagrama-er.png`.

Ya hecho el 02/12/2026. La disputa sin pago, la zona al emitir presupuesto, cambiar contraseña, Mi perfil del cliente, cambiar fecha, mensajes, pedir reenvío, copias de seguridad, licencias y demo con dos zonas. Ver 12.12 a 12.20 del archivo de cambios.

Los motivos de lo no programado ya los dio Roberto el 02/12/2026 y están en la sección 13. Son GPS fuera de alcance, sin pantalla de reintento, sin JaCoCo, sin enlace de recuperar en el registro repetido y sin firma real del archivo.

## 8. Lo que no se ha visto en la aplicación real

- Ninguna pantalla nueva ni los scripts de copia. La aplicación no se ha visto andando en pantalla.
- La pantalla del registro con verificación.
- La pantalla del pago en dos partes.
- El panel con selector y gráfico.
- La consulta SQL del panel contra MySQL.
- La API real de IA. Todo se probó con el simulador.

No lo afirmes como probado en el v2.

## 9. Datos del proyecto que puedes usar

- Autor. Roberto Fernández Mañero. Repositorio `github.com/RoberFdez06/localrepair`.
- Asignatura. Desarrollo Asistido por IA, 2.º DAM, curso 2026/27. Entrega Proyecto Integral II, generación, refactorización y optimización.
- Pila. Java 17, Swing con FlatLaf, MySQL 8 por Docker en el puerto 3307, JDBC con `PreparedStatement`, Maven, BCrypt, Gson con `HttpClient`, OpenPDF y JUnit 5.
- Capas. views, controllers, services, repository y models. Más dto, enums, util, security, config y exceptions.
- Reglas de negocio. RN-01 a RN-05 y la política de cancelación RN-07 en `CancelacionService`.
- Según la última ejecución pasan 401 pruebas. Vuelve a comprobarlo con `mvn -q test` antes de escribir una cifra.

## 10. Cosas que debes preguntar a Roberto

- Si queda alguna fila marcada motivo por confirmar con Roberto en la sección 6 o 7 del archivo de cambios.
- Qué hacer con los pendientes de mensajes y de cambiar fecha. Entran en el v2 como límites conocidos o se arreglan antes.
- Cuál de las dos salidas se elige para Pedir reenvío.
- Qué numeración nueva usar para los requisitos repetidos del v1.

## Decisiones tomadas el 02/12 por la noche
- Pedir reenvío se queda como está. El admin rechaza y el técnico reenvía.
- Mensajes arreglado. El técnico habla antes de que le acepten el presupuesto. Hay contador de no leídos y refresco cada 10 segundos. Ver 12.21 del archivo de cambios.
- Cambiar fecha arreglado. Franjas con la duración de la cita. El técnico con causa justificada mueve la cita con menos de 24 horas. Tope de 2 cambios. Tabla nueva `reprogramaciones` y script 05. Ya son 19 tablas. Ver 12.22.
- Demo ampliada. Un técnico de cada categoría en las zonas 417 y 410 y 4 clientes nuevos con averías. Desplegable de cuentas en el inicio de sesión. Basta con volver a lanzar --seed. No hace falta vaciar la base. Ver 12.23.
- El v2 recoge todo lo distinto del v1.

## Lo que sigue abierto
- La numeración de los requisitos repetidos del v1. Roberto lo explica luego.
- La app no se ha visto andando en pantalla. Registro con códigos, pago en dos partes, panel del admin, categorías, fotos de demo, las pantallas nuevas, Pedir reenvío, la bandeja de mensajes, Cambiar fecha y el desplegable de cuentas.
- Antes de citar el número de pruebas ejecuta mvn -q test. La última ejecución dio 417 sin fallos.
- Las filas pendiente de confirmar de las secciones 4 a 6 del documento de cambios las revisa Roberto.
