# Especificación de Requisitos del Sistema - LocalRepair

**Proyecto:** LocalRepair  
**Autor:** Roberto Fernández Mañero  
**Versión del documento:** v1.0 (05/10/2026)

---

## 1. Introducción y Alcance

### 1.1. Propósito del Documento
Este documento define de forma detallada y rigurosa el conjunto de requisitos funcionales, requisitos no funcionales, restricciones tecnológicas y reglas de negocio que componen el sistema **LocalRepair**. Funciona como referencia técnica para el desarrollo, la arquitectura del software y la validación mediante pruebas automatizadas.

### 1.2. Alcance del Sistema

#### Dentro del Alcance
* **Módulo de Clientes (Solicitantes):**
  * Registro y publicación de incidencias con descripción, ubicación, nivel de urgencia (`NORMAL`, `URGENTE_24H`, `EMERGENCIA`) y fotografías adjuntas.
  * Comparador visual de presupuestos en formato de tarjetas desglosando costes y reputación del técnico.
  * Reserva y confirmación de citas con bloqueo explícito de agenda.
  * Sistema de valoraciones y reseñas restringido a servicios finalizados.
  * Expediente e historial digital de reparaciones agrupado por propiedad (Libro Técnico de la Vivienda).
  * Solicitud de cancelación y reprogramación con aplicación de retenciones.
  * Registro y seguimiento del estado financiero del pago en depósito (*escrow*).

* **Módulo de Profesionales (Técnicos):**
  * Configuración del perfil operativo, especialidades acreditadas, tarifa base por hora y zona de cobertura (código postal de origen y radio en kilómetros).
  * Tablero interactivo (*marketplace*) para explorar e interaccionar con solicitudes abiertas filtrables por zona, categoría y urgencia.
  * Generador de presupuestos desglosados en mano de obra y materiales.
  * Agenda de trabajo interactiva con prevención automática de solapamientos horarios.
  * Seguimiento y actualización de la máquina de estados completa del servicio.
  * Reporte de cancelaciones justificadas por fuerza mayor para evitar sanciones automáticas.

* **Módulo de Inteligencia Artificial:**
  * Triaje y categorización automática de averías, detección de urgencias y sugerencia de repuestos.
  * Algoritmo de recomendación (*matching*) para sugerir los 3 profesionales más aptos por proximidad, disponibilidad y valoración.
  * Asistente de redacción para transformar notas informales del técnico en propuestas comerciales estructuradas.
  * Chatbot de consulta técnica (ServiBot) para soporte en diagnóstico y normativas.

* **Módulo de Administración y Negocio:**
  * Panel de verificación y aprobación manual de credenciales y licencias profesionales.
  * Motor automático de cálculo de comisiones según la categoría del servicio.
  * Sistema automático de penalización y congelación de cuentas por bajas calificaciones o cancelaciones.
  * Cuadro de mando analítico con métricas clave de actividad, facturación global, comisiones y tiempos de respuesta.
  * Registro de auditoría anonimizado de interacciones con modelos de Inteligencia Artificial.
  * Administración centralizada de usuarios, categorías de servicio y comisiones.

* **Módulo Transversal:**
  * Sistema de notificaciones multicanal.
  * Mensajería interna/chat entre cliente y profesional asociado a cada incidencia.
  * Gestión centralizada y validación de archivos adjuntos (imágenes, PDF).
  * Mecanismo de recuperación de contraseña y verificación de cuenta.

#### Fuera del Alcance
* Pasarela de pagos en línea e integración bancaria real con tarjeta de crédito en tiempo real (la plataforma gestiona el registro y estado del cobro en *escrow*, pero no procesa directamente transacciones con pasarelas financieras de terceros).
* Geolocalización GPS y rastreo en vivo sobre mapa en tiempo real durante los desplazamientos del técnico.
* Aplicaciones móviles nativas (iOS / Android), limitándose el sistema a un entorno de escritorio nativo Java Swing.
* Sincronización o integración con sistemas ERP o contabilidad de terceros.
* Gestión de inventario físico y stock de repuestos en almacén.
* Canales de comunicación en vivo por voz o videollamada.

---

## 2. Catálogo de Requisitos Funcionales

### Módulo General y Autenticación
* **RF-01 - Registrar usuario:** El sistema permitirá el registro de nuevos usuarios en la plataforma, asignando su rol (`CLIENTE` o `PROFESIONAL`) y solicitando los datos personales y credenciales de acceso correspondientes.
* **RF-02 - Autenticar usuario:** El sistema permitirá a los usuarios registrados iniciar sesión mediante sus credenciales (correo electrónico y contraseña hash), otorgando acceso y permisos de interfaz mediante Control de Acceso Basado en Roles (RBAC).
* **RF-03 - Gestionar perfil de usuario:** El sistema permitirá a los usuarios consultar y modificar sus datos personales, información de contacto y preferencias de la cuenta.

### Módulo 1: Clientes (Solicitantes)
* **RF-04 - Gestionar propiedades de la vivienda:** El sistema permitirá al cliente registrar, editar y administrar sus propiedades o inmuebles para vincular las solicitudes de avería y estructurar su historial técnico.
* **RF-05 - Registrar solicitud de avería:** El sistema permitirá a los clientes publicar solicitudes de reparación vinculadas a una propiedad, especificando título, descripción detallada, imágenes/adjuntos multimedia, ubicación y nivel de urgencia (`NORMAL`, `URGENTE_24H` o `EMERGENCIA`).
* **RF-06 - Consultar y comparar presupuestos:** El sistema ofrecerá una interfaz comparativa en formato de tarjetas para visualizar las propuestas recibidas, detallando precio total, desglose de mano de obra y materiales, tiempo estimado y la valoración/reputación del profesional.
* **RF-07 - Reservar cita y confirmar servicio:** El sistema permitirá al cliente seleccionar una propuesta de presupuesto y confirmar la reserva eligiendo una fecha y franja horaria disponible en la agenda del profesional.
* **RF-08 - Valorar y reseñar servicio:** El sistema permitirá al cliente otorgar una puntuación (de 1 a 5 estrellas) y redactar un comentario sobre la intervención, habilitando esta funcionalidad únicamente cuando el servicio haya sido completado.
* **RF-09 - Consultar libro técnico e historial de la vivienda:** El sistema registrará y mostrará el expediente técnico cronológico de cada propiedad del cliente, detallando reparaciones pasadas, profesionales intervinientes, fechas y repuestos utilizados.
* **RF-10 - Solicitud de cancelación y reprogramación (Vista Cliente):** El sistema permitirá al cliente cancelar o solicitar cambio de fecha/hora de una cita confirmada, aplicando las retenciones o penalizaciones fijadas por las reglas del negocio.
* **RF-11 - Gestión de pagos y transacciones:** Registro del pago del presupuesto aceptado por parte del cliente, retención temporal de los fondos (*escrow*) y emisión de comprobante/factura simplificada.

### Módulo 2: Profesionales (Técnicos)
* **RF-12 - Gestionar perfil profesional y zona de cobertura:** El sistema permitirá al profesional configurar sus especialidades técnicas, delimitar su ámbito geográfico de actuación (por códigos postales o radio en kilómetros) y establecer su tarifa base por hora.
* **RF-13 - Explorar marketplace de trabajos:** El sistema proporcionará un tablero interactivo con las averías abiertas, permitiendo al profesional filtrar las solicitudes por zona geográfica, categoría de servicio y nivel de urgencia.
* **RF-14 - Generar y enviar presupuesto desglosado:** El sistema permitirá a los profesionales emitir propuestas detallando horas estimadas, tarifa/hora y coste de repuestos, restringiendo el envío únicamente a las categorías en las que el profesional haya sido previamente validado por un administrador (RN-01).
* **RF-15 - Gestionar agenda e itinerario diario:** El sistema mostrará al profesional una vista de calendario con sus citas programadas y el orden u hoja de ruta para sus intervenciones diarias.
* **RF-16 - Prevenir solapamiento de agenda:** El sistema bloqueará automáticamente cualquier intento de confirmación o asignación de cita que coincida en fecha y tramo horario con una reserva previa en la agenda del técnico (RN-02).
* **RF-17 - Máquina de estados completa de la obra:** El sistema gestionará la secuencia de estados para reflejar el ciclo de vida real de la obra:
  $$\text{ACEPTADO} \rightarrow \text{EN\_CAMINO} \rightarrow \text{EN\_PROCESO} \rightarrow (\text{PENDIENTE\_REPUESTO}) \rightarrow \text{FINALIZADO} \rightarrow \text{PAGADO}$$
* **RF-18 - Reprogramación y cancelación justificada (Vista Profesional):** El sistema permitirá al técnico reportar cancelaciones por causas justificadas (fuerza mayor, avería de vehículo) para evitar la activación automática de la congelación preventiva de la cuenta (RN-04).

### Módulo 3: Servicios de Inteligencia Artificial
* **RF-19 - Triaje y categorización automática de averías:** El sistema analizará el texto explicativo de la solicitud del cliente para clasificar de forma autónoma la categoría del problema, inferir el nivel de urgencia y sugerir repuestos preliminares.
* **RF-20 - Generar recomendaciones de técnicos (Matching):** El sistema evaluará cercanía, disponibilidad de agenda, valoración media y tasa de éxito previo para recomendar al cliente los 3 profesionales más aptos para su avería.
* **RF-21 - Asistir en la redacción de presupuestos:** El sistema permitirá convertir notas o apuntes técnicos esquemáticos del profesional en propuestas comerciales redactadas en lenguaje claro y formal.
* **RF-22 - Consultar asistente técnico (ServiBot):** El sistema ofrecerá un chatbot interactivo de soporte para que los profesionales resuelvan dudas sobre normativas vigentes, esquemas de montaje o secuencias de diagnóstico.

### Módulo 4: Administración y Negocio
* **RF-23 - Verificar credenciales y licencias de profesionales:** El sistema permitirá a los administradores revisar, validar o rechazar la documentación y certificaciones aportadas por los profesionales antes de habilitar su actividad en cada categoría (RN-01).
* **RF-24 - Calcular importes y comisiones de plataforma:** El sistema calculará explícitamente el importe total del trabajo y la comisión de la plataforma en función del porcentaje asignado a la categoría del servicio (RN-03).
* **RF-25 - Aplicar congelación preventiva por penalización automática:** El sistema actualizará de manera automática el estado de un profesional a `CONGELADO_REVISION` si este acumula 3 valoraciones consecutivas inferiores a 2.0 estrellas o 2 cancelaciones injustificadas en un periodo de 7 días (RN-04).
* **RF-26 - Visualizar cuadro de mando analítico:** El sistema proporcionará al administrador un panel con métricas consolidadas sobre volumen de incidencias por zona, facturación global, comisiones generadas y tiempo medio de resolución.
* **RF-27 - Registrar auditoría de operaciones de IA:** El sistema almacenará un registro de cada interacción con los modelos de Inteligencia Artificial, guardando los datos de solicitud (*prompts* anonimizados), respuestas de la API, tasa de aceptación por parte del usuario y métricas de satisfacción.
* **RF-28 - Administración de usuarios y suspensión de cuentas:** Panel administrativo para activar, congelar, suspender o bloquear cuentas de clientes o técnicos, con registro del motivo administrativo.
* **RF-29 - Gestión de categorías de servicio y comisiones:** Mantenimiento (Alta/Baja/Modificación) de categorías de trabajo (Fontanería, Electricidad, Cerrajería, etc.), fijando los requerimientos de licencias acreditativas y los porcentajes de comisión de la plataforma.

### Módulo Transversal
* **RF-30 - Sistema de notificaciones multicanal:** Emisión de alertas (internas en Swing) ante cambios de estado de obra, nuevos presupuestos, confirmación de cita o mensajes recibidos.
* **RF-31 - Mensajería entre cliente y profesional:** Chat vinculado a una solicitud específica para resolver dudas antes y durante el servicio.
* **RF-32 - Gestión centralizada de archivos y adjuntos:** Validación de formato (JPG, PNG, PDF), límites de tamaño (máx. 10 MB) y almacenamiento seguro de imágenes de averías, comprobantes de pago y licencias de técnicos.
* **RF-33 - Recuperación de contraseña y verificación de cuenta:** Mecanismos de contraseña olvidada mediante generación de tokens temporales de restablecimiento y validación de correo.

---

## 3. Catálogo de Requisitos No Funcionales

### Seguridad, Privacidad y Sesión
* **RNF-01 - Cifrado y Hash de Contraseñas:** Las contraseñas de los usuarios en ningún caso se almacenarán en texto plano dentro de la base de datos MySQL. Se aplicará un algoritmo de hashing seguro con *salt* (BCrypt o Argon2) en la capa de servicio antes de persistir cualquier credencial.
* **RNF-02 - Privacidad y Minimización de Datos en Servicios de IA:** Antes de transmitir información a proveedores externos de IA (para triaje, *matching* o generación de presupuestos), el sistema aplicará el principio de minimización de datos del RGPD. Los datos identificativos directos (nombres, teléfonos, correos o direcciones exactas) serán omitidos, pseudonimizados o anonimizados.
* **RNF-03 - Control de Acceso basado en Roles (RBAC):** El sistema verificará el rol del usuario (`CLIENTE`, `PROFESIONAL`, `ADMINISTRADOR`) tanto en la capa de presentación (habilitando/deshabilitando opciones de la UI) como de forma estricta en la capa de lógica de negocio (`services`), denegando la ejecución de cualquier método no autorizado.
* **RNF-04 - Seguridad en las Comunicaciones (HTTPS/TLS):** Toda comunicación entre la aplicación cliente de escritorio y servicios o APIs REST externas (como los endpoints de IA) se realizará mediante canales cifrados utilizando el protocolo HTTPS/TLS.
* **RNF-05 - Gestión Segura de Sesiones:** El sistema gestionará las sesiones de usuario en memoria de forma segura, ofreciendo cierre de sesión explícito, expiración por inactividad prolongada y almacenamiento protegido de tokens temporales de autenticación.

### Rendimiento, Concurrencia e Integridad
* **RNF-06 - Rendimiento y Tiempos de Respuesta:** Las operaciones de consulta del marketplace, filtrado de averías y carga del libro técnico deberán mostrar sus resultados en menos de 1,5 segundos en al menos el 95% de las peticiones, bajo una carga de 10.000 registros y 50 consultas concurrentes.
* **RNF-07 - Concurrencia e Integridad Transaccional:** Las operaciones de negocio complejas (confirmación de presupuestos, reserva de citas, cobros y penalizaciones) se ejecutarán bajo transacciones ACID en MySQL sobre InnoDB mediante bloqueos explícitos (`SELECT ... FOR UPDATE`). En caso de error, el sistema ejecutará un *rollback* completo impidiendo modificaciones parciales.

### Arquitectura, Calidad de Código y Trazabilidad
* **RNF-08 - Mantenibilidad y Arquitectura en Capas Desacopladas:** El sistema estará estructurado en capas desacopladas: presentación (`views`), controladores (`controllers`), lógica de negocio (`services`), acceso a datos (`repository/dao`) y modelo (`models`). Toda la lógica de negocio y validaciones residirán exclusivamente en la capa `services`.
* **RNF-09 - Calidad del Software y Cobertura de Pruebas Unitarias:** La suite de pruebas automatizadas con JUnit 5 alcanzará una cobertura mínima del 80% de líneas e instrucciones ejecutables en la capa `services`. Será obligatoria la cobertura de las reglas de negocio RN-01 a RN-04.
* **RNF-10 - Trazabilidad y Registro de Errores (Logging):** El sistema registrará errores técnicos, eventos de seguridad y operaciones relevantes en archivos de log estructurados. Queda prohibido volcar contraseñas, tokens o datos personales sensibles en dichos registros.

### Usabilidad, Experiencia de Usuario y Accesibilidad
* **RNF-11 - Usabilidad y Consistencia Visual (UX):** La interfaz gráfica desarrollada en Java Swing integrará la librería FlatLaf (tema *Dark Slate*), estructurada visualmente mediante una jerarquía clara, categorización por colores según niveles de urgencia (`NORMAL`, `URGENTE_24H`, `EMERGENCIA`) y diseño en tarjetas para presupuestos.
* **RNF-12 - Feedback Visual en Operaciones Asíncronas:** Cualquier tarea que supere los 300 ms de procesamiento (consultas pesadas a BD o peticiones REST a IA) mostrará indicadores visuales de progreso (barras de carga o diálogos de espera) en el hilo de la UI.
* **RNF-13 - Accesibilidad Visual y Navegación:** La interfaz permitirá la navegación completa mediante atajos de teclado (Tab, Enter, Esc), mantendrá contrastes de color adecuados y no utilizará el color como único canal para transmitir información.

### Disponibilidad, Resiliencia y Mantenimiento de Datos
* **RNF-14 - Tolerancia a Fallos y Degradación Elegante en Servicios de IA:** Si la API externa de IA supera un *timeout* de 5 segundos o devuelve un código de error HTTP (4xx / 5xx), el sistema cancelará la petición y activará de forma transparente el modo de procesamiento manual sin perder información.
* **RNF-15 - Copias de Seguridad y Recuperación de Datos (Backups):** Procedimiento y scripts automatizados de respaldo periódico de la base de datos MySQL para garantizar la restauración completa del esquema y datos ante fallos.

---

## 4. Restricciones Tecnológicas y de Entorno

* **RT-01 - Lenguaje y Entorno:** Java 17 LTS como versión objetivo para compilación y ejecución.
* **RT-02 - Interfaz Gráfica:** Java Swing combinado con la librería FlatLaf para soporte de temas moderno/oscuro (*Dark Slate*).
* **RT-03 - Persistencia de Datos:** MySQL 8.0 (motor InnoDB) accedido exclusivamente mediante JDBC nativo (`java.sql`) con consultas preparadas (`PreparedStatement`).
* **RT-04 - Framework de Pruebas:** JUnit 5 para la suite de pruebas unitarias e integración en la capa `services`.
* **RT-05 - Integración Externa:** Cliente nativo `java.net.http.HttpClient` y librería Gson para la comunicación REST JSON con las APIs de IA.

---

## 5. Reglas de Negocio Vinculadas

* **RN-01 (Acreditación Obligatoria por Categoría):**  
  Un profesional solo puede emitir presupuestos en aquellas categorías técnicas donde su documentación y licencia hayan sido revisadas y marcadas como `VALIDADO` por un administrador (`UnaccreditedProfessionalException`).

* **RN-02 (Prevención Transaccional de Solapamientos):**  
  El sistema impide la confirmación de dos citas para el mismo profesional en franjas horarias coincidentes mediante el uso de transacciones ACID con bloqueos explícitos a nivel de fila (`SELECT ... FOR UPDATE` en `CitaDAOJdbc`).

* **RN-03 (Cálculo Financiero y Comisiones):**  
  Las propuestas económicas se calculan aplicando rigurosamente las siguientes fórmulas:
  $$\text{Importe Total} = (\text{Horas Estimadas} \times \text{Tarifa Hora Aplicada}) + \text{Coste Materiales}$$
  $$\text{Comisión Plataforma} = \text{Importe Total} \times \frac{\text{Porcentaje Comisión Categoría}}{100}$$

* **RN-04 (Penalización Automática y Congelación de Cuentas):**  
  Si un profesional acumula 3 valoraciones consecutivas inferiores a 2.0 estrellas o 2 cancelaciones injustificadas en un periodo de 7 días, el sistema actualizará automáticamente su cuenta a `CONGELADO_REVISION` (`AccountFrozenException`).

* **RN-05 (Caducidad de Presupuestos):**  
  Los presupuestos emitidos tienen una validez temporal máxima de 72 horas desde su creación. Expirado dicho plazo, el estado cambiará automáticamente a `CADUCADO`.