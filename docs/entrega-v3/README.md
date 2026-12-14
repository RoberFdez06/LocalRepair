# Proyecto Integral III: pruebas y detección de errores

Este directorio recoge lo que pide el Proyecto III. Cada fichero responde a un bloque del enunciado.

| Fichero | Bloque | Contenido |
|---|---|---|
| `01_casos_de_prueba.md` | 1 | Estrategia, 30 casos de prueba con su prueba automática y lo que propuso la IA |
| `02_informe_cobertura.md` | 2C | Informe JaCoCo, capturas y su interpretación |
| `03_informe_calidad_depuracion.md` | 3 | Error corregido paso a paso, prueba de mutación y análisis estático |
| `04_informe_auditoria_seguridad.md` | 4 | Auditoría con evidencias, falsos positivos y correcciones |
| `05_registro_uso_ia.md` | 4 (registro) | Intervenciones de la IA en esta entrega |
| `06_pruebas_ejecutadas.md` | 2 (capturas) | Pruebas pasadas y las más importantes para la seguridad |
| `07_estado_sonarcloud.md` | 3 (análisis estático) | Estado completo del proyecto en SonarCloud, sacado de su API |
| `img/` | | Capturas del informe JaCoCo |

## Cómo ejecutar todo

Hace falta JDK 17 o superior y Maven 3.9 o superior.

Pruebas automáticas, sin base de datos:
```bash
mvn test
```
Salen 469 pruebas. El informe de cobertura queda en `target/site/jacoco/index.html`.

Prueba de integración con MySQL real. Necesita el MySQL de `docker/` en marcha:
```bash
docker compose -f docker/docker-compose.yml up -d
mvn test -Pintegracion
```
Esta prueba crea la base `localrepair_test`, carga el esquema, ejecuta 4 pruebas y la borra. No toca `localrepair_db`. Si la URL no apunta a `localrepair_test`, la clase se salta sola.

Análisis estático con SpotBugs. No hace falta cuenta:
```bash
mvn com.github.spotbugs:spotbugs-maven-plugin:4.8.6.6:spotbugs -Dspotbugs.effort=Max -Dspotbugs.threshold=Medium -Dspotbugs.xmlOutput=true
mvn com.github.spotbugs:spotbugs-maven-plugin:4.8.6.6:gui
```
El segundo comando abre el informe en una ventana.

Análisis con SonarCloud. Ya está hecho (resultados en el informe 03, sección C). Para repetirlo:
1. Entra en https://sonarcloud.io con tu cuenta de GitHub.
2. Pulsa «Analyze new project» y elige el repositorio `LocalRepair`.
3. Copia la clave del proyecto y la organización. Si no son `RoberFdez06_LocalRepair` y `roberfdez06`, cámbialas en las propiedades `sonar.*` del `pom.xml`.
4. Genera un token en «My Account > Security».
5. Ejecuta, con el token en una variable de entorno y sin escribirlo en ningún fichero:
```bash
mvn clean verify org.sonarsource.scanner.maven:sonar-maven-plugin:4.0.0.4121:sonar -Dsonar.token=$SONAR_TOKEN
```
