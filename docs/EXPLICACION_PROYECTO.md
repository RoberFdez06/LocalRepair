# Guía y Desglose Arquitectural de LocalRepair (Extracción Graphify)

Este documento detalla la estructura completa de **LocalRepair** organizada por capas arquitectónicas y componentes a partir del grafo de conocimiento extraído (2.395 nodos y 10.226 aristas).

---

## 1. Entrada y Configuración del Sistema

- **`src/main/java/com/localrepair/App.java`**: Punto de entrada (`main()`) de la aplicación de escritorio Java Swing. Inicializa la base de datos, el tema visual, la configuración de registro y arranca `VentanaAcceso` o `VentanaPrincipal`.
- **`src/main/java/com/localrepair/config/AppConfig.java`**: Gestiona la carga de variables y parámetros de configuración (`config.properties`, rutas de almacenamiento local, timeouts, credenciales de base de datos).
- **`src/main/java/com/localrepair/config/Database.java`**: Proveedor de conexiones JDBC hacia MySQL utilizando un pool ligero o conexión gestionada.
- **`src/main/java/com/localrepair/config/LoggerConfig.java`**: Configuración centralizada de `java.util.logging` para registrar auditorías y errores en ficheros dentro de `logs/`.

---

## 2. Enums de Dominio (`enums/`)

Representan las máquinas de estado y valores finitos del negocio:
- **`EstadoCita.java`**: Estados del ciclo de vida de una cita presencial (`PROGRAMADA`, `EN_EJECUCION`, `COMPLETADA`, `CANCELADA`).
- **`EstadoCuenta.java`**: Estados de cuenta del usuario (`ACTIVO`, `BLOQUEADO`, `CONGELADO_REVISION`).
- **`EstadoPago.java`**: Estados de la retención de pago (`RETENIDO`, `LIBERADO`, `EN_DISPUTA`, `REEMBOLSADO`).
- **`EstadoPresupuesto.java`**: Ciclo de vida de las propuestas económicas (`BORRADOR`, `EMITIDO`, `ACEPTADO`, `RECHAZADO`, `CADUCADO`).
- **`EstadoSolicitud.java`**: Estados de la avería (`ABIERTA`, `PRESUPUESTADA`, `CITA_CONFIRMADA`, `EN_CAMINO`, `EN_PROCESO`, `FINALIZADO`, `CANCELADO_CLIENTE`, `CANCELADO_PRO`, `EN_DISPUTA`, etc.).
- **`EstadoValidacion.java`**: Estados de verificación documental del profesional (`PENDIENTE`, `VALIDADO`, `RECHAZADO`).
- **`NivelUrgencia.java`**: Clasificación de prioridad de la avería (`NORMAL`, `URGENTE_24H`, `EMERGENCIA`).
- **`RolUsuario.java`**: Roles del sistema (`CLIENTE`, `PROFESIONAL`, `ADMINISTRADOR`).
- **`TipoOperacionIA.java`**: Tipos de asistencia por IA (`TRIAJE`, `MATCHING`, `REDACCION_PRESUPUESTO`, `SERVIBOT`).

---

## 3. Excepciones de Negocio (`exceptions/`)

Jerarquía que hereda de `LocalRepairException`:
- **`LocalRepairException.java`**: Excepción raíz no comprobada / comprobada del dominio.
- **`ValidationException.java`**: Fallos de validación en formularios y reglas de negocio con lista de campos erróneos.
- **`EntityNotFoundException.java`**: Lanzada cuando un ID consultado no existe en base de datos.
- **`DuplicateKeyException.java`**: Conflicto por email, DNI/NIE o clave única duplicada.
- **`InvalidStateTransitionException.java`**: Intento de cambiar un estado a otro no permitido en la máquina de estados.
- **`InvalidValueRangeException.java`**: Valores monetarios, porcentajes o fechas fuera del rango permitido.
- **`AccessDeniedException.java`**: Control de autorización por RBAC cuando el rol no tiene privilegios.
- **`AccountFrozenException.java`**: Operación denegada por cuenta suspendida o en revisión.
- **`UnaccreditedProfessionalException.java`**: Profesional intentando emitir presupuestos sin documentación aprobada.
- **`AgendaConflictException.java`**: Solapamiento de citas o franjas horarias no disponibles.
- **`ReferencedEntityException.java`**: Violación de integridad referencial o dependencia externa bloqueante.
- **`AIServiceUnavailableException.java`**: Fallback cuando el servicio/heurística de IA no responde.

---

## 4. Modelos de Dominio (`models/`)

Entidades principales de datos:
- **`Usuario.java`**: Entidad base de usuarios (id, email, password_hash, rol, estado, fecha_alta).
- **`Cliente.java`**: Datos específicos del perfil cliente (teléfono, preferencias).
- **`Profesional.java`**: Datos del técnico (categoría principal, radio de acción en km, acreditado, bio, penalizaciones).
- **`SolicitudAveria.java`**: Entidad central (God Node) de la incidencia reportada por el cliente.
- **`Vivienda.java`**: Inmueble donde se ubica la avería (dirección, CP, tipo de vivienda).
- **`Presupuesto.java`**: Oferta económica emitida por un profesional (desglose mano de obra, materiales, total, plazo).
- **`Cita.java`**: Cita agendada para diagnóstico o ejecución de la reparación.
- **`Pago.java`**: Registro del pago retenido con custodia (escrow simulado) y liberación.
- **`Valoracion.java`**: Reseña y puntuación (1 a 5 estrellas) emitida por el cliente tras finalizar.
- **`Cancelacion.java`**: Registro de cancelaciones con motivo, parte responsable y penalizaciones aplicadas.
- **`Mensaje.java`**: Mensajería directa entre cliente y profesional para una solicitud.
- **`Notificacion.java`**: Alertas en la bandeja de entrada del usuario.
- **`AdjuntoSolicitud.java`**: Fotos o archivos adjuntos a una avería.
- **`CategoriaServicio.java`**: Catálogo de gremios/especialidades (Fontanería, Electricidad, Albañilería, etc.).
- **`AcreditacionProfesional.java`**: Documentos acreditativos (carnet profesional, IAE, seguro RC).
- **`AuditoriaAdmin.java`**: Trazabilidad de acciones realizadas por el rol Administrador.
- **`AuditoriaIA.java`**: Trazabilidad de peticiones, tokens y respuestas generadas por los módulos de IA.
- **`TokenRecuperacion.java`**: Tokens temporales para restablecer contraseñas olvidadas.

---

## 5. DTOs de Transferencia (`dto/`)

Estructuras optimizadas para la comunicación entre capas de servicio y vistas Swing:
- **`RegistroUsuarioDTO.java`**: Datos del formulario de alta unificado.
- **`PresupuestoDTO.java`**: Entrada de creación/modificación de presupuestos.
- **`PresupuestoConProfesionalDTO.java`**: Vista combinada del presupuesto con la valoración y nombre del técnico.
- **`FiltroMarketplaceDTO.java`**: Criterios de filtrado de averías disponibles para técnicos.
- **`ResumenMarketplaceDTO.java`**: Tarjeta de avería para la bolsa de trabajo.
- **`FranjaDTO.java`**: Franjas horarias y disponibilidad en la agenda.
- **`HistorialViviendaDTO.java`**: Registro histórico de averías de un inmueble (Libro Técnico).
- **`MetricasDashboardDTO.java`**: KPIs calculados para los paneles de mando.
- **`TriajeResultadoDTO.java`**: Clasificación automática sugerida de la avería (urgencia, categoría estimada).
- **`RecomendacionDTO.java`**: Puntuación de matching entre técnico y solicitud.
- **`AcreditacionPendienteDTO.java`**: Fila de acreditaciones pendientes para el panel de administración.

---

## 6. Capa de Acceso a Datos (`repository/` y `repository/jdbc/`)

Interfaces DAO e implementaciones con `PreparedStatement` seguro:
- **`UsuarioDAO` / `UsuarioDAOJdbc`**: CRUD de cuentas de usuario y consultas por email.
- **`ClienteDAO` / `ClienteDAOJdbc`**: Acceso al perfil del cliente.
- **`ProfesionalDAO` / `ProfesionalDAOJdbc`**: Búsqueda de profesionales por categoría, radio y estado.
- **`SolicitudDAO` / `SolicitudDAOJdbc`**: Consultas y cambios de estado de solicitudes y averías.
- **`ViviendaDAO` / `ViviendaDAOJdbc`**: Gestión de viviendas por cliente.
- **`PresupuestoDAO` / `PresupuestoDAOJdbc`**: Emisión, consulta y aceptación de presupuestos.
- **`CitaDAO` / `CitaDAOJdbc`**: Control de huecos de agenda y estados de citas.
- **`PagoDAO` / `PagoDAOJdbc`**: Transacciones de pago y escrow.
- **`ValoracionDAO` / `ValoracionDAOJdbc`**: Cálculo de medias de puntuación y listado de opiniones.
- **`CancelacionDAO` / `CancelacionDAOJdbc`**: Conteo de cancelaciones semanales y motivos.
- **`MensajeDAO` / `MensajeDAOJdbc`**: Hilo de mensajes entre usuarios.
- **`NotificacionDAO` / `NotificacionDAOJdbc`**: Bandeja de notificaciones y marcado de leídas.
- **`AdjuntoDAO` / `AdjuntoDAOJdbc`**: Metadatos de archivos adjuntos.
- **`CategoriaDAO` / `CategoriaDAOJdbc`**: Catálogo de categorías activas.
- **`AcreditacionDAO` / `AcreditacionDAOJdbc`**: Verificación de documentos de profesionales.
- **`AuditoriaAdminDAO` / `AuditoriaAdminDAOJdbc`**: Inserción y consulta del log de auditoría administrativa.
- **`AuditoriaIADAO` / `AuditoriaIADAOJdbc`**: Registro de operaciones IA.
- **`TokenRecuperacionDAO` / `TokenRecuperacionDAOJdbc`**: Validación y expiración de tokens de recuperación.
- **`DashboardDAO` / `DashboardDAOJdbc`**: Consultas analíticas agregadas para KPIs y métricas.

---

## 7. Capa de Servicios de Negocio (`services/`)

Contiene las reglas de negocio (RN-01 a RN-15), validaciones y control de transacciones:
- **`AuthService.java`**: Autenticación, hashing BCrypt y cierre de sesión.
- **`UsuarioService.java`**: Gestión de perfiles y cambios de datos de usuario.
- **`SolicitudService.java`**: Lógica de publicación, triaje y ciclo de vida de averías.
- **`ViviendaService.java`**: Alta y consulta del libro técnico de viviendas.
- **`PresupuestoService.java`**: Reglas de emisión (RN-03, RN-04), límites y caducidad.
- **`AgendaService.java`**: Detección de colisiones de agenda y reserva de citas (RN-05).
- **`EstadoObraService.java`**: Coordinación de transiciones de estados de ejecución (RN-06 a RN-10).
- **`PagoService.java`**: Retención de pago inicial y liberación tras firma/conformidad (RN-11).
- **`ValoracionService.java`**: Reglas para admitir valoraciones solo en trabajos completados (RN-12).
- **`CancelacionService.java`**: Penalizaciones y políticas de cancelación antes o después de 24h (RN-08).
- **`PenalizacionService.java`**: Control de faltas, cancelaciones reiteradas y congelación automática de cuentas.
- **`AcreditacionService.java`**: Validación de títulos y desbloqueo de profesionales.
- **`CategoriaService.java`**: Gestión de oficios y gremios.
- **`MensajeriaService.java`**: Envío y recepción de mensajes asociados a una obra.
- **`NotificacionService.java`**: Generación de alertas para los usuarios.
- **`RecuperacionService.java`**: Flujo de reseteo de contraseñas.
- **`AdminService.java`**: Métricas globales, desbloqueo de cuentas y resolución de disputas.
- **`AuditoriaIAService.java`**: Monitorización de costes y auditoría de IA.
- **`TransaccionUtil.java`**: Ejecutor de bloques transaccionales con `commit` y `rollback` seguro.
- **`services/ai/AsistenteIA.java`**: Interfaz de los motores inteligentes.
- **`services/ai/AsistenteIAManual.java`**: Implementación determinista / heurística de triaje, redacción asistida y ServiBot.

---

## 8. Seguridad y Controladores (`security/` y `controllers/`)

- **`security/Rbac.java`**: Matriz de permisos y control de acceso basado en roles.
- **`security/SessionManager.java`**: Almacena el usuario conectado en la sesión actual de la app de escritorio y controla expiraciones por inactividad.
- **`controllers/Resultado.java`**: Objeto monádico contenedor de éxito o error con mensaje descriptivo para la UI.
- **`controllers/AuthController.java`**: Orquesta inicio de sesión, registro y logout.
- **`controllers/ClienteController.java`**: Coordina todas las acciones del cliente (solicitar, comparar, agendar, pagar, valorar).
- **`controllers/ProfesionalController.java`**: Coordina el marketplace, presupuesto, calendario y seguimiento de obra del técnico.
- **`controllers/AdminController.java`**: Coordina validación de credenciales, bloqueo de usuarios y analítica.
- **`controllers/GeneralController.java`**: Notificaciones globales, mensajería y perfil.

---

## 9. Utilidades (`util/`)

- **`Validador.java`**: Métodos estáticos de validación de formato (DNI/NIE, email, código postal español, teléfonos).
- **`FileManager.java`**: Carga, almacenamiento local seguro y validación de tipos MIME/tamaño de imágenes de averías.
- **`DatosDemo.java`**: Población automática de datos de prueba para demostración y evaluación docente.

---

## 10. Interfaz de Usuario Swing (`views/`)

### Vista Base y Navegación
- **`ContextoApp.java`**: Punto central de inyección de controladores y servicios para las vistas.
- **`Navegador.java`**: Interfaz de cambio de panel y apilado de navegación.
- **`PanelNavegable.java`**: Clase base de la que heredan los paneles de pantalla.
- **`VentanaPrincipal.java`**: Marco principal (`JFrame`) que contiene la cabecera, menú lateral y contenedor de tarjetas.

### Componentes Reutilizables (`views/components/`)
- **`Tema.java`**: Paleta cromática corporativa, tipografías y soporte de temas (Claro/Oscuro).
- **`Iconos.java`**: Generador y cargador de vectores gráficos / iconos en botones y etiquetas.
- **`CampoValidado.java`**: `JTextField` con borde reactivo y mensaje de error en tiempo real.
- **`Botones.java`**: Estilos primarios, secundarios y de peligro.
- **`Etiqueta.java`**: Tipografía normalizada para títulos, subtítulos y textos tenues.
- **`Tarjeta.java` & `TarjetaKpi.java`**: Contenedores redondeados con sombra para métricas y resúmenes.
- **`TarjetaPresupuesto.java`**: Componente visual para comparar presupuestos recibidos.
- **`InsigniaEstado.java` & `InsigniaUrgencia.java`**: Badges visuales de colores según estado de la avería.
- **`Estrellas.java`**: Componente interactivo para puntuar con estrellas de 1 a 5.
- **`Pastilla.java`**: Tags o etiquetas de categorías.
- **`TablaFiltrable.java`**: `JTable` personalizada con búsqueda, filtrado y renderizado coherente.
- **`Dialogos.java` & `DialogoCarga.java`**: Modales de confirmación, alerta y spinner de carga asíncrona.
- **`TareaAsync.java`**: Envoltorio sobre `SwingWorker` para no congelar la UI de Swing durante llamadas pesadas.
- **`Interruptor.java`**: Switch toggle para opciones binarias.
- **`PanelTema.java`**: Selector de tema visual para la barra de herramientas.

### Pantallas de Autenticación (`views/auth/`)
- **`VentanaAcceso.java`**: Ventana inicial de login y registro.
- **`VistaLogin.java`**: Formulario de credenciales con recordatorio de contraseña.
- **`VistaRegistro.java`**: Asistente de alta distinguiendo rol Cliente o Profesional.
- **`VistaRecuperar.java`**: Petición de recuperación y verificación de token.
- **`CuentasDemo.java`**: Acceso rápido con 1 clic para cuentas preconfiguradas del evaluador.
- **`BotonModo.java`**: Botón alternador de vista.

### Pantallas del Cliente (`views/cliente/`)
- **`PanelesCliente.java`**: Factoría y catálogo de vistas del cliente.
- **`PanelDashboard.java`**: Resumen de averías activas, últimas notificaciones y accesos rápidos.
- **`PanelNuevaSolicitud.java`**: Asistente paso a paso para reportar avería (con triaje IA y subida de fotos).
- **`PanelMisSolicitudes.java`**: Listado de incidencias con filtrado por estado.
- **`PanelComparador.java`**: Comparador lado a lado de presupuestos recibidos para una avería.
- **`PanelReservaCita.java`**: Calendario interactivo y selección de franja para agendar cita.
- **`CalendarioMes.java`**: Componente de cuadrícula mensual para elegir fechas disponibles.
- **`PanelLibroTecnico.java`**: Historial de averías y reparaciones agrupadas por vivienda.
- **`DialogoViviendas.java`**: Modal de gestión de viviendas asociadas al cliente.
- **`DialogoValorar.java`**: Modal para calificar y dejar reseña al técnico una vez finalizada la obra.
- **`ColumnaAccion.java`, `Formato.java`, `Caja.java`, `DatosCliente.java`, `ParametroAgenda.java`, `PanelPagina.java`**: Componentes auxiliares de layout y formato.

### Pantallas del Profesional (`views/profesional/`)
- **`PanelesProfesional.java`**: Factoría de vistas del técnico.
- **`PanelMarketplace.java`**: Bolsa de trabajo con averías disponibles según su radio y especialidad.
- **`FormularioPresupuesto.java`**: Emisión detallada de propuesta con desglose y redactor asistido por IA.
- **`PanelAgenda.java`**: Vista de agenda con las citas confirmadas y rutas del día.
- **`PanelObraActiva.java`**: Panel de seguimiento paso a paso del estado de la reparación (en camino, en proceso, firma).
- **`PanelPerfilProfesional.java`**: Información pública, valoraciones acumuladas y estado de acreditación.
- **`AyudaVista.java` & `CajaAviso.java`**: Banners explicativos y consejos de operativa.

### Pantallas de Administración (`views/admin/`)
- **`PanelesAdmin.java`**: Factoría de vistas de administración.
- **`PanelDashboard.java`**: Métricas clave del sistema (volumen de averías, disputas, ingresos retenidos).
- **`PanelCuentas.java`**: Listado, filtrado y acciones de congelación/activación de usuarios.
- **`PanelAcreditaciones.java`**: Bandeja de entrada para revisar y aprobar la documentación de nuevos técnicos.
- **`PanelDisputas.java`**: Mediación y resolución de incidencias con retención de pagos en conflicto.
- **`PanelRegistroAdmin.java`**: Visor de los logs de auditoría administrativa e intervenciones del sistema.
- **`ExpedienteCuenta.java` & `CeldasAdmin.java`**: Ficha técnica detallada de usuario y renderizadores de tabla.

---

## 11. Infraestructura y Base de Datos

- **`docker/docker-compose.yml`**: Orquestación del contenedor MySQL con variables de entorno, volumen persistente y puerto expuesto 3306.
- **`db/backup/backup.sh`**: Script Bash para exportar volcados de base de datos automatizados con `mysqldump`.
- **`pom.xml`**: Configuración de Maven con dependencias (MySQL Connector/J, BCrypt, FlatLaf para Swing, JUnit, etc.).
