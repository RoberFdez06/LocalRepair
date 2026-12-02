# Explicación de LocalRepair para la defensa oral

Este documento explica lo que hay hoy en el programa. Se escribió leyendo el código real, los enums, el esquema SQL `db/schema/01_schema.sql` y `docs/entrega-v2/CAMBIOS_V2.md`. Fecha de lectura: 16/11/2026.

Cómo se leyó. Se abrieron todos los servicios, controladores, enums, excepciones, DTOs, interfaces DAO, `JdbcUtils`, `CitaDAOJdbc`, seguridad, config, util y las pruebas. De los DAO JDBC y de las vistas grandes se leyó la cabecera y las llamadas clave, no cada línea de SQL ni de Swing. Si algo no se comprobó, se dice.

Aviso. Al escribir esto había cambios sin commit en `MatchingService`, `CitaDAO` y `CitaDAOJdbc`. Lo que se cuenta de esas tres clases es lo que se leyó en ese momento. Pueden haber cambiado.

---

## 1. Qué es LocalRepair y para quién

LocalRepair es una aplicación de escritorio en Java para averías del hogar. Un cliente publica una avería. Los profesionales acreditados envían presupuestos. El cliente compara, elige uno y reserva cita. El profesional avanza la obra hasta el final y el cliente da su conformidad. Un administrador valida las licencias, vigila las cuentas y media en las disputas.

Hay tres roles: `CLIENTE`, `PROFESIONAL` y `ADMINISTRADOR`. Hay un módulo de IA con triaje, redacción de presupuestos y ServiBot. Hay una recomendación de técnicos que usa una fórmula propia y no llama a ninguna IA externa.

El stack es Java 17, Swing con FlatLaf, MySQL 8 por Docker y JDBC nativo. Sin ORM. Maven para compilar. JUnit 5 para pruebas. No hay pasarela de pago real ni GPS.

---

## 2. Mapa de capas

```
VISTA  ->  CONTROLADOR  ->  SERVICIO  ->  DAO  ->  MySQL
views      controllers      services      repository
                               |
                               +-> services/ai  ->  API REST de IA o mock
```

Transversales: `models`, `enums`, `dto`, `exceptions`, `util`, `security`, `config`.

Una regla simple por capa:

| Capa | Regla |
|---|---|
| `views` | Solo Swing. Pintan, recogen eventos y llaman al controlador. Ninguna vista importa un servicio ni un DAO. Se comprobó con una búsqueda de imports. |
| `controllers` | Solo llaman al servicio y convierten el resultado o la excepción en un `Resultado` para la vista. No deciden nada de negocio. |
| `services` | Aquí vive toda la lógica. Comprueban el rol con `Rbac`, aplican las reglas RN, abren transacciones y lanzan las excepciones de dominio. |
| `repository` | Todo el SQL, siempre con `PreparedStatement`. No tiene reglas de negocio. |
| `models`, `dto`, `enums` | Solo datos. Con una excepción pequeña. `Presupuesto.calcularTotales` y `SolicitudAveria.transicionarEstado` llevan lógica. |

La inyección es manual. Cada servicio tiene un constructor vacío que crea sus DAO JDBC y otro constructor que recibe los DAO. El segundo se usa en las pruebas con DAO falsos.

---

## 3. Cómo arranca la app

Archivo: `App.java`.

1. `main` mira los argumentos. Con `--seed` llama a `DatosDemo.sembrar` y termina. Sin argumentos llama a `SwingUtilities.invokeLater` con `arrancar`.
2. `arrancar` instala el tema claro con `Tema.instalarClaro`.
3. Entra en un bucle con `Database.probarConexion`. Si falla, un diálogo pregunta si reintentar. Si el usuario dice no, `System.exit 1`. La app no crea el esquema. Lo crea Docker la primera vez que se levanta el contenedor.
4. `crearContexto` crea 21 servicios con sus constructores vacíos. Después crea los cinco controladores `AuthController`, `ClienteController`, `ProfesionalController`, `AdminController` y `GeneralController`. Los mete en un `ContextoApp`. Es lo único que las vistas conocen de la app.
5. Crea `VentanaPrincipal` y registra los paneles con `PanelesCliente.registrar`, `PanelesProfesional.registrar` y `PanelesAdmin.registrar`.
6. Crea `VentanaAcceso`. Cuando el login sale bien, llama a `principal.construirPara` con el usuario, oculta el acceso y muestra la ventana principal. Cerrar sesión hace el camino contrario.
7. Conecta `SessionManager.setAlExpirar` para que, al caducar la sesión, se muestre un aviso y se vuelva al login.
8. Crea un `PenalizacionService` y llama a `iniciarTareaProgramada`. Esa tarea corre cada 15 minutos. La primera pasada ocurre al minuto de arrancar.
9. Escribe en el log y muestra la ventana de acceso.

Configuración. `AppConfig` lee `config/config.properties` junto a la app. Si no existe, usa `config.properties.example` del classpath y avisa. Cada clave se puede cambiar con una variable de entorno. `db.url` se cambia con `DB_URL`. La plantilla trae `ai.provider=none`.

Datos de demo. `DatosDemo.sembrar` crea 1 administrador, 2 clientes, 3 profesionales, 3 viviendas y 3 solicitudes. Deja acreditados a Juan y Manuel en Fontanería y a Sofía en Electricidad. La clave de todas las cuentas es `Demo1234!`. Además crea a la clienta Carmen, `cliente3@localrepair.es`, con 7 viviendas y trabajos ya pagados en meses pasados para la analítica. Cada parte se siembra solo si falta. Los datos básicos no se repiten si ya existe `admin@localrepair.es`. Los trabajos antiguos no se repiten si Carmen ya tiene solicitudes. Al final pone 2 fotos de ejemplo en cada avería de demo. Las dibuja `DibujoFotoDemo` y las reparte `FotosDemo`. Así un segundo `--seed` en una base ya creada añade solo lo que falta, también las fotos.

Las dos zonas de la demo. Manuel, el fontanero acreditado en Fontanería, tiene su código postal base en 41010, zona 410. Juan y Sofía están en la zona 417. En la zona 410 solo hay fontanero. Por eso una avería de Electricidad de Ana en 41010 no la verá ningún profesional en el marketplace. Es normal y sirve para enseñar el filtro por zona y categoría. Para ver estas zonas nuevas hay que vaciar la base y volver a crearla con `--seed`. Ese paso borra todos los datos de la base.

Logs. `LoggerConfig` manda `java.util.logging` a `logs/localrepair.log`.

---

## 4. Base de datos

Esquema real en `db/schema/01_schema.sql`. Son 18 tablas, motor InnoDB. Docker lo carga solo la primera vez, junto con `db/seeds/01_categorias.sql` que crea 6 categorías.

`Database.getConnection` abre una conexión nueva con `DriverManager` en cada llamada y quien la pide la cierra. No hay pool.

### Las 12 tablas del v1

| Tabla | Para qué sirve | Relaciones clave |
|---|---|---|
| `usuarios` | Datos comunes, email único, hash de contraseña, rol, `activo`. | Base de `clientes` y `profesionales`. |
| `clientes` | Teléfono y dirección principal. | `id_cliente` es FK a `usuarios`. |
| `profesionales` | Tarifa base, radio, CP base, puntuación media, `estado_cuenta`, `cancelaciones_semana`. | `id_profesional` es FK a `usuarios`. |
| `viviendas` | Inmuebles del cliente. | FK a `clientes`. |
| `categorias_servicio` | Oficio, porcentaje de comisión, `requiere_licencia`. | Nombre único. |
| `acreditaciones_profesional` | Licencia de un profesional por categoría. | Única por profesional y categoría. |
| `solicitudes_averia` | La avería y su estado. | FK a cliente, vivienda y categoría. |
| `presupuestos` | Oferta con horas, tarifa, materiales, total y comisión. | FK a solicitud y profesional. |
| `citas` | Franja reservada. | `id_presupuesto` único. Índice por profesional, fecha y horas. |
| `valoraciones` | Estrellas y comentario. | `id_solicitud` único, así que solo una por solicitud. |
| `pagos` | Pago retenido, liberado o reembolsado. | `id_presupuesto` único. |
| `auditoria_ia` | Registro de cada llamada a la IA. | FK a `usuarios`. |

### Las 6 tablas añadidas respecto al v1

| Tabla | Para qué sirve | Requisito |
|---|---|---|
| `adjuntos_solicitud` | Fotos y PDF de una avería. | RF-05 y RF-32 |
| `cancelaciones` | Quién canceló, si fue justificada, horas de antelación, porcentaje e importe retenido. | RF-10, RF-18, RN-04, RN-07 |
| `notificaciones` | Avisos internos con campo `leida`. | RF-30 |
| `mensajes` | Chat por solicitud entre emisor y receptor. | RF-31 |
| `tokens_recuperacion` | Guarda el hash del código, caducidad y si se usó. | RF-33 |
| `auditoria_admin` | Acción, motivo y admin de cada decisión administrativa. | CU-21, CU-23, RF-28 |

### Columnas añadidas a tablas del v1

- `acreditaciones_profesional`: `motivo_revision`, `id_admin_revisor`, `fecha_revision`.
- `presupuestos`: `descripcion`.
- `solicitudes_averia`: `fecha_actualizacion`.
- `auditoria_ia`: `latencia_ms`.
- `pagos`: `importe_reembolsado`.
- `comision_plataforma` se guarda como importe en euros, no como porcentaje.

### Enums que son ENUM de MySQL y de Java a la vez

Se contrastaron con `enums/`. `estado_presupuesto` es `EMITIDO`, `ACEPTADO`, `RECHAZADO`, `CADUCADO`. No existe `BORRADOR`. `estado_cuenta` es `ACTIVO`, `CONGELADO_REVISION`, `BLOQUEADO`. El estado final de la obra es `PAGADO`. No existe `COBRADO` ni `BLOQUEADO_DEFINITIVO`.

---

## 5. Capa por capa

### 5.1 `config`

- `AppConfig`. Lee propiedades y variables de entorno. Da `getDbUrl`, `getAiProvider`, `getAiTimeoutSeconds`, `getUploadsDir` y similares.
- `Database`. Abre una conexión JDBC por llamada con `DriverManager`. `probarConexion` la usa en el arranque. Si falla lanza `LocalRepairException` con un mensaje sin datos sensibles.
- `LoggerConfig`. Crea un `FileHandler` hacia `logs/localrepair.log` y reparte el logger a las clases.

### 5.2 `enums`

- `RolUsuario`. `CLIENTE`, `PROFESIONAL`, `ADMINISTRADOR`.
- `EstadoCuenta`. `ACTIVO`, `CONGELADO_REVISION`, `BLOQUEADO`.
- `NivelUrgencia`. `NORMAL`, `URGENTE_24H`, `EMERGENCIA`.
- `EstadoPresupuesto`. `EMITIDO`, `ACEPTADO`, `RECHAZADO`, `CADUCADO`.
- `EstadoCita`. `PROGRAMADA`, `EN_EJECUCION`, `COMPLETADA`, `CANCELADA`.
- `EstadoPago`. `RETENIDO`, `LIBERADO`, `REEMBOLSADO`, `EN_DISPUTA`.
- `EstadoValidacion`. `PENDIENTE`, `VALIDADO`, `RECHAZADO`.
- `TipoOperacionIA`. `TRIAJE`, `MATCHING`, `REDACCION_PRESUPUESTO`, `SERVIBOT`.
- `EstadoSolicitud`. Los 11 estados de la obra. Guarda el mapa de transiciones válidas. Tiene `puedeIrA` y `esTerminal`. Ver sección 7.

### 5.3 `exceptions`

Todas heredan de `LocalRepairException`, que es una `RuntimeException`.

- `ValidationException`. Dato mal o falta. Lleva la lista de campos para pintarlos en rojo.
- `InvalidValueRangeException`. Número fuera de rango. Por ejemplo tarifa fuera de 0,01 a 500,00.
- `DuplicateKeyException`. Clave única repetida. Por ejemplo email.
- `EntityNotFoundException`. El registro ya no existe.
- `ReferencedEntityException`. No se puede borrar porque otras filas lo usan. Es el error MySQL 1451.
- `UnaccreditedProfessionalException`. RN-01.
- `AccountFrozenException`. Cuenta congelada o bloqueada. RN-04.
- `AgendaConflictException`. RN-02.
- `InvalidStateTransitionException`. Salto de estado no permitido.
- `AccessDeniedException`. RBAC o recurso ajeno.
- `AIServiceUnavailableException`. La IA no responde. Activa el modo manual.

### 5.4 `models`

Son POJOs con getters y setters.

- `Usuario`. Id, nombre, apellidos, email, hash, rol, fecha de registro y `activo`.
- `Cliente`. Hereda de `Usuario`. Teléfono, dirección y lista de viviendas con `agregarVivienda` y `obtenerViviendaPorId`.
- `Profesional`. Hereda de `Usuario`. Tarifa base, radio, CP base, puntuación media, estado de cuenta y cancelaciones de la semana. Tiene `estaActivo` y `actualizarPuntuacionMedia`.
- `Vivienda`. Alias, dirección, CP, población y notas de acceso.
- `CategoriaServicio`. Nombre, descripción, porcentaje de comisión y `requiereLicencia`.
- `AcreditacionProfesional`. Profesional, categoría, número de licencia, ruta del documento, estado y datos de la revisión.
- `SolicitudAveria`. La avería. `transicionarEstado` comprueba con `EstadoSolicitud.puedeIrA` y fija `fechaActualizacion`. `esEditable` dice si sigue abierta.
- `AdjuntoSolicitud`. Ruta y nombre original de un archivo.
- `Presupuesto`. Horas, tarifa, materiales, total, comisión, descripción, estado y caducidad. `calcularTotales` aplica RN-03. `estaCaducado` compara con la hora actual.
- `Cita`. Presupuesto, profesional, cliente, fecha, hora de inicio y de fin, estado.
- `Valoracion`. Solicitud, cliente, profesional, puntuación entera y comentario.
- `Pago`. Importe bruto, comisión retenida, neto del profesional, estado e importe reembolsado.
- `Cancelacion`. Solicitud, quién canceló, rol, justificada, motivo, horas de antelación, porcentaje e importe retenido.
- `Notificacion`. Título, mensaje y leída.
- `Mensaje`. Solicitud, emisor, receptor, contenido y leído.
- `TokenRecuperacion`. Hash del token, caducidad y usado.
- `AuditoriaAdmin`. Admin, usuario afectado, acción y motivo.
- `AuditoriaIA`. Usuario, tipo de operación, resumen del prompt, respuesta, aceptado y latencia en ms.

### 5.5 `dto`

Son `record`.

- `RegistroUsuarioDTO`. Datos del alta. Su `toString` oculta la contraseña.
- `PresupuestoDTO`. Solicitud, horas, tarifa, materiales y descripción.
- `PresupuestoConProfesionalDTO`. Presupuesto, nombre y puntuación del técnico. Lo usa el comparador.
- `FiltroMarketplaceDTO`. Categoría, urgencia, CP y texto. Un campo nulo es sin filtro.
- `ResumenMarketplaceDTO`. Fila del marketplace. Incluye si el profesional está acreditado.
- `FranjaDTO`. Un tramo de agenda y si está libre.
- `HistorialViviendaDTO`. Una línea del libro técnico.
- `MetricasDashboardDTO`. Incidencias por zona, facturación, comisiones y tiempo medio.
- `TriajeResultadoDTO`. Categoría, urgencia, repuestos y `usaIA`.
- `RecomendacionDTO`. Técnico recomendado, puntuación calculada y motivo.
- `AcreditacionPendienteDTO`. Acreditación con nombre del profesional y de la categoría.

### 5.6 `repository` y `repository/jdbc`

Hay 19 interfaces DAO y 19 implementaciones `...DAOJdbc`. Todas usan `PreparedStatement`. Las operaciones con transacción reciben la `Connection` del servicio y no hacen commit.

| DAO | Qué hace y con quién habla |
|---|---|
| `UsuarioDAO` | Alta, búsqueda por email o id, listado por rol, activar o desactivar, cambiar hash. |
| `ClienteDAO` | Alta y lectura del cliente con los datos de usuario. |
| `ProfesionalDAO` | Alta, lectura, listados, `congelarSiActiva` con UPDATE condicionado, contadores de cancelaciones, puntuación media y `estaAcreditadoEnCategoria`. |
| `ViviendaDAO` | CRUD de viviendas. Borrar una vivienda con solicitudes lanza `ReferencedEntityException`. |
| `CategoriaDAO` | CRUD de categorías. Borrar una con solicitudes lanza `ReferencedEntityException`. |
| `AcreditacionDAO` | Alta, listados y `actualizarEstado`. Solo cambia la fila si sigue `PENDIENTE`. |
| `SolicitudDAO` | CRUD de solicitudes, `buscarPorIdParaActualizar` con `FOR UPDATE`, marketplace con filtros, libro técnico y listados para RN-05 y para liberar pagos. |
| `AdjuntoDAO` | Inserta y lista adjuntos. |
| `PresupuestoDAO` | Altas, `buscarPorIdParaActualizar` con `FOR UPDATE`, `rechazarOtros`, `marcarCaducados`, comparador con datos del técnico. |
| `CitaDAO` | `existeSolapamiento` y `existeSolapamientoExcluyendo` con `FOR UPDATE`, alta con transacción, agenda y cambio de estado y de hora. Tiene un conteo de citas de varios profesionales de una sola vez. |
| `PagoDAO` | Alta, cambio de estado y `reembolsar` con el importe devuelto. |
| `ValoracionDAO` | Alta, últimas n de un profesional y media. |
| `CancelacionDAO` | Alta, cuenta de injustificadas desde una fecha y cambio de justificada. |
| `NotificacionDAO` | Alta, listado, no leídas y marcar leídas. |
| `MensajeDAO` | Alta, lista por solicitud y marcar leídos. |
| `TokenRecuperacionDAO` | Alta, tokens vigentes de un usuario y marcar usado. |
| `AuditoriaAdminDAO` | Alta, listado y fecha de la última acción de un tipo sobre un usuario. |
| `AuditoriaIADAO` | Alta, listado, tasa de aceptación y `actualizarAceptado`. |
| `DashboardDAO` | Cuatro consultas agregadas para el cuadro de mando. |

`JdbcUtils` es una clase de ayuda de la refactorización R1. Lee y escribe con seguridad enteros nulos, `BigDecimal`, fechas y horas. Así los DAO no repiten el manejo de nulos.

Los errores SQL se convierten en excepciones de dominio. El código 1062 pasa a `DuplicateKeyException` y el 1451 a `ReferencedEntityException`. Esto se vio en varios DAO. No se revisó en los 19.

### 5.7 `security`

- `Rbac`. `exigirRol` devuelve el usuario de la sesión o lanza `AccessDeniedException`. Si el usuario está marcado como suspendido, cierra su sesión. Si todo va bien, reinicia el contador de inactividad. `exigirPropietario` comprueba que el recurso es del usuario.
- `SessionManager`. Singleton en memoria con el usuario actual. Caduca a los 30 minutos sin actividad. Un `Timer` lo revisa cada minuto. Guarda el conjunto de ids suspendidos.

### 5.8 `services`

Todos los métodos públicos de negocio empiezan con `Rbac.exigirRol`, salvo los públicos de registro, login y recuperación.

| Servicio | Qué hace y con quién habla |
|---|---|
| `AuthService` | Registro, login, logout y cambio de contraseña con BCrypt. Habla con `UsuarioDAO`, `ClienteDAO`, `ProfesionalDAO` y `SessionManager`. |
| `UsuarioService` | Ver y editar el perfil propio. El email no se puede cambiar. |
| `ViviendaService` | Alta, edición, borrado y lista de viviendas del cliente. |
| `CategoriaService` | Lista con caché en memoria. Alta, edición y borrado solo para el administrador. |
| `AcreditacionService` | El profesional pide la acreditación. El administrador la aprueba o rechaza. RN-01 se alimenta de aquí. |
| `SolicitudService` | Publica la avería con adjuntos, pide el triaje, lista el marketplace y da el libro técnico. |
| `PresupuestoService` | Emite presupuestos. Aplica RN-01, RN-03 y RN-05. Da el comparador. Redacta con el asistente. |
| `AgendaService` | Reserva de cita con RN-02 y transacción. Franjas libres y agenda. |
| `EstadoObraService` | Avance de la obra por el profesional. Aplica la máquina de estados y la congelación en obras nuevas. |
| `PagoService` | Pago retenido, conformidad, disputas y liberación automática a los 4 días. |
| `ValoracionService` | Guarda la valoración, actualiza la media y llama a la revisión de RN-04. |
| `CancelacionService` | Cancelación de cliente y de profesional y reprogramación. Aplica RN-07. |
| `PenalizacionService` | RN-04, congelar, bloquear y reactivar cuentas, y la tarea programada. |
| `AdminService` | Lista usuarios, suspende y activa cuentas, da las métricas y la auditoría del admin. |
| `RecuperacionService` | Recuperación de contraseña con token temporal. |
| `NotificacionService` | Crea y lee notificaciones internas. El envío por email o SMS está simulado en el log. |
| `MensajeriaService` | Chat entre el cliente y los técnicos con presupuesto en esa solicitud. |
| `AuditoriaIAService` | Guarda y lista la auditoría de IA. Da la tasa de aceptación. |
| `AsistenteService` | Llama al asistente de IA y guarda la auditoría con latencia. |
| `MatchingService` | Recomienda los 3 mejores técnicos con una fórmula de puntos. |
| `PdfService` | Exporta el expediente de la vivienda y la factura simplificada a PDF con OpenPDF. |
| `TransaccionUtil` | Ayuda interna con `abrir`, `commit`, `rollback` y `cerrar`. Si se cierra sin commit hace rollback. Las pruebas cambian su proveedor de conexión por una conexión falsa. |

### 5.9 `services/ai`

- `AsistenteIA`. Interfaz con `triarAveria`, `redactarPresupuesto` y `consultarServiBot`.
- `AIServiceClient`. Cliente HTTP real. Ver sección 9.
- `AIServiceClientMock`. Respuestas de prueba por palabras clave. Ver sección 9.
- `AsistenteIAManual`. Implementación que siempre lanza `AIServiceUnavailableException`. Significa modo manual.
- `AIServiceFactory`. Elige la implementación según `ai.provider`.
- `Anonimizador`. Quita datos personales con expresiones regulares.

### 5.10 `controllers`

- `Resultado`. Record con `ok`, `valor`, `mensaje` y `camposInvalidos`. `ejecutar` llama al servicio y captura. Una `ValidationException` devuelve los campos. Otra `LocalRepairException` devuelve su mensaje. Una excepción inesperada se anota en el log con solo el nombre de la clase y la vista recibe un mensaje genérico.
- `AuthController`. Login, registro, logout, cambio de contraseña y recuperación.
- `ClienteController`. Viviendas, solicitudes, triaje, comparador, recomendaciones, reserva, pago, conformidad, disputa, valoración, cancelación, reprogramación y exportar PDF.
- `ProfesionalController`. Perfil, acreditaciones, marketplace, presupuestos, agenda, obras, cancelación, valoraciones recibidas y ServiBot.
- `AdminController`. Acreditaciones, categorías, cuentas, expedientes, cancelaciones, disputas, métricas y auditoría de IA.
- `GeneralController`. Perfil, notificaciones y mensajes.

### 5.11 `util`

- `Validador`. Email y teléfono con regex. Campo obligatorio. Rangos. Tarifa de 0,01 a 500,00. Datos de presupuesto. Texto con máximo. No valida DNI ni código postal.
- `FileManager`. Valida archivo, copia a `uploads/<subcarpeta>/` con nombre UUID. Solo `jpg`, `jpeg`, `png` y `pdf`. Máximo por `uploads.maxMb`, 10 por defecto. Comprueba la firma de los primeros bytes, no el tipo MIME. Evita salir de la carpeta de uploads.
- `DatosDemo`. Datos de demostración. Ver sección 3.
- `DibujoFotoDemo`. Dibuja con Java2D las fotos PNG de ejemplo. Sin pantalla y sin librerías.
- `FotosDemo`. Decide qué fotos faltan en las averías de demo y las crea sin duplicar.

### 5.12 `views`

Raíz.
- `ContextoApp`. Record con los cinco controladores.
- `Navegador`. Interfaz con `irA` para cambiar de pantalla.
- `PanelNavegable`. Base de las pantallas. Su `alMostrarse` recarga datos.
- `VentanaPrincipal`. Barra superior, menú lateral por rol, `CardLayout` central y campana de avisos que se refresca cada 30 segundos.

`views/auth`.
- `VentanaAcceso`. Alterna login, registro y recuperar.
- `VistaLogin`. V-01. Recuerda el correo, no la contraseña. Tiene botones de cuentas demo.
- `VistaRegistro`. V-02. Cliente o profesional.
- `VistaRecuperar`. Dos pasos. Pide el correo y luego el código con la nueva contraseña.
- `CuentasDemo` y `BotonModo`. Constantes de demo y botón de modo claro u oscuro.

`views/components`.
- `Tema`, `PanelTema`, `Etiqueta`, `Botones`, `Iconos`. Colores, fondos que siguen el tema, textos con estilo, botón primario e iconos vectoriales dibujados con `Graphics2D`.
- `Tarjeta`, `TarjetaKpi`, `TarjetaPresupuesto`. Contenedor redondeado, indicador y tarjeta del comparador.
- `Pastilla`, `InsigniaEstado`, `InsigniaUrgencia`. Insignias con color y texto.
- `CampoValidado`, `Estrellas`, `Interruptor`, `TablaFiltrable`. Campo con error, estrellas, interruptor y tabla con filtro.
- `Dialogos`, `DialogoCarga`, `TareaAsync`. Avisos, diálogo de carga y envoltorio de `SwingWorker`. Muestra la carga si pasan más de 300 ms.

`views/cliente`.
- `PanelesCliente`. Registra las pantallas.
- `PanelDashboard`. V-03.
- `PanelNuevaSolicitud`. V-04. Formulario, hasta 6 adjuntos y botón de triaje.
- `PanelMisSolicitudes`. V-05 lista. Cancelar, disputa, conformidad y valorar.
- `PanelComparador`. V-05. Tarjetas de presupuestos y técnicos recomendados.
- `PanelReservaCita`. V-06. Día, franja, reserva y pago.
- `PanelLibroTecnico`. V-07. Historial y botones de PDF.
- `DialogoViviendas`, `DialogoValorar`. Viviendas y valoración.
- `CalendarioMes`, `Caja`, `ColumnaAccion`, `DatosCliente`, `Formato`, `PanelPagina`, `ParametroAgenda`. Ayudas de pantalla.

`views/profesional`.
- `PanelesProfesional`. Registra las pantallas.
- `PanelMarketplace`. V-08.
- `FormularioPresupuesto`. V-09. Pide el cálculo al controlador y tiene botón de redactar con IA.
- `PanelAgenda`. V-10. Línea horaria, tabla de citas y hoja de ruta.
- `PanelObraActiva`. V-11. Pasos del estado, cancelación con justificación y chat con ServiBot.
- `PanelPerfilProfesional`. Perfil, acreditaciones y valoraciones recibidas.
- `AyudaVista`, `CajaAviso`. Ayudas de presentación.

`views/admin`.
- `PanelesAdmin`. Registra las pantallas.
- `PanelAcreditaciones`. V-12.
- `PanelCuentas`. V-13 con pestañas Cuentas, Disputas y Registro de acciones.
- `ExpedienteCuenta`. Ficha de una cuenta con acciones de congelar, bloquear y reactivar y revisión de cancelaciones.
- `PanelDisputas`, `PanelRegistroAdmin`. Las pestañas de disputas y de registro.
- `PanelDashboard`. V-14. Métricas y auditoría de IA.
- `CeldasAdmin`. Ayudas de tabla.

---

## 6. Reglas de negocio

Solo existen RN-01 a RN-05 y RN-07. No hay RN-06 ni RN-08 en adelante. Esto está en `CAMBIOS_V2.md`.

### RN-01 Acreditación por categoría

- Texto. Un profesional solo emite presupuesto en categorías donde su acreditación está `VALIDADO`. Si la categoría tiene `requiere_licencia` en falso, no se pide.
- Dónde. `PresupuestoService.exigirAcreditacion`, llamado desde `validarPrecondicionesEmision` dentro de `emitirPresupuesto`. Consulta `ProfesionalDAO.estaAcreditadoEnCategoria`.
- Excepción. `UnaccreditedProfessionalException`.
- Pruebas. `PresupuestoServiceTest.rn01SinAcreditacionValidadaLanzaExcepcionYNoGuarda` y `rn01CategoriaSinLicenciaNoExigeAcreditacion`.

### RN-02 Sin citas solapadas

- Texto. Un profesional no puede tener dos citas que se pisen.
- Dónde. `AgendaService.ejecutarReservaTransaccional` llama a `CitaDAO.existeSolapamiento`. La consulta en `CitaDAOJdbc` usa `SELECT ... FOR UPDATE` y excluye las citas `CANCELADA`. Hay solape si `hora_inicio < fin AND hora_fin > inicio`. La reprogramación usa `existeSolapamientoExcluyendo` desde `CancelacionService.reprogramarCita`.
- Antes de eso, la transacción bloquea la solicitud y el presupuesto. El orden es solicitud, presupuesto y citas.
- Excepción. `AgendaConflictException`. Hace rollback.
- Prueba. `AgendaServiceTest.rn02SolapamientoLanzaConflictoYHaceRollback`. Usa DAO falsos. Prueba cómo reacciona el servicio, no el SQL real. La carrera con dos clientes a la vez contra MySQL no se probó.

### RN-03 Importe y comisión

- Texto. `importeTotal = horas * tarifa + materiales`. `comision = importeTotal * porcentaje / 100`.
- Dónde. `Presupuesto.calcularTotales`. Lo llaman `PresupuestoService.construir` y `calcularVistaPrevia`. Usa `BigDecimal` y redondea a 2 decimales con `HALF_UP`. El porcentaje sale de la categoría.
- Excepción. `ValidationException` si faltan datos. `InvalidValueRangeException` desde `Validador.exigirDatosPresupuesto` si horas, tarifa o materiales están fuera de rango.
- Pruebas. `PresupuestoServiceTest.rn03CalculaImporteYComisionConDosDecimales` y `rn03RedondeaElImporteTotalHaciaArribaEnLaMitad`. Más `tarifaFueraDeRangoLanzaInvalidValueRange`, `tarifaEnLosLimitesSeAcepta` y `horasCeroLanzaInvalidValueRange`.

### RN-04 Congelación automática

- Texto. La cuenta pasa a `CONGELADO_REVISION` con 3 valoraciones consecutivas por debajo de 2.0 o con 2 cancelaciones injustificadas en 7 días. Solo cuenta lo posterior a la última reactivación.
- Dónde se decide. `PenalizacionService.evaluarPenalizacionAutomatica`. La llaman `ValoracionService.valorar`, `CancelacionService.cancelarComoProfesional` cuando no es justificada, `PenalizacionService.revisarCancelacion` y la tarea programada de cada 15 minutos. Congela con `ProfesionalDAO.congelarSiActiva`, un UPDATE condicionado a `ACTIVO`. Así solo una evaluación escribe el expediente y los avisos.
- Dónde se hace cumplir. `PresupuestoService.exigirCuentaActiva`, `AgendaService.exigirProfesionalActivo`, `SolicitudService.listarMarketplace` y `EstadoObraService.avanzarEstado`. Una cuenta congelada puede seguir las obras `EN_CAMINO`, `EN_PROCESO` y `PENDIENTE_REPUESTO`. No puede sacar una obra de `CITA_CONFIRMADA`. Una cuenta `BLOQUEADO` no mueve ninguna obra.
- Excepción. `AccountFrozenException` al operar. Congelar no lanza nada.
- Pruebas. Nueve en `PenalizacionServiceTest`. Incluyen tres valoraciones bajas, un 2 que no cuenta, dos cancelaciones injustificadas, las justificadas que no cuentan, las de más de 7 días y la reactivación. También `PresupuestoServiceTest.cuentaCongeladaNoEmitePresupuestos` y `AgendaServiceTest.profesionalCongeladoNoAceptaTrabajosNuevos`. Sin prueba. El bloqueo en `EstadoObraService` y en el marketplace.

### RN-05 Caducidad a las 72 horas

- Texto. Un presupuesto `EMITIDO` caduca a las 72 horas y pasa a `CADUCADO`. Si una solicitud `PRESUPUESTADA` se queda sin presupuestos `EMITIDO` ni `ACEPTADO`, vuelve a `SOLICITUD_ABIERTA` y se avisa al cliente.
- Dónde. Se fija en `PresupuestoService.emitirPresupuesto` con `HORAS_VALIDEZ = 72`. `PresupuestoService.caducarVencidos` llama a `PresupuestoDAO.marcarCaducados` y a `reabrirSiSinPresupuestos`. Lo ejecutan `compararPresupuestos` y la tarea programada. En la reserva, `AgendaService.comprobarVigenciaPresupuesto` lo marca `CADUCADO` y rechaza.
- Excepción. La reserva lanza `ValidationException` con el texto "El presupuesto ha caducado". No hay excepción propia.
- Pruebas. `PresupuestoServiceTest.emitirGuardaEnEmitidoConImportesYCaducidadDe72Horas` y `AgendaServiceTest.presupuestoCaducadoLanzaValidationYSeMarcaCaducado`. Sin prueba. `caducarVencidos` y la reapertura de la solicitud.

### RN-07 Política de cancelación

Es la política decidida por Roberto. No estaba definida en el v1.

- Texto. Sobre el importe total del presupuesto aceptado.
  - Cliente con más de 48 h de antelación. Sin retención.
  - Entre 24 h y 48 h. Retiene el 10 %. Con justo 48 h y con justo 24 h se aplica el 10 %.
  - Con menos de 24 h. Retiene el 30 %.
  - Si ya había pago, pasa a `REEMBOLSADO` y se guarda lo devuelto, que es el bruto menos la retención.
  - Profesional que cancela. Reembolso total y sin retención.
  - Reprogramar. Solo se puede con al menos 24 h.
- Dónde. `CancelacionService.porcentajeRetencion` calcula el porcentaje. `aplicarCancelacionConCita` guarda horas, porcentaje e importe. `reembolsarSiRetenido` actualiza el pago. El cliente puede cancelar en `SOLICITUD_ABIERTA`, `PRESUPUESTADA`, `CITA_CONFIRMADA` y `EN_CAMINO`. El profesional, en `CITA_CONFIRMADA`, `EN_CAMINO`, `EN_PROCESO` y `PENDIENTE_REPUESTO`.
- Excepción. `InvalidStateTransitionException` si el estado no permite cancelar. `ValidationException` si se reprograma con menos de 24 h. Eso difiere de `CAMBIOS_V2.md`, que dice que en ese caso se trata como cancelación. El código solo rechaza y avisa de que hay que cancelar.
- Si el profesional cancela sin justificar, suma al contador de RN-04. Si marca justificada, no suma. El administrador puede cambiarlo después con `PenalizacionService.revisarCancelacion`.
- Prueba. Ninguna. `CancelacionService` no tiene pruebas.

---

## 7. Máquina de estados de la obra

Leída de `EstadoSolicitud.TRANSICIONES`. Lo que no aparece como origen es terminal.

| Desde | Puede ir a |
|---|---|
| `SOLICITUD_ABIERTA` | `PRESUPUESTADA`, `CANCELADO_CLIENTE` |
| `PRESUPUESTADA` | `CITA_CONFIRMADA`, `SOLICITUD_ABIERTA`, `CANCELADO_CLIENTE` |
| `CITA_CONFIRMADA` | `EN_CAMINO`, `CANCELADO_CLIENTE`, `CANCELADO_PRO`, `EN_DISPUTA` |
| `EN_CAMINO` | `EN_PROCESO`, `CANCELADO_CLIENTE`, `CANCELADO_PRO`, `EN_DISPUTA` |
| `EN_PROCESO` | `FINALIZADO`, `PENDIENTE_REPUESTO`, `CANCELADO_PRO`, `EN_DISPUTA` |
| `PENDIENTE_REPUESTO` | `EN_PROCESO`, `CANCELADO_PRO`, `EN_DISPUTA` |
| `FINALIZADO` | `PAGADO`, `EN_DISPUTA` |
| `EN_DISPUTA` | `PAGADO`, `CANCELADO_CLIENTE` |
| `PAGADO`, `CANCELADO_CLIENTE`, `CANCELADO_PRO` | Ninguno. Son terminales. |

Quién provoca cada paso.

- `SOLICITUD_ABIERTA` a `PRESUPUESTADA`. `PresupuestoService.persistirEmisionTransaccional` con el primer presupuesto.
- `PRESUPUESTADA` a `SOLICITUD_ABIERTA`. `PresupuestoService.reabrirSiSinPresupuestos`.
- `PRESUPUESTADA` a `CITA_CONFIRMADA`. `AgendaService.reservarCita`.
- `CITA_CONFIRMADA` a `EN_CAMINO` a `EN_PROCESO` a `FINALIZADO`, y la pausa con `PENDIENTE_REPUESTO`. `EstadoObraService.avanzarEstado`. Solo el profesional asignado y solo hacia `EN_CAMINO`, `EN_PROCESO`, `PENDIENTE_REPUESTO` o `FINALIZADO`.
- Hacia `CANCELADO_CLIENTE` y `CANCELADO_PRO`. `CancelacionService`.
- Hacia `EN_DISPUTA`. `PagoService.abrirDisputa`. Se puede abrir desde `CITA_CONFIRMADA`, `EN_CAMINO`, `EN_PROCESO`, `PENDIENTE_REPUESTO` y `FINALIZADO`.
- `FINALIZADO` a `PAGADO`. `PagoService.confirmarConformidad` o la liberación automática a los 4 días.
- `EN_DISPUTA` a `PAGADO` o a `CANCELADO_CLIENTE`. `PagoService.resolverDisputa`.

Un salto prohibido lanza `InvalidStateTransitionException` desde `SolicitudAveria.transicionarEstado` o desde `EstadoObraService`. La cita acompaña a la obra. Pasa a `EN_EJECUCION` con `EN_PROCESO` y a `COMPLETADA` con `FINALIZADO`. Se marca `CANCELADA` al cancelar.

Prueba. `MaquinaEstadosTest` con 2 pruebas. Comprueba el camino feliz y que desde `SOLICITUD_ABIERTA` no se salta a `FINALIZADO` ni a `PAGADO`. No prueba pausas, cancelaciones ni disputas.

---

## 8. Flujos completos

### 8.1 Registro y login

1. `VistaRegistro` recoge los datos y llama a `AuthController.registrar`.
2. `Resultado.ejecutar` llama a `AuthService.registrar`.
3. Valida nombre, email, contraseña, rol y los campos del rol. No deja crear administradores.
4. Comprueba el email en `UsuarioDAO.existeEmail`. Si existe lanza `DuplicateKeyException` y sugiere recuperar la contraseña.
5. Genera el hash con BCrypt coste 12.
6. Abre transacción con `TransaccionUtil`. Inserta en `usuarios` y en `clientes` o `profesionales`. Si algo falla hace rollback.
7. Login. `VistaLogin` llama a `AuthController.login` y este a `AuthService.login`.
8. Busca por email. Verifica con BCrypt. El mensaje es el mismo si el correo no existe o la clave falla.
9. Rechaza cuentas con `activo` en falso y profesionales `BLOQUEADO`. Un profesional `CONGELADO_REVISION` entra.
10. `SessionManager.iniciarSesion` guarda el usuario. La vista llama a `VentanaPrincipal.construirPara`.

### 8.2 Publicar avería con triaje IA y modo manual

1. `PanelNuevaSolicitud` pide vivienda, título, descripción, urgencia y adjuntos.
2. El botón de triaje usa `TareaAsync` y llama a `ClienteController.sugerirTriaje`.
3. `SolicitudService.sugerirTriaje` llama a `AsistenteService.triarAveria`, que llama al `AsistenteIA` configurado y guarda la auditoría.
4. Si lanza `AIServiceUnavailableException`, el servicio devuelve `null`. La vista muestra "Asistente no disponible: continúa en modo manual" y deja elegir la categoría a mano. No se pierde lo escrito.
5. Al publicar, `ClienteController.registrarSolicitud` llama a `SolicitudService.registrarSolicitud`.
6. Valida título y descripción. Comprueba que el cliente tiene vivienda y que es suya. Valida todos los adjuntos con `FileManager.validar` antes de guardar nada.
7. Abre transacción. Inserta la solicitud en `SOLICITUD_ABIERTA`. Copia los archivos con `FileManager.guardar` y guarda los adjuntos. Notifica a los profesionales activos y acreditados en la categoría. Si la categoría no pide licencia, avisa a todos los activos.
8. Si falla, hace rollback y borra los archivos ya copiados.

Problema detectado al escribir este documento. Ver sección 13. Con los constructores actuales, el triaje siempre cae en modo manual.

### 8.3 Emitir presupuesto

1. `PanelMarketplace` lista las averías con `ProfesionalController.listarMarketplace`. `SolicitudService.listarMarketplace` rechaza cuentas no `ACTIVO` con `AccountFrozenException`. Filtra por los 3 primeros dígitos del CP base.
2. El profesional abre `FormularioPresupuesto`. Cada cambio de horas, tarifa o materiales llama a `ProfesionalController.calcularVistaPrevia`. El cálculo es del servicio. La vista solo pinta.
3. Opcional. "Redactar con IA" llama a `redactarConAsistente`. Si falla, las notas se conservan.
4. Al enviar, `PresupuestoService.emitirPresupuesto` comprueba el rol, que la cuenta sea `ACTIVO`, que la solicitud sea `SOLICITUD_ABIERTA` o `PRESUPUESTADA` y la RN-01.
5. Construye el presupuesto con RN-03 y caducidad a 72 horas.
6. Abre transacción. Bloquea la solicitud con `FOR UPDATE`. Comprueba que el profesional no tiene ya un presupuesto activo. Inserta. Si la solicitud estaba `SOLICITUD_ABIERTA` la pasa a `PRESUPUESTADA`. Notifica al cliente.

### 8.4 Comparar y reservar cita con RN-02

1. `PanelMisSolicitudes` abre `PanelComparador`. Este llama a `compararPresupuestos`, que antes caduca los vencidos.
2. El cliente pulsa "Aceptar y Agendar". `PanelReservaCita` pide las franjas con `franjasLibres`. Son tramos de 1 hora entre las 08:00 y las 20:00. Los pasados y los ocupados salen marcados.
3. Al confirmar llama a `reservarCita`. Antes de la transacción valida la franja. Debe estar en jornada, durar de 1 a 8 horas y ser futura. También comprueba la vigencia del presupuesto.
4. Abre transacción. Bloquea en este orden la solicitud, el presupuesto y las citas del profesional con `FOR UPDATE`. Comprueba que el presupuesto siga `EMITIDO` y que el profesional esté activo.
5. Si hay solape lanza `AgendaConflictException` y hace rollback. La vista muestra el mensaje y recarga las franjas.
6. Si no hay solape, pasa el presupuesto a `ACEPTADO`, rechaza los demás, inserta la cita, pasa la solicitud a `CITA_CONFIRMADA` y avisa al profesional. Después hace commit.
7. La vista llama a `registrarPago`. El pago es una segunda transacción aparte. Si el pago falla, la cita queda confirmada sin pago y la vista lo avisa.

### 8.5 Avanzar estado de obra

1. `PanelObraActiva` pide los estados siguientes con `siguientesEstadosValidos`.
2. Al confirmar llama a `avanzarEstado`. El servicio exige el rol, que el estado pedido esté entre los que mueve el profesional y que la cuenta no esté `BLOQUEADO`.
3. Abre transacción y bloquea la solicitud. Comprueba que el profesional es el del presupuesto aceptado.
4. Si la cuenta está `CONGELADO_REVISION`, solo deja seguir obras ya empezadas.
5. Comprueba `puedeIrA`. Guarda el estado, actualiza la cita y avisa al cliente.

### 8.6 Pago, conformidad y disputa

1. Pago. `PagoService.registrarPago` exige un presupuesto `ACEPTADO` y que la obra esté en un estado pagable. Guarda el pago en `RETENIDO`. El neto es total menos comisión. Si ya hay pago lanza `DuplicateKeyException`.
2. Conformidad. `confirmarConformidad` exige `FINALIZADO` y pago `RETENIDO`. Pasa el pago a `LIBERADO` y la obra a `PAGADO`.
3. Liberación automática. La tarea programada llama a `liberarPagosVencidos`. Libera las obras `FINALIZADO` desde hace más de 4 días con pago `RETENIDO`. Sin pago registrado no toca nada.
4. Disputa. `abrirDisputa` pasa la obra a `EN_DISPUTA` y el pago a `EN_DISPUTA`. Anota el motivo en `auditoria_admin` y avisa a los administradores.
5. Mediación. En `PanelCuentas`, pestaña Disputas, el administrador llama a `resolverDisputa`. Reembolsa al cliente y deja `CANCELADO_CLIENTE`, o libera al profesional y deja `PAGADO`.

### 8.7 Valoración y congelación por RN-04

1. `DialogoValorar` llama a `ClienteController.valorar`.
2. `ValoracionService.valorar` exige puntuación de 1 a 5, que la solicitud sea suya, que esté `FINALIZADO` o `PAGADO` y que no haya otra valoración. Si ya hay una lanza `DuplicateKeyException`.
3. Abre transacción. Inserta la valoración, recalcula la media del profesional con `ValoracionDAO.promedioDelProfesional` y avisa al técnico. Hace commit.
4. Después llama a `PenalizacionService.evaluarPenalizacionAutomatica`. Si hay 3 valoraciones seguidas por debajo de 2.0, congela con `congelarSiActiva`, abre expediente en `auditoria_admin` y avisa al profesional y a los administradores.
5. Un fallo en esta revisión no pierde la valoración. Se anota en el log y la tarea programada lo reintenta.

### 8.8 Validación de acreditaciones por el administrador

1. El profesional pide la acreditación en `PanelPerfilProfesional`. `AcreditacionService.solicitarAcreditacion` valida el archivo, lo guarda en `uploads/licencias` y crea la fila `PENDIENTE`. Si ya había una `RECHAZADA`, la reenvía. Si hay una `PENDIENTE` o `VALIDADO`, rechaza.
2. `PanelAcreditaciones` lista las pendientes con `listarPendientes`.
3. El administrador aprueba con `aprobar` o rechaza con `rechazar`. El rechazo pide motivo.
4. `AcreditacionService.revisar` abre transacción. El UPDATE solo cambia la fila si sigue `PENDIENTE`. Así dos administradores no se pisan. Después guarda la auditoría y notifica al profesional. Hace commit.
5. Desde ese momento RN-01 deja emitir presupuestos en esa categoría.

### 8.9 Exportar PDF del libro técnico

1. `PanelLibroTecnico` carga el historial con `libroTecnico`. Son las solicitudes `FINALIZADO` o `PAGADO` de la vivienda.
2. El botón de exportar abre un `JFileChooser` de guardar y llama a `ClienteController.exportarExpediente`. El botón de factura llama a `exportarFactura`.
3. `PdfService` comprueba que la vivienda es del cliente. Escribe el PDF con OpenPDF. Es solo texto y una tabla. No guarda nada en la base de datos.

### 8.10 Técnicos recomendados

1. `PanelComparador` llama a `ClienteController.recomendarProfesionales`.
2. `MatchingService.recomendarParaSolicitud` exige rol `CLIENTE` y que la solicitud sea suya. Toma el CP de la vivienda.
3. `calcularRecomendaciones` carga los profesionales activos y acreditados en la categoría. Puntúa cada uno.
   - Cercanía. 40 puntos con el mismo CP, 25 con los mismos 3 primeros dígitos, 10 con los mismos 2 primeros y 0 si no.
   - Valoración. Media dividida entre 5 y multiplicada por 30. Si no hay media, usa 3.0.
   - Disponibilidad. 20 puntos con 2 citas o menos en los próximos 3 días, 10 con hasta 5 y 0 con más.
   - Éxito. 10 puntos con 0 cancelaciones esta semana, 5 con 1 y 0 con más.
4. Ordena y devuelve los 3 mejores. La distancia en km que se muestra es un valor fijo por tramo, no una distancia real. No llama a ninguna IA y no deja auditoría.

---

## 9. IA

Selección. `AIServiceFactory.crearSegunConfig` lee `ai.provider`.

| Valor | Resultado |
|---|---|
| `mock` | `AIServiceClientMock` |
| `http` o `api` | `AIServiceClient` |
| `none` o `manual` | `AsistenteIAManual`, que siempre lanza `AIServiceUnavailableException` |
| otro valor | `AIServiceClientMock` |

Mock. No usa red. Espera 50 ms. Anonimiza el texto y busca palabras clave. Con "fuga" o "grifo" responde Fontanería, con "enchufe" o "diferencial" Electricidad, y así con Cerrajería, Climatización, Albañilería y Pintura. Si no hay coincidencia responde Fontanería con urgencia normal. La urgencia sale de otras palabras como "fuga" o "cortocircuito". La redacción devuelve una plantilla fija que incluye las notas ya anonimizadas. ServiBot responde con tres textos fijos según palabras como garantía o seguro. Lanza `AIServiceUnavailableException` si el texto queda vacío.

Cliente HTTP. `AIServiceClient` usa `java.net.http.HttpClient` y Gson.
- Exige que `ai.baseUrl` empiece por `https://`. Si no, lanza `AIServiceUnavailableException`.
- Hace POST a `/triaje`, `/presupuesto` o `/servibot` con un JSON de un solo campo y cabecera `Authorization Bearer` con la clave.
- El timeout sale de `ai.timeoutSeconds`, 5 por defecto, y se aplica a la conexión y a la petición.
- Una respuesta que no sea 2xx, un error de red, un timeout o un JSON con formato raro lanzan `AIServiceUnavailableException`. La IA nunca bloquea la app. El usuario sigue en modo manual.

Anonimizador. `Anonimizador.anonimizar` sustituye por etiquetas.
- Quita emails, teléfonos españoles, DNI y NIE, direcciones que empiezan por calle, c/, avenida, plaza, paseo o carretera, y códigos postales de 5 dígitos.
- No quita nombres ni apellidos. No quita direcciones sin esas palabras. No quita otros números que parezcan personales. Y el patrón de código postal también puede tapar cualquier otro número de 5 cifras que empiece por 01 a 52.
- El cliente HTTP y el mock lo aplican antes de enviar o procesar.

Auditoría. `AsistenteService.auditar` guarda en `auditoria_ia`:
- tipo de operación,
- un resumen como "Triaje de una avería" con la longitud del texto y la nota "texto no guardado",
- la respuesta de la IA, recortada a 4000 caracteres,
- la latencia en ms,
- `aceptado_por_usuario`, que queda en verdadero por defecto.

No guarda el texto del usuario. Pero la respuesta puede contener parte de él. Por ejemplo la plantilla del mock repite las notas anonimizadas. Si la IA falla no se guarda nada. `MATCHING` existe como tipo pero nadie lo registra. `AuditoriaIADAO.actualizarAceptado` existe y ningún servicio la llama, así que la tasa de aceptación sale siempre alta sin reflejar decisiones reales del usuario.

---

## 10. Seguridad

- BCrypt. `AuthService` usa la librería `at.favre.lib:bcrypt` con coste 12. Mínimo 8 caracteres y máximo 71 bytes UTF-8 porque BCrypt solo admite 72. Nunca se guarda ni se registra la contraseña. El hash no se escribe en el log.
- Recuperación. `RecuperacionService` crea un código de 8 caracteres con `SecureRandom`. Guarda solo su hash BCrypt con coste 10. Dura 30 minutos y se marca usado. Responde igual exista o no el correo. El "correo" es una simulación y escribe el código en `logs/correo_simulado.txt`, nunca en el log principal.
- RBAC. `Rbac.exigirRol` al inicio de cada método de servicio y `Rbac.exigirPropietario` en los recursos con dueño. Se aplica en la capa de servicio, no solo en la vista. Los intentos denegados se anotan en el log con el id del usuario.
- Sesión. `SessionManager` en memoria. Cierre explícito con `logout`. Caduca a los 30 minutos sin actividad y la ventana vuelve al login. Una cuenta suspendida por el administrador pierde la sesión en la siguiente acción.
- SQL. Todo con `PreparedStatement`. Las listas dinámicas con `IN` generan solo marcadores `?` y los valores van como parámetros. Se vio en `CitaDAOJdbc` y en el filtro del marketplace.
- Logs. `java.util.logging` a `logs/localrepair.log`. Se anotan ids y no emails ni contraseñas. Las excepciones inesperadas se anotan con el nombre de la clase y no con el mensaje.
- Archivos. `FileManager` limita tipo, tamaño y firma, y evita salir de `uploads`.
- Límites. La clave de la base de datos va en `config.properties` en texto plano, fuera de git. No encontré un límite de intentos de login. La sesión es un singleton, una por proceso.

---

## 11. Pruebas

Hay 39 pruebas JUnit 5 en 9 clases bajo `src/test`. No se ejecutaron al escribir este documento. Ninguna usa MySQL.

| Clase | Pruebas | Qué cubre |
|---|---|---|
| `PresupuestoServiceTest` | 10 | RN-01, RN-03, RN-04 al emitir, rangos de tarifa y horas, caducidad de 72 h y rollback por presupuesto duplicado. |
| `PenalizacionServiceTest` | 9 | RN-04 completa con valoraciones y cancelaciones. |
| `AgendaServiceTest` | 5 | Reserva correcta, RN-02 con rollback, presupuesto caducado, cuenta congelada y franja inválida. |
| `AIServiceClientMockTest` | 4 | Triaje de fontanería y electricidad, redacción y ServiBot del mock. |
| `ValidadorTest` | 4 | Email, teléfono, campo obligatorio y tarifa. |
| `MaquinaEstadosTest` | 2 | Camino feliz y salto prohibido. |
| `RbacTest` | 2 | Rol correcto pasa y rol incorrecto lanza `AccessDeniedException`. |
| `AnonimizadorTest` | 2 | Email, teléfono, dirección y documento. |
| `MatchingServiceTest` | 1 | El técnico con el mismo CP queda primero y se devuelven los mejores. Esta prueba y `MatchingService` estaban en edición. |
| `ConexionFalsa` | no es prueba | Conexión de mentira que solo apunta commit, rollback y close. |

Cómo funcionan. Los servicios reciben DAO falsos en memoria. `TransaccionUtil.proveedorConexion` se cambia por `ConexionFalsa`. Así se prueba la lógica y la reacción a errores sin base de datos.

Qué NO cubren.
- El SQL real de los DAO y el `FOR UPDATE` con concurrencia real.
- `CancelacionService` y la política RN-07.
- `EstadoObraService`, `PagoService`, `ValoracionService` y `AuthService`.
- `RecuperacionService`, `AcreditacionService`, `AdminService`, `MensajeriaService` y `PdfService`.
- `AIServiceClient` con HTTP real, el timeout y el formato de respuesta.
- `FileManager` y todas las vistas Swing.
- La caducidad automática y la liberación automática de pagos.

El v1 pide 80 % de cobertura en servicios. No hay plugin de cobertura en el `pom.xml` y no se midió. Con esta lista, ese objetivo no se cumple.

---

## 12. Refactorizaciones y optimizaciones

Documentos en `docs/refactorizacion` y `docs/optimizacion`.

- `docs/refactorizacion/R1_extraccion_jdbc_utils.md`. Los DAO repetían lecturas de fechas, decimales y enteros nulos. Se extrajo `JdbcUtils` y se aplicó en 17 DAO. El documento explica qué se dejó sin migrar a propósito.
- `docs/refactorizacion/R2_metodo_largo_emitir_presupuesto.md`. `emitirPresupuesto` mezclaba validación, construcción y transacción. Se partió en `validarPrecondicionesEmision`, `construirPresupuestoEmitido` y `persistirEmisionTransaccional`.
- `docs/refactorizacion/R3_modularizacion_reserva_cita.md`. `reservarCita` era un bloque largo. Se partió en `comprobarVigenciaPresupuesto`, `ejecutarReservaTransaccional` y `construirCita`. El orden de bloqueo queda visible.
- `docs/optimizacion/O1_cache_categorias_servicio.md`. `CategoriaService.listar` guarda la lista en memoria con doble comprobación y la invalida al crear, editar o borrar. Las cifras de tiempo del documento no se pudieron comprobar aquí. Además el documento nombra un `PanelCategorias` que no existe en el código.

- `docs/optimizacion/O2_matching_consulta_unica_citas.md`. El matching pedía las citas de cada profesional en una consulta aparte. Ahora `contarCitasPorProfesionalEntre` las cuenta todas en una sola.
- `docs/optimizacion/O3_indice_marketplace.md`. Índice `idx_solicitudes_marketplace` sobre estado, categoría y urgencia. La pantalla del marketplace solo envía el código postal a la consulta, así que hoy esa mejora casi no se nota en la aplicación. El documento lo avisa.

Quedan documentadas las 3 refactorizaciones y las 3 optimizaciones que pide el enunciado.

---

## 13. Limitaciones conocidas y cosas aplazadas

Se contrastó `CAMBIOS_V2.md`, secciones 4 y 5, con el código.

### Lo que dice CAMBIOS_V2 y es cierto

- PDF hecho con OpenPDF. Sí, con `PdfService` y botones en el libro técnico.
- Notificaciones por email y SMS simuladas. Sí. Se guarda una notificación interna y se anota en el log.
- Cliente HTTP, mock, anonimizador y factoría de IA. Sí.
- El anonimizador no quita nombres propios y la auditoría no guarda el texto. Sí.
- Matching con 40, 30, 20 y 10 puntos y top 3. Sí.
- Caché de categorías. Sí.
- Zona por prefijo de CP y radio sin calcular. Sí.

### Lo que dice CAMBIOS_V2 y hoy no es del todo cierto
- "El resto del v1 se implementa". Al comprobarlo el 16/11 no era cierto para la interfaz, porque cinco casos tenían servicio y controlador sin pantalla. Se programaron todas hasta el 02/12/2026.
  - Gestión de categorías por el administrador, CU-22 y RF-29. Ya tiene pantalla.
  - Mensajería entre cliente y profesional, RF-31. Ya tiene pantalla. Pendiente decidir cómo entra el técnico antes de ser aceptado.
  - Reprogramar una cita, parte de RF-10 y CU-11. Ya tiene pantalla con el botón Cambiar fecha.
  - Cambiar la contraseña con sesión iniciada. Ya tiene pantalla para los tres roles.
  - Editar el perfil del cliente, parte de RF-03. Ya tiene pantalla Mi perfil. El administrador no tiene perfil.
- "Reprogramar con menos de 24 h se trata como cancelación". El código lo rechaza con `ValidationException`. No cancela solo.
- "La tabla se actualiza al cierre". Sigue sin actualizarse.
- "Si falla algo el usuario sigue en modo manual". Es cierto. Antes había un fallo de cableado que ya se corrigió. Ver abajo.

### Fallo de cableado de la IA. Corregido

Al escribir este documento se vio que `SolicitudService` y `PresupuestoService` creaban su asistente con `AsistenteIAManual`. Por eso el triaje de averías y la redacción de presupuestos caían siempre en modo manual, aunque `ai.provider` fuera `mock` o `http`. Ya se corrigió. Ahora sus constructores vacíos usan `AIServiceFactory.crearSegunConfig`, igual que ServiBot.

### Otras limitaciones

- No hay pasarela de pago real. Solo registro y estado del pago.
- Las reservas y el pago son dos transacciones separadas.
- La distancia del matching es un valor fijo por tramo de CP.
- La tasa de aceptación de IA no refleja decisiones del usuario.
- Cobertura de pruebas baja. Ver sección 11.
- `AuthController` tiene un comentario antiguo que dice que el token de recuperación se muestra en pantalla. Hoy se escribe en `logs/correo_simulado.txt`.
- Los datos de demo y la clave `Demo1234!` son solo para desarrollo.
- Copias de seguridad. Existen los scripts `db/backup/backup.sh` y `backup.bat`. No se probaron aquí.

---

## 14. Preguntas probables del profesor

1. **¿Por qué JDBC y no JPA o Hibernate?**
   Fue una decisión del v1. Se quería control directo del SQL y de los bloqueos `SELECT ... FOR UPDATE`. Un ORM esconde eso. Además evita una capa más que explicar.

2. **¿Cómo se evita la doble reserva?**
   `AgendaService.reservarCita` abre una transacción. Bloquea la solicitud, el presupuesto y las citas del profesional con `FOR UPDATE`. Si hay solape lanza `AgendaConflictException` y hace rollback. Lo que no hice fue probarlo con dos clientes reales a la vez contra MySQL.

3. **¿Qué pasa si la IA falla o tarda más de 5 segundos?**
   El cliente HTTP corta la petición y lanza `AIServiceUnavailableException`. El usuario ve un aviso y sigue en modo manual sin perder lo escrito.

4. **¿Cómo se guarda la contraseña?**
   Con BCrypt coste 12. Solo se guarda el hash. Nunca va a un log. Se pide mínimo 8 caracteres y máximo 71 bytes.

5. **¿Qué datos se mandan a la IA?**
   El texto de la avería, tras pasar por `Anonimizador`. Quita email, teléfono, DNI, direcciones con calle o avenida y códigos postales. No quita nombres propios. Lo digo claro.

6. **¿Cómo se calcula la comisión?**
   `Presupuesto.calcularTotales`. Total es horas por tarifa más materiales. Comisión es el total por el porcentaje de la categoría entre 100. Todo con `BigDecimal` y 2 decimales.

7. **¿Por qué `BigDecimal` y no `double`?**
   Por precisión con dinero. El v1 usaba `double` y se cambió. Está en `CAMBIOS_V2.md`.

8. **¿Dónde se comprueba el rol del usuario?**
   En la capa de servicio con `Rbac.exigirRol`. La vista solo oculta opciones. Si alguien salta la vista, el servicio lo para con `AccessDeniedException`.

9. **¿Qué pasa si se corta MySQL a mitad de una operación?**
   Los servicios usan `TransaccionUtil`. Si hay excepción hacen rollback. Si la conexión se cierra sin commit, `TransaccionUtil.cerrar` hace rollback. No queda nada a medias dentro de esa transacción.

10. **¿Cómo se congela una cuenta?**
    `PenalizacionService.evaluarPenalizacionAutomatica` mira las 3 últimas valoraciones y las cancelaciones injustificadas de 7 días. Se ejecuta tras cada valoración y cancelación y cada 15 minutos. Congela con un UPDATE condicionado a `ACTIVO` para no duplicar el expediente.

11. **¿Qué pasa con las obras de un profesional congelado?**
    Puede terminar las que ya empezaron. No puede iniciar las que están en `CITA_CONFIRMADA`, ni ver el marketplace, ni emitir presupuestos, ni recibir reservas.

12. **¿Cómo se prueban las reglas sin base de datos?**
    Los servicios reciben los DAO por constructor. Las pruebas usan DAO falsos en memoria y una `ConexionFalsa`. Se prueba la lógica, no el SQL.

13. **¿Por qué no hay pool de conexiones?**
    Se abre una conexión por operación con `DriverManager`. Es más simple de explicar. Para una app de escritorio con un usuario es suficiente. Está anotado como cambio respecto al v1.

14. **¿Qué hace el administrador cuando hay una disputa?**
    Mira la solicitud en la pestaña Disputas. Decide reembolsar al cliente o liberar el pago al profesional con un motivo. `PagoService.resolverDisputa` lo aplica y lo deja en `auditoria_admin`.

15. **¿Qué se dejó fuera o a medias?**
    Fuera por diseño. Pasarela de pago real, GPS y apps móviles. A medias. Los mensajes dejan sin decidir el acceso del técnico antes de aceptar su presupuesto y reprogramar usa franjas de 1 hora. Faltan 2 optimizaciones documentadas. La cobertura de pruebas es baja.

16. **¿Quién escribió el código?**
    Parte del código se generó con un Asistente de IA en el IDE. Cada fase se revisó antes de aceptarla y las refactorizaciones y optimizaciones quedan documentadas en `docs`. Roberto debe poder explicar cada parte con este documento.
