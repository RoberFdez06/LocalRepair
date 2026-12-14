# Bloque 4. Informe de auditoría de seguridad

## 1. Preparación

Se dio al asistente de IA este contexto antes de empezar.

- **Finalidad.** LocalRepair es una aplicación de escritorio para averías del hogar. Los clientes publican averías, los técnicos acreditados envían presupuestos y el administrador valida licencias y media en las disputas.
- **Arquitectura y tecnologías.** Java 17, Swing con FlatLaf, capas vista, controlador, servicio y DAO. MySQL 8 en Docker con JDBC y sin ORM. Contraseñas con BCrypt. IA externa opcional por HTTPS.
- **Usuarios.** Cliente, profesional y administrador. El control de roles se hace en los servicios con `Rbac.exigirRol` y `Rbac.exigirPropietario`.
- **Componentes revisados.** `AuthService`, `Rbac`, `SessionManager`, los DAO JDBC, `FileManager`, `AsistenteService` con el cliente de IA y el anonimizador, `RecuperacionService`, la configuración (`AppConfig`, `config.properties.example`, `docker-compose.yml`) y las dependencias del `pom.xml`.
- **Restricciones dadas al asistente.** No modificar ficheros durante la auditoría. Aportar evidencia concreta de cada hallazgo. No inventar problemas. No usar datos ni credenciales reales.

La corrección de los problemas confirmados se hizo después, de forma separada, con pruebas.

## 2. Aspectos revisados

| Aspecto | Resultado |
|---|---|
| Validación de datos | Sin hallazgo grave. Todo texto pasa por `Validador`. `FileManager` comprueba extensión, tamaño y firma del contenido, y que el destino quede dentro de `uploads/`. Hay un hallazgo menor: la contraseña solo exige 8 caracteres (H4). |
| Inyecciones | Sin hallazgo. Las 5 alertas de SpotBugs son falsos positivos. Ver sección 4. |
| Autenticación y autorización | Un hallazgo medio, corregido (H1). Dos menores (H4 y H5). La autorización por propietario está bien aplicada. |
| Secretos y credenciales | Sin secretos en el repositorio. Un hallazgo menor sobre el token simulado (H3). |
| Manejo de errores | Sin hallazgo. Ver sección 5. |
| Dependencias y configuración | Un hallazgo medio de configuración, corregido (H2). Las dependencias no se pudieron comprobar contra una base de CVE (H6). |

## 3. Hallazgos

| ID | Problema | Ubicación | Evidencia | Gravedad | Consecuencia | Solución | Verificación | Estado |
|---|---|---|---|---|---|---|---|---|
| H1 | Sin límite de intentos fallidos en el inicio de sesión | `AuthService.login` | El método comprobaba correo y contraseña y lanzaba `AccessDeniedException` en cada fallo, sin contar ni bloquear. Un atacante con acceso a la ventana de login podía probar contraseñas sin límite. BCrypt de coste 12 frena cada intento pero no los limita. | Media | Fuerza bruta contra cuentas con contraseña débil, incluida la del administrador. | 5 fallos seguidos bloquean ese correo 5 minutos. El contador es por correo normalizado, también cuenta los correos inexistentes y se borra con un acierto. | 7 pruebas nuevas en `AuthServiceTest`. Se escribieron antes y no compilaban. Ahora pasan. | **Corregido** |
| H2 | MySQL expuesto en todas las interfaces de red con claves de desarrollo | `docker/docker-compose.yml` | `ports: - "${MYSQL_PORT:-3307}:3306"` publica el puerto en `0.0.0.0`. Las claves por defecto son `root_dev` y `localrepair_dev`. En una red compartida, como la del aula, cualquiera podía conectarse. | Media | Lectura o borrado de toda la base desde otro equipo de la red. | Publicar solo en `127.0.0.1`. | `docker compose config` muestra `host_ip: 127.0.0.1`. La app sigue conectando a `localhost:3307`. | **Corregido** |
| H3 | Código de recuperación escrito en un fichero | `RecuperacionService.enviarCorreoSimulado` | El token de 30 minutos se añade en claro a `logs/correo_simulado.txt`. No va a `localrepair.log`. Es la simulación del correo, porque la app no envía correo real. `logs/*` está en `.gitignore`. | Baja | Quien lea el fichero local puede usar el código. Es una simulación documentada. | Aceptado para la demo. En producción se sustituye por un envío SMTP y no se escribe el token. | Comprobado con `git check-ignore logs/correo_simulado.txt`. | **Aceptado** |
| H4 | Política de contraseña mínima | `AuthService.validarPassword` | Solo exige 8 caracteres como mínimo y 71 bytes como máximo. No pide mezcla de tipos. | Baja | Contraseñas débiles como `12345678`. Se mitiga con H1. | Decisión de producto: no se cambia en esta entrega. Si se quisiera, exigir una lista de contraseñas comunes. | | **Recomendación** |
| H5 | Diferencia de tiempo entre correo inexistente y contraseña incorrecta | `AuthService.login` | Si el correo no existe se responde sin calcular BCrypt. Si existe, BCrypt tarda unos cientos de milisegundos. Los mensajes son idénticos. | Baja | Se puede deducir por el tiempo qué correos están registrados. | No se corrige. Es una app de escritorio y el límite de H1 ya cuenta los correos inexistentes. | Prueba `unCorreoQueNoExisteSeLimitaIgualYNoDelataQueNoEstaRegistrado`. | **Aceptado** |
| H6 | Dependencias sin comprobar contra una base de vulnerabilidades | `pom.xml` | Versiones: `mysql-connector-j` 8.4.0, `gson` 2.11.0, `openpdf` 1.3.43, `flatlaf` 3.5.4, `bcrypt` 0.10.2, JUnit 5.11.3 y Mockito 5.14.2. | No valorable | No se pudo consultar ninguna base de avisos desde el entorno de la IA. | Se añadió `.github/dependabot.yml` para avisos semanales. Queda pendiente pasar OWASP Dependency-Check en el PC. | | **Pendiente** |

### Falsos positivos y descartes

- **Cinco alertas de SpotBugs por SQL generado con texto** (`SQL_PREPARED_STATEMENT_GENERATED_FROM_NONCONSTANT_STRING`). Se leyó cada una. Todas unen solo marcadores `?` o fragmentos fijos con `StringBuilder`, y los valores del usuario entran con `setObject` o `setInt`. Son `CitaDAOJdbc.contarCitasPorProfesionalEntre`, `ContactoObraDAOJdbc.listarPorCitas`, `SolicitudDAOJdbc.listarMarketplace`, `.listarPorEstadoYProfesional` y `.listarTrabajosDeProfesionales`. La más sensible es el marketplace, con filtros opcionales: el texto libre se pasa como parámetro y solo se añade `LIKE ?` a la consulta.

## 4. Inyección SQL

Evidencia de que todo el acceso a datos usa consultas parametrizadas:

- Una búsqueda de `prepareStatement(` en `src/main/java` devuelve solo llamadas con una variable `sql` o la constante `SQL_DETALLE`. No hay `Statement` con texto montado: no existen `createStatement` ni `executeQuery("...")` en el código de producción.
- La prueba `AuthServiceTest.loginConInyeccionSqlNuncaAbreSesion` y `registroConInyeccionSqlEnElEmailSeRechazaPorValidacion` comprueban que el texto de inyección se rechaza por validación antes de llegar al DAO.

## 5. Manejo de errores y datos sensibles

- `Resultado.ejecutar` convierte las excepciones de dominio en su mensaje en español y las inesperadas en «Ha ocurrido un error inesperado», sin trazas ni SQL. En el log solo escribe el nombre de la clase de la excepción.
- `AcreditacionService.revisar` hace lo mismo: lanza «No se pudo guardar la revisión» y no el texto del error interno. La prueba `siFallaLaNotificacionTodoSeDeshaceYElErrorNoFiltraDetallesInternos` lo verifica con un mensaje de MySQL simulado.
- Las contraseñas no se escriben en logs. Los mensajes de login registran el id del usuario y no el correo ni la contraseña. Las contraseñas se guardan con BCrypt.
- La auditoría de IA no guarda el texto del usuario. Lo comprueban `laAuditoriaNoGuardaElTextoDelUsuarioSoloUnResumen` y `IntegracionMySqlTest.laAuditoriaGuardaElTextoConAcentosYNoElTextoDelUsuario`.

## 6. Secretos

- `config/config.properties` y `.env` están en `.gitignore`. Solo se versiona `config.properties.example`.
- La clave de la IA se lee de una variable de entorno o de `config.properties`. El cliente de IA solo envía la clave si la URL es HTTPS (`AIServiceClientTest.sinHttpsLaIANoSeUsaNiSeEnviaLaClave`).
- Las claves `root_dev` y `localrepair_dev` aparecen en `docker-compose.yml`, `README.md`, los scripts de copia y en la prueba de integración. Son claves de desarrollo de una base local de datos inventados. Con H2 ya no se publican fuera del propio ordenador.
- El volcado `db/demo/localrepair_demo.sql` contiene hashes BCrypt de la contraseña de demostración `Demo1234!`. Los datos de las cuentas son inventados.

## 7. Qué corregir después

1. Ejecutar OWASP Dependency-Check o activar Dependabot en GitHub (H6).
2. Decidir si se endurece la política de contraseñas (H4).
3. Sustituir el correo simulado por envío real antes de usar la app con personas reales (H3).
