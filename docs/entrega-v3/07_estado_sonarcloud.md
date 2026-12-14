# Estado del proyecto en SonarCloud

Datos descargados de la API de SonarCloud (proyecto `RoberFdez06_LocalRepair`) tras el segundo análisis, el 14/12/2026. Panel: https://sonarcloud.io/project/overview?id=RoberFdez06_LocalRepair

![Estado en SonarCloud](img/sonarcloud-estado.png)

## Medidas

| Medida | Valor |
|---|---|
| Líneas de código | 26343 |
| Ficheros / clases / funciones | 238 / 305 / 2186 |
| Pruebas ejecutadas | 469 |
| Cobertura (JaCoCo, sin vistas Swing) | 51.0 % |
| Cobertura de líneas | 48.8 % |
| Cobertura de ramas | 58.1 % |
| Bugs | 0 (fiabilidad A) |
| Vulnerabilidades | 0 (seguridad A) |
| Puntos calientes de seguridad | 0 |
| Code smells | 0 (mantenibilidad A) |
| Deuda técnica | 0 min |
| Duplicación | 0.9 % |
| Complejidad ciclomática / cognitiva | 4984 / 2954 |

## Historial de hallazgos

El primer análisis encontró 13 hallazgos. En el segundo quedan 0 abiertos.

| Regla | Tipo | Gravedad | Ubicación | Mensaje | Resultado |
|---|---|---|---|---|---|
| java:S1845 | CODE_SMELL | BLOCKER | src/main/java/com/localrepair/views/auth/VentanaAcceso.java | Rename field "login" to prevent any misunderstanding/clash with field "LOGIN". | Corregido |
| java:S1845 | CODE_SMELL | BLOCKER | src/main/java/com/localrepair/views/auth/VentanaAcceso.java | Rename field "recuperar" to prevent any misunderstanding/clash with field "RECUPERAR". | Corregido |
| java:S1845 | CODE_SMELL | BLOCKER | src/main/java/com/localrepair/views/auth/VentanaAcceso.java | Rename field "registro" to prevent any misunderstanding/clash with field "REGISTRO". | Corregido |
| java:S1845 | CODE_SMELL | BLOCKER | src/main/java/com/localrepair/views/components/Tema.java | Rename method "azul" to prevent any misunderstanding/clash with field "AZUL". | Corregido |
| java:S1845 | CODE_SMELL | BLOCKER | src/main/java/com/localrepair/views/profesional/PanelMarketplace.java | Rename field "tabla" to prevent any misunderstanding/clash with field "TABLA". | Corregido |
| java:S1845 | CODE_SMELL | BLOCKER | src/main/java/com/localrepair/views/profesional/PanelObraActiva.java | Rename field "pasos" to prevent any misunderstanding/clash with field "PASOS". | Corregido |
| java:S5443 | VULNERABILITY | CRITICAL | src/main/java/com/localrepair/util/FotosDemo.java:95 | Make sure publicly writable directories are used safely here. | Falso positivo revisado |
| java:S5998 | BUG | MAJOR | src/main/java/com/localrepair/util/Validador.java | Refactor this repetition that can lead to a stack overflow for large inputs. | Corregido |
| java:S8700 | BUG | MAJOR | src/main/java/com/localrepair/services/CancelacionService.java | Convert these arguments to time zone-aware types before computing a duration between them. | Corregido |
| java:S8700 | BUG | MAJOR | src/main/java/com/localrepair/views/admin/CeldasAdmin.java | Convert these arguments to time zone-aware types before computing a duration between them. | Corregido |
| java:S8700 | BUG | MAJOR | src/main/java/com/localrepair/views/profesional/AyudaVista.java | Convert these arguments to time zone-aware types before computing a duration between them. | Corregido |
| java:S8700 | BUG | MAJOR | src/test/java/com/localrepair/services/PresupuestoServiceTest.java | Convert these arguments to time zone-aware types before computing a duration between them. | Corregido |
| java:S8700 | BUG | MAJOR | src/test/java/com/localrepair/services/RecuperacionServiceTest.java | Convert these arguments to time zone-aware types before computing a duration between them. | Corregido |

## Qué se hizo con cada regla

- `java:S1845` (6): campos y un método con nombre igual a una constante en otras mayúsculas. Se renombraron (`vistaLogin`, `vistaRegistro`, `vistaRecuperar`, `CARTA_TABLA`, `ORDEN_PASOS`, `Tema.acento()`).
- `java:S8700` (5): duración entre fechas sin zona horaria. Ahora se calcula con `ZonedDateTime` y la zona del sistema, en `CancelacionService`, `CeldasAdmin`, `AyudaVista` y dos tests.
- `java:S5998` (1): regex del email con grupo repetido sin límite. Ahora repite como máximo 10 etiquetas de dominio.
- `java:S5443` (1): `createTempFile` en `FotosDemo`. Revisado y marcado como falso positivo con comentario: permisos 600, nombre aleatorio, se borra en `finally`.

## Limitaciones

- La cobertura del 51 % no cuenta las vistas Swing (`sonar.coverage.exclusions` en el `pom.xml`), porque no tienen tests automáticos. Con las vistas incluidas era del 20,2 %. Es una decisión de medida, no una mejora del código: las vistas siguen sin probar.
- Quality Gate: **superado** (fiabilidad, seguridad y mantenibilidad A, cobertura del código nuevo 100 %, duplicación del código nuevo 0 %, hotspots revisados al 100 %). Antes de excluir las vistas fallaba por la cobertura del código nuevo (4,8 % frente al 80 % exigido).
- Que haya 0 hallazgos no significa que el código esté libre de errores. Solo que las reglas de SonarCloud no encuentran más.
