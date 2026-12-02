# Contexto para escribir el documento de análisis y diseño v2

Este archivo es para quien escriba el documento v2 de LocalRepair. Léelo entero antes de empezar.

Estado a 02/12/2026. El código está casi terminado. Quedan unas pantallas por programar. El documento v2 aún no está escrito.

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
- Pantalla de Categorías y comisiones del administrador.
- Los datos de demo ya se han cargado con el modo `--seed`.
- Hay unas 367 pruebas según Roberto. Vuelve a comprobarlo con `mvn -q test` antes de escribir una cifra.

En curso el 02/12/2026.
- Arreglo de la disputa sin pago.
- Comprobación de la zona del técnico al emitir un presupuesto.
- Pantallas de cambiar contraseña, perfil del cliente, cambiar fecha de cita y mensajes. Pueden quedar pendientes. Pregunta a Roberto cómo quedaron.

## 0.2. Cómo seguir en casa

1. Clona el repositorio con `git clone https://github.com/RoberFdez06/localrepair.git`.
2. Levanta MySQL con `docker compose -f docker/docker-compose.yml up -d`.
3. Si la base ya existía, aplica los scripts de `db/actualizaciones`. Son `01_usuarios_nif.sql`, `02_profesionales_telefono.sql` y `03_pagos_adelanto.sql`. Los comandos exactos están en `README.md`.
4. Copia `src/main/resources/config/config.properties.example` a `config/config.properties`. Ese archivo no se sube a git.
5. Ejecuta las pruebas con `mvn -q test`.
6. Ejecuta la app con `mvn -q exec:java`. Para cargar los datos de demo usa `mvn -q exec:java -Dexec.args="--seed"`.
7. En el PC de Roberto Maven no está en el PATH. La ruta es `C:\Users\PC-08\tools\apache-maven-3.9.9\bin\mvn.cmd`.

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
| `db/schema/01_schema.sql` | Base de datos actual con 18 tablas |
| `db/actualizaciones/` | Scripts 01, 02 y 03 para bases antiguas |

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
12. Cambios programados tras las respuestas. NIF, verificación, pago en dos partes, 4 días, zona, matching, licencias, panel, fotos de demo, Categorías y fotos mínimas.
13. Diferencias frente al v1. Una tabla por apartado con tres columnas. Qué dice el v1, qué hace la app y por qué.
14. Pendiente, no programado.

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
- La IA tiene un simulador para la demo y un modo manual cuando falla.
- Importes en `BigDecimal`. Maven como sistema de build. BCrypt, OpenPDF y `maven-shade` añadidos.
- Controladores agrupados por rol. Conexión con `DriverManager` en vez de un pool.

## 7. Lo que sigue sin programar o en curso

Debe aparecer en el v2 como pendiente o como trabajo futuro si no se termina. Comprueba con Roberto o con `git log` qué quedó hecho.
- Mensajería entre cliente y técnico, RF-31. Puede quedar pendiente.
- Cambiar la fecha de una cita, RF-10, RF-18 y CU-11. Puede quedar pendiente.
- Cambiar la contraseña. Puede quedar pendiente.
- Perfil del cliente, RF-03. Puede quedar pendiente.
- Una disputa sin pago resuelta a favor del técnico deja la obra en PAGADO sin dinero. Se arregla el 02/12/2026.
- Al emitir un presupuesto no se comprueba la zona del técnico, CU-14. Se arregla el 02/12/2026.
- La aceptación de las respuestas de la IA no se guarda.
- No hay diagrama entidad relación ni medida de cobertura de pruebas.

En los cuatro primeros casos los servicios y controladores ya existen. Falta la pantalla.

## 8. Lo que no se ha visto en la aplicación real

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
- Hay unas 367 pruebas según Roberto. Vuelve a comprobarlo con `mvn -q test` antes de escribir una cifra.

## 10. Cosas que debes preguntar a Roberto

- Cada fila marcada motivo por confirmar con Roberto en las secciones 13 y 14 del archivo de cambios.
- Si la tarea de las pantallas que faltan se programa antes de entregar o se deja como futuro.
- Si el script de Albañilería y Pintura con licencia va en `db/actualizaciones`.
- Qué numeración nueva usar para los requisitos repetidos del v1.
