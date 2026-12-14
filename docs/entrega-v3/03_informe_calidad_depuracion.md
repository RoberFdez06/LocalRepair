# Bloque 3. Informe de calidad y depuración

## A. Error corregido: la tasa de aceptación de la IA siempre era del 100 %

### 1. Problema inicial

El panel del administrador muestra la «tasa de aceptación» de las sugerencias de la IA (RF-27). El comportamiento esperado es que baje cuando los usuarios descartan sugerencias. En la demo siempre salía el 100 %.

### 2. Reproducción

- En el volcado de la demo, la única fila de `auditoria_ia` tiene `aceptado_por_usuario = 1`.
- `AuditoriaIADAOJdbc.tasaAceptacion` calcula `AVG(aceptado_por_usuario) * 100`. Si todas las filas valen 1, da 100.
- Se buscó quién escribe un 0 en esa columna con `grep -rn actualizarAceptado src/main`. Solo aparece la definición en el DAO. Ningún servicio ni pantalla la llama.

### 3. Análisis de la IA, sin tocar código

Se pidió al asistente que analizara el problema y no modificara nada. Su respuesta:

1. `AuditoriaIA.aceptadoPorUsuario` nace con valor `true`, así que cada fila se guarda como aceptada.
2. `AsistenteService.auditar` guarda la interacción pero nunca recibe la decisión del usuario.
3. El DAO tiene `actualizarAceptado(idAuditoria, aceptado)`, pero nadie sabe el `idAuditoria` después de guardar, porque `AsistenteService` devuelve un `String` o un `TriajeResultadoDTO` y no el id.
4. Las pantallas no tienen ningún control con el que el usuario diga si le sirvió la sugerencia.

### 4. Causa real

Se comprobó leyendo el código y con la prueba de la sección 5. Es una combinación de dos fallos: el valor por defecto `true` y la ausencia de camino para registrar la decisión. Esta funcionalidad (RF-27) quedó definida pero no cableada.

### 5. Propuesta y corrección

Decisión de Roberto: arreglarlo entero, con servicio y botones en las pantallas.

- `AuditoriaIA.aceptadoPorUsuario` nace en `false`. Una sugerencia sin decisión no cuenta como aceptada.
- Nuevo método `AuditoriaIADAO.marcarUltima(idUsuario, tipo, aceptado)`. Actualiza la última fila de ese usuario y tipo con `UPDATE ... ORDER BY id_auditoria DESC LIMIT 1`. Así no hace falta guardar el id entre pantallas, porque `SolicitudService` y `PresupuestoService` tienen cada uno su propio `AsistenteService`.
- `AsistenteService.registrarDecision(tipo, aceptada)`. Comprueba el rol: el triaje es del cliente y lo demás del profesional.
- Dos controladores nuevos y dos pantallas con los botones «Me sirve» y «No me sirve»: triaje en «Nueva solicitud» y redacción en el formulario de presupuesto.

La prueba se escribió antes que el arreglo. En ese momento no compilaba: faltaba `registrarDecision`.

### 6. Verificación

- `AceptacionIATest`: 5 pruebas que pasan. Usan un DAO en memoria con estado y comprueban la tasa final, que es lo que ve el administrador.
- `IntegracionMySqlTest`: 4 pruebas con MySQL 8.0 real. Comprueban que la nueva consulta funciona y que solo marca la fila del usuario correcto.
- Se ejecutó toda la batería: 469 pruebas sin fallos.
- **No se vio funcionando en la ventana.** Los botones compilan, pero la interfaz no se ha probado a mano en esta entrega.

### 7. Prueba de mutación

Para comprobar que las pruebas detectan el error, se volvió a poner `aceptadoPorUsuario = true` en una copia de trabajo. Resultado: fallaron 2 de las 5 pruebas de `AceptacionIATest` (`unaSugerenciaSinDecisionNoCuentaComoAceptada` y `laDecisionAfectaSoloALaUltimaInteraccion...`) con `expected: <false> but was: <true>`. Se revirtió el cambio y volvieron a pasar.

## B. Análisis estático con SpotBugs

Se usó SpotBugs 4.8.6.6 con esfuerzo máximo y umbral medio, desde Maven. SonarCloud se describe en la sección C.

| Resultado | Cantidad |
|---|---|
| Avisos antes de corregir | 128 |
| Avisos después de corregir | 127 |

| Tipo | Cantidad | Valoración |
|---|---|---|
| `EI_EXPOSE_REP` y `EI_EXPOSE_REP2` | 109 | Descartado. Avisan de que una clase guarda o devuelve una referencia a un objeto mutable. Son los servicios que reciben sus DAO en el constructor, los DTO que son `record` y los modelos. Es la inyección de dependencias que usa el proyecto. |
| `NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE` | 9 | Descartado. Todos son `Path.getFileName()` o `getParent()`, que solo devuelven `null` para una ruta raíz. Ver análisis abajo. |
| `SQL_PREPARED_STATEMENT_GENERATED_FROM_NONCONSTANT_STRING` | 5 | Descartado. Ver informe de seguridad, sección 3. |
| `CT_CONSTRUCTOR_THROW` | 3 | Descartado. Constructores de insignias y de un diálogo de la interfaz. Sin riesgo de seguridad. |
| `MS_EXPOSE_REP` | 1 | Descartado. Es el `SessionManager` singleton, que devuelve su instancia a propósito. |
| `DCN_NULLPOINTER_EXCEPTION` | 1 | **Corregido.** |

### Hallazgo 1: captura de `NullPointerException` (corregido)

`AIServiceClient.triarAveria` leía la respuesta de la IA y capturaba `NullPointerException` junto con las excepciones de formato. Si faltaba un campo, la IA fallaba en silencio por una excepción de programación. Eso oculta errores reales y es una mala práctica.

- Corrección: `parsearTriaje` comprueba que existan `categoria`, `urgencia` y `repuestos` y que `repuestos` sea un array. Si no, lanza un `AIServiceUnavailableException` claro. Ya no se captura `NullPointerException`.
- Verificación: `AIServiceClientTest` con 17 pruebas, de ellas 12 con respuestas nulas, vacías, `null`, no JSON, incompletas y con tipos equivocados. Todas devuelven el error controlado.

### Hallazgo 2: `getFileName()` posiblemente nulo en `FileManager` (descartado)

SpotBugs avisa en `FileManager.guardar` (línea 23), `validar` (43) y `esFoto` (66).

- `Path.getFileName()` solo devuelve `null` para una ruta que no tiene elementos, como `/`.
- `guardar` llama primero a `validar`, que exige `Files.isRegularFile(archivo)`. La raíz no es un fichero normal, así que esa ruta nunca llega a `getFileName()`.
- `esFoto` comprueba `archivo.getFileName() == null` en su primera línea, y aun así el aviso aparece en la línea 66 por cómo analiza SpotBugs la segunda llamada.
- Se descartó como falso positivo. No se añadió código.

### Otros del mismo tipo

`RecuperacionService:122`, `SolicitudService:122`, `FotosDemo:129` y `:131`, `PanelLibroTecnico:134` y `PanelNuevaSolicitud:634` son el mismo patrón: `getParent()` o `getFileName()` de rutas que vienen del sistema de ficheros y no pueden ser la raíz.


## C. Análisis estático con SonarCloud

Proyecto `RoberFdez06_LocalRepair`, analizado con `sonar-maven-plugin` 4.0.0.4121 tras `mvn clean verify`, que genera el informe de JaCoCo. Se hicieron dos análisis. El estado completo, descargado de la API, está en `07_estado_sonarcloud.md`.

| Medida | 1.er análisis | 2.º análisis |
|---|---|---|
| Líneas de código | 26 337 | 26 343 |
| Bugs | 6 | 0 |
| Vulnerabilidades | 1 | 0 |
| Code smells | 6 | 0 |
| Cobertura (JaCoCo) | 20,2 % | 51,0 % sin vistas Swing |
| Duplicación | 0,9 % | 0,9 % |

Hallazgos del primer análisis: `java:S8700` (5, bug), `java:S1845` (6, smell), `java:S5998` (1, bug), `java:S5443` (1, vulnerabilidad).

### Hallazgo 1: `java:S5998`, regex con riesgo de desbordar la pila (corregido)

- Fichero: `Validador.java:14`, patrón `EMAIL`.
- Motivo: el grupo repetido `(\\.[\\w-]+)*` no tiene límite. En Java cada vuelta de un grupo repetido usa pila y un texto muy largo puede dar `StackOverflowError`.
- Valoración: real, de impacto bajo. El correo pasa por un formulario antes de validarse.
- Corrección: la repetición se limita a 10 etiquetas de dominio, `(?:\\.[\\w-]+){0,10}`. Un primer intento, solo con grupo sin captura, no quitó el aviso: el segundo análisis lo confirmó. Los 9 tests de `ValidadorTest` siguen en verde.
- Límite: un correo con más de 11 etiquetas de dominio ya no se acepta. No es un caso real.

### Hallazgo 2: `java:S5443`, directorio temporal compartido (falso positivo revisado)

- Fichero: `FotosDemo.java:95`, `Files.createTempFile("foto-ejemplo-", ".png")`.
- Motivo: SonarCloud avisa de que `/tmp` es escribible por todos.
- Valoración: falso positivo en la práctica. `Files.createTempFile` crea el fichero con permisos 600 en sistemas POSIX y con nombre aleatorio. Se borra en un `finally` y es una imagen de demostración sin datos personales.
- Decisión: no se cambia el código. Se marcó en SonarCloud como falso positivo, con ese comentario.

### Hallazgo 3: `java:S8700`, duración entre fechas sin zona horaria (corregido)

- Ficheros: `CancelacionService:369`, `CeldasAdmin:132`, `AyudaVista:103` y dos tests.
- Motivo: `Duration.between` con `LocalDateTime` no tiene en cuenta el cambio de hora. La noche del cambio, las horas hasta la cita salen con una hora de error, y `CancelacionService` las usa para el porcentaje de penalización.
- Corrección: los dos valores se pasan a `ZonedDateTime` con la zona del sistema antes de restarlos.
- Verificación: los 469 tests siguen en verde, incluidos los de cancelación y penalización.

### Hallazgo 4: `java:S1845`, nombres que solo se diferencian en mayúsculas (corregido)

- Ficheros: `VentanaAcceso`, `Tema`, `PanelMarketplace`, `PanelObraActiva`.
- Motivo: un campo `login` y una constante `LOGIN` se confunden al leer.
- Valoración: es de estilo y no cambia el comportamiento. SonarCloud lo marca BLOCKER por defecto.
- Corrección: se renombraron `vistaLogin`, `vistaRegistro`, `vistaRecuperar`, `CARTA_TABLA`, `ORDEN_PASOS` y `Tema.acento()`. Compila y pasan los 469 tests. Las vistas no se abrieron en una ventana después del cambio.

### Quality Gate y limitaciones

El primer análisis no tenía Quality Gate evaluado. En el segundo falló por la cobertura del código nuevo (4,8 % frente al 80 % exigido), porque casi todos los cambios estaban en vistas Swing sin tests. Se excluyeron las vistas de la métrica de cobertura (`sonar.coverage.exclusions` en el `pom.xml`) y el Quality Gate pasó a **superado**. Esto cambia lo que se mide, no el código: con las vistas incluidas la cobertura sigue siendo del 20 %. Que no queden hallazgos no demuestra que el código esté libre de errores, solo que las reglas de SonarCloud no encuentran más.

### Uso de la IA

El análisis lo lanzó el asistente con un token que dio Roberto. Cada hallazgo se leyó en el código antes de decidir. El primer arreglo de `S5998` no funcionó y se comprobó volviendo a analizar.
