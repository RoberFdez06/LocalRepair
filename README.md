# LocalRepair - Plataforma de Gestión de Servicios de Campo y Reparaciones del Hogar

LocalRepair es una plataforma integral de gestión de servicios de campo (*Field Service Management*) que conecta a clientes que requieren reparaciones u obras en el hogar con profesionales cualificados de su zona geográfica. 

La solución combina un comparador de presupuestos, gestión de agenda interactiva sin solapamientos, expediente e historial técnico digital por propiedad (Libro Técnico de la Vivienda) y un motor de asistencia con Inteligencia Artificial que automatiza el triaje de incidencias, la recomendación de técnicos por cercanía y reputación, y la asistencia en la redacción de propuestas comerciales.

---

## Índice

1. [Descripción General](#descripción-general)
2. [Módulos del Sistema](#módulos-del-sistema)
3. [Arquitectura del Software](#arquitectura-del-software)
4. [Pila Tecnológica](#pila-tecnológica)
5. [Modelo de Datos](#modelo-de-datos)
6. [Reglas de Negocio Principales](#reglas-de-negocio-principales)
7. [Estructura del Código Fuente](#estructura-del-código-fuente)
8. [Requisitos e Instalación Local](#requisitos-e-instalación-local)
9. [Pruebas y Calidad](#pruebas-y-calidad)

---

## Descripción General

El proyecto resuelve dos problemáticas fundamentales del sector de reformas y reparaciones del hogar:
* **Para los clientes:** Dificultad para encontrar mano de obra verificada, falta de transparencia en presupuestos y la pérdida de historial de mantenimiento de sus viviendas.
* **Para los profesionales:** Ineficiencia en la captación de clientes locales, pérdidas de tiempo en la elaboración de propuestas y conflictos de agenda o solapamientos de citas.

Además, el sistema integra un motor de reglas administrativas que mitiga la mala praxis mediante validación de licencias oficiales, retención temporal de pagos (*escrow*) y sanciones disciplinarias automáticas por bajas calificaciones o cancelaciones injustificadas.

---

## Módulos del Sistema

### 1. Módulo de Clientes (Solicitantes)
* **Gestión de Propiedades:** Registro y administración de inmuebles vinculados al cliente.
* **Publicación de Averías:** Registro de incidencias con descripción, grado de urgencia (NORMAL, URGENTE_24H, EMERGENCIA) y adjuntos multimedia.
* **Comparador de Presupuestos:** Interfaz visual en tarjetas para evaluar propuestas desglosadas por horas, precio/hora, repuestos y reputación del técnico.
* **Reserva de Citas y Pagos:** Selección de franja horaria disponible y registro de transacciones con retención de fondos (*escrow*). El técnico recibe la mitad de su parte al empezar la obra. El resto se le paga cuando el cliente da su conformidad o, si no dice nada, a los 4 días de terminar.
* **Libro Técnico de la Vivienda:** Expediente cronológico de intervenciones, profesionales intervinientes y piezas sustituidas por inmueble.
* **Valoraciones y Reseñas:** Evaluación de 1 a 5 estrellas restringida a intervenciones finalizadas.

### 2. Módulo de Profesionales (Técnicos)
* **Perfil Operativo y Cobertura:** Configuración de tarifa base/hora, radio de acción en kilómetros, código postal de origen y especialidades.
* **Marketplace de Trabajos:** Tablero interactivo con filtros por categoría, urgencia y proximidad.
* **Generador de Presupuestos:** Herramienta de cálculo automatizado de costes y desglose formal de mano de obra y materiales.
* **Agenda e Itinerario:** Calendario de intervenciones con bloqueo automático anti-solapamientos.
* **Ciclo de Vida de la Obra:** Máquina de estados completa (`ACEPTADO` -> `EN_CAMINO` -> `EN_PROCESO` -> `PENDIENTE_REPUESTO` -> `FINALIZADO` -> `PAGADO`).

### 3. Módulo de Inteligencia Artificial
* **Triaje y Categorización:** Análisis del texto descriptivo para inferir categoría técnica, urgencia y repuestos preliminares.
* **Algoritmo de Matching:** Recomendación de los 3 profesionales más aptos considerando cercanía, puntuación media y disponibilidad.
* **Asistente de Presupuestos:** Conversión de notas borrador esquemáticas del técnico en propuestas comerciales profesionales.
* **ServiBot:** Chatbot de consulta técnica para normativas, diagramas de montaje y diagnósticos.

### 4. Módulo de Administración y Negocio
* **Verificación de Credenciales:** Validación manual de certificaciones y licencias aportadas por técnicos por categoría.
* **Gestión de Categorías y Comisiones:** Configuración de oficios y porcentajes de comisión de la plataforma.
* **Penalizaciones Automáticas:** Motor disciplinario para la congelación preventiva de cuentas por bajo rendimiento o cancelaciones.
* **Dashboard Analítico e Inspección IA:** Métricas de negocio y registro de auditoría anonimizado de interacciones con IA.

---

## Arquitectura del Software

El sistema sigue una **Arquitectura en Capas Desacopladas (MVC + DAO)**, garantizando la separación estricta de responsabilidades:

```
+-------------------------------------------------------------+
|               Capa de Presentación / UI                    |
|             (Java Swing + FlatLaf Look&Feel)                |
+-------------------------------------------------------------+
                              |
                              v
+-------------------------------------------------------------+
|                 Capa de Controladores                       |
|         (SolicitudController, AgendaController, etc.)       |
+-------------------------------------------------------------+
                              |
                              v
+-------------------------------------------------------------+
|                Capa de Servicios / Negocio                  |
|    (PresupuestoService, AgendaService, PenalizacionService) |
+-------------------------------------------------------------+
                 |                           |
                 v                           v
+-------------------------------+ +---------------------------+
|    Capa de Acceso a Datos     | |   Cliente API REST IA     |
|      (JDBC Nativo / DAO)      | |   (HttpClient + Gson)     |
+-------------------------------+ +---------------------------+
                 |
                 v
+-------------------------------+
|    Base de Datos Relacional   |
|        (MySQL 8.0 InnoDB)     |
+-------------------------------+
```

* **Presentación (`views`):** Formularios, tableros y comparadores creados en Java Swing. No contienen lógica de negocio.
* **Controladores (`controllers`):** Capturan eventos de usuario, invocan servicios de dominio y gestionan el flujo de las vistas.
* **Servicios (`services`):** Encapsulan todas las Reglas de Negocio (RN-01 a RN-04), orquestan transacciones y aplican políticas de seguridad.
* **Acceso a Datos (`repository/dao`):** Clases DAO que ejecutan consultas SQL relacionales con `PreparedStatement` y manejan bloqueos explícitos (`SELECT ... FOR UPDATE`).
* **Modelo (`models`):** Entidades POJO que transportan la información entre todas las capas.

---

## Pila Tecnológica

| Componente | Tecnología | Justificación |
| :--- | :--- | :--- |
| **Lenguaje de Programación** | Java 17 LTS | Estabilidad, rendimiento en JVM, soporta Records, Bloques de Texto y Tipado Inferido. |
| **Interfaz Gráfica (GUI)** | Java Swing + FlatLaf | Aplicación de escritorio nativa con diseño moderno y soporte de temas (Dark Slate). |
| **Base de Datos** | MySQL 8.0 (InnoDB) | Soporte estricto de transacciones ACID, integridad referencial y bloqueos a nivel de fila. |
| **Conexión a BD** | JDBC Nativo (`java.sql`) | Consultas preparadas directas contra inyección SQL sin sobrecarga de ORMs pesados. |
| **Cliente REST / JSON** | Java `HttpClient` + Gson | Comunicación HTTP/2 asíncrona/síncrona con servicios externos de IA y formateo JSON. |
| **Exportación a PDF** | OpenPDF | Expediente de la vivienda y factura simplificada del libro técnico. |
| **Construcción** | Maven | Dependencias, compilación, pruebas y ejecución con `mvn exec:java`. |
| **Pruebas Unitarias** | JUnit 5 | Cobertura de pruebas en la capa de servicios y verificación de reglas de negocio. |
| **Control de Versiones** | Git + GitHub | Gestión de ramas, trazabilidad de código y colaboración. |
| **Entorno Local** | Docker + Portainer | Despliegue en contenedor aislado de la base de datos MySQL 8.0. |

---

## Modelo de Datos

El esquema relacional está compuesto por 12 tablas interconectadas en MySQL sobre el motor InnoDB:

1. **`usuarios`**: Entidad base para autenticación y RBAC (`id_usuario`, `email`, `password_hash`, `rol`, `activo`).
2. **`clientes`**: Extensión de datos de cliente (`id_cliente`, `telefono`, `direccion_principal`).
3. **`profesionales`**: Extensión técnica (`id_profesional`, `tarifa_hora_base`, `radio_cobertura_km`, `puntuacion_media`, `estado_cuenta`).
4. **`viviendas`**: Propiedades vinculadas a los clientes (`id_vivienda`, `id_cliente`, `alias`, `direccion`, `codigo_postal`).
5. **`categorias_servicio`**: Oficios técnicos (`id_categoria`, `nombre_categoria`, `porcentaje_comision`, `requiere_licencia`).
6. **`acreditaciones_profesional`**: Certificaciones del técnico (`id_acreditacion`, `id_profesional`, `id_categoria`, `estado_validacion`).
7. **`solicitudes_averia`**: Registro de incidencias (`id_solicitud`, `id_cliente`, `id_vivienda`, `urgencia`, `estado_solicitud`).
8. **`presupuestos`**: Propuestas económicas (`id_presupuesto`, `id_solicitud`, `horas_estimadas`, `importe_total`, `comision_plataforma`).
9. **`citas`**: Reservas de agenda (`id_cita`, `id_presupuesto`, `fecha_intervencion`, `hora_inicio`, `hora_fin`).
10. **`valoraciones`**: Reseñas de clientes (`id_valoracion`, `id_solicitud`, `puntuacion`, `comentario`).
11. **`pagos`**: Control de fondos y retenciones (`id_pago`, `id_presupuesto`, `importe_bruto`, `comision_retenida`, `estado_pago`, `importe_adelanto`, `fecha_adelanto`).
12. **`auditoria_ia`**: Trazabilidad de interacción con IA (`id_auditoria`, `tipo_operacion`, `prompt_anonimizado`, `respuesta_ia`).

---

## Reglas de Negocio Principales

* **RN-01 (Acreditación Obligatoria):** Un profesional solo puede emitir presupuestos en categorías donde su documentación haya sido revisada y aprobada (`VALIDADO`) por un administrador.
* **RN-02 (Prevención de Solapamientos):** El sistema bloquea reservas de citas en franjas coincidentes para un mismo técnico mediante transacciones ACID (`SELECT ... FOR UPDATE`).
* **RN-03 (Cálculo Financiero):** 
  $$\text{Importe Total} = (\text{Horas Estimadas} \times \text{Tarifa Hora}) + \text{Coste Materiales}$$
  $$\text{Comisión Plataforma} = \text{Importe Total} \times \% \text{Comisión Categoría}$$
* **RN-04 (Penalización Automática):** Si un técnico acumula 3 valoraciones consecutivas inferiores a 2.0 estrellas o 2 cancelaciones injustificadas en 7 días, su cuenta pasa automáticamente a `CONGELADO_REVISION`.
* **RN-05 (Caducidad de Presupuestos):** Los presupuestos emitidos tienen una validez de 72 horas antes de pasar a estado `CADUCADO`.
* **RNF-02 (Privacidad RGPD en IA):** Exclusión o anonimización de cualquier dato personal identificativo (PII) antes de enviar peticiones a APIs externas de IA.
* **RNF-14 (Degradación Elegante):** Si la API de IA no responde en menos de 5 segundos, el sistema permite continuar el flujo de trabajo en modo manual sin interrumpir al usuario.

---

## Estructura del Código Fuente

```
src/main/java/com/localrepair/
├── App.java                 # Arranque: config, conexión, servicios, controladores y ventana de acceso
├── config/                  # AppConfig (config.properties), Database (JDBC), LoggerConfig
├── controllers/             # Puente vista-servicio: AuthController, ClienteController, ProfesionalController, AdminController
├── dto/                     # Objetos de transferencia entre capas (PresupuestoDTO, RecomendacionDTO, ...)
├── enums/                   # Estados, roles y niveles de urgencia
├── exceptions/              # Excepciones de dominio (UnaccreditedProfessionalException, AgendaConflictException, ...)
├── models/                  # Entidades POJO (Usuario, Cliente, Profesional, SolicitudAveria, Presupuesto, Cita, ...)
├── repository/              # Interfaces DAO
│   └── jdbc/                # Implementaciones JDBC con PreparedStatement y JdbcUtils
├── security/                # SessionManager (sesión y expiración) y Rbac (control de roles)
├── services/                # Reglas de negocio RN-01 a RN-05, máquina de estados, matching, PDF
│   └── ai/                  # Cliente de IA (HTTP y mock), Anonimizador, fábrica de proveedor
├── util/                    # Validador, FileManager, DatosDemo con el modo --seed y fotos de ejemplo
└── views/                   # Swing + FlatLaf
    ├── auth/                # Login, registro y recuperar contraseña
    ├── cliente/             # Viviendas, solicitudes, comparador, agenda, pago, libro técnico
    ├── profesional/         # Marketplace, presupuesto, agenda, obra activa, ServiBot
    ├── admin/               # Acreditaciones, cuentas, categorías, disputas, dashboard
    └── components/          # Tema, tarjetas, insignias, diálogos, iconos vectoriales
db/
├── schema/01_schema.sql     # Esquema MySQL (se carga solo al crear el contenedor)
├── seeds/01_categorias.sql  # Categorías de servicio y comisiones
└── backup/                  # backup.sh y backup.bat
docker/docker-compose.yml    # MySQL 8.0
docs/                        # Análisis y diseño, wireframes, cambios del v2, registro de IA, refactorizaciones y optimizaciones
```

---

## Requisitos e Instalación Local

### Requisitos Previos
* **JDK 17** o superior.
* **Maven 3.9** o superior.
* **Docker y Docker Compose** para la base de datos MySQL 8.0.

### Pasos de Configuración

1. **Clonar el repositorio:**
   ```bash
   git clone https://github.com/RoberFdez06/localrepair.git
   cd localrepair
   ```

2. **Levantar MySQL con Docker.** La primera vez crea las tablas y carga las categorías solas:
   ```bash
   docker compose -f docker/docker-compose.yml up -d
   ```
   MySQL queda en el puerto **3307** para no chocar con otro MySQL local, como el de XAMPP. Se cambia con la variable `MYSQL_PORT`. Las contraseñas de desarrollo por defecto se cambian con `MYSQL_ROOT_PASSWORD` y `MYSQL_PASSWORD`.

   **Si ya tenías la base creada de antes**, ejecuta los scripts de `db/actualizaciones` que te falten, en orden. Cada uno se hace una sola vez y no borra datos. Una base nueva no los necesita.

   * `01_usuarios_nif.sql` añade la columna `nif`. Sin ella fallan el inicio de sesión y el registro.
   * `02_profesionales_telefono.sql` añade la columna `telefono` a los profesionales. Sin ella fallan el registro y el inicio de sesión de los técnicos y las pantallas que cargan un profesional. Los técnicos que ya existen quedan sin teléfono.
   * `03_pagos_adelanto.sql` añade a los pagos el adelanto que recibe el técnico al empezar la obra. Sin él fallan el pago, el avance de las obras y las disputas. Los pagos que ya existen quedan sin adelanto.
   * `04_categorias_licencia.sql` marca todas las categorías como que exigen licencia. Se puede repetir sin problema.
   * `05_reprogramaciones.sql` crea la tabla `reprogramaciones`. Sin ella falla Cambiar fecha. Guarda cada cambio de fecha para el tope de 2 cambios por cita y la causa justificada del técnico.

   Con el contenedor en marcha, ejecuta estos comandos en PowerShell o en cmd desde la raíz del proyecto:
   ```powershell
   docker cp db/actualizaciones/01_usuarios_nif.sql localrepair-db:/tmp/01_usuarios_nif.sql
   docker exec -it localrepair-db sh -c "mysql -ulocalrepair -p localrepair_db < /tmp/01_usuarios_nif.sql"
   docker cp db/actualizaciones/02_profesionales_telefono.sql localrepair-db:/tmp/02_profesionales_telefono.sql
   docker exec -it localrepair-db sh -c "mysql -ulocalrepair -p localrepair_db < /tmp/02_profesionales_telefono.sql"
   docker cp db/actualizaciones/03_pagos_adelanto.sql localrepair-db:/tmp/03_pagos_adelanto.sql
   docker exec -it localrepair-db sh -c "mysql -ulocalrepair -p localrepair_db < /tmp/03_pagos_adelanto.sql"
   docker cp db/actualizaciones/04_categorias_licencia.sql localrepair-db:/tmp/04_categorias_licencia.sql
   docker exec -it localrepair-db sh -c "mysql -ulocalrepair -p localrepair_db < /tmp/04_categorias_licencia.sql"
   docker cp db/actualizaciones/05_reprogramaciones.sql localrepair-db:/tmp/05_reprogramaciones.sql
   docker exec -it localrepair-db sh -c "mysql -ulocalrepair -p localrepair_db < /tmp/05_reprogramaciones.sql"
   ```
   Los comandos `docker exec` piden la contraseña del usuario de la base. Por defecto es `localrepair_dev`. Si cambiaste `MYSQL_USER` o `MYSQL_PASSWORD`, usa los tuyos.

3. **Crear la configuración local.** Copia el ejemplo a `config/config.properties` en la raíz del proyecto (este archivo está ignorado por git) y ajusta los valores:
   ```bash
   mkdir config
   cp src/main/resources/config/config.properties.example config/config.properties
   ```
   * `db.url`, `db.user` y `db.password`: conexión a MySQL. Deben coincidir con las del contenedor.
   * `ai.provider`: `mock` (respuestas de prueba sin clave), `http` (API externa con `ai.baseUrl` y `ai.apiKey`, solo HTTPS) o `none` (siempre modo manual).
   * `ai.timeoutSeconds`: tiempo máximo de espera a la IA. Por defecto 5 s. Si se supera, se sigue en modo manual.
   * Cada clave se puede sustituir por una variable de entorno, por ejemplo `DB_PASSWORD` o `AI_APIKEY`.

4. **Cargar los datos de demostración (opcional):**
   ```bash
   mvn -q exec:java -Dexec.args="--seed"
   ```
   Deja también 2 fotos de ejemplo, dibujadas por la app, en cada avería de demo. Se puede lanzar otra vez y solo añade lo que falte.

   La demo tiene dos zonas, la 417 y la 410. Cada zona tiene un técnico de cada una de las 6 categorías, todos acreditados. Hay 4 clientes nuevos, 2 por zona, con 2 averías abiertas cada uno. En una base que ya tenía la demo antigua basta con volver a lanzar `--seed`: crea solo las cuentas que falten y no borra nada.

5. **Compilar y ejecutar:**
   ```bash
   mvn -q compile
   mvn -q exec:java
   ```

### Cuentas de demostración
Tras cargar los datos con `--seed`, todas usan la contraseña `Demo1234!`:

| Rol | Correo |
| :--- | :--- |
| Cliente | `cliente@localrepair.es` a `cliente7@localrepair.es` |
| Profesional | `profesional@localrepair.es` y de `profesional2@localrepair.es` a `profesional12@localrepair.es` |
| Administrador | `admin@localrepair.es` |

En la pantalla de inicio de sesión las tarjetas Cliente y Profesional abren un desplegable con todas las cuentas de demo, con su oficio y su zona. Al elegir una se inicia sesión con ella. La lista sale de `util/CatalogoDemo.java`.

La contraseña es solo para desarrollo y se guarda con hash BCrypt.

### Crear cuenta y recuperar contraseña
La app no envía correos ni SMS de verdad. Es una simulación.

* **Crear cuenta**: el cliente y el técnico escriben su correo y su teléfono. Al pulsar "Crear cuenta" se abre una ventana que imita un correo y un SMS. Cada uno trae un código de 6 cifras. La cuenta solo se crea al escribir los dos códigos bien. Caducan a los 10 minutos y hay 3 intentos. El botón "Reenviar códigos" da otros nuevos.
* **Recuperar contraseña**: si el correo no tiene una cuenta activa, la app lo avisa. Si la tiene, el código sale en la misma ventana simulada y también se guarda en `logs/correo_simulado.txt`.

### Copia de seguridad
Los scripts de `scripts/` hacen un volcado completo de `localrepair_db` desde el contenedor `localrepair-db`. Las copias se guardan en `backups/` con el nombre `localrepair_AAAA-MM-DD_HHMM.sql`. Esa carpeta no se sube a git.

Usan el usuario y la contraseña de las variables `MYSQL_USER` y `MYSQL_PASSWORD`. Si no existen, usan los valores de desarrollo del ejemplo de configuración.

* **Crear una copia.** En Windows: `.\scripts\backup.ps1`. En Linux o macOS: `./scripts/backup.sh`.
* **Restaurar una copia.** En Windows: `.\scripts\restore.ps1 backups\localrepair_2026-12-02_1030.sql`. En Linux o macOS: `./scripts/restore.sh backups/localrepair_2026-12-02_1030.sql`. Antes de sobrescribir la base piden que escribas `SI`.
* **Programarla en Windows.** En el Programador de tareas crea una tarea diaria con la acción "Iniciar un programa". Programa: `powershell.exe`. Argumentos: `-NoProfile -ExecutionPolicy Bypass -File "C:\ruta\al\proyecto\scripts\backup.ps1"`.
* **Programarla en Linux o macOS.** Con `crontab -e` añade una línea como esta para copiar cada día a las 03:00: `0 3 * * * /ruta/al/proyecto/scripts/backup.sh`.

También siguen disponibles `db/backup/backup.sh` y `db/backup/backup.bat`.

### Datos de demostración
`db/demo/` guarda una copia de la base de prueba con averías, presupuestos, citas, pagos y mensajes ya creados. También trae sus 68 fotos. Todos los datos son inventados. Sirve para enseñar la app con contenido sin tener que crearlo a mano.

1. Arranca MySQL con Docker como en los pasos de configuración.
2. Carga la base. En Windows: `.\scripts\restore.ps1 db\demo\localrepair_demo.sql`. En Linux o macOS: `./scripts/restore.sh db/demo/localrepair_demo.sql`. Escribe `SI` cuando lo pida.
3. Copia las fotos. En Windows: `Copy-Item db\demo\uploads\averias\* uploads\averias\`. En Linux o macOS: `cp db/demo/uploads/averias/* uploads/averias/`.

Esto sustituye lo que haya en tu base local.

---

## Pruebas y Calidad

Pruebas con JUnit 5 y Mockito. No necesitan base de datos:
```bash
mvn test
```
Salen 469 pruebas. El informe de cobertura de JaCoCo queda en `target/site/jacoco/index.html`.

Prueba de integración con MySQL real, en una base aparte (`localrepair_test`) que se crea y se borra sola. Necesita el MySQL de `docker/` en marcha y no toca `localrepair_db`:
```bash
mvn test -Pintegracion
```

Análisis estático con SpotBugs:
```bash
mvn com.github.spotbugs:spotbugs-maven-plugin:4.8.6.6:spotbugs -Dspotbugs.effort=Max -Dspotbugs.threshold=Medium
```
Los informes de pruebas, cobertura, calidad y seguridad están en `docs/entrega-v3/`.

### Flujos Críticos Probados:
* Comprobación matemática de comisiones e importes totales (`RN-03`).
* Detección de solapamientos en la agenda (`RN-02`).
* Validación de acreditaciones de profesionales previo al envío de propuestas (`RN-01`).
* Motor de penalizaciones automáticas y congelación de cuentas (`RN-04`).
* Pago en dos partes y liberación automática a los 4 días.
* Límite de 5 intentos fallidos en el inicio de sesión.
* Asistente de IA: respuestas incompletas, auditoría sin datos personales y tasa de aceptación.
* Máquina de estados de la obra, control de acceso por rol, validaciones, anonimizador y matching.

Cobertura de líneas en `services`: 79,5 %. En el total sale el 19,4 % porque las pantallas Swing y los DAO JDBC no entran en `mvn test`. Ver `docs/entrega-v3/02_informe_cobertura.md`.

---

## Documentación

* `docs/entrega-v1/`: especificación completa del documento de análisis y diseño v1.
* `docs/entrega-v2/CAMBIOS_V2.md`: cambios y decisiones respecto al v1.
* `docs/registro-ia/`: registro de uso de IA en la implementación.
* `docs/refactorizacion/` y `docs/optimizacion/`: refactorizaciones y optimizaciones con su justificación.
* `docs/wireframes/`: capturas de las pantallas V-01 a V-14.
