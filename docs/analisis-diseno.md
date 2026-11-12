# Documento de Análisis y Diseño de Software - LocalRepair

**Proyecto:** LocalRepair  
**Autor:** Roberto Fernández Mañero  
**Versión del documento:** v1.0 (05/10/2026)  

---

## 1. Identificación del Proyecto

LocalRepair es una plataforma integral de gestión de servicios de campo (*Field Service Management*) que conecta a personas que necesitan arreglos en el hogar con profesionales cualificados de su zona geográfica. 

En la plataforma, los clientes pueden publicar averías, comparar presupuestos de distintos técnicos, reservar citas y consultar el historial de reparaciones de sus inmuebles (Libro Técnico de la Vivienda). Los profesionales encuentran trabajos cercanos dentro de su zona de cobertura, emiten presupuestos desglosados, organizan su agenda diaria sin solapamientos y gestionan la secuencia de estados de cada servicio. El sistema cuenta con el respaldo de un motor de Inteligencia Artificial que automatiza el triaje de incidencias, recomienda profesionales por cercanía y reputación, asiste en la redacción de propuestas comerciales y ofrece soporte técnico interactivo (ServiBot).

---

## 2. Problema o Necesidad

### 2.1. Descripción del Problema
* **Para los clientes:** Resuelve la dificultad de encontrar mano de obra cualificada y verificada, la falta de transparencia en la estructura de precios y la pérdida del historial de mantenimiento y reparaciones de sus propiedades.
* **Para los profesionales:** Optimiza la captación de clientes locales, elimina la ineficiencia en la elaboración manual de propuestas comerciales y previene conflictos de agenda o reservas dobles.
* **Para la plataforma:** Mitiga el intrusismo laboral y la mala praxis mediante la validación obligatoria de licencias oficiales, el depósito en garantía (*escrow*), sanciones disciplinarias automáticas por bajas calificaciones o cancelaciones y el triaje asistido por IA.

### 2.2. Objetivos

#### Objetivo General
Desarrollar una solución integral de gestión de servicios de campo que digitalice y optimice la intermediación de reparaciones del hogar, conectando a clientes con profesionales cualificados mediante una plataforma transparente, eficiente y asistida por Inteligencia Artificial.

#### Objetivos Específicos
* **Gestión de solicitudes e historial de vivienda:** Diseñar una interfaz intuitiva que permita a los clientes registrar incidencias, comparar presupuestos detallados, agendar citas directas y mantener un libro técnico digital con el historial de reparaciones por propiedad.
* **Herramientas de gestión para profesionales:** Proveer a los técnicos un tablero interactivo filtrable por zona de cobertura y urgencia, junto a utilidades para redactar presupuestos formales, estructurar sus itinerarios de trabajo y controlar la secuencia de estados de cada obra.
* **Automatización con Inteligencia Artificial:** Integrar modelos de Inteligencia Artificial para automatizar el triaje y categorización de averías, ejecutar algoritmos de recomendación inteligente basados en reputación y cercanía, y asistir en la generación de propuestas comerciales.
* **Control administrativo y motor de reglas:** Implementar un panel de administración para la verificación de licencias profesionales, el cálculo automático de comisiones por servicio y la congelación preventiva de cuentas mediante un sistema de penalización por baja calificación o cancelaciones.
* **Arquitectura robusta y gestión de datos:** Estructurar la aplicación bajo un modelo de diseño modular (MVC + DAO), garantizando la integridad de la base de datos relacional, la correcta aplicación de las reglas de negocio y la validación sistemática mediante pruebas de calidad.

### 2.3. Usuarios Objetivo
* **Cliente:** Usuarios particulares o gestores de inmuebles que requieren soluciones a incidencias en el hogar.
* **Profesional:** Especialistas acreditados en diversos oficios (fontanería, electricidad, cerrajería, etc.) que buscan captar trabajos en su zona de cobertura.
* **Administrador de la plataforma:** Personal interno encargado de la supervisión operativa, verificación de licencias, auditoría de IA y control analítico del negocio.

### 2.4. Alcance del Proyecto

#### Dentro del Alcance
* **Módulo de Clientes:** Registro de averías con imágenes y urgencia, comparador visual de presupuestos, reserva de citas con bloqueo de horario, valoraciones/reseñas y Libro Técnico de la Vivienda.
* **Módulo de Profesionales:** Perfil operativo con tarifa base y radio de acción, marketplace de trabajos filtrable, generador de presupuestos desglosados, agenda interactiva anti-solapamiento y máquina de estados del servicio.
* **Módulo de Inteligencia Artificial:** Triaje y categorización autónoma de averías, algoritmo de *matching* (top 3 profesionales), asistente de redacción formal de propuestas y chatbot técnico (ServiBot).
* **Módulo de Administración:** Panel de verificación de credenciales, motor de cálculo de comisiones, congelación automática preventiva de cuentas, dashboard analítico y registro de auditoría de IA.

#### Fuera del Alcance
* Pasarela de pagos bancarios en línea con tarjeta de crédito en tiempo real (se gestiona el registro y estado del cobro en *escrow*).
* Geolocalización GPS con rastreo en vivo sobre mapa en tiempo real.
* Aplicaciones móviles nativas (iOS / Android).
* Integración con sistemas ERP o contabilidad externa.
* Gestión de inventario físico y stock de repuestos.
* Chat interactivo por voz o videollamada.

---

## 3. Requisitos Funcionales

### Módulo General y Autenticación
* **RF-01 - Registrar usuario:** Permite el registro de nuevos usuarios en la plataforma asignando rol (Cliente o Profesional) y capturando credenciales.
* **RF-02 - Autenticar usuario:** Permite iniciar sesión mediante correo y contraseña hash, aplicando control de acceso basado en roles (RBAC).
* **RF-03 - Gestionar perfil de usuario:** Consulta y actualización de datos personales y preferencias de contacto.

### Módulo 1: Clientes (Solicitantes)
* **RF-04 - Gestionar propiedades de la vivienda:** Alta, edición y administración de inmuebles asociados al cliente.
* **RF-05 - Registrar solicitud de avería:** Publicación de incidencias especificando título, descripción, adjuntos, ubicación y nivel de urgencia (`NORMAL`, `URGENTE_24H`, `EMERGENCIA`).
* **RF-06 - Consultar y comparar presupuestos:** Interfaz comparativa en tarjetas desglosando mano de obra, repuestos, tiempo estimado y reputación del técnico.
* **RF-07 - Reservar cita y confirmar servicio:** Selección de propuesta y reserva de franja horaria disponible en la agenda del profesional.
* **RF-08 - Valorar y reseñar servicio:** Calificación (1 a 5 estrellas) y comentario restringido a servicios finalizados.
* **RF-09 - Consultar libro técnico e historial de la vivienda:** Expediente cronológico de reparaciones, profesionales y piezas por propiedad.
* **RF-10 - (Vista Cliente) Solicitud de cancelación y reprogramación:** Cancelación o solicitud de cambio de fecha aplicando retenciones (RN-07).
* **RF-11 - Gestión de pagos y transacciones:** Registro de cobro, retención temporal en depósito (*escrow*) y emisión de comprobante simplificado.

### Módulo 2: Profesionales (Técnicos)
* **RF-12 - Gestionar perfil profesional y zona de cobertura:** Configuración de especialidades, radio en km, código postal de origen y tarifa base por hora.
* **RF-13 - Explorar marketplace de trabajos:** Tablero interactivo de solicitudes abiertas filtrable por zona, categoría y urgencia.
* **RF-14 - Generar y enviar presupuesto desglosado:** Elaboración de propuestas económicas desglosadas en mano de obra y materiales, restringido a categorías donde el técnico esté validado (RN-01).
* **RF-15 - Gestionar agenda e itinerario diario:** Calendario de intervenciones y orden de ruta diario.
* **RF-16 - Prevenir solapamiento de agenda:** Bloqueo automático de franjas horarias coincidentes mediante transacciones ACID (RN-02).
* **RF-17 - Máquina de estados completa de la obra:** Transición secuencial de estados: `ACEPTADO` $\rightarrow$ `EN_CAMINO` $\rightarrow$ `EN_PROCESO` $\rightarrow$ `PENDIENTE_REPUESTO` $\rightarrow$ `FINALIZADO` $\rightarrow$ `PAGADO`.
* **RF-18 - (Vista Profesional) Reprogramación y cancelación justificada:** Reporte de cancelaciones con causa de fuerza mayor para evitar sanciones automáticas.

### Módulo 3: Servicios de Inteligencia Artificial
* **RF-19 - Triaje y categorización automática de averías:** Análisis del texto explicativo para clasificar categoría, inferir urgencia y sugerir repuestos.
* **RF-20 - Generar recomendaciones de técnicos (Matching):** Algoritmo que sugiere los 3 profesionales más aptos considerando distancia, disponibilidad y valoración media.
* **RF-21 - Asistir en la redacción de presupuestos:** Conversión de notas borrador esquemáticas en textos comerciales estructurados y formales.
* **RF-22 - Consultar asistente técnico (ServiBot):** Chatbot interactivo de consulta sobre normativas, esquemas de montaje y secuencias de diagnóstico.

### Módulo 4: Administración y Negocio
* **RF-23 - Verificar credenciales y licencias de profesionales:** Revisión y aprobación o rechazo de certificaciones aportadas por técnicos (RN-01).
* **RF-24 - Calcular importes y comisiones de plataforma:** Aplicación de fórmulas oficiales para calcular importe total y comisión de la plataforma (RN-03).
* **RF-25 - Aplicar congelación preventiva por penalización automática:** Actualización automática a `CONGELADO_REVISION` si el técnico acumula 3 valoraciones $< 2.0$ estrellas o 2 cancelaciones en 7 días (RN-04).
* **RF-26 - Visualizar cuadro de mando analítico:** Métricas consolidadas sobre volumen de incidencias, facturación, comisiones y tiempos de respuesta.
* **RF-27 - Registrar auditoría de operaciones de IA:** Almacenamiento de logs anonimizados de peticiones, respuestas, tasa de aceptación y satisfacción de IA.
* **RF-28 - Administración de usuarios y suspensión de cuentas:** Panel administrativo para activar, congelar, suspender o bloquear usuarios con registro de motivo.
* **RF-29 - Gestión de categorías de servicio y comisiones:** Mantenimiento de categorías técnicas, licencias requeridas y porcentajes de comisión.

### Módulo Transversal
* **RF-30 - Sistema de notificaciones multicanal:** Alertas internas en UI Swing y notificaciones ante cambios de estado de obra o citas.
* **RF-31 - Mensajería entre cliente y profesional:** Chat vinculado a una solicitud específica para resolver dudas de la intervención.
* **RF-32 - Gestión centralizada de archivos y adjuntos:** Validación de formatos (JPG, PNG, PDF), límite de tamaño (máx. 10 MB) y almacenamiento seguro.
* **RF-33 - Recuperación de contraseña y verificación de cuenta:** Restablecimiento mediante tokens temporales de seguridad.

---

## 4. Requisitos No Funcionales

### Seguridad, Privacidad y Sesión
* **RNF-01 - Cifrado y Hash de Contraseñas:** Almacenamiento seguro con *salt* utilizando el algoritmo BCrypt o Argon2 en la capa de servicios. Prohibido texto plano.
* **RNF-02 - Privacidad y Minimización de Datos en IA:** Omisión, pseudonimización o anonimización de datos de identificación personal (PII) antes de enviar peticiones a APIs externas de IA (cumplimiento RGPD).
* **RNF-03 - Control de Acceso Basado en Roles (RBAC):** Verificación de roles (`CLIENTE`, `PROFESIONAL`, `ADMINISTRADOR`) tanto en componentes de la interfaz de usuario como en los métodos de la capa de servicios.
* **RNF-04 - Seguridad en Comunicaciones:** Transmisión de datos con servicios web externos cifrada mediante HTTPS/TLS.
* **RNF-05 - Gestión Segura de Sesiones:** Mantenimiento de sesiones en memoria con expiración por inactividad y almacenamiento protegido de tokens.

### Rendimiento, Concurrencia e Integridad
* **RNF-06 - Rendimiento y Tiempos de Respuesta:** Tiempos de respuesta inferiores a 1,5 segundos en el 95% de las consultas bajo cargas de 10.000 registros y 50 consultas concurrentes.
* **RNF-07 - Concurrencia e Integridad Transaccional:** Ejecución de operaciones complejas bajo transacciones ACID en MySQL sobre InnoDB mediante bloqueos explícitos (`SELECT ... FOR UPDATE`) con reversión completa (*rollback*) en caso de error.

### Arquitectura, Calidad de Código y Trazabilidad
* **RNF-08 - Mantenibilidad y Arquitectura en Capas:** Estructura desacoplada en `views`, `controllers`, `services`, `repository/dao` y `models`. Toda la lógica de negocio reside exclusivamente en `services`.
* **RNF-09 - Calidad del Software y Cobertura de Pruebas:** Cobertura mínima del 80% de líneas e instrucciones en la capa `services` verificada con JUnit 5, incluyendo flujos críticos (RN-01 a RN-04).
* **RNF-10 - Trazabilidad y Logging:** Registro de errores y eventos de seguridad en archivos de log estructurados, omitiendo información sensible o contraseñas.

### Usabilidad, Experiencia de Usuario y Accesibilidad
* **RNF-11 - Usabilidad y Consistencia Visual (UX):** Interfaz gráfica moderna en Java Swing utilizando la librería FlatLaf (tema *Dark Slate*), jerarquía clara, colores por nivel de urgencia e interfaz en tarjetas.
* **RNF-12 - Feedback Visual en Operaciones Asíncronas:** Indicadores de carga o barras de progreso para tareas que superen los 300 ms.
* **RNF-13 - Accesibilidad Visual y Navegación:** Soporte completo de navegación por teclado (Tab, Enter, Esc) y contraste adecuado sin basar la información únicamente en el color.

### Disponibilidad, Resiliencia y Mantenimiento
* **RNF-14 - Tolerancia a Fallos y Degradación Elegante en IA:** *Timeout* de 5 segundos para peticiones a la API de IA; en caso de caída o demora, se activa de forma transparente el modo de entrada manual sin perder datos.
* **RNF-15 - Copias de Seguridad y Recuperación:** Scripts automatizados de respaldo periódico de la base de datos MySQL para restauración rápida ante fallos.

---

## 5. Restricciones Tecnológicas y de Entorno

* **RT-01 - Lenguaje y Entorno:** Java 17 LTS como versión de compilación y ejecución.
* **RT-02 - Interfaz Gráfica:** Java Swing combinado con la librería FlatLaf para diseño de componentes y temas.
* **RT-03 - Persistencia de Datos:** MySQL 8.0 (motor InnoDB) accedido mediante JDBC nativo (`java.sql`) con consultas preparadas (`PreparedStatement`).
* **RT-04 - Framework de Pruebas:** JUnit 5 para la ejecución de la suite de pruebas unitarias e integración.
* **RT-05 - Integración REST/JSON:** Cliente nativo `java.net.http.HttpClient` y librería Gson para serialización/deserialización de objetos JSON.

---

## 6. Actores y Catálogo de Casos de Uso

| ID Caso de Uso | Actor Principal | Descripción |
| --- | --- | --- |
| **CU-01** | Cliente / Profesional | **Registrar usuario:** Creación de cuenta seleccionando rol y aportando datos. |
| **CU-02** | Cliente / Pro / Admin | **Iniciar sesión:** Validación de credenciales y asignación de permisos según rol. |
| **CU-03** | Cliente / Profesional | **Recuperar contraseña:** Restablecimiento mediante token temporal seguro. |
| **CU-04** | Cliente | **Gestionar viviendas:** Alta, consulta y edición de inmuebles vinculados. |
| **CU-05** | Cliente | **Registrar solicitud de avería:** Publicación de incidencia con fotos, ubicación y urgencia. |
| **CU-06** | Cliente | **Comparar y aceptar presupuesto:** Evaluación de propuestas en tarjetas y elección de opción. |
| **CU-07** | Cliente | **Reservar y confirmar cita:** Selección de franja horaria disponible y bloqueo de agenda. |
| **CU-08** | Cliente | **Efectuar pago del servicio:** Registro del pago y retención en *escrow*. |
| **CU-09** | Cliente | **Valorar y reseñar servicio:** Calificación con estrellas y comentario tras finalizar la obra. |
| **CU-10** | Cliente | **Consultar libro técnico de la vivienda:** Revisión del historial de reparaciones por inmueble. |
| **CU-11** | Cliente / Profesional | **Gestionar cancelación o reprogramación:** Modificación o anulación aplicando reglas RN-07. |
| **CU-12** | Profesional | **Configurar perfil y cobertura:** Definición de tarifa/hora, especialidades y radio geográfico. |
| **CU-13** | Profesional | **Explorar marketplace de trabajos:** Consulta y filtrado de averías abiertas en la zona. |
| **CU-14** | Profesional | **Emitir presupuesto desglosado:** Elaboración de oferta detallada previa validación (RN-01). |
| **CU-15** | Profesional | **Gestionar agenda e itinerario:** Calendario de citas e itinerario diario sin solapamientos (RN-02). |
| **CU-16** | Profesional | **Actualizar estado de la obra:** Avance secuencial en la máquina de estados del servicio. |
| **CU-17** | Sistema de IA | **Triar avería automáticamente:** Inferencia de categoría, urgencia y repuestos sugeridos. |
| **CU-18** | Sistema de IA | **Recomendar técnicos (Matching):** Sugerencia de los 3 profesionales más idóneos. |
| **CU-19** | Sistema de IA | **Asistir en redacción de presupuestos:** Conversión de borradores en propuestas formales. |
| **CU-20** | Profesional / Sistema IA | **Consultar asistente técnico (ServiBot):** Soporte en normativas, diagnósticos y diagramas. |
| **CU-21** | Administrador | **Validar credenciales profesionales:** Revisión y aprobación de licencias por categoría (RN-01). |
| **CU-22** | Administrador | **Gestionar categorías y comisiones:** Mantenimiento de oficios y % de comisión (RN-03). |
| **CU-23** | Administrador | **Administrar cuentas y congelaciones:** Sanciones y congelación automática preventiva (RN-04). |
| **CU-24** | Administrador | **Gestionar disputas y mediaciones:** Auditoría de conflictos para reembolso o liberación de pago. |
| **CU-25** | Administrador | **Consultar dashboard y auditoría de IA:** Métricas del negocio y logs de operaciones de IA. |

---

## 7. Especificación Detallada de Casos de Uso Críticos

### CU-05 - Registrar Solicitud de Avería
* **Actores:** Cliente (Principal), Sistema de IA (Secundario).
* **Objetivo:** Registrar una nueva incidencia técnica asociada a una propiedad.
* **Precondiciones:** Cliente autenticado y al menos una vivienda registrada.
* **Flujo Principal:**
  1. El cliente accede al formulario de publicación de averías.
  2. Selecciona la vivienda afectada e introduce título, descripción e imágenes.
  3. Indica el nivel de urgencia estimado (`NORMAL`, `URGENTE_24H`, `EMERGENCIA`).
  4. Solicita la verificación previa mediante el triaje de IA.
  5. El sistema envía la descripción anonimizada al servicio de IA para categorización e inferencia de repuestos.
  6. El sistema muestra la propuesta de la IA y el cliente confirma la solicitud.
  7. El sistema valida los campos, asigna estado `SOLICITUD_ABIERTA` y persiste en base de datos.
* **Flujos Alternativos:**
  * *FA-01 (Sin IA / Fallback):* Si el cliente omite la IA o la API no responde en 5 segundos, el sistema pasa a selección manual de categoría sin interrumpir la publicación.
  * *FA-02 (Ajuste manual):* El cliente modifica la categoría o urgencia sugerida por la IA antes de confirmar.
* **Excepciones:**
  * *E-01:* Sin vivienda registrada $\rightarrow$ Redirección a CU-04.
  * *E-02:* Adjunto mayor a 10 MB o campos vacíos $\rightarrow$ Muestra mensaje de error sin guardar.

### CU-14 - Emitir Presupuesto Desglosado
* **Actores:** Profesional.
* **Objetivo:** Elaborar y enviar una propuesta económica formal para una avería abierta.
* **Precondiciones:** Profesional autenticado y solicitud en estado `SOLICITUD_ABIERTA` dentro de su cobertura.
* **Flujo Principal:**
  1. El profesional selecciona una solicitud en el marketplace y pulsa "Generar presupuesto".
  2. El sistema verifica que el profesional tenga la acreditación aprobada (`VALIDADO`) para esa categoría (RN-01).
  3. Carga la tarifa base por hora del técnico e introduce estimación de horas y coste de materiales.
  4. El sistema calcula en tiempo real el importe total y la comisión aplicando las fórmulas oficiales (RN-03).
  5. El profesional confirma el envío.
  6. El sistema guarda el presupuesto en estado `EMITIDO` con caducidad a 72 horas (RN-05) y notifica al cliente.
* **Excepciones:**
  * *E-01 (Falta de acreditación):* Si el técnico no está validado en la categoría, el sistema interrumpe el flujo y muestra error de acceso restringido (RN-01).
  * *E-02 (Cuenta congelada):* Si la cuenta está en `CONGELADO_REVISION`, se impide la emisión (RN-04).

### CU-07 - Reservar y Confirmar Cita
* **Actores:** Cliente.
* **Objetivo:** Aceptar un presupuesto y reservar franja horaria bloqueando la agenda del profesional.
* **Precondiciones:** Cliente autenticado y presupuesto recibido en estado `EMITIDO`.
* **Flujo Principal:**
  1. El cliente selecciona una propuesta en el comparador y pulsa "Aceptar y agendar".
  2. Consulta la disponibilidad del técnico y selecciona fecha y tramo horario.
  3. El sistema abre una transacción en base de datos (`SELECT ... FOR UPDATE`) para comprobar que no existan reservas en esa franja (RN-02).
  4. Marca el presupuesto como `ACEPTADO`, rechaza propuestas competidoras, registra la cita y cambia el estado a `CITA_CONFIRMADA`.
  5. Notifica la confirmación a ambas partes.
* **Excepciones:**
  * *E-01 (Solapamiento detectado):* Si la franja fue reservada en paralelo por otro usuario, se ejecuta *rollback* y se notifica al cliente para elegir otro horario (RN-02).
  * *E-02 (Presupuesto caducado):* Si superó las 72 horas, se marca como `CADUCADO` y se impide la reserva.

### CU-16 - Actualizar Estado de la Obra
* **Actores:** Profesional.
* **Objetivo:** Registrar el avance secuencial de la intervención en la máquina de estados.
* **Precondiciones:** Servicio en estado `CITA_CONFIRMADA` o posterior.
* **Flujo Principal:**
  1. El profesional selecciona la obra en curso en su itinerario.
  2. Pulsa "Avanzar estado" y el sistema muestra la siguiente transición válida (`CITA_CONFIRMADA` $\rightarrow$ `EN_CAMINO` $\rightarrow$ `EN_PROCESO` $\rightarrow$ `FINALIZADO` $\rightarrow$ `PAGADO`).
  3. El técnico confirma el cambio, el sistema registra la marca temporal y notifica al cliente.
* **Flujos Alternativos:**
  * *FA-01 (Pausa por repuesto):* En `EN_PROCESO`, si requiere comprar piezas, selecciona "Pausar obra" cambiando el estado a `PENDIENTE_REPUESTO`.
* **Excepciones:**
  * *E-01 (Transición inválida):* Intento de salto de estado no permitido $\rightarrow$ El sistema rechaza la acción.

### CU-21 - Validar Credenciales Profesionales
* **Actores:** Administrador.
* **Objetivo:** Verificar la documentación legal para habilitar o denegar la capacidad de ofertar por categoría (RN-01).
* **Precondiciones:** Administrador autenticado y solicitudes de acreditación pendientes.
* **Flujo Principal:**
  1. El administrador accede al panel de verificación.
  2. Revisa la licencia, número de colegiado y documento adjunto del profesional.
  3. Selecciona "Aprobar acreditación".
  4. El sistema actualiza la acreditación a `VALIDADO`, registra la auditoría y notifica al técnico.
* **Flujos Alternativos:**
  * *FA-01 (Rechazo):* Documentación ilegible o caducada $\rightarrow$ Selecciona "Rechazar", indica el motivo y notifica al técnico para subsanar.

### CU-23 - Administrar Cuentas y Congelaciones
* **Actores:** Administrador (Principal), Sistema / Tarea Periódica (Secundario).
* **Objetivo:** Aplicar congelaciones automáticas preventivas ante incumplimiento de calidad (RN-04).
* **Flujo Principal:**
  1. El sistema evalúa el historial reciente de los técnicos activos.
  2. Verifica si el profesional acumula 3 valoraciones consecutivas $< 2.0$ estrellas o 2 cancelaciones en 7 días.
  3. Si cumple los criterios, actualiza su estado a `CONGELADO_REVISION` de forma automática.
  4. Revoca la capacidad de emitir nuevos presupuestos y genera expediente para revisión administrativa.

---

## 8. Casos Límite y Situaciones Excepcionales

* **Datos incorrectos o formato inválido:** Validación mediante expresiones regulares (Regex) y verificación de firma MIME de archivos. Los errores deshabilitan el envío y destacan los campos en rojo en UI Swing via FlatLaf (`ValidationException`).
* **Campos vacíos o incompletos:** Verificación mediante `StringUtils.isBlank()`. Botones de acción deshabilitados en UI hasta completar campos requeridos.
* **Valores fuera de rango:** Control de límites numéricos en tarifas ($0.01 \le \text{Tarifa} \le 500.00$), valoraciones (1 a 5 estrellas) y tamaño de archivos ($\le 10\text{ MB}$).
* **Registros duplicados y concurrencia:** Restricciones `UNIQUE` en MySQL para emails. Concurrencia de agenda gestionada con transacciones ACID y bloqueos `SELECT ... FOR UPDATE` (`AgendaConflictException`).
* **Recursos inexistentes o eliminados:** Captura de `EntityNotFoundException` en la capa de servicios con refresco automático de tablas en la UI.
* **Violación de Reglas de Negocio:** Intercepción en la capa `services` lanzando `UnaccreditedProfessionalException` (RN-01), `AccountFrozenException` (RN-04) o `InvalidStateTransitionException`.
* **Caída de base de datos o APIs externas:** Fallo en MySQL ejecuta *rollback* transaccional. Caída o *timeout* ($> 5\text{ s}$) en la API de IA activa la degradación elegante (*fallback* manual).
* **Violación de control de acceso (RBAC):** Captura de `AccessDeniedException` con registro en logs de seguridad.

---

## 9. Modelo de Datos

### 9.1. Entidades del Sistema
1. **Usuario:** Entidad base de autenticación y datos de perfil común (RBAC).
2. **Cliente:** Subentidad que extiende los datos específicos del solicitante.
3. **Profesional:** Subentidad con parámetros técnicos, tarifa, cobertura y estado disciplinario.
4. **Vivienda:** Inmuebles registrados para estructurar el Libro Técnico de la Vivienda.
5. **CategoriaServicio:** Oficios técnicos, requerimiento de licencias y % de comisión.
6. **AcreditacionProfesional:** Licencias y certificados subidos para validación (RN-01).
7. **SolicitudAveria:** Registro de incidencias, urgencia y ciclo de vida de la obra.
8. **Presupuesto:** Propuesta económica desglosada y cálculo de comisiones (RN-03).
9. **Cita:** Reserva temporal en la agenda del profesional evitando solapamientos (RN-02).
10. **Valoracion:** Reseña y calificación (1 a 5 estrellas) otorgada por el cliente.
11. **Pago:** Registro de transacciones financieras y depósito en garantía (*escrow*).
12. **AuditoriaIA:** Historial anonimizado de interacciones con modelos de IA.

### 9.2. Reglas de Negocio Matemáticas
* **Cálculo Financiero (RN-03):**
  $$\text{Importe Total} = (\text{Horas Estimadas} \times \text{Tarifa Hora}) + \text{Coste Materiales}$$
  $$\text{Comisión Plataforma} = \text{Importe Total} \times \frac{\text{Porcentaje Comisión}}{100}$$

### 9.3. Esquema Relacional DDL SQL (MySQL 8.0 / InnoDB)

```sql
CREATE TABLE usuarios (
    id_usuario INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    apellidos VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    rol ENUM('CLIENTE', 'PROFESIONAL', 'ADMINISTRADOR') NOT NULL,
    fecha_registro TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    activo BOOLEAN DEFAULT TRUE,
    INDEX idx_usuarios_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE clientes (
    id_cliente INT PRIMARY KEY,
    telefono VARCHAR(20) NOT NULL,
    direccion_principal VARCHAR(255),
    CONSTRAINT fk_clientes_usuario FOREIGN KEY (id_cliente)
        REFERENCES usuarios(id_usuario) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE profesionales (
    id_profesional INT PRIMARY KEY,
    tarifa_hora_base DECIMAL(8,2) NOT NULL,
    radio_cobertura_km INT NOT NULL DEFAULT 15,
    codigo_postal_base VARCHAR(10) NOT NULL,
    puntuacion_media DECIMAL(3,2) DEFAULT 0.00,
    estado_cuenta ENUM('ACTIVO', 'CONGELADO_REVISION', 'BLOQUEADO') DEFAULT 'ACTIVO',
    cancelaciones_semana INT DEFAULT 0,
    CONSTRAINT fk_profesionales_usuario FOREIGN KEY (id_profesional)
        REFERENCES usuarios(id_usuario) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE viviendas (
    id_vivienda INT AUTO_INCREMENT PRIMARY KEY,
    id_cliente INT NOT NULL,
    alias VARCHAR(50) NOT NULL,
    direccion VARCHAR(255) NOT NULL,
    codigo_postal VARCHAR(10) NOT NULL,
    poblacion VARCHAR(100) NOT NULL,
    notas_acceso TEXT,
    CONSTRAINT fk_viviendas_cliente FOREIGN KEY (id_cliente)
        REFERENCES clientes(id_cliente) ON DELETE CASCADE,
    INDEX idx_viviendas_cliente (id_cliente)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE categorias_servicio (
    id_categoria INT AUTO_INCREMENT PRIMARY KEY,
    nombre_categoria VARCHAR(100) NOT NULL UNIQUE,
    descripcion TEXT,
    porcentaje_comision DECIMAL(5,2) NOT NULL DEFAULT 10.00,
    requiere_licencia BOOLEAN DEFAULT TRUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE acreditaciones_profesional (
    id_acreditacion INT AUTO_INCREMENT PRIMARY KEY,
    id_profesional INT NOT NULL,
    id_categoria INT NOT NULL,
    numero_licencia VARCHAR(50) NOT NULL,
    documento_url VARCHAR(255) NOT NULL,
    estado_validacion ENUM('PENDIENTE', 'VALIDADO', 'RECHAZADO') DEFAULT 'PENDIENTE',
    fecha_solicitud TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_acred_profesional FOREIGN KEY (id_profesional)
        REFERENCES profesionales(id_profesional) ON DELETE CASCADE,
    CONSTRAINT fk_acred_categoria FOREIGN KEY (id_categoria)
        REFERENCES categorias_servicio(id_categoria) ON DELETE CASCADE,
    CONSTRAINT uk_profesional_categoria UNIQUE (id_profesional, id_categoria)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE solicitudes_averia (
    id_solicitud INT AUTO_INCREMENT PRIMARY KEY,
    id_cliente INT NOT NULL,
    id_vivienda INT NOT NULL,
    id_categoria INT NOT NULL,
    titulo VARCHAR(150) NOT NULL,
    descripcion TEXT NOT NULL,
    urgencia ENUM('NORMAL', 'URGENTE_24H', 'EMERGENCIA') NOT NULL DEFAULT 'NORMAL',
    estado_solicitud ENUM(
        'SOLICITUD_ABIERTA', 'PRESUPUESTADA', 'CITA_CONFIRMADA',
        'EN_CAMINO', 'EN_PROCESO', 'PENDIENTE_REPUESTO',
        'FINALIZADO', 'PAGADO', 'CANCELADO_CLIENTE',
        'CANCELADO_PRO', 'EN_DISPUTA'
    ) DEFAULT 'SOLICITUD_ABIERTA',
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_solicitudes_cliente FOREIGN KEY (id_cliente)
        REFERENCES clientes(id_cliente) ON DELETE RESTRICT,
    CONSTRAINT fk_solicitudes_vivienda FOREIGN KEY (id_vivienda)
        REFERENCES viviendas(id_vivienda) ON DELETE RESTRICT,
    CONSTRAINT fk_solicitudes_categoria FOREIGN KEY (id_categoria)
        REFERENCES categorias_servicio(id_categoria) ON DELETE RESTRICT,
    INDEX idx_solicitudes_estado (estado_solicitud),
    INDEX idx_solicitudes_categoria (id_categoria)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE presupuestos (
    id_presupuesto INT AUTO_INCREMENT PRIMARY KEY,
    id_solicitud INT NOT NULL,
    id_profesional INT NOT NULL,
    horas_estimadas DECIMAL(5,2) NOT NULL,
    tarifa_hora_aplicada DECIMAL(8,2) NOT NULL,
    coste_materiales DECIMAL(8,2) DEFAULT 0.00,
    importe_total DECIMAL(8,2) NOT NULL,
    comision_plataforma DECIMAL(8,2) NOT NULL,
    estado_presupuesto ENUM('EMITIDO', 'ACEPTADO', 'RECHAZADO', 'CADUCADO') DEFAULT 'EMITIDO',
    fecha_emision TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    fecha_caducidad TIMESTAMP NOT NULL,
    CONSTRAINT fk_presupuestos_solicitud FOREIGN KEY (id_solicitud)
        REFERENCES solicitudes_averia(id_solicitud) ON DELETE CASCADE,
    CONSTRAINT fk_presupuestos_profesional FOREIGN KEY (id_profesional)
        REFERENCES profesionales(id_profesional) ON DELETE RESTRICT,
    INDEX idx_presupuestos_solicitud (id_solicitud)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE citas (
    id_cita INT AUTO_INCREMENT PRIMARY KEY,
    id_presupuesto INT NOT NULL UNIQUE,
    id_profesional INT NOT NULL,
    id_cliente INT NOT NULL,
    fecha_intervencion DATE NOT NULL,
    hora_inicio TIME NOT NULL,
    hora_fin TIME NOT NULL,
    estado_cita ENUM('PROGRAMADA', 'EN_EJECUCION', 'COMPLETADA', 'CANCELADA') DEFAULT 'PROGRAMADA',
    CONSTRAINT fk_citas_presupuesto FOREIGN KEY (id_presupuesto)
        REFERENCES presupuestos(id_presupuesto) ON DELETE CASCADE,
    CONSTRAINT fk_citas_profesional FOREIGN KEY (id_profesional)
        REFERENCES profesionales(id_profesional) ON DELETE RESTRICT,
    CONSTRAINT fk_citas_cliente FOREIGN KEY (id_cliente)
        REFERENCES clientes(id_cliente) ON DELETE RESTRICT,
    INDEX idx_citas_agenda (id_profesional, fecha_intervencion, hora_inicio, hora_fin)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE valoraciones (
    id_valoracion INT AUTO_INCREMENT PRIMARY KEY,
    id_solicitud INT NOT NULL UNIQUE,
    id_cliente INT NOT NULL,
    id_profesional INT NOT NULL,
    puntuacion INT NOT NULL CHECK (puntuacion BETWEEN 1 AND 5),
    comentario TEXT,
    fecha_valoracion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_valoraciones_solicitud FOREIGN KEY (id_solicitud)
        REFERENCES solicitudes_averia(id_solicitud) ON DELETE CASCADE,
    CONSTRAINT fk_valoraciones_cliente FOREIGN KEY (id_cliente)
        REFERENCES clientes(id_cliente) ON DELETE RESTRICT,
    CONSTRAINT fk_valoraciones_profesional FOREIGN KEY (id_profesional)
        REFERENCES profesionales(id_profesional) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE pagos (
    id_pago INT AUTO_INCREMENT PRIMARY KEY,
    id_presupuesto INT NOT NULL UNIQUE,
    importe_bruto DECIMAL(8,2) NOT NULL,
    comision_retenida DECIMAL(8,2) NOT NULL,
    importe_neto_profesional DECIMAL(8,2) NOT NULL,
    estado_pago ENUM('RETENIDO', 'LIBERADO', 'REEMBOLSADO', 'EN_DISPUTA') DEFAULT 'RETENIDO',
    fecha_pago TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pagos_presupuesto FOREIGN KEY (id_presupuesto)
        REFERENCES presupuestos(id_presupuesto) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE auditoria_ia (
    id_auditoria INT AUTO_INCREMENT PRIMARY KEY,
    id_usuario INT NOT NULL,
    tipo_operacion ENUM('TRIAJE', 'MATCHING', 'REDACCION_PRESUPUESTO', 'SERVIBOT') NOT NULL,
    prompt_anonimizado TEXT NOT NULL,
    respuesta_ia TEXT NOT NULL,
    aceptado_por_usuario BOOLEAN DEFAULT TRUE,
    fecha_registro TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_auditoria_usuario FOREIGN KEY (id_usuario)
        REFERENCES usuarios(id_usuario) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

---

## 10. Arquitectura de la Aplicación

### Capas del Sistema (MVC + DAO)
* **Capa de Presentación / UI (`views`):** Formularios, tableros y comparadores en Java Swing estructurados visualmente con FlatLaf. Sin lógica de negocio.
* **Capa de Controladores (`controllers`):** Intermediarios que capturan eventos de la interfaz, extraen datos, invocan servicios y manejan excepciones.
* **Capa de Lógica de Negocio (`services`):** Encapsula estrictamente las Reglas de Negocio (RN-01 a RN-04), orquesta transacciones y efectúa llamadas a la API REST de IA.
* **Capa de Acceso a Datos (`repository/dao`):** Clases DAO que ejecutan consultas preparadas (`PreparedStatement`) mediante JDBC nativo y gestionan bloqueos explícitos (`SELECT ... FOR UPDATE`).
* **Modelo de Dominio (`models`):** Entidades POJO (`Usuario`, `Cliente`, `Profesional`, `Vivienda`, `SolicitudAveria`, `Presupuesto`, `Cita`, `Valoracion`, `Pago`, `AuditoriaIA`).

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

---

## 11. Tecnologías Propuestas

| Elemento | Tecnología | Justificación |
| --- | --- | --- |
| **Lenguaje de Programación** | Java 17 LTS | Estabilidad, soporte a largo plazo, uso de *Records*, bloques de texto e inferencia de tipos (`var`). |
| **Control de Versiones** | Git + GitHub | Gestión trazable con ramas de características (*feature branching*) y repositorio remoto. |
| **Entorno de Desarrollo** | VS Code | Entorno ligero con *Extension Pack for Java* e integración nativa con Git y JUnit 5. |
| **Base de Datos** | MySQL 8.0 | Motor InnoDB con soporte estricto de transacciones ACID y bloqueos a nivel de fila (`FOR UPDATE`). |
| **Pruebas Unitarias** | JUnit 5 | Cobertura automatizada mínima del 80% en la capa de servicios (`services`). |
| **Interfaz Gráfica (GUI)** | Java Swing + FlatLaf | Aplicación de escritorio con soporte para temas claro/oscuro (*Dark Slate*). |
| **Conexión a BD** | JDBC Nativo (`java.sql`) | Consultas preparadas directas contra inyección SQL sin la sobrecarga de ORMs pesados. |
| **Integración REST IA** | Java `HttpClient` + Gson | Comunicación HTTP/2 asíncrona/síncrona y parseo JSON para llamadas a IA. |
| **Despliegue Local** | Docker + Portainer | Entorno aislado para la base de datos MySQL 8.0 en desarrollo. |

---

## 12. Registro del Uso de Inteligencia Artificial

| ID | Tarea | Herramienta | Objetivo | Resultado | Decisión Tomada |
| --- | --- | --- | --- | --- | --- |
| **IA-01** | Elicitación de Requisitos | Gemini 3.6 Flash | Identificar catálogo inicial de requisitos. | Catálogo base de 24 requisitos funcionales. | Adoptar estructura base y ampliar para cubrir casos reales. |
| **IA-02** | Análisis Crítico de Estados | Gemini 3.6 Flash | Analizar casos límite y ciclo de vida de obras. | Detección de rigidez en el flujo lineal feliz. | Incorporación de RF-25 a RF-32 y estados de pausa/disputa. |
| **IA-03** | Requisitos No Funcionales | Gemini 3.6 Flash | Formular cualidades de calidad y restricciones. | Definición de 15 RNF y 5 restricciones técnicas. | Separar restricciones tecnológicas de atributos de calidad. |
| **IA-04** | Casos de Uso | Gemini 3.6 Flash | Mapear actores y 25 casos de uso. | Catálogo completo y especificación detallada de 6 casos. | Definir flujos alternativos, excepciones y precondiciones. |
| **IA-05** | Modelo de Datos y DDL | Gemini 3.6 Flash | Diseñar entidades, cardinalidades y script SQL. | Modelo de 12 tablas con claves foráneas e índices. | Utilizar motor InnoDB para bloqueos `SELECT ... FOR UPDATE`. |
| **IA-06** | Arquitectura y UML | Gemini 3.6 Flash | Estructurar capas (MVC + DAO) y diseño de clases. | Diagrama de componentes y diseño de clases UML. | Aislar toda la lógica de negocio en la capa `services`. |
| **IA-07** | Diseño UI/UX | Gemini 3.6 Flash | Definir mapa de navegación y tokens de color. | Sistema de diseño Dark Slate y mapa de pantallas. | Vincular tokens de diseño directamente a `FlatLaf.properties`. |
| **IA-08** | Justificación del Stack | Gemini 3.6 Flash | Justificar tecnologías e implementar jerarquía base. | Árbol de paquetes y excepciones personalizadas. | Confirmar arquitectura ligera sin ORMs pesados. |

---

## 13. Evaluación Crítica del Uso de IA

### 13.1. Tareas donde la IA fue útil
* **Generación de esquemas y diagramas:** Agilización de la sintaxis para el modelo entidad-relación, navegación entre vistas y arquitectura MVC + DAO.
* **Estructuración del DDL SQL:** Redacción del script para MySQL 8.0 con claves primarias, foráneas e índices de rendimiento.
* **Definición de tokens de diseño:** Traducción de paletas de color en tokens (*Dark Slate*) para `FlatLaf.properties`.
* **Identificación de casos límite:** Detección de condiciones de carrera en reservas de agenda y propuesta de excepciones personalizadas.

### 13.2. Propuestas de la IA rechazadas
* **Uso de frameworks pesados (Spring Boot / Hibernate):** Se rechazó para evitar sobreingeniería (*over-engineering*) y mantener control directo sobre bloqueos transaccionales vía JDBC.
* **Migración a JavaFX / Electron:** Se rechazó en favor de Java Swing + FlatLaf por menor consumo de memoria RAM y empaquetado directo.
* **Toma de decisiones autónoma por la IA sin revisión humana:** Se descartó sancionar técnicos o rechazar averías sin la supervisión del cliente o administrador (*Human-in-the-Loop*).

### 13.3. Errores y deficiencias detectadas
* **Secuencia rígida de la máquina de estados:** Inicialmente propuso solo el flujo feliz lineal, omitiendo pausas por falta de repuestos (`PENDIENTE_REPUESTO`), cancelaciones o disputas.
* **Omisión de subsistemas clave:** Omitió inicialmente la retención de pagos (*escrow*), notificaciones y mensajería directa.
* **Almacenamiento indiscriminado de datos en auditoría:** Propuso guardar texto completo sin considerar la minimización de datos personales (PII) exigida por el RGPD.

### 13.4. Decisiones tomadas directamente por el autor
* **Selección del stack tecnológico:** Elección explícita de Java 17 LTS, Swing + FlatLaf, MySQL 8.0 InnoDB, JDBC nativo y JUnit 5.
* **Formulación de las Reglas de Negocio (RN-01 a RN-04):** Acreditación obligatoria por categoría, prevención de solapamientos, fórmulas de comisiones y congelación automática por baja calificación.
* **Estrategia de concurrencia:** Implementación de bloqueos explícitos a nivel de fila (`SELECT ... FOR UPDATE`) en `CitaDAOJdbc`.
* **Política de privacidad para IA:** Exigencia de anonimización previa de datos personales antes de enviar peticiones HTTP a endpoints externos.