![][image1]

**Proyecto de Análisis y Diseño** 

Realizado por Roberto Fernández Mañero

![][image2]  
**Roberto Fernández Mañero** 

**![][image3]Índice** 

**1\. Documento de Análisis y Diseño..................................................................................... 3** 1.1. Identificación del proyecto...........................................................................................3 1.2. Problema o necesidad.................................................................................................3 

1.2.1. Objetivos............................................................................................................ 3 1.2.2. Usuarios objetivo................................................................................................4 1.2.3. Alcance del proyecto.......................................................................................... 4 

1.3. Requisitos funcionales................................................................................................ 6 1.4. Requisitos no funcionales........................................................................................... 9 1.5. Restricciones tecnológicas y de entorno...................................................................12 1.6. Actores y casos de uso............................................................................................. 12 1.7. Especificación de casos de uso................................................................................ 16 1.8. Casos límite y situaciones excepcionales.................................................................23 1.9. Modelo de datos........................................................................................................25 

1.9.1. Entidades......................................................................................................... 25 1.9.2. Atributos........................................................................................................... 27 1.9.3. Relaciones........................................................................................................31 1.9.4. Cardinalidades................................................................................................. 31 1.9.5. Diagrama entidad-relación............................................................................... 34 1.9.6. Esquema relacional inicial................................................................................34 1.9.7. Arquitectura de la aplicación............................................................................ 38 1.9.8. Diseño inicial de clases.................................................................................... 41 

1.10. Diseño de la interfaz................................................................................................45 1.11. Tecnologías propuestas...........................................................................................46 1.12. Registro del uso de inteligencia artificial................................................................. 49 1.13. Evaluación crítica del uso de IA.............................................................................. 52 

1.13.1. ¿En qué tareas te ha resultado útil la IA?...................................................... 52 1.13.2. ¿Qué propuestas de la IA has rechazado?....................................................52 1.13.3. ¿Has detectado algún error o propuesta inadecuada?.................................. 53 1.13.4. ¿Qué decisiones has tomado tú directamente?.............................................53 1.13.5. ¿Ha cambiado el diseño inicial de tu proyecto como consecuencia de utilizar   
IA?.............................................................................................................................. 54 ![][image4]2![][image5]  
**Roberto Fernández Mañero** 

**![][image6]1\. Documento de Análisis y Diseño 1.1. Identificación del proyecto**   
● **Nombre del proyecto**: ChapuApp. 

● **Autor**: Roberto Fernández Mañero 

● **Descripción breve de la aplicación**: ChapuApp es una plataforma que conecta a personas que necesitan arreglos en el hogar con profesionales cualificados de su zona. En ella los clientes pueden publicar averías, comparar presupuestos de distintos técnicos, reservar cita y guardar el historial de reparaciones de su vivienda, mientras que los profesionales encuentran trabajos cercanos, envían presupuestos, organizan su agenda diaria y gestionan el estado de cada servicio; todo ello respaldado por un asistente inteligente que analiza la urgencia del problema y sugiere automáticamente al profesional más adecuado según su cercanía y valoración. 

● **Versión y Fecha del documento**: v1. 05/10/2026 

![][image7]3![][image8]  
**Roberto Fernández Mañero** 

**![][image9]**

**1.2. Problema o necesidad** 

● **Problema**: Para los **usuarios**, resuelve la dificultad de encontrar mano de obra fiable mediante presupuestos comparables, agenda sin solapamientos e historial técnico de la vivienda. Para los **profesionales**, optimiza la captación de clientes y la gestión de obras, mientras que para la plataforma mitiga el intrusismo y la mala praxis mediante validación de licencias, penalizaciones automáticas y proceso de evaluación y clasificación rápida de incidencias o solicitudes asistido por IA. 

**1.2.1. Objetivos** 

● **Objetivo general**: Desarrollar una solución integral de gestión de servicios de campo que digitalice y optimice la intermediación de reparaciones del hogar, conectando a clientes con profesionales cualificados mediante una plataforma transparente, eficiente y asistida por Inteligencia Artificial. 

● **Objetivos específicos**: 

○ **Gestión de solicitudes e historial de vivienda:** Diseñar una interfaz intuitiva que permita a los clientes registrar incidencias, comparar presupuestos detallados, agendar citas directas y mantener un libro técnico digital con el historial de reparaciones por propiedad. 

○ **Herramientas de gestión para profesionales:** Proveer a los técnicos un tablero interactivo filtrable por zona de cobertura y urgencia, junto a utilidades para redactar presupuestos formales, estructurar sus itinerarios de trabajo y controlar la secuencia de estados de cada obra. 

○ **Automatización con Inteligencia Artificial:** Integrar modelos de Inteligencia Artificial para automatizar el triaje y categorización de averías, ejecutar algoritmos de recomendación inteligente basados en reputación y cercanía, y asistir en la generación de propuestas comerciales. 

○ **Control administrativo y motor de reglas:** Implementar un panel de administración para la verificación de licencias profesionales, el cálculo automático de comisiones por servicio y la congelación preventiva de cuentas mediante un sistema de penalización por baja calificación o cancelaciones. 

○ **Arquitectura robusta y gestión de datos:** Estructurar la aplicación bajo un modelo de diseño modular, garantizando la integridad de la base de datos relacional, la correcta aplicación de las reglas de negocio y la validación sistemática mediante pruebas de calidad. 

![][image10]4![][image11]  
**Roberto Fernández Mañero** 

**![][image12]1.2.2. Usuarios objetivo**   
● **Cliente**: **Usuarios particulares** o **gestores de inmuebles** que requieren soluciones a incidencias en el hogar. Utilizan la plataforma para publicar averías, comparar propuestas económicas, agendar intervenciones y mantener un registro técnico estructurado de las reparaciones realizadas en sus propiedades. 

● **Profesional**: **Especialistas acreditados** en diversos oficios que buscan captar clientes dentro de su zona de cobertura. Emplean la herramienta para consultar solicitudes de trabajo, emitir presupuestos desglosados, planificar sus agendas diarias y gestionar la secuencia de estados de cada servicio. 

● **Administrador de la plataforma**: **Personal interno** encargado de la supervisión operativa y la calidad del ecosistema. Sus funciones incluyen la verificación de acreditaciones y licencias profesionales, la auditoría del rendimiento del sistema, la gestión de penalizaciones por incumplimiento de normas y el control analítico del negocio. 

**1.2.3. Alcance del proyecto** 

**● Dentro del alcance:** 

**Módulo de Clientes (Solicitantes):** 

○ Registro y publicación de incidencias con detalles, ubicación, 

nivel de urgencia y fotografías adjuntas. 

○ Comparador visual de presupuestos recibidos por propuesta, 

desglosando costes y reputación del técnico. 

○ Sistema de reserva y confirmación de citas con bloqueo de 

horario. 

○ Módulo de valoraciones y reseñas restringido a intervenciones 

completadas. 

○ Historial y libro técnico digital de reparaciones agrupado por 

propiedad. 

**Módulo de Profesionales (Técnicos):** 

○ Configuración del perfil profesional, especialidades 

acreditadas, zona de cobertura y tarifa base. 

○ Tablero interactivo (marketplace) para explorar e interaccionar 

con solicitudes abiertas. 

○ Herramienta para la elaboración de presupuestos detallados 

(mano de obra y materiales). 

○ Agenda de trabajo interactiva con prevención automática de 

solapamientos horarios. 

○ Seguimiento y actualización del ciclo de vida del servicio 

(desde la aceptación hasta el cobro). 

![][image13]5![][image14]  
**Roberto Fernández Mañero** 

**![]()Módulo de Inteligencia Artificial:** 

○ Triaje y categorización automática de averías, detección de 

urgencias y sugerencia de repuestos. 

○ Algoritmo de recomendación (matching) para sugerir los 

profesionales más aptos por ubicación y valoración. 

○ Asistente de redacción para transformar notas informales del 

técnico en presupuestos profesionales. 

○ Chatbot de consulta técnica para soporte en diagnóstico y 

normativas. 

**Módulo de Administración y Negocio:** 

○ Panel de verificación y aprobación de credenciales para 

nuevos profesionales. 

○ Motor automático de cálculo de comisiones según la categoría 

del servicio. 

○ Sistema automático de penalización y congelación de cuentas 

por bajas calificaciones o cancelaciones. 

○ Cuadro de mando analítico con métricas clave de actividad, 

facturación y tiempos de respuesta. 

○ Registro de auditoría de las interacciones y respuestas de la 

Inteligencia Artificial. 

**● Fuera del alcance:** 

○ **Pasarela de pagos en línea e integración bancaria real**: En la versión inicial, la plataforma gestiona el registro y estado del cobro, pero no procesa transacciones con tarjetas de crédito, transferencias directas ni pasarelas financieras de terceros. 

○ **Geolocalización GPS y rastreo en tiempo real**: No se incluye la visualización del técnico en movimiento sobre un mapa interactivo en vivo durante sus desplazamientos. 

○ **Aplicaciones móviles nativas (iOS / Android)**: La solución está concebida exclusivamente para entornos de escritorio, dejando las apps móviles para fases posteriores. 

○ **Integración con sistemas ERP o contabilidad externa**: No se contempla la sincronización automatizada de facturas o datos contables con software empresarial de terceros. 

○ **Gestión de inventario y stock físico de repuestos**: La plataforma no administra el inventario, almacén ni compras de suministros de las empresas técnicas. 

○ **Chat interactivo por voz o videollamada**: La comunicación entre cliente y profesional se limita a las propuestas, agendas y notificaciones del sistema, omitiendo canales de comunicación en vivo por voz o vídeo. 

![][image15]6![]()  
**Roberto Fernández Mañero** 

**![]()**

**1.3. Requisitos funcionales** 

**Módulo General y Autenticación** 

**RF-01 \- Registrar usuario**: El sistema permitirá el registro de nuevos usuarios en la plataforma, asignando su rol (Cliente o Profesional) y solicitando los datos personales y credenciales de acceso correspondientes. 

**RF-02 \- Autenticar usuario**: El sistema permitirá a los usuarios registrados iniciar sesión mediante sus credenciales, otorgando el acceso y los permisos de interfaz según su rol asignado. 

**RF-03 \- Gestionar perfil de usuario**: El sistema permitirá a los usuarios consultar y modificar sus datos personales, información de contacto y preferencias de la cuenta. 

**Módulo 1: Clientes** 

**RF-04 \- Gestionar propiedades de la vivienda**: El sistema permitirá al cliente registrar, editar y administrar sus propiedades o inmuebles para vincular las solicitudes de avería y estructurar su historial técnico. 

**RF-05 \- Registrar solicitud de avería**: El sistema permitirá a los clientes publicar solicitudes de reparación vinculadas a una propiedad, especificando título, descripción detallada, imágenes/adjuntos multimedia, ubicación y nivel de urgencia. 

**RF-06 \- Consultar y comparar presupuestos**: El sistema ofrecerá una interfaz comparativa en formato de tarjetas para visualizar las propuestas recibidas, detallando precio total, desglose de mano de obra y materiales, tiempo estimado y la valoración/reputación del profesional. 

**RF-07 \- Reservar cita y confirmar servicio**: El sistema permitirá al cliente seleccionar una propuesta de presupuesto y confirmar la reserva eligiendo una fecha y franja horaria disponible en la agenda del profesional. 

**RF-08 \- Valorar y reseñar servicio**: El sistema permitirá al cliente otorgar una puntuación (de 1 a 5 estrellas) y redactar un comentario sobre la intervención, habilitando esta funcionalidad únicamente cuando el servicio haya sido completado. 

**RF-09 \- Consultar libro técnico e historial de la vivienda**: El sistema registrará y mostrará el expediente técnico cronológico de cada propiedad del cliente, detallando reparaciones pasadas, profesionales intervinientes, fechas y repuestos utilizados. 

![]()7![]()  
**Roberto Fernández Mañero** 

**![]()**

**RF-10 (Vista Cliente) \- Solicitud de Cancelación y Reprogramación**: Permitir al cliente cancelar o solicitar cambio de fecha/hora de una cita confirmada, aplicando las retenciones o penalizaciones fijadas en la RN-07. 

**RF-11 \- Gestión de Pagos y Transacciones**: Registro del pago del presupuesto aceptado por parte del cliente, retención temporal de los fondos (escrow) y emisión de comprobante/factura simplificada. 

**Módulo 2: Profesionales (Técnicos)** 

**RF-12 \- Gestionar perfil profesional y zona de cobertura**: El sistema permitirá al profesional configurar sus especialidades técnicas, delimitar su ámbito geográfico de actuación (por códigos postales o radio en kilómetros) y establecer su tarifa base por hora. 

**RF-13 \- Explorar marketplace de trabajos**: El sistema proporcionará un tablero interactivo con las averías abiertas, permitiendo al profesional filtrar las solicitudes por zona geográfica, categoría de servicio y nivel de urgencia. 

**RF-14 \- Generar y enviar presupuesto desglosado**: El sistema permitirá a los profesionales emitir propuestas detallando horas estimadas, tarifa/hora y coste de repuestos, restringiendo el envío únicamente a las categorías en las que el profesional haya sido previamente validado por un administrador (RN-01). 

**RF-15 \- Gestionar agenda e itinerario diario**: El sistema mostrará al profesional una vista de calendario con sus citas programadas y el orden u hoja de ruta para sus intervenciones diarias. 

**RF-16 \- Prevenir solapamiento de agenda**: El sistema bloqueará automáticamente cualquier intento de confirmación o asignación de cita que coincida en fecha y tramo horario con una reserva previa en la agenda del técnico (RN-02). 

**RF-17 \- Máquina de Estados Completa de la Obra**: Gestión de la secuencia amplia de estados para evitar bloqueos ante imprevistos: 

(ACEPTADO \-\> EN\_CAMINO \-\> EN\_PROCESO \-\> FINALIZADO \-\> COBRADO). 

**RF-18 (Vista Profesional) \- Reprogramación y Cancelación Justificada**: Permitir al técnico reportar cancelaciones por causas justificadas (ej. avería en vehículo, fuerza mayor) para no activar automáticamente la congelación preventiva (RN-04). 

**Módulo 3: Servicios de Inteligencia Artificial** 

**![]()**8![]()  
**Roberto Fernández Mañero** 

**![]()**

**RF-19 \- Triaje y categorización automática de averías**: El sistema analizará el texto explicativo de la solicitud del cliente para clasificar de forma autónoma la categoría del problema, inferir el nivel de urgencia y sugerir repuestos preliminares. 

**RF-20 \- Generar recomendaciones de técnicos (Matching)**: El sistema evaluará cercanía, disponibilidad de agenda, valoración media y tasa de éxito previo para recomendar al cliente los 3 profesionales más aptos para su avería. 

**RF-21 \- Asistir en la redacción de presupuestos**: El sistema permitirá convertir notas o apuntes técnicos esquemáticos del profesional en propuestas comerciales redactadas en lenguaje claro y formal. 

**RF-22 \- Consultar asistente técnico (ServiBot)**: El sistema ofrecerá un chatbot interactivo de soporte para que los profesionales resuelvan dudas sobre normativas vigentes, esquemas de montaje o secuencias de diagnóstico. 

**Módulo 4: Administración y Negocio** 

**RF-23 \- Verificar credenciales y licencias de profesionales**: El sistema permitirá a los administradores revisar, validar o rechazar la documentación y certificaciones aportadas por los profesionales antes de habilitar su actividad en cada categoría (RN-01). 

**RF-24 \- Calcular importes y comisiones de plataforma**: El sistema calculará de forma explícita el importe total del trabajo (Importe Total \= (Horas Estimadas \* Tarifa Hora) \+ Coste Materiales) y la comisión de la plataforma en función del porcentaje asignado a la categoría del servicio (RN-03). 

**RF-25 \- Aplicar congelación preventiva por penalización automática**: El sistema actualizará de manera automática el estado de un profesional a CONGELADO\_REVISION si este acumula 3 valoraciones consecutivas inferiores a 2.0 estrellas o 2 cancelaciones injustificadas en un periodo de 7 días (RN-04). 

**RF-26 \- Visualizar cuadro de mando analítico**: El sistema proporcionará al administrador un panel con métricas consolidadas sobre volumen de incidencias por zona, facturación global, comisiones generadas y tiempo medio de resolución. 

**RF-27 \- Registrar auditoría de operaciones de IA**: El sistema almacenará un registro de cada interacción con los modelos de inteligencia artificial, guardando los datos de solicitud (prompts), respuestas de la API, tasa de aceptación por parte del usuario y métricas de satisfacción. 

![]()9![]()  
**Roberto Fernández Mañero** 

**![]()**

**RF-28 \- Administración de Usuarios y Suspensión de Cuentas**: Panel para activar, congelar, suspender o bloquear cuentas de clientes o técnicos, con registro del motivo administrativo. 

**RF-29 \- Gestión de Categorías de Servicio y Comisiones**: ABM (Alta/Baja/Modificación) de categorías de trabajo (Fontanería, Electricidad, Cerrajería, etc.), fijando los requerimientos de licencias acreditativas y los porcentajes de comisión de plataforma (RN-03). 

**Módulo Transversal: Autenticación, Seguridad y Comunicaciones RF-30 \- Sistema de Notificaciones Multicanal**: Emisión de alertas (internas en Swing, email/SMS) ante cambios de estado de obra, nuevos presupuestos, confirmación de cita o mensajes recibidos. 

**RF-31 \- Mensajería entre Cliente y Profesional**: Chat en tiempo real/asíncrono vinculado a una solicitud específica para resolver dudas antes y durante el servicio. 

**RF-32 \- Gestión Centralizada de Archivos y Adjuntos**: Validación de formato (JPG, PNG, PDF), límites de tamaño (ej. máx. 10MB) y almacenamiento seguro de imágenes de averías, comprobantes de pago y licencias de técnicos. 

**RF-33 \- Recuperación de Contraseña y Verificación de Cuenta**: Mecanismos de "Contraseña olvidada", generación de tokens temporales de restablecimiento y validación de correo/teléfono. 

![]()10![]()  
**Roberto Fernández Mañero** 

**![]()**

**1.4. Requisitos no funcionales** 

**Seguridad, Privacidad y Sesión** 

**RNF-01 \- Cifrado y Hash de Contraseñas**: Las contraseñas de los usuarios en ningún caso se almacenarán en texto plano dentro de la base de datos MySQL. Se aplicará un algoritmo de hashing seguro con salt (BCrypt o Argon2) en la capa de servicio antes de persistir cualquier credencial. 

**RNF-02 \- Privacidad y Minimización de Datos en Servicios de IA**: Antes de transmitir información a proveedores externos de IA (para triaje, matching o generación de presupuestos), el sistema aplicará el principio de minimización de datos del RGPD. Los datos identificativos directos (nombres, teléfonos, correos o direcciones exactas) serán omitidos, pseudonimizados o anonimizados siempre que no sean estrictamente necesarios para la inferencia requerida.. 

**RNF-03 \- Control de Acceso basado en Roles (RBAC)**: El sistema verificará el rol del usuario (CLIENTE, PROFESIONAL, ADMINISTRADOR) tanto en la capa de presentación (habilitando/deshabilitando opciones de la UI) como de forma estricta en la capa de lógica de negocio (Service), denegando la ejecución de cualquier método no autorizado. 

**RNF-04 \- Seguridad en las Comunicaciones (HTTPS/TLS)**: Toda comunicación entre la aplicación cliente de escritorio y servicios o APIs REST externas (como los endpoints de Inteligencia Artificial) se realizará mediante canales cifrados utilizando el protocolo HTTPS/TLS. 

**RNF-05 \- Gestión Segura de Sesiones**: El sistema gestionará las sesiones de usuario en memoria de forma segura, ofreciendo cierre de sesión explícito, expiración por inactividad prolongada y almacenamiento protegido de tokens temporales de autenticación. 

**Rendimiento, Concurrencia e Integridad** 

**RNF-06 \- Rendimiento y Tiempos de Respuesta**: Las operaciones de consulta del marketplace, filtrado de averías y carga del libro técnico de la vivienda deberán mostrar sus resultados en menos de 1,5 segundos en al menos el 95% de las peticiones, bajo un escenario de prueba con una base de datos de 10.000 registros y hasta 50 consultas concurrentes. 

**RNF-07 \- Concurrencia e Integridad Transaccional**: Las operaciones de negocio complejas (confirmación de presupuestos, reserva de citas, cobros y penalizaciones) se ejecutarán bajo transacciones ACID en MySQL (SELECT ... FOR UPDATE o nivel de aislamiento READ COMMITTED / REPEATABLE READ). En caso de error o excepción durante el proceso, el sistema ejecutará un rollback completo impidiendo modificaciones parciales o estados inconsistentes. 

![]()11![]()  
**Roberto Fernández Mañero** 

**![]()**

**Arquitectura, Calidad de Código y Trazabilidad** 

**RNF-08 \- Mantenibilidad y Arquitectura en Capas Desacopladas**: El sistema estará estructurado en capas claramente desacopladas: presentación (views), controladores de interfaz (controllers), lógica de negocio (services), acceso a datos (repository/dao) y entidades del dominio (models). Toda la lógica de negocio, reglas RN-01 a RN-04 y validaciones residirán exclusivamente en la capa services.. 

**RNF-09 \- Calidad del Software y Cobertura de Pruebas Unitarias**: 

La suite de pruebas automatizadas con JUnit 5 alcanzará una cobertura mínima del 80% de líneas e instrucciones ejecutables en la capa de servicios (services). Asimismo, será obligatoria la cobertura mediante pruebas unitarias de los flujos críticos: cálculo de comisiones (RN-03), detección de solapamientos (RN-02), máquina de estados de la obra, algoritmo de matching, cancelaciones y congelación de cuentas (RN-04). 

**Usabilidad, Accesibilidad y Diseño** 

**RNF-08 \- Usabilidad: Interfaz Moderna e Intuitiva (FlatLaf & UX)**: La interfaz gráfica desarrollada en Java Swing integrará la librería FlatLaf (Look & Feel moderno con soporte para modo claro/oscuro), estructurada visualmente mediante un sistema claro de componentes (tarjetas para presupuestos, insignias de urgencia de color y tablas filtrables). 

**RNF-09 \- Usabilidad: Feedback Visual e Indicadores de Estado**: Cualquier operación asíncrona o de cierta duración (como las peticiones HTTP a la API de IA o ejecuciones SQL complejas) mostrará indicadores visuales de carga en la UI (barras de progreso o diálogos de espera) e informará de forma clara mediante mensajes contextuales de éxito o error. 

**RNF-10 \- Trazabilidad y Registro de Errores (Logging)**: El sistema registrará errores técnicos, eventos de seguridad (fallos de autenticación, accesos denegados) y operaciones relevantes en archivos de log estructurados. Queda expresamente prohibido volcar contraseñas, tokens, credenciales o datos personales sensibles en dichos registros. 

**Usabilidad, Experiencia de Usuario y Accesibilidad** 

**RNF-11 \- Usabilidad y Consistencia Visual (UX)**: La interfaz gráfica proporcionará una experiencia intuitiva con una jerarquía visual clara, categorización por colores según niveles de urgencia (NORMAL, URGENTE\_24H, EMERGENCIA) y diseño basado en tarjetas para el comparador de presupuestos, reduciendo la carga cognitiva y la probabilidad de error del usuario. 

**RNF-12 \- Feedback Visual en Operaciones Asíncronas**: Cualquier tarea que supere los 300 ms de procesamiento (consultas pesadas a la base de datos o peticiones HTTP a la API de IA) mostrará indicadores visuales de 

![]()12![]()  
**Roberto Fernández Mañero** 

**![]()**

progreso (barras de carga o diálogos de espera) en el hilo de la UI, informando posteriormente mediante diálogos claros del resultado. 

**RNF-13 \- Accesibilidad Visual y Navegación**: La interfaz permitirá la navegación completa de los formularios principales mediante atajos de teclado (Tab, Enter, Esc), mantendrá contrastes de color adecuados para lectura y no utilizará el color como único canal para transmitir información (acompañando estados y urgencias con texto o iconos explícitos). 

**Disponibilidad, Resiliencia y Mantenimiento de Datos** 

**RNF-14 \- Tolerancia a Fallos y Degradación Elegante en Servicios de IA**: Si la API externa de IA supera un timeout de 5 segundos o devuelve un código de error HTTP (5xx / 4xx), el sistema cancelará la petición, notificará al usuario de la indisponibilidad temporal del asistente y le permitirá continuar la publicación de averías o redacción de presupuestos de forma manual, conservando en todo momento la información introducida sin generar estados inconsistentes. 

**RNF-15 \- Copias de Seguridad y Recuperación de Datos (Backups)**: El sistema proporcionará un procedimiento o script de respaldo periódico de la base de datos MySQL, permitiendo la restauración completa del esquema y datos ante fallos de hardware o corrupción de información. 

![]()13![]()  
**Roberto Fernández Mañero** 

**![]()**

**1.5. Restricciones tecnológicas y de entorno** 

**RT-01 \- Lenguaje y Entorno \- Java 17 LTS**: Versión objetivo y de referencia para la compilación y ejecución del sistema. 

**RT-02 \- Interfaz Gráfica \- Java Swing \+ FlatLaf**: Marco de trabajo UI en escritorio con librería FlatLaf para soporte de temas moderno/oscuro. 

**RT-03 \- Persistencia \- MySQL 8.0 / MariaDB**: Motor relacional accedido exclusivamente vía JDBC con consultas preparadas (PreparedStatement). 

**RT-04 \- Testing \- JUnit 5**: Framework oficial para pruebas unitarias e integración en la capa services. 

**RT-05 \- Integración Externa \- HTTP Client / REST JSON**: Cliente HTTP nativo de Java para la comunicación con las APIs REST de los servicios de IA. 

![]()14![]()  
**Roberto Fernández Mañero** 

**![]()**

**1.6. Actores y casos de uso** 

**Actores del sistema**: 

\- **Cliente**: Usuario particular o gestor de inmuebles que utiliza la 

plataforma para dar de alta sus propiedades, registrar incidencias o 

averías, comparar las propuestas económicas recibidas, agendar 

citas con los técnicos, abonar los servicios y mantener un registro del 

libro técnico de sus viviendas. 

\- **Profesional**: Especialista acreditado en uno o varios oficios. Define 

su zona de cobertura geográfica y tarifa por hora, consulta averías 

abiertas en el marketplace, emite presupuestos desglosados, 

organiza su agenda e itinerario diario y actualiza los estados del 

trabajo. 

\- **Administrador**: Personal interno encargado del control operativo de 

la plataforma. Se encarga de la verificación de licencias profesionales, 

la configuración de categorías y comisiones, la gestión administrativa 

de cuentas, la mediación de disputas y el análisis de métricas de 

negocio. 

\- **Sistema**: Servicio encargado de procesar peticiones asistidas para el 

triaje autónomo de averías, la recomendación inteligente de técnicos, 

la formalización de borradores de presupuestos y la atención de 

consultas técnicas mediante ServiBot. 

| ID Caso de uso | Actor principal  | Descripción |
| :---- | ----- | :---- |
| **CU-01**  | Cliente / Profesional  | **Registrar usuario:** Permite crear una nueva cuenta en la plataforma seleccionando el rol correspondiente y aportando los datos personales o profesionales. |
| **CU-02  CU-03**  | Cliente / Profesional / Admin  Cliente / Profesional  | **Iniciar sesión:** Permite acceder al sistema mediante credenciales validadas, aplicando el control de acceso basado en roles.  **Recuperar contraseña:** Permite restablecer la clave de acceso mediante el envío y validación de un token temporal seguro. |

![]()15![]()  
**Roberto Fernández Mañero** 

**![]()**

| CU-04  | Cliente  | Gestionar viviendas: Permite dar de alta, consultar y modificar las propiedades sobre las que se registran las solicitudes de avería. |
| :---- | ----- | :---- |
| **CU-05**  | Cliente  | **Registrar solicitud de avería:** Permite publicar una incidencia adjuntando descripción, fotos, ubicación y grado de urgencia. |
| **CU-06**  | Cliente  | **Comparar y aceptar presupuesto:** Permite examinar las propuestas recibidas en formato tarjeta y seleccionar la opción idónea. |
| **CU-07**  | Cliente  | **Reservar y confirmar cita:** Permite elegir una franja horaria disponible en la agenda del técnico para fijar la intervención. |
| **CU-08**  | Cliente  | **Efectuar pago del servicio:** Permite registrar el pago del presupuesto aceptado, manteniendo el importe retenido hasta la finalización conforme del trabajo. |
| **CU-09**  | Cliente  | **Valorar y reseñar servicio:** Permite otorgar una calificación y redactar un comentario una vez completada la intervención. |
| **CU-10**  | Cliente  | **Consultar libro técnico de la vivienda:** Permite revisar el historial cronológico de reparaciones, repuestos utilizados y profesionales que han intervenido en la propiedad. |
| **CU-11**  | Cliente / Profesional  | **Gestionar cancelación o reprogramación:** Permite solicitar la modificación o anulación de una cita aplicando las reglas y retenciones de la política de cancelación (**RN-07**). |
| **CU-12**  | Profesional  | **Configurar perfil y cobertura:** Permite definir especialidades técnicas, radio o códigos postales de actuación y la tarifa base por hora. |

![]()16![]()  
**Roberto Fernández Mañero** 

**![]()**

| CU-13  | Profesional  | Explorar marketplace de trabajos: Permite consultar y filtrar las averías abiertas publicadas en su zona geográfica de cobertura. |
| :---- | :---- | :---- |
| **CU-14**  | Profesional  | **Emitir presupuesto desglosado:** Permite elaborar y enviar propuestas económicas detallando estimación de horas, precio/hora y coste de repuestos, verificando su acreditación previa (**RN-01**). |
| **CU-15**  | Profesional  | **Gestionar agenda e itinerario:** Permite visualizar en un calendario las citas confirmadas y la hoja de ruta diaria, previniendo solapamientos de horario (**RN-02**). |
| **CU-16**  | Profesional  | **Actualizar estado de la obra:** Permite controlar la máquina de estados del servicio. |
| **CU-17**  | Sistema de IA  | **Triar avería automáticamente:** Analiza la descripción de una incidencia para sugerir de forma autónoma la categoría, el nivel de urgencia y los repuestos orientativos. |
| **CU-18**  | Sistema de IA  | **Recomendar técnicos (Matching):** Evalúa distancia, disponibilidad, puntuación y tasa de éxito para sugerir los 3 profesionales más idóneos al cliente (**RN-11**). |
| **CU-19**  | Sistema de IA  | **Asistir en redacción de presupuestos:** Convierte apunte técnicos o notas esquemáticas redactadas por el profesional en propuestas formales escritas en lenguaje claro. |
| **CU-20**  | Profesional / Sistema IA | **Consultar asistente técnico (ServiBot):** Permite al técnico resolver dudas sobre normativas vigentes, esquemas de montaje y secuencias de diagnóstico. |

![]()17![]()  
**Roberto Fernández Mañero** 

**![]()**

| CU-21  | Administrador  | Validar credenciales profesionales: Permite revisar y aprobar o rechazar la documentación y certificaciones aportadas por los técnicos por categoría (RN-01). |
| :---- | :---- | :---- |
| **CU-22**  | Administrador  | **Gestionar categorías y comisiones:** Permite crear, modificar y configurar los tipos de servicio, fijando licencias requeridas y el porcentaje de comisión de la plataforma (**RN-03**). |
| **CU-23**  | Administrador  | **Administrar cuentas y congelaciones:** Permite consultar, activar, suspender o bloquear usuarios, gestionando las congelaciones preventivas por penalización automática (**RN-04**). |
| **CU-24**  | Administrador  | **Gestionar disputas y mediaciones:** Permite auditar trabajos en conflicto para dictaminar el reembolso al cliente o la liberación del pago retenido al profesional (**RN-09**). |
| **CU-25**  | Administrador  | **Consultar dashboard y auditoría de IA:** Muestra un cuadro de mando analítico con indicadores globales del negocio y el registro de auditoría de interacciones con IA. |

![]()18![]()  
**Roberto Fernández Mañero** 

**![]()**

**1.7. Especificación de casos de uso** 

| CU-05 \- Registrar solicitud de avería |
| :---- |
| **Identificador:** CU-05  **Nombre:** Registrar solicitud de avería  **Actor o actores:** Cliente (Principal), Sistema de IA (Secundario)  **Objetivo:** Permitir al cliente dar de alta una nueva incidencia en el hogar asociada a una de sus propiedades, clasificando su urgencia y descripción.  **Precondiciones:**  ● El cliente debe haber iniciado sesión en la plataforma.  ● Debe existir al menos una vivienda registrada en el perfil del cliente.  **Flujo principal:**  1\. El cliente selecciona la opción de publicar una nueva solicitud de avería.  2\. El sistema muestra el formulario de registro y el listado de propiedades del cliente. 3\. El cliente elige la vivienda afectada e introduce el título, la descripción detallada del problema y adjunta imágenes explicativas.  4\. El cliente selecciona el nivel de urgencia estimado (NORMAL, URGENTE\_24H o EMERGENCIA). 5\. El cliente solicita la verificación previa mediante triaje de IA.  6\. El sistema envía el texto de la avería al servicio de IA (anonimizando datos personales) para inferir la categoría técnica y confirmar la urgencia.  7\. El sistema muestra la sugerencia de categoría y repuestos orientativos generada por la IA. 8\. El cliente confirma los datos de la solicitud.  9\. El sistema valida la integridad de los datos, asigna el estado SOLICITUD\_ABIERTA y persiste la avería en la base de datos.  10\. El sistema muestra un mensaje de confirmación y notifica a los profesionales acreditados en esa categoría y zona de cobertura.  **Flujos alternativos:**  ● **FA-01 (Sin asistencia de IA):** En el paso 5, el cliente omite la verificación por IA o la API de IA no responde (tiempo de espera \> 5s). El sistema activa el modo manual, permitiendo al cliente seleccionar la categoría del desplegable sin bloquear la publicación.  ● **FA-02 (Modificación de sugerencia de IA):** En el paso 7, el cliente no está de acuerdo con la categoría o urgencia inferida por la IA y la modifica manualmente antes de guardar.  **Excepciones:** |

![]()19![]()  
**Roberto Fernández Mañero** 

**![]()**

| ● E-01: Si el cliente no ha registrado previamente ninguna propiedad, el sistema detiene el flujo, informa del requisito y redirige al caso de uso CU-04 (Gestionar viviendas).  ● E-02: Si faltan campos obligatorios (título o descripción) o los archivos adjuntos superan el tamaño máximo permitido (10MB), el sistema muestra un mensaje de error explícito y no guarda la solicitud.  Postcondiciones:  ● La solicitud de avería queda registrada en estado SOLICITUD\_ABIERTA asociada a la vivienda del cliente.  ● La incidencia pasa a estar visible en el marketplace para los profesionales de la zona. |
| :---- |

| CU-14 \- Emitir presupuesto desglosado |
| ----- |
| **Identificador:** CU-14  **Nombre:** Emitir presupuesto desglosado  **Actor o actores:** Profesional  **Objetivo:** Permitir a un técnico elaborar y enviar una propuesta económica formal para una solicitud de avería abierta.  **Precondiciones:**  ● El profesional debe haber iniciado sesión.  ● Debe existir una solicitud de avería en estado SOLICITUD\_ABIERTA en la zona de cobertura del profesional.  ● El profesional no debe haber enviado previamente un presupuesto activo para la misma solicitud.  **Flujo principal:**  1\. El profesional accede al marketplace de trabajos y selecciona una solicitud de avería. 2\. El profesional pulsa la opción "Generar presupuesto".  3\. El sistema verifica que el profesional cuenta con la acreditación validada por un administrador para la categoría de la avería (**RN-01**).  4\. El sistema despliega el formulario de presupuesto, cargando automáticamente la tarifa por hora base configurada en el perfil del técnico.  5\. El profesional introduce la estimación de horas de mano de obra y el coste desglose de materiales o repuestos necesarios.  6\. El sistema calcula en tiempo real el importe total y la comisión de la plataforma aplicando la fórmula oficial (**RN-03**):  7\. ImporteTotal=(HorasEstimadasTarifaHora)+CosteMateriales |

![]()20![]()  
**Roberto Fernández Mañero** 

**![]()**

| 8\. Comisión Plataforma \= Importe Total x %Comisión Categoría  9\. El profesional confirma y envía el presupuesto.  10\. El sistema guarda la propuesta en estado EMITIDO vinculándola a la solicitud y fija su caducidad en 72 horas (RN-05).  11\. El sistema notifica al cliente la recepción de una nueva propuesta económica.  Flujos alternativos:  ● FA-01 (Asistencia de IA en redacción): En el paso 5, el profesional introduce anotaciones técnicas esquemáticas y pulsa "Redactar con IA". El sistema genera una propuesta formal y estructurada lista para revisión y envío.  Excepciones:  ● E-01: Si el profesional NO está validado en la categoría de la avería, el sistema interrumpe el proceso, bloquea el formulario y muestra la alerta: "Acceso denegado: Requiere acreditación validada para esta categoría (RN-01)".  ● E-02: Si el profesional tiene la cuenta en estado CONGELADO\_REVISION, el sistema impide la emisión del presupuesto.  Postcondiciones:  ● El presupuesto queda registrado y visible para el cliente en el comparador de propuestas. ● Se actualiza el estado de la solicitud a PRESUPUESTADA. |
| :---- |

| CU-07 \- Reservar y confirmar cita |
| :---- |

**Identificador:** CU-07 

**Nombre:** Reservar y confirmar cita 

**Actor o actores:** Cliente 

**Objetivo:** Permitir al cliente aceptar una propuesta de presupuesto y agendar una cita bloqueando la franja horaria en la agenda del profesional. 

**Precondiciones:** 

● El cliente debe haber iniciado sesión. 

● La solicitud debe tener al menos un presupuesto en estado EMITIDO y no caducado. ![]()21![]()  
**Roberto Fernández Mañero** 

**![]()**

| Flujo principal:  1\. El cliente accede a la vista comparativa de presupuestos de su solicitud.  2\. El cliente selecciona el presupuesto del profesional deseado y pulsa "Aceptar y agendar". 3\. El sistema solicita al servicio de agenda las franjas horarias libres del profesional. 4\. El cliente selecciona una fecha y tramo horario para la intervención.  5\. El sistema inicia una transacción en base de datos (SELECT ... FOR UPDATE) y comprueba que el técnico no tenga compromisos previos en esa franja (RN-02).  6\. El sistema procesa la reserva, cambia el estado del presupuesto a ACEPTADO, rechaza automáticamente los demás presupuestos competidores y bloquea el hueco en la agenda del técnico.  7\. El sistema cambia el estado del servicio a CITA\_CONFIRMADA.  8\. El sistema muestra la confirmación al cliente y emite una notificación prioritaria al profesional. Flujos alternativos:  ● FA-01: El cliente decide cancelar la selección antes de confirmar la fecha. El sistema aborta la operación sin modificar estados ni reservas.  Excepciones:  ● E-01 (Solapamiento de agenda \- RN-02): Si durante la confirmación se detecta que el profesional ha recibido otra reserva en esa misma franja horaria, el sistema realiza un rollback, cancela la operación y notifica al cliente: "La franja horaria seleccionada ya no está disponible. Por favor, elija otro horario".  ● E-02: Si el presupuesto ha superado el tiempo límite de validez (72 horas), el sistema lo marca como CADUCADO e impide la reserva.  Postcondiciones:  ● La cita queda agendada e inamovible en el calendario del profesional.  ● Los demás presupuestos de la solicitud pasan a estado RECHAZADO. |
| :---- |

| CU-16 \- Actualizar estado de la obra |
| :---- |
| **Identificador:** CU-16  **Nombre:** Actualizar estado de la obra  **Actor o actores:** Profesional  **Objetivo:** Permitir al técnico registrar el avance secuencial de la intervención según la máquina de estados del servicio. |

![]()22![]()  
**Roberto Fernández Mañero** 

**![]()**

| Precondiciones:  ● El servicio debe encontrarse en estado CITA\_CONFIRMADA o posterior.  ● El profesional asignado debe estar autenticado.  Flujo principal:  1\. El profesional consulta su itinerario diario de trabajo.  2\. El profesional selecciona la obra en curso y pulsa "Avanzar estado".  3\. El sistema evalúa el estado actual y muestra la siguiente transición válida según el flujo secuencial:  4\. ��������\_�������������������� → ����\_������������ → ����\_�������������� → �������������������� → ������������ 5\. El profesional confirma el cambio de estado (ej. de EN\_CAMINO a EN\_PROCESO). 6\. El sistema registra el nuevo estado en la base de datos junto con la marca temporal (timestamp) y la ubicación geográfica si aplica.  7\. El sistema envía una notificación automática al cliente informando del avance de la intervención. Flujos alternativos:  ● FA-01 (Pausa por pendiente de repuesto): Si durante la fase EN\_PROCESO el técnico necesita adquirir una pieza no disponible, selecciona la opción "Pausar obra". El sistema cambia el estado a PENDIENTE\_REPUESTO hasta que el técnico reanude el servicio a EN\_PROCESO.  Excepciones:  ● E-01 (Intento de salto de estado): Si el profesional intenta forzar un cambio de estado no permitido por la máquina de estados (ej. pasar de EN\_CAMINO a FINALIZADO sin pasar por EN\_PROCESO), el sistema deniega la acción y muestra un error de transición inválida.  Postcondiciones:  ● El historial del servicio actualiza su estado operativo y notifica a las partes interesadas. |
| ----- |

| CU-21 \- Validar credenciales profesionales |
| :---- |
| **Identificador:** CU-21  **Nombre:** Validar credenciales profesionales  **Actor o actores:** Administrador  **Objetivo:** Verificar la documentación legal y acreditaciones presentadas por los técnicos para habilitar o denegar su capacidad de ofertar en categorías específicas (**RN-01**). |

![]()23![]()  
**Roberto Fernández Mañero** 

**![]()**

| Precondiciones:  ● El administrador debe estar autenticado.  ● Debe existir al menos una solicitud de acreditación pendiente de revisión de un profesional. Flujo principal:  1\. El administrador accede al panel de "Verificación de Profesionales".  2\. El sistema muestra la lista de técnicos con documentación pendiente, detallando categoría solicitada, número de colegiado/licencia y archivos adjuntos (certificados en PDF/imagen).  3\. El administrador selecciona un registro y examina los documentos cargados a través del visor del sistema.  4\. El administrador valida la autenticidad de la documentación y selecciona "Aprobar Acreditación". 5\. El sistema actualiza el estado de la acreditación del profesional para esa categoría a VALIDADO. 6\. El sistema registra la auditoría administrativa (ID de administrador, fecha y motivo) y notifica al profesional de su habilitación.  Flujos alternativos:  ● FA-01 (Rechazo de acreditación): En el paso 4, el administrador detecta documentación ilegible, caducada o insuficiente. Selecciona "Rechazar Acreditación" e introduce el motivo del rechazo. El sistema guarda el estado RECHAZADO y envía una notificación al técnico para que subsane la documentación.  Excepciones:  ● E-01: Si el archivo adjunto está corrupto o no se puede visualizar, el sistema informa al administrador y permite solicitar el reenvío del documento al profesional.  Postcondiciones:  ● El profesional queda habilitado para emitir presupuestos exclusivamente en la categoría aprobada (RN-01). |
| :---- |

| CU-23 \- Administrar cuentas y congelaciones |
| :---- |
| **Identificador:** CU-23  **Nombre:** Administrar cuentas y congelaciones  **Actor o actores:** Administrador (Principal), Sistema / Cron Job (Secundario)  **Objetivo:** Aplicar medidas disciplinarias o preventivas sobre las cuentas de usuarios, incluyendo la congelación automática por penalizaciones (**RN-04**). |

![]()24![]()  
**Roberto Fernández Mañero** 

**![]()**

| Precondiciones:  ● El administrador debe estar autenticado en el sistema.  Flujo principal:  1\. El sistema ejecuta una tarea periódica de evaluación o el administrador accede manualmente al módulo de "Gestión de Cuentas".  2\. El sistema evalúa el historial reciente de los profesionales activos buscando incumplimientos de la RN-04:  ○ Acumular 3 valoraciones consecutivas inferiores a 2\. 0 estrellas.  ○ Acumular 2 cancelaciones injustificadas en un periodo de 7 días.  3\. Si se detecta un técnico que cumple las condiciones, el sistema actualiza automáticamente su estado a CONGELADO\_REVISION.  4\. El sistema revoca de forma inmediata la capacidad del técnico para explorar el marketplace y emitir nuevos presupuestos.  5\. El sistema genera un expediente de revisión en el panel del administrador y notifica al técnico por correo electrónico con los detalles de la suspensión preventiva.  Flujos alternativos:  ● FA-01 (Reactivación manual por Administrador): El administrador revisa el expediente congelado, analiza las alegaciones del técnico y decide reactivar la cuenta. El sistema cambia el estado a ACTIVO y restablece sus permisos.  ● FA-02 (Bloqueo definitivo): Tras la revisión, el administrador confirma mala praxis grave y cambia el estado a BLOQUEADO\_DEFINITIVO.  Excepciones:  ● E-01: Si durante el proceso de congelación automática el técnico se encuentra en medio de una obra en estado EN\_PROCESO, el sistema permite la finalización y cobro de ese servicio específico, pero le prohíbe aceptar nuevos trabajos.  Postcondiciones:  ● La cuenta del profesional queda restringida en estado CONGELADO\_REVISION, impidiendo la captación de nuevos clientes en la plataforma. |
| :---- |

![]()25![]()  
**Roberto Fernández Mañero** 

**![]()**

**1.8. Casos límite y situaciones excepcionales** 

**Datos incorrectos o formato inválido** 

● **Escenario:** El usuario introduce un correo electrónico con sintaxis errónea, un número de teléfono con letras, o intenta adjuntar un archivo con formato no permitido (ej. .exe o .bat en lugar de .jpg, .png o .pdf). 

● **Comportamiento del sistema:** El sistema valida el formato de entrada mediante expresiones regulares (*Regex*) y comprobación de firma MIME de archivos antes de procesar la solicitud. Si detecta inconsistencias, detiene el envío, resalta los campos afectados en rojo en la interfaz gráfica mediante componentes FlatLaf y muestra un mensaje contextual explícito. 

● **Manejo técnico:** Disparo de ValidationException en la capa de 

control/servicio, impidiendo cualquier llamada a la capa de persistencia (DAO). 

**Campos vacíos o datos incompletos** 

● **Escenario:** Un cliente intenta publicar una solicitud de avería omitiendo el título o la descripción, o un profesional intenta emitir un presupuesto sin especificar la estimación de horas de mano de obra. 

● **Comportamiento del sistema:** El botón de acción permanece deshabilitado hasta cumplir los requisitos mínimos del formulario. En caso de forzar el envío, el sistema cancela la operación y despliega un diálogo de advertencia (*Modal Dialog*) indicando la lista exacta de campos obligatorios pendientes de cumplimentar. 

● **Manejo técnico:** Validación mediante utilidades de la capa Service (StringUtils.isBlank()). No se genera ninguna entidad parcial en memoria ni en la base de datos MySQL. 

**Valores fuera de rango o límites fuera de norma** 

● **Escenario:** 

○ Un profesional introduce una tarifa por hora negativa (-50 €/h) o una estimación de horas igual a cero en un presupuesto. 

○ Un cliente intenta otorgar una valoración de 0 estrellas o mayor a 5 estrellas. 

○ Un cliente intenta adjuntar imágenes que superan el tamaño máximo establecido (10����). 

● **Comportamiento del sistema:** El sistema evalúa los límites numéricos y de tamaño. Para montos o tarifas fuera del rango permitido ( 

0, 01 ≤ ������������ ≤ 500, 00), la aplicación muestra un mensaje de restricción. Para archivos excedidos, informa del límite y ofrece la opción de seleccionar otro archivo. 

● **Manejo técnico:** Disparo de InvalidValueRangeException y descarte del archivo en memoria mediante control de flujo en la clase FileManager. 

**Registros duplicados y concurrencia** 

● **Escenario:** 

**![]()**26![]()  
**Roberto Fernández Mañero** 

**![]()**

○ Un nuevo usuario intenta registrarse utilizando un correo electrónico o NIF/CIF que ya existe en la base de datos. 

○ Dos clientes intentan aceptar simultáneamente presupuestos 

diferentes para un mismo profesional en la misma fecha y franja 

horaria. 

● **Comportamiento del sistema:** 

○ En el registro, el sistema verifica la unicidad de credenciales e informa que el usuario ya está dado de alta, sugiriendo la recuperación de 

contraseña. 

○ En la reserva de cita, el primer cliente que confirme bloquea la franja horaria. El segundo cliente recibe un aviso inmediato indicando que la franja seleccionada ya no está disponible (**RN-02**). 

● **Manejo técnico:** 

○ Unicidad de datos controlada por restricciones UNIQUE en la base de datos MySQL (DuplicateKeyException). 

○ Concurrencia de agenda controlada mediante transacciones ACID con bloqueo explícito de filas (SELECT ... FOR UPDATE) y 

lanzamiento de AgendaConflictException. 

**Usuarios y recursos inexistentes** 

● **Escenario:** Un usuario intenta acceder a una solicitud de avería, propiedad o presupuesto que ha sido eliminado por otro usuario o mediante un proceso administrativo, o intenta interactuar con un usuario cuya cuenta ha sido dada de baja. 

● **Comportamiento del sistema:** La aplicación detecta que el identificador (ID) no devuelve registros en la base de datos relacional. Actualiza la vista eliminando el recurso del listado y despliega un aviso indicando que el elemento ya no está disponible. 

● **Manejo técnico:** Captura de EntityNotFoundException en la capa Service y refresco automático de las tablas de la interfaz Swing. 

**Operaciones no permitidas y violaciones de Reglas de Negocio** ● **Escenario:** 

○ **Violación de RN-01:** Un profesional intenta enviar un presupuesto a una avería de la categoría *Climatización* sin poseer la acreditación 

validada por un administrador para dicha categoría. 

○ **Violación de RN-04:** Un profesional cuya cuenta se encuentra en estado CONGELADO\_REVISION intenta acceder al *marketplace* de 

trabajos para ofertar en nuevas solicitudes. 

○ **Violación de ciclo de vida:** Un cliente intenta emitir una reseña 

sobre un servicio que se encuentra en estado EN\_PROCESO o 

CANCELADO. 

● **Comportamiento del sistema:** El sistema bloquea el acceso a los formularios de acción. Si se intenta realizar la operación por vía directa o manipulación de la UI, la capa de servicio deniega la transacción y notifica el motivo de la restricción legal/operativa. 

![]()27![]()  
**Roberto Fernández Mañero** 

**![]()**

● **Manejo técnico:** Disparo de excepciones específicas del dominio: UnaccreditedProfessionalException (**RN-01**), AccountFrozenException (**RN-04**) e InvalidStateTransitionException. 

**Errores de conexión y fallos en servicios externos** 

● **Escenario:** 

○ Pérdida de conexión con la base de datos MySQL durante la 

navegación o en medio de una transacción. 

○ Caída o tiempo de respuesta excesivo (\> 5����������������) de la API 

externa de Inteligencia Artificial durante el triaje o la recomendación 

de técnicos. 

● **Comportamiento del sistema:** 

○ **Fallo en MySQL:** El sistema cancela la transacción en curso 

(ejecutando un *rollback* automático) y muestra una pantalla de error 

de red con opción de reintento. 

○ **Fallo en API de IA (Degradación elegante):** El sistema cancela la petición al servicio externo sin congelar la interfaz gráfica de Swing y 

activa el modo de procesamiento manual. El cliente o profesional 

puede continuar completando la avería o el presupuesto 

seleccionando las categorías y datos de forma manual. 

● **Manejo técnico:** Captura de SQLException con reversión de transacción, y manejo de TimeoutException / AIServiceUnavailableException mediante el patrón de fallback manual. 

**Problemas de permisos y Control de Acceso (RBAC)** 

● **Escenario:** Un usuario con rol CLIENTE intenta acceder por manipulación del código a métodos de la interfaz de administración (como la verificación de licencias o el panel de comisiones), o un PROFESIONAL intenta modificar los datos de una vivienda que no le pertenece. 

● **Comportamiento del sistema:** El sistema verifica las credenciales de sesión y el rol activo antes de ejecutar cualquier método en el controlador o servicio. Si la verificación falla, se deniega la acción, se registra el evento en los *logs* de seguridad y se devuelve al usuario a su panel principal. 

● **Manejo técnico:** Lanzamiento de AccessDeniedException por parte del módulo de seguridad y auditoría en el archivo de registros del sistema. 

![]()28![]()  
**Roberto Fernández Mañero** 

**![]()**

**1.9. Modelo de datos** 

**1.9.1. Entidades** 

**Usuario**: Almacena los datos compartidos de autenticación, perfil 

básico y control de acceso por roles (RBAC) para todos los usuarios 

de la plataforma (Clientes, Profesionales y Administradores). 

**Cliente**: Subentidad que extiende la información específica del 

solicitante de servicios (dirección principal y teléfono de contacto). 

**Profesional**: Subentidad que extiende la información técnica del 

prestador de servicios (tarifa hora base, radio de cobertura, 

puntuación media acumulada y estado disciplinario de la cuenta). 

**Vivienda**: Almacena los inmuebles o propiedades registrados por los 

clientes. Es la entidad central para estructurar el libro técnico digital y 

el historial de reparaciones. 

**CategoriaServicio**: Define las disciplinas o campos técnicos 

(Fontanería, Electricidad, Cerrajería, Climatización, etc.), 

estableciendo el porcentaje de comisión de la plataforma y los 

requisitos de acreditación. 

**AcreditacionProfesional**: Almacena los certificados y licencias 

subidos por los profesionales para cada categoría, permitiendo su 

validación administrativa para cumplir la RN-01. 

**SolicitudAveria**: Registra las incidencias o reparaciones publicadas 

por un cliente para una vivienda determinada, gestionando su ciclo de vida y nivel de urgencia. 

**Presupuesto**: Almacena la propuesta económica emitida por un 

técnico para una solicitud, desglosando horas, materiales, importe 

total y comisión (RN-03). 

**Cita**: Controla la asignación temporal (fecha, hora inicio y hora fin) 

reservada en la agenda del profesional para la ejecución del servicio, 

evitando solapamientos (RN-02). 

**Valoracion**: Registra la puntuación (1 a 5 estrellas) y el comentario 

del cliente tras finalizar una obra, sirviendo de base para las 

penalizaciones automáticas (RN-04). 

![]()29![]()  
**Roberto Fernández Mañero** 

**![]()**

**Pago**: Almacena el registro transaccional y el estado financiero del 

presupuesto aceptado (retención escrow, liberación al profesional o 

reembolso). 

**AuditoriaIA**: Guarda el historial de interacciones anonimizadas con 

los servicios de Inteligencia Artificial para auditoría, análisis de 

rendimiento y tasa de aceptación. 

**1.9.2. Atributos** 

**Usuario** 

● id\_usuario (INT, PK, Auto\_Increment): Identificador único del usuario. ● nombre (VARCHAR(100), NOT NULL): Nombre del usuario. 

● apellidos (VARCHAR(100), NOT NULL): Apellidos del usuario. 

● email (VARCHAR(150), UNIQUE, NOT NULL): Correo electrónico de acceso. 

● password\_hash (VARCHAR(255), NOT NULL): Hash seguro de la contraseña (BCrypt/Argon2). 

● rol (ENUM('CLIENTE', 'PROFESIONAL', 'ADMINISTRADOR'), NOT NULL): Rol asignado. 

● fecha\_registro (TIMESTAMP, NOT NULL): Fecha y hora de alta en la plataforma. 

● activo (BOOLEAN, DEFAULT TRUE): Estado lógico de la cuenta. 

**Cliente** 

● id\_cliente (INT, PK, FK \-\> Usuario.id\_usuario): Identificador del 

cliente. 

● telefono (VARCHAR(20), NOT NULL): Teléfono principal de contacto. ● direccion\_principal (VARCHAR(255), NULL): Dirección habitual de residencia. 

**Profesional** 

● id\_profesional (INT, PK, FK \-\> Usuario.id\_usuario): Identificador del profesional. 

● tarifa\_hora\_base (DECIMAL(8,2), NOT NULL): Tarifa por hora 

predeterminada en euros. 

● radio\_cobertura\_km (INT, NOT NULL): Radio de actuación en 

kilómetros. 

● codigo\_postal\_base (VARCHAR(10), NOT NULL): Código postal de origen. 

● puntuacion\_media (DECIMAL(3,2), DEFAULT 0.00): Promedio 

acumulado de valoraciones. 

● estado\_cuenta (ENUM('ACTIVO', 'CONGELADO\_REVISION', 

'BLOQUEADO'), DEFAULT 'ACTIVO'): Estado disciplinario (**RN-04**). 

● cancelaciones\_semana (INT, DEFAULT 0): Contador de 

cancelaciones en los últimos 7 días. 

![]()30![]()  
**Roberto Fernández Mañero** 

**![]()**

**Vivienda** 

● id\_vivienda (INT, PK, Auto\_Increment): Identificador único del 

inmueble. 

● id\_cliente (INT, FK \-\> Cliente.id\_cliente, NOT NULL): Propietario del inmueble. 

● alias (VARCHAR(50), NOT NULL): Nombre identificativo (ej. "Casa Principal", "Piso Centro"). 

● direccion (VARCHAR(255), NOT NULL): Dirección completa del 

inmueble. 

● codigo\_postal (VARCHAR(10), NOT NULL): Código postal. 

● poblacion (VARCHAR(100), NOT NULL): Municipio o ciudad. 

● notas\_acceso (TEXT, NULL): Indicaciones específicas de acceso o entrada. 

**CategoriaServicio** 

● id\_categoria (INT, PK, Auto\_Increment): Identificador único de la 

categoría. 

● nombre\_categoria (VARCHAR(100), UNIQUE, NOT NULL): Nombre del oficio (ej. "Fontanería"). 

● descripcion (TEXT, NULL): Descripción de la especialidad. 

● porcentaje\_comision (DECIMAL(5,2), NOT NULL): Porcentaje de 

comisión para la plataforma (**RN-03**). 

● requiere\_licencia (BOOLEAN, DEFAULT TRUE): Indica si requiere validación previa (**RN-01**). 

**AcreditacionProfesional** 

● id\_acreditacion (INT, PK, Auto\_Increment): Identificador de la 

acreditación. 

● id\_profesional (INT, FK \-\> Profesional.id\_profesional, NOT NULL): Técnico solicitante. 

● id\_categoria (INT, FK \-\> CategoriaServicio.id\_categoria, NOT NULL): Categoría técnica. 

● numero\_licencia (VARCHAR(50), NOT NULL): Número de colegiado o certificado oficial. 

● documento\_url (VARCHAR(255), NOT NULL): Ruta al archivo adjunto cargado. 

● estado\_validacion (ENUM('PENDIENTE', 'VALIDADO', 

'RECHAZADO'), DEFAULT 'PENDIENTE'): Estado de aprobación 

(**RN-01**). 

● fecha\_solicitud (TIMESTAMP, DEFAULT CURRENT\_TIMESTAMP): Fecha de envío. 

**SolicitudAveria** 

● id\_solicitud (INT, PK, Auto\_Increment): Identificador único de la 

avería. 

● id\_cliente (INT, FK \-\> Cliente.id\_cliente, NOT NULL): Cliente emisor. ● id\_vivienda (INT, FK \-\> Vivienda.id\_vivienda, NOT NULL): Inmueble afectado. 

![]()31![]()  
**Roberto Fernández Mañero** 

**![]()**

● id\_categoria (INT, FK \-\> CategoriaServicio.id\_categoria, NOT NULL): Categoría asignada. 

● titulo (VARCHAR(150), NOT NULL): Título corto del problema. 

● descripcion (TEXT, NOT NULL): Explicación detallada de la 

incidencia. 

● urgencia (ENUM('NORMAL', 'URGENTE\_24H', 'EMERGENCIA'), 

NOT NULL): Nivel de prioridad. 

● estado\_solicitud (ENUM('SOLICITUD\_ABIERTA', 

'PRESUPUESTADA', 'CITA\_CONFIRMADA', 'EN\_CAMINO', 

'EN\_PROCESO', 'PENDIENTE\_REPUESTO', 'FINALIZADO', 

'PAGADO', 'CANCELADO\_CLIENTE', 'CANCELADO\_PRO', 

'EN\_DISPUTA'), DEFAULT 'SOLICITUD\_ABIERTA'): Estado 

operativo. 

● fecha\_creacion (TIMESTAMP, DEFAULT CURRENT\_TIMESTAMP): Fecha de alta. 

**Presupuesto** 

● id\_presupuesto (INT, PK, Auto\_Increment): Identificador único de la propuesta. 

● id\_solicitud (INT, FK \-\> SolicitudAveria.id\_solicitud, NOT NULL): 

Avería asociada. 

● id\_profesional (INT, FK \-\> Profesional.id\_profesional, NOT NULL): Técnico emisor. 

● horas\_estimadas (DECIMAL(5,2), NOT NULL): Estimación del tiempo de trabajo. 

● tarifa\_hora\_aplicada (DECIMAL(8,2), NOT NULL): Tarifa por hora 

aplicada en la propuesta. 

● coste\_materiales (DECIMAL(8,2), DEFAULT 0.00): Importe de 

repuestos necesarios. 

● importe\_total (DECIMAL(8,2), NOT NULL): Importe calculado 

(**RN-03**). 

● comision\_plataforma (DECIMAL(8,2), NOT NULL): Porcentaje 

cobrado por la plataforma (**RN-03**). 

● estado\_presupuesto (ENUM('EMITIDO', 'ACEPTADO', 

'RECHAZADO', 'CADUCADO'), DEFAULT 'EMITIDO'): Estado 

comercial. 

● fecha\_emision (TIMESTAMP, DEFAULT CURRENT\_TIMESTAMP): Fecha de envío. 

● fecha\_caducidad (TIMESTAMP, NOT NULL): Límite de validez (72 horas, **RN-05**). 

**Cita** 

● id\_cita (INT, PK, Auto\_Increment): Identificador de la reserva de 

agenda. 

● id\_presupuesto (INT, FK \-\> Presupuesto.id\_presupuesto, UNIQUE, NOT NULL): Presupuesto aceptado. 

● id\_profesional (INT, FK \-\> Profesional.id\_profesional, NOT NULL): Técnico reservado. 

![]()32![]()  
**Roberto Fernández Mañero** 

**![]()**

● id\_cliente (INT, FK \-\> Cliente.id\_cliente, NOT NULL): Cliente que 

reserva. 

● fecha\_intervencion (DATE, NOT NULL): Fecha programada. 

● hora\_inicio (TIME, NOT NULL): Hora de inicio de la franja. 

● hora\_fin (TIME, NOT NULL): Hora de finalización prevista. 

● estado\_cita (ENUM('PROGRAMADA', 'EN\_EJECUCION', 

'COMPLETADA', 'CANCELADA'), DEFAULT 'PROGRAMADA'): 

Estado del compromiso. 

**Valoracion** 

● id\_valoracion (INT, PK, Auto\_Increment): Identificador de la reseña. ● id\_solicitud (INT, FK \-\> SolicitudAveria.id\_solicitud, UNIQUE, NOT NULL): Servicio evaluado. 

● id\_cliente (INT, FK \-\> Cliente.id\_cliente, NOT NULL): Autor de la 

opinión. 

● id\_profesional (INT, FK \-\> Profesional.id\_profesional, NOT NULL): Técnico evaluado. 

● puntuacion (INT, CHECK (puntuacion BETWEEN 1 AND 5), NOT 

NULL): Puntuación en estrellas. 

● comentario (TEXT, NULL): Reseña escrita. 

● fecha\_valoracion (TIMESTAMP, DEFAULT CURRENT\_TIMESTAMP): Fecha de publicación. 

**Pago** 

● id\_pago (INT, PK, Auto\_Increment): Identificador de la transacción. ● id\_presupuesto (INT, FK \-\> Presupuesto.id\_presupuesto, UNIQUE, NOT NULL): Presupuesto pagado. 

● importe\_bruto (DECIMAL(8,2), NOT NULL): Importe total cobrado al cliente. 

● comision\_retenida (DECIMAL(8,2), NOT NULL): Cuota retenida para la plataforma. 

● importe\_neto\_profesional (DECIMAL(8,2), NOT NULL): Cantidad a transferir al profesional. 

● estado\_pago (ENUM('RETENIDO', 'LIBERADO', 'REEMBOLSADO', 'EN\_DISPUTA'), DEFAULT 'RETENIDO'): Estado de los fondos. 

● fecha\_pago (TIMESTAMP, DEFAULT CURRENT\_TIMESTAMP): 

Registro de cobro. 

**AuditoriaIA** 

● id\_auditoria (INT, PK, Auto\_Increment): Identificador del registro. 

● id\_usuario (INT, FK \-\> Usuario.id\_usuario, NOT NULL): Usuario que activa la IA. 

● tipo\_operacion (ENUM('TRIAJE', 'MATCHING', 

'REDACCION\_PRESUPUESTO', 'SERVIBOT'), NOT NULL): Módulo 

involucrado. 

● prompt\_anonimizado (TEXT, NOT NULL): Texto enviado a la API sin datos personales (**RNF-02**). 

● respuesta\_ia (TEXT, NOT NULL): Respuesta devuelta por el modelo. ![]()33![]()  
**Roberto Fernández Mañero** 

**![]()**

● aceptado\_por\_usuario (BOOLEAN, DEFAULT TRUE): Métrica de 

utilidad. 

● fecha\_registro (TIMESTAMP, DEFAULT CURRENT\_TIMESTAMP): Fecha y hora de la interacción. 

**1.9.3. Relaciones** 

● **Usuario — Cliente / Profesional:** Un Usuario se extiende 

opcionalmente como Cliente o Profesional mediante una relación de 

herencia/especialización por clave primaria compartida (1: 1). 

● **Cliente — Vivienda**: Un Cliente posee una o varias Viviendas 

registradas (1: ��). 

● **Cliente — SolicitudAveria**: Un Cliente publica una o varias 

SolicitudesAveria (1: ��). 

● **Vivienda — SolicitudAveria**: Una Vivienda es el escenario de cero, una o varias SolicitudesAveria (1: ��). 

● **CategoriaServicio — SolicitudAveria**: Una CategoriaServicio 

clasifica múltiples SolicitudesAveria (1: ��). 

● **Profesional — AcreditacionProfesional — CategoriaServicio**: Un Profesional dispone de varias AcreditacionesProfesionales para 

certificar sus especialidades en distintas CategoriasServicio (��: �� 

resuelta mediante entidad intermedia). 

● **SolicitudAveria — Presupuesto**: Una SolicitudAveria puede recibir múltiples Presupuestos de diferentes técnicos (1: ��). 

● **Profesional — Presupuesto**: Un Profesional emite múltiples 

Presupuestos (1: ��). 

● **Presupuesto — Cita**: Un Presupuesto aceptado genera exactamente una Cita de trabajo (1: 1). 

● **SolicitudAveria — Valoracion**: Una SolicitudAveria completada 

genera como máximo una Valoracion (1: 1). 

● **Presupuesto — Pago**: Un Presupuesto aceptado genera un único registro de Pago (1: 1). 

● **Usuario — AuditoriaIA**: Un Usuario puede generar múltiples 

registros de AuditoriaIA (1: ��). 

**1.9.4. Cardinalidades** 

**Entidad Origen Entidad Destino** 

**![]()**  
**Cardinalidad Mín/Máx** 

**(Origen \-\> Destino)** 

34  
**Cardinalidad Mín/Máx** 

**(Destino \-\> Origen)**   
**Descripción de Negocio ![]()**

**Usuario Usuario** 

**Cliente** 

**Cliente Vivienda**   
**Roberto Fernández Mañero** 

**![]()**

| Cliente  | (0, 1\)  | (1, 1\)  | Un usuario puede ser o no un cliente; un cliente es  exactamente un usuario. |
| ----- | :---- | :---- | :---- |
| **Profesional**  | (0, 1\)  | (1, 1\)  | Un usuario puede ser o no un profesional; un  profesional es exactamente un usuario. |
| **Vivienda**  | (1, ��)  | (1, 1\)  | Un cliente posee al menos 1 vivienda; una vivienda  pertenece a exactamente 1 cliente. |
| **SolicitudAveria**  | (0, ��)  | (1, 1\)  | Un cliente emite 0 o n  averías; una avería  pertenece a exactamente 1 cliente. |
| **SolicitudAveria**  | (0, ��)  | (1, 1\)  | Una vivienda registra 0 o n averías; una avería ocurre en exactamente 1 vivienda. |
| **SolicitudAveria**  | (0, ��)  | (1, 1\)  | Una categoría agrupa 0 o n averías; una avería  pertenece a 1 categoría. |

**CategoriaServicio** 

**![]()**35![]()  
**Roberto Fernández Mañero** 

**![]()**

**Profesional** 

**CategoriaServicio SolicitudAveria Profesional** 

**Presupuesto** 

**SolicitudAveria ![]()**

| Acreditacion  | (0, ��)  | (1, 1\)  | Un técnico solicita 0 o n  acreditaciones; cada  acreditación es de 1 técnico. |
| :---- | :---- | :---- | ----- |
| **Acreditacion**  | (0, ��)  | (1, 1\)  | Una categoría exige 0 o n acreditaciones; cada  acreditación se refiere a 1 categoría. |
| **Presupuesto**  | (0, ��)  | (1, 1\)  | Una avería recibe 0 o n  presupuestos; cada  presupuesto pertenece a 1 avería. |
| **Presupuesto**  | (0, ��)  | (1, 1\)  | Un técnico emite 0 o n  presupuestos; un  presupuesto es de 1 solo técnico. |
| **Cita**  | (0, 1\)  | (1, 1\)  | Un presupuesto aceptado genera 1 cita; una cita se deriva de 1 presupuesto. |
| **Valoracion**  | (0, 1\)  | (1, 1\)  | Una avería completada  recibe máximo 1 valoración; 1 valoración evalúa 1 avería. |

36![]()  
**Roberto Fernández Mañero** 

**![]()**

**Presupuesto Usuario** 

| Pago  | (0, 1\)  | (1, 1\)  | Un presupuesto aceptado registra 1 pago; un pago  corresponde a 1  presupuesto. |
| :---- | :---- | :---- | :---- |
| **AuditoriaIA**  | (0, ��)  | (1, 1\)  | Un usuario genera 0 o n  registros de IA; cada registro pertenece a 1 usuario. |

**1.9.5. Diagrama entidad-relación** 

**![]()**  
**1.9.6. Esquema relacional inicial** 

| \-- 1\. Tabla USUARIOS |
| :---- |

![]()37![]()  
**Roberto Fernández Mañero** 

**![]()**

CREATE TABLE usuarios (   
id\_usuario INT AUTO\_INCREMENT PRIMARY KEY,   
nombre VARCHAR(100) NOT NULL,   
apellidos VARCHAR(100) NOT NULL,   
email VARCHAR(150) NOT NULL UNIQUE,   
password\_hash VARCHAR(255) NOT NULL,   
rol ENUM('CLIENTE', 'PROFESIONAL', 'ADMINISTRADOR') NOT NULL,   
fecha\_registro TIMESTAMP DEFAULT CURRENT\_TIMESTAMP,   
activo BOOLEAN DEFAULT TRUE,   
INDEX idx\_usuarios\_email (email)   
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4; 

\-- 2\. Tabla CLIENTES   
CREATE TABLE clientes (   
id\_cliente INT PRIMARY KEY,   
telefono VARCHAR(20) NOT NULL,   
direccion\_principal VARCHAR(255),   
CONSTRAINT fk\_clientes\_usuario FOREIGN KEY (id\_cliente)   
REFERENCES usuarios(id\_usuario) ON DELETE CASCADE   
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4; 

\-- 3\. Tabla PROFESIONALES   
CREATE TABLE profesionales (   
id\_profesional INT PRIMARY KEY,   
tarifa\_hora\_base DECIMAL(8,2) NOT NULL,   
radio\_cobertura\_km INT NOT NULL DEFAULT 15,   
codigo\_postal\_base VARCHAR(10) NOT NULL,   
puntuacion\_media DECIMAL(3,2) DEFAULT 0.00,   
estado\_cuenta ENUM('ACTIVO', 'CONGELADO\_REVISION', 'BLOQUEADO') DEFAULT 'ACTIVO', cancelaciones\_semana INT DEFAULT 0, 

CONSTRAINT fk\_profesionales\_usuario FOREIGN KEY (id\_profesional)   
REFERENCES usuarios(id\_usuario) ON DELETE CASCADE   
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4; 

\-- 4\. Tabla VIVIENDAS   
CREATE TABLE viviendas (   
id\_vivienda INT AUTO\_INCREMENT PRIMARY KEY,   
id\_cliente INT NOT NULL,   
alias VARCHAR(50) NOT NULL,   
direccion VARCHAR(255) NOT NULL,   
codigo\_postal VARCHAR(10) NOT NULL,   
poblacion VARCHAR(100) NOT NULL,   
notas\_acceso TEXT,   
CONSTRAINT fk\_viviendas\_cliente FOREIGN KEY (id\_cliente)   
REFERENCES clientes(id\_cliente) ON DELETE CASCADE,   
INDEX idx\_viviendas\_cliente (id\_cliente)   
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4; 

\-- 5\. Tabla CATEGORIAS\_SERVICIO   
CREATE TABLE categorias\_servicio (   
id\_categoria INT AUTO\_INCREMENT PRIMARY KEY,   
nombre\_categoria VARCHAR(100) NOT NULL UNIQUE,   
descripcion TEXT,   
porcentaje\_comision DECIMAL(5,2) NOT NULL DEFAULT 10.00, 

![]()38![]()  
**Roberto Fernández Mañero** 

**![]()**

requiere\_licencia BOOLEAN DEFAULT TRUE   
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4; 

\-- 6\. Tabla ACREDITACIONES\_PROFESIONAL   
CREATE TABLE acreditaciones\_profesional (   
id\_acreditacion INT AUTO\_INCREMENT PRIMARY KEY,   
id\_profesional INT NOT NULL,   
id\_categoria INT NOT NULL,   
numero\_licencia VARCHAR(50) NOT NULL,   
documento\_url VARCHAR(255) NOT NULL,   
estado\_validacion ENUM('PENDIENTE', 'VALIDADO', 'RECHAZADO') DEFAULT 'PENDIENTE', fecha\_solicitud TIMESTAMP DEFAULT CURRENT\_TIMESTAMP, 

CONSTRAINT fk\_acred\_profesional FOREIGN KEY (id\_profesional)   
REFERENCES profesionales(id\_profesional) ON DELETE CASCADE,   
CONSTRAINT fk\_acred\_categoria FOREIGN KEY (id\_categoria)   
REFERENCES categorias\_servicio(id\_categoria) ON DELETE CASCADE,   
CONSTRAINT uk\_profesional\_categoria UNIQUE (id\_profesional, id\_categoria) ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4; 

\-- 7\. Tabla SOLICITUDES\_AVERIA   
CREATE TABLE solicitudes\_averia (   
id\_solicitud INT AUTO\_INCREMENT PRIMARY KEY,   
id\_cliente INT NOT NULL,   
id\_vivienda INT NOT NULL,   
id\_categoria INT NOT NULL,   
titulo VARCHAR(150) NOT NULL,   
descripcion TEXT NOT NULL,   
urgencia ENUM('NORMAL', 'URGENTE\_24H', 'EMERGENCIA') NOT NULL DEFAULT 'NORMAL', estado\_solicitud ENUM( 

'SOLICITUD\_ABIERTA', 'PRESUPUESTADA', 'CITA\_CONFIRMADA',   
'EN\_CAMINO', 'EN\_PROCESO', 'PENDIENTE\_REPUESTO',   
'FINALIZADO', 'PAGADO', 'CANCELADO\_CLIENTE',   
'CANCELADO\_PRO', 'EN\_DISPUTA'   
) DEFAULT 'SOLICITUD\_ABIERTA',   
fecha\_creacion TIMESTAMP DEFAULT CURRENT\_TIMESTAMP,   
CONSTRAINT fk\_solicitudes\_cliente FOREIGN KEY (id\_cliente)   
REFERENCES clientes(id\_cliente) ON DELETE RESTRICT,   
CONSTRAINT fk\_solicitudes\_vivienda FOREIGN KEY (id\_vivienda)   
REFERENCES viviendas(id\_vivienda) ON DELETE RESTRICT,   
CONSTRAINT fk\_solicitudes\_categoria FOREIGN KEY (id\_categoria)   
REFERENCES categorias\_servicio(id\_categoria) ON DELETE RESTRICT,   
INDEX idx\_solicitudes\_estado (estado\_solicitud),   
INDEX idx\_solicitudes\_categoria (id\_categoria)   
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4; 

\-- 8\. Tabla PRESUPUESTOS   
CREATE TABLE presupuestos (   
id\_presupuesto INT AUTO\_INCREMENT PRIMARY KEY,   
id\_solicitud INT NOT NULL,   
id\_profesional INT NOT NULL,   
horas\_estimadas DECIMAL(5,2) NOT NULL,   
tarifa\_hora\_aplicada DECIMAL(8,2) NOT NULL,   
coste\_materiales DECIMAL(8,2) DEFAULT 0.00,   
importe\_total DECIMAL(8,2) NOT NULL, 

![]()39![]()  
**Roberto Fernández Mañero** 

**![]()**

comision\_plataforma DECIMAL(8,2) NOT NULL,   
estado\_presupuesto ENUM('EMITIDO', 'ACEPTADO', 'RECHAZADO', 'CADUCADO') DEFAULT 'EMITIDO', fecha\_emision TIMESTAMP DEFAULT CURRENT\_TIMESTAMP, 

fecha\_caducidad TIMESTAMP NOT NULL,   
CONSTRAINT fk\_presupuestos\_solicitud FOREIGN KEY (id\_solicitud)   
REFERENCES solicitudes\_averia(id\_solicitud) ON DELETE CASCADE,   
CONSTRAINT fk\_presupuestos\_profesional FOREIGN KEY (id\_profesional)   
REFERENCES profesionales(id\_profesional) ON DELETE RESTRICT,   
INDEX idx\_presupuestos\_solicitud (id\_solicitud)   
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4; 

\-- 9\. Tabla CITAS   
CREATE TABLE citas (   
id\_cita INT AUTO\_INCREMENT PRIMARY KEY,   
id\_presupuesto INT NOT NULL UNIQUE,   
id\_profesional INT NOT NULL,   
id\_cliente INT NOT NULL,   
fecha\_intervencion DATE NOT NULL,   
hora\_inicio TIME NOT NULL,   
hora\_fin TIME NOT NULL,   
estado\_cita ENUM('PROGRAMADA', 'EN\_EJECUCION', 'COMPLETADA', 'CANCELADA') DEFAULT 'PROGRAMADA', 

CONSTRAINT fk\_citas\_presupuesto FOREIGN KEY (id\_presupuesto)   
REFERENCES presupuestos(id\_presupuesto) ON DELETE CASCADE,   
CONSTRAINT fk\_citas\_profesional FOREIGN KEY (id\_profesional)   
REFERENCES profesionales(id\_profesional) ON DELETE RESTRICT,   
CONSTRAINT fk\_citas\_cliente FOREIGN KEY (id\_cliente)   
REFERENCES clientes(id\_cliente) ON DELETE RESTRICT,   
INDEX idx\_citas\_agenda (id\_profesional, fecha\_intervencion, hora\_inicio, hora\_fin) ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4; 

\-- 10\. Tabla VALORACIONES   
CREATE TABLE valoraciones (   
id\_valoracion INT AUTO\_INCREMENT PRIMARY KEY,   
id\_solicitud INT NOT NULL UNIQUE,   
id\_cliente INT NOT NULL,   
id\_profesional INT NOT NULL,   
puntuacion INT NOT NULL CHECK (puntuacion BETWEEN 1 AND 5),   
comentario TEXT,   
fecha\_valoracion TIMESTAMP DEFAULT CURRENT\_TIMESTAMP,   
CONSTRAINT fk\_valoraciones\_solicitud FOREIGN KEY (id\_solicitud)   
REFERENCES solicitudes\_averia(id\_solicitud) ON DELETE CASCADE,   
CONSTRAINT fk\_valoraciones\_cliente FOREIGN KEY (id\_cliente)   
REFERENCES clientes(id\_cliente) ON DELETE RESTRICT,   
CONSTRAINT fk\_valoraciones\_profesional FOREIGN KEY (id\_profesional)   
REFERENCES profesionales(id\_profesional) ON DELETE RESTRICT   
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4; 

\-- 11\. Tabla PAGOS   
CREATE TABLE pagos (   
id\_pago INT AUTO\_INCREMENT PRIMARY KEY,   
id\_presupuesto INT NOT NULL UNIQUE,   
importe\_bruto DECIMAL(8,2) NOT NULL,   
comision\_retenida DECIMAL(8,2) NOT NULL, 

![]()40![]()  
**Roberto Fernández Mañero** 

**![]()**

| importe\_neto\_profesional DECIMAL(8,2) NOT NULL,  estado\_pago ENUM('RETENIDO', 'LIBERADO', 'REEMBOLSADO', 'EN\_DISPUTA') DEFAULT 'RETENIDO',  fecha\_pago TIMESTAMP DEFAULT CURRENT\_TIMESTAMP,  CONSTRAINT fk\_pagos\_presupuesto FOREIGN KEY (id\_presupuesto)  REFERENCES presupuestos(id\_presupuesto) ON DELETE RESTRICT  ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;  \-- 12\. Tabla AUDITORIA\_IA  CREATE TABLE auditoria\_ia (  id\_auditoria INT AUTO\_INCREMENT PRIMARY KEY,  id\_usuario INT NOT NULL,  tipo\_operacion ENUM('TRIAJE', 'MATCHING', 'REDACCION\_PRESUPUESTO', 'SERVIBOT') NOT NULL, prompt\_anonimizado TEXT NOT NULL,  respuesta\_ia TEXT NOT NULL,  aceptado\_por\_usuario BOOLEAN DEFAULT TRUE,  fecha\_registro TIMESTAMP DEFAULT CURRENT\_TIMESTAMP,  CONSTRAINT fk\_auditoria\_usuario FOREIGN KEY (id\_usuario)  REFERENCES usuarios(id\_usuario) ON DELETE CASCADE  ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4; |
| :---- |

**1.9.7. Arquitectura de la aplicación** 

**Componentes y Responsabilidad** 

**Capa de Interfaz de Usuario / Presentación (views):** 

● **Componentes:** Formularios, vistas tabulares, comparadores 

en formato tarjeta y paneles de calendario desarrollados en 

**Java Swing** con la librería **FlatLaf**. 

● **Responsabilidad:** Capturar los eventos del usuario, presentar 

la información procesada y realizar validaciones primarias de 

formato en la interfaz gráfica (campos requeridos, tipos de 

datos) sin incluir lógica de negocio. 

**Capa de Controladores (controllers):** 

● **Componentes:** Clientes de control como SolicitudController, 

PresupuestoController, AgendaController o AdminController. 

● **Responsabilidad:** Actuar como intermediario entre la vista y 

la lógica de negocio. Reciben los eventos de la interfaz, 

extraen los datos del formulario, invocan a los servicios 

correspondientes y capturan las excepciones para actualizar la 

vista o mostrar diálogos de error contextuales. 

**Capa de Lógica de Negocio (services):** 

● **Componentes:** Clases de servicio de dominio 

(PresupuestoService, AgendaService, PenalizacionService, 

AIServiceClient). 

![]()41![]()  
**Roberto Fernández Mañero** 

**![]()**

● **Responsabilidad:** Encapsular de forma estricta las Reglas de 

Negocio del sistema (**RN-01 a RN-04**), controlar el ciclo de 

vida de los estados de la obra, calcular comisiones e importes 

financieros, gestionar la seguridad RBAC y coordinar las 

peticiones HTTP REST con la API de IA. 

**Capa de Acceso a Datos (repository / dao):** 

● **Componentes:** Interfaces e implementaciones DAO que 

utilizan **JDBC** nativo (ej. SolicitudDAOJdbc, 

PresupuestoDAOJdbc). 

● **Responsabilidad:** Aislar las sentencias SQL relacionales. Se 

encargan de ejecutar consultas preparadas 

(PreparedStatement), gestionar transacciones ACID (commit / 

rollback), controlar la concurrencia con bloqueos (SELECT ... 

FOR UPDATE) y transformar los ResultSet en objetos del 

modelo. 

**Modelo de Dominio (models):** 

● **Componentes:** Entidades POJO (Usuario, Cliente, 

Profesional, Vivienda, SolicitudAveria, Presupuesto, Cita, 

Valoracion, Pago, AuditoriaIA). 

● **Responsabilidad:** Representar los objetos del negocio y sus 

relaciones. Fluyen transversalmente por todas las capas de la 

aplicación transportando el estado de la información. 

**Base de Datos y Servicios Externos:** 

● **Base de Datos MySQL:** Motor relacional encargado de la 

persistencia física de la información, aplicando restricciones 

de integridad referencial (FOREIGN KEY) y claves únicas. 

● **API REST de Inteligencia Artificial:** Servicio externo en la 

nube que procesa peticiones de triaje, *matching*, generación 

de borradores de presupuestos y consultas de *ServiBot*. 

**Comunicación entre Componentes** 

**Flujo Descendente (Petición):** 

La interacción se inicia en la **Vista** ante un evento del usuario. 

La **Vista** delega la acción al **Controlador**, el cual invoca un 

método de la capa de **Servicios**. El **Servicio** aplica las 

validaciones de las reglas de negocio (**RN-01 a RN-04**) y, si 

son satisfactorias, delega la persistencia al **DAO**, el cual 

ejecuta la instrucción SQL en **MySQL**. 

**Flujo Ascendente (Respuesta y Excepciones):** 

**![]()**42![]()  
**Roberto Fernández Mañero** 

**![]()**

El **DAO** mapea los registros relacionales a entidades 

**Model** y los devuelve a la capa de **Servicios**. Si ocurre 

una violación de regla de negocio o un error técnico, el 

**Servicio** lanza una excepción personalizada (ej. 

UnaccreditedProfessionalException o 

AgendaConflictException). El **Controlador** captura 

dicha excepción y notifica a la **Vista** para renderizar un 

aviso visual al usuario. 

**Integración Externa (IA):** 

La capa de **Servicios** utiliza AIServiceClient para 

enviar peticiones HTTP REST anonimizadas (**RNF-02**). 

En caso de *timeout* (5 segundos) o indisponibilidad, la 

comunicación se corta y el servicio activa el 

mecanismo de degradación elegante (*fallback* manual). 

**Justificación de la Elección Arquitectónica** 

**Desacoplamiento y Mantenibilidad (RNF-08):** 

La separación en capas estrictas permite modificar la tecnología de la interfaz (ej. cambiar Java Swing por otra librería) o el motor de 

persistencia (ej. reemplazar MySQL o JDBC) sin alterar la lógica de 

negocio central. 

**Facilidad de Pruebas Automatizadas (RNF-09):** 

Al estar la lógica de negocio aislada en la capa services, es posible 

ejecutar suites de pruebas unitarias con **JUnit 5** aislando las 

dependencias mediante patrones de simulación (*mocking*), 

verificando matemáticamente las reglas **RN-01 a RN-04** sin requerir la ejecución de la UI ni una base de datos real. 

**Control de Concurrencia e Integridad Transaccional (RNF-05 y** 

**RNF-07):** 

La ubicación centralizada de transacciones en la capa de servicio y 

acceso a datos permite manejar explícitamente bloqueos a nivel de 

fila en MySQL para evitar reservas dobles en la agenda (**RN-02**). 

![]()43![]()  
**Roberto Fernández Mañero** 

**![]()**

**1.9.8. Diseño inicial de clases** 

**![]()**  
**Descripción de las clases principales por capa** 

**1\. Capa de Modelo de Dominio (models)** 

**Usuario** 

● **Atributos:** idUsuario (int), nombre (String), apellidos 

(String), email (String), passwordHash (String), rol 

(RolUsuario), activo (boolean). 

● **Responsabilidad:** Representar la entidad base de 

autenticación y datos personales comunes. 

● **Métodos principales:** Getters/Setters, 

validarPassword(String plainText) (boolean). 

● **Relaciones:** Clase padre de Cliente y Profesional. 

**Cliente** 

● **Atributos:** telefono (String), direccionPrincipal (String), 

viviendas (List\<Vivienda\>). 

● **Responsabilidad:** Gestionar los datos específicos del 

solicitante de servicios y su inventario de propiedades. 

● **Métodos principales:** agregarVivienda(Vivienda v) 

(void), obtenerViviendaPorId(int id) (Vivienda). 

![]()44![]()  
**Roberto Fernández Mañero** 

**![]()**

● **Relaciones:** Hereda de Usuario. Posee de 1 a N 

instancias de Vivienda. 

**Profesional** 

● **Atributos:** tarifaHoraBase (double), radioCoberturaKm 

(int), codigoPostalBase (String), puntuacionMedia 

(double), estadoCuenta (EstadoCuenta), 

cancelacionesSemana (int). 

● **Responsabilidad:** Almacenar los parámetros 

operativos y el estado disciplinario del técnico. 

● **Métodos principales:** estaActivo() (boolean), 

actualizarPuntuacionMedia(double nuevaPuntuacion) 

(void). 

● **Relaciones:** Hereda de Usuario. Mantiene relaciones 

con sus presupuestos emitidos y acreditaciones 

cargadas. 

**SolicitudAveria** 

● **Atributos:** idSolicitud (int), idCliente (int), idVivienda 

(int), idCategoria (int), titulo (String), descripcion 

(String), urgencia (NivelUrgencia), estado 

(EstadoSolicitud), fechaCreacion (LocalDateTime). 

● **Responsabilidad:** Representar una incidencia de 

reparación en una propiedad concreta. 

● **Métodos principales:** 

transicionarEstado(EstadoSolicitud nuevoEstado) 

(void), esEditable() (boolean). 

● **Relaciones:** Pertenece a un Cliente, se ubica en una 

Vivienda y recibe de 0 a N Presupuestos. 

**Presupuesto** 

● **Atributos:** idPresupuesto (int), idSolicitud (int), 

idProfesional (int), horasEstimadas (double), 

tarifaHoraAplicada (double), costeMateriales (double), 

importeTotal (double), comisionPlataforma (double), 

estado (EstadoPresupuesto), fechaCaducidad 

(LocalDateTime). 

● **Responsabilidad:** Encapsular la oferta económica 

desglosada y calcular comisiones según la **RN-03**. 

● **Métodos principales:** 

calcularTotales(double porcentajeComision) (void): 

������������������������ \= (ℎ�������������������������� × ������������������������������������) \+ ��������������������������

������������������������������������ \= ������������������������ ×������������������������������������   
( 100 ~~)~~ 

estaCaducado() (boolean) 

![]()45![]()  
**Roberto Fernández Mañero** 

**![]()**

● **Relaciones:** Vincula una SolicitudAveria con un 

Profesional. Genera opcionalmente un Pago y una 

Cita. 

**2\. Capa de Lógica de Negocio / Servicios (services)** 

**PresupuestoService** 

● **Atributos:** presupuestoDAO (PresupuestoDAO), 

profesionalDAO (ProfesionalDAO), categoriaDAO 

(CategoriaDAO). 

● **Responsabilidad:** Validar y procesar la emisión de 

presupuestos aplicando la **RN-01** y la **RN-03**. 

● **Métodos principales:** 

○ emitirPresupuesto(Presupuesto p) 

(Presupuesto): Verifica si el técnico está 

acreditado mediante 

profesionalDAO.estaAcreditadoEnCategoria(). 

Si no lo está, lanza 

UnaccreditedProfessionalException (**RN-01**). Si 

está validado, calcula importes y comisiones 

(**RN-03**) y delega a 

presupuestoDAO.guardar(p). 

● **Relaciones:** Utiliza PresupuestoDAO, ProfesionalDAO 

y CategoriaDAO. 

**AgendaService** 

● **Atributos:** citaDAO (CitaDAO), presupuestoDAO 

(PresupuestoDAO). 

● **Responsabilidad:** Controlar la disponibilidad de los 

profesionales y evitar solapamientos de horario 

(**RN-02**). 

● **Métodos principales:** 

○ reservarCita(int idPresupuesto, LocalDate 

fecha, LocalTime inicio, LocalTime fin) (Cita): 

Ejecuta una comprobación previa mediante 

citaDAO.existeSolapamiento(). Si existe 

conflicto, aborta y lanza 

AgendaConflictException (**RN-02**). En caso 

contrario, confirma la cita transaccionalmente. 

● **Relaciones:** Utiliza CitaDAO y PresupuestoDAO. 

**PenalizacionService** 

● **Atributos:** profesionalDAO (ProfesionalDAO), 

valoracionDAO (ValoracionDAO). 

![]()46![]()  
**Roberto Fernández Mañero** 

**![]()**

● **Responsabilidad:** Evaluar las calificaciones y 

cancelaciones de los profesionales para aplicar 

sanciones automáticas (**RN-04**). 

● **Métodos principales:** 

○ evaluarPenalizacionAutomatica(int 

idProfesional) (void): Comprueba si el técnico 

acumula 3 valoraciones consecutivas \< 2\. 0 

estrellas o 2 cancelaciones en los últimos 7 

días. De cumplirse, invoca 

profesionalDAO.actualizarEstadoCuenta(idProf 

esional, 

EstadoCuenta.CONGELADO\_REVISION). 

● **Relaciones:** Utiliza ProfesionalDAO y ValoracionDAO. 

**AIServiceClient** 

● **Atributos:** httpClient (HttpClient), baseUrl (String), 

apiKey (String). 

● **Responsabilidad:** Comunicar la aplicación con las 

APIs REST de Inteligencia Artificial de forma 

anonimizada (**RNF-02**), manejando *timeouts* y 

fallbacks. 

● **Métodos principales:** 

○ triarAveria(String descripcionAnonimizada) 

(TriajeResultadoDTO). 

○ recomendarProfesionales(SolicitudAveria 

solicitud) (List\<Profesional\>). 

● **Relaciones:** Consumido por los servicios de la capa de 

negocio. 

**3\. Capa de Acceso a Datos (repository / dao)** 

**PresupuestoDAOJdbc (Implementación de** 

**PresupuestoDAO)** 

● **Atributos:** connectionPool (DataSource). 

● **Responsabilidad:** Ejecutar operaciones CRUD sobre 

la tabla presupuestos mediante consultas preparadas 

SQL (PreparedStatement). 

● **Métodos principales:** guardar(Presupuesto p) 

(boolean), obtenerPorId(int id) (Presupuesto), 

actualizarEstado(int id, EstadoPresupuesto estado) 

(boolean). 

**CitaDAOJdbc (Implementación de CitaDAO)** 

● **Atributos:** connectionPool (DataSource). 

● **Responsabilidad:** Gestionar la persistencia de citas y 

aplicar bloqueos a nivel de fila (SELECT ... FOR 

UPDATE) en MySQL para garantizar la consistencia en 

entornos concurrentes. 

![]()47![]()  
**Roberto Fernández Mañero** 

**![]()**

● **Métodos principales:** 

○ existeSolapamiento(int idProf, LocalDate fecha, 

LocalTime inicio, LocalTime fin) (boolean). 

○ guardarConTransaccion(Cita cita, Connection 

conn) (boolean). 

**4\. Capa de Controladores y Presentación (controllers /** 

**views)** 

**PresupuestoController** 

● **Atributos:** presupuestoService (PresupuestoService), 

vistaFormulario (VistaPresupuestoForm). 

● **Responsabilidad:** Capturar los eventos de envío de 

presupuesto desde la interfaz Swing, traducir las 

entradas a objetos Presupuesto y gestionar las 

excepciones para mostrar diálogos de error en la UI. 

● **Métodos principales:** 

procesarEnvioPresupuesto(PresupuestoDTO dto) 

(void). 

**AgendaController** 

● **Atributos:** agendaService (AgendaService), 

vistaAgenda (VistaAgendaPanel). 

● **Responsabilidad:** Gestionar la interacción del cliente 

al seleccionar franjas horarias en el calendario gráfico 

de Swing. 

● **Métodos principales:** procesarReserva(int 

idPresupuesto, LocalDate fecha, LocalTime inicio, 

LocalTime fin) (void). 

![]()48![]()  
**Roberto Fernández Mañero** 

**![]()**

**1.10. Diseño de la interfaz** 

Figma \- Diseño de la interfaz 

![]()49![]()  
**Roberto Fernández Mañero** 

**![]()1.11. Tecnologías propuestas** 

| Elemento  | Tecnología  prevista | Justificación |
| :---- | ----- | :---- |
| **Lenguaje de  programación** | **Java 17 LTS**  | Versión de soporte extendido (*Long Term Support*) que aporta estabilidad, rendimiento optimizado en la JVM, nuevas características del lenguaje (como *Records*, bloques de texto y tipado inferido var) y compatibilidad multiplataforma sin depender de librerías externas para la gestión de hilos y redes. |
| **Control de  versiones** | **Git \+ GitHub**  | Git permite una gestión trazable del código fuente mediante ramas de funcionalidades (*feature branching*) y *commits* semánticos.  GitHub sirve como repositorio remoto seguro, facilitando el control de versiones, el respaldo en la nube y la auditoría de cambios. |
| **Entorno de  desarrollo (IDE)** | **Visual  Studio Code** | Entorno ligero, modular y altamente  personalizable mediante el *Extension Pack for Java* (Red Hat, Debugger for Java, Test Runner for Java). Permite la integración directa con Git, ejecución de suites JUnit 5 y gestión de contenedores localmente. |
| **Base de datos  relacional** | **MySQL 8.0**  | Motor de base de datos relacional de alto rendimiento. Se utiliza el motor de  almacenamiento **InnoDB** por su soporte estricto de transacciones ACID, integridad referencial mediante claves foráneas y capacidad de bloqueo de filas (SELECT ... FOR UPDATE), indispensable para la |

![]()50![]()  
**Roberto Fernández Mañero** 

**![]()**

|  |  | prevención de solapamientos de agenda (RN-02). |
| :---- | ----- | :---- |
| **Framework /  Pruebas  unitarias** | **JUnit 5**  | *Framework* estándar para el diseño y  ejecución de pruebas unitarias y de  integración automatizadas. Se empleará en la capa de servicios (services/) para certificar la validez de las reglas de negocio (**RN-01 a RN-04**) con una cobertura mínima del 80% en la lógica de dominio. |
| **Interfaz gráfica  (GUI)** | **Java Swing  \+ FlatLaf** | **Java Swing** proporciona el marco nativo para aplicaciones de escritorio en la JVM. La librería **FlatLaf** aporta un *Look & Feel* moderno, limpio y con soporte para temas claro y oscuro (*Dark Mode*), mejorando sustancialmente la experiencia de usuario (UX) sin cambiar el modelo de eventos Swing. |
| **Conexión a base de datos** | **JDBC Nativo (**java.sql**)** | Acceso a la base de datos MySQL mediante consultas preparadas (PreparedStatement) para evitar vulnerabilidades de inyección SQL, controlar manualmente las transacciones y mantener la independencia de *frameworks* ORM pesados. |
| **Integración con IA (REST)** | **Java 17  HttpClient \+  Gson** | Uso de la API nativa java.net.http.HttpClient para la ejecución de peticiones HTTP/2 asíncronas y síncronas hacia las APIs externas de Inteligencia Artificial (triaje, *matching* y *ServiBot*), junto con la librería **Gson** para la serialización y deserialización del formato JSON de datos anonimizados. |

![]()51![]()  
**Roberto Fernández Mañero** 

**![]()**

| Despliegue local / Contenedores | Docker \+  Portainer | Permite empaquetar y ejecutar la instancia de la base de datos MySQL 8.0 y servicios auxiliares en contenedores aislados en el entorno de desarrollo local, garantizando la homogeneidad del entorno de datos. |
| :---- | :---- | :---- |

![]()52![]()  
**Roberto Fernández Mañero** 

**![]()**

**1.12. Registro del uso de inteligencia artificial** 

| ID  | Tarea  | Herramienta  | Objetivo  | Resultado  | Decisión  tomada |
| ----- | ----- | ----- | :---- | ----- | :---- |
| **IA-01**  | Elicitación  de  Requisitos  Funcionales | Gemini 3.6  Flash  Extended | Identificar y  definir los  requisitos  funcionales  iniciales del  sistema. | Obtención del  catálogo inicial de 24 requisitos  funcionales  (RF-01 a RF-24) agrupados por  módulos. | Adoptar la  estructura base y posteriormente  ampliarla para  cubrir casos de  uso reales. |
| **IA-02**  | Análisis  Crítico y  Máquina de  Estados | Gemini 3.6  Flash  Extended | Analizar casos  límite, flujos  alternativos e  imprevistos en el ciclo de vida de  los servicios. | Detección de  rigidez en la  secuencia lineal  de estados de  obra y falta de  gestión de  cancelaciones,  pagos y disputas. | Incorporar los  requisitos RF-25 al RF-32,  redefinir la  máquina de  estados completa y formalizar las  reglas RN-05 a  RN-11. |
| **IA-03**  | Requisitos  No  Funcionales y  Restriccione s | Gemini 3.6  Flash  Extended | Formular los  requisitos de  calidad y  delimitar las  restricciones del entorno técnico. | Definición de 15  requisitos no  funcionales  (RNF-01 a  RNF-15) y 5  restricciones  tecnológicas  (RT-01 a RT-05). | Separar  explícitamente  las  decisiones/restric ciones  tecnológicas  (Java 17, Swing, FlatLaf, MySQL) de las cualidades globales de  calidad. |

![]()53![]()  
**Roberto Fernández Mañero** 

**![]()**

| IA-04  | Casos de  Uso y  Especificaci  ón Detallada | Gemini 3.6  Flash High | Mapear los  actores,  identificar 25  casos de uso  (CU-01 a CU-25) y especificar los 6 más críticos. | Catálogo de  casos de uso y  especificación  detallada de  CU-05, CU-07,  CU-14, CU-16,  CU-21 y CU-23. | Estructurar las  especificaciones con  precondiciones,  flujo principal,  flujos  alternativos,  excepciones y  postcondiciones. |
| :---: | ----- | :---- | :---- | :---- | ----- |
| **IA-05**  | Modelo de  Datos  Relacional y DDL SQL | Gemini 3.6  Flash High | Definir entidades, atributos,  relaciones,  cardinalidades,  diagrama ER y el esquema DDL en MySQL. | Modelo relacional de 12 tablas  interconectadas  con claves  primarias,  foráneas,  restricciones de  unicidad e  índices. | Utilizar el motor  InnoDB para  asegurar  transacciones  ACID y bloqueos SELECT ... FOR UPDATE en  reservas  concurrentes. |
| **IA-06**  | Arquitectura y Diseño de  Clases UML | Gemini 3.6  Flash High | Estructurar la  arquitectura por  capas (MVC \+  DAO) y diseñar  el diagrama UML de clases inicial. | Diagramas  Mermaid de  arquitectura en  capas e  interacción de  componentes,  más el diagrama UML de clases. | Implementar un  modelo de capas estricto donde  toda la lógica de negocio y  validaciones  residen en la  capa services. |
| **IA-07**  | Diseño  UI/UX y  Sistema de  Tokens de  Color | Gemini 3.6  Flash High | Definir las 14  pantallas  principales (V-01 a V-14), el mapa de navegación,  wireframes y  paleta de  colores. | Matriz completa  de pantallas,  mapa de  navegación por  roles, wireframes textuales y paleta de tokens Dark  Slate. | Establecer el  tema visual Dark Slate (\#0F172A, \#1E293B,  \#2563EB,  \#10B981) con  mapeo 1:1 entre Figma y  FlatLaf.properties . |

![]()54![]()  
**Roberto Fernández Mañero** 

**![]()**

| IA-08  | Justificación del Stack e  Implementa  ción Base | Gemini 3.6  Flash High | Justificar la pila  tecnológica  seleccionada y  generar la  estructura base  del proyecto en  Java 17\. | Justificación  técnica  comparativa,  árbol de paquetes com.localrepair y clases de  excepciones de  dominio. | Confirmar la  arquitectura sin  ORMs pesados  para control  absoluto de la  concurrencia y  montar la  jerarquía de  excepciones. |
| :---: | ----- | :---- | :---- | :---- | :---- |

![]()55![]()  
**Roberto Fernández Mañero** 

**![]()1.13. Evaluación crítica del uso de IA**   
**1.13.1. ¿En qué tareas te ha resultado útil la IA?** 

La Inteligencia Artificial ha demostrado ser especialmente eficiente en las siguientes tareas de soporte y aceleración: 

● **Generación de esquemas y diagramas visuales:** Agilización 

en la sintaxis de diagramas Mermaid para el modelo 

entidad-relación, el mapa de navegación entre vistas por roles 

y la arquitectura de componentes en capas (MVC \+ DAO). 

● **Estructuración del modelo relacional (DDL):** Redacción del 

script SQL para MySQL 8.0, asegurando la definición de 

claves primarias, foráneas, restricciones de unicidad e índices 

de rendimiento en consultas complejas. 

● **Definición de tokens de diseño e interfaz:** Traducción de 

requisitos de usabilidad en un sistema de color estructurado 

en tokens (*Dark Slate*: \#0F172A, \#1E293B, \#2563EB), 

facilitando su equivalencia directa entre Figma y el archivo 

FlatLaf.properties de Java Swing. 

● **Construcción de escenarios límite y pruebas:** Identificación 

de posibles condiciones de carrera en reservas concurrentes 

de agenda y propuesta de jerarquías de excepciones 

personalizadas para Java 17 (AgendaConflictException, 

UnaccreditedProfessionalException). 

**1.13.2. ¿Qué propuestas de la IA has rechazado?** 

Se han rechazado de forma explícita varias recomendaciones 

generadas por la IA que no se alineaban con los principios de 

eficiencia, simplificación y control del proyecto: 

**Uso de *frameworks* pesados (Spring Boot y** 

**JPA/Hibernate):** La IA sugirió inicialmente incorporar el 

ecosistema Spring y el ORM Hibernate. Se rechazó para evitar 

capas de abstracción innecesarias (*over-engineering*) y 

mantener un control directo sobre las consultas SQL y los 

bloqueos de transacciones (SELECT ... FOR UPDATE) 

mediante JDBC nativo. 

**Migración a JavaFX o Electron:** La IA planteó entornos 

web/desktop basados en Node.js o JavaFX. Se rechazó en 

favor de Java Swing \+ FlatLaf, garantizando un consumo 

mínimo de memoria RAM y cero complejidad en la 

empaquetación de ejecutables nativos. 

**Toma de decisiones autónoma por la IA sin revisión** 

**humana:** Se descartó que la IA determinase unilateralmente si 

![]()56![]()  
**Roberto Fernández Mañero** 

**![]()**

una avería es o no una emergencia real o aplique sanciones 

de forma irrevocable sin pasar por el principio 

*Human-in-the-Loop* (supervisión del cliente o administrador). 

**1.13.3. ¿Has detectado algún error o propuesta inadecuada?** 

Durante las iteraciones de diseño se identificaron varias deficiencias 

importantes en las propuestas iniciales de la IA: 

● **Secuencia rígida e incompleta de la máquina de estados:** 

La IA propuso un flujo lineal de obra que solo contemplaba el 

"camino feliz" (ACEPTADO → EN\_CAMINO → EN\_PROCESO 

→ FINALIZADO → COBRADO). Ignoraba estados del mundo 

real como pausado por falta de repuestos 

(PENDIENTE\_REPUESTO), cancelaciones de cualquiera de 

las partes o disputas comerciales. 

● **Omisión de funcionalidades esenciales de un** 

***marketplace*****:** En la primera versión de requisitos, la IA omitió 

subsistemas clave como la retención temporal de pagos 

(*escrow*), notificaciones multicanal, mensajería directa previo 

presupuesto, facturación y gestión de categorías por el 

administrador. 

● **Confusión entre Requisitos No Funcionales y** 

**Restricciones:** Inicialmente mezcló decisiones tecnológicas 

específicas (como "usar FlatLaf" o "compilar en Java 17") con 

atributos de calidad de software (rendimiento, seguridad o 

resiliencia). 

● **Almacenamiento indiscriminado de datos de auditoría** 

**(RF-24):** Inicialmente propuso guardar el texto íntegro de 

prompts y respuestas sin contemplar la anonimización previa 

de la Información de Identificación Personal (PII) exigida por el 

RGPD. 

**1.13.4. ¿Qué decisiones has tomado tú directamente?** 

Como responsable de la arquitectura del proyecto, he asumido la 

toma de decisiones directa en los siguientes bloques estructurales: 

● **Selección definitiva del *stack* tecnológico**: Elección de Java 

17 LTS, Java Swing con FlatLaf, MySQL 8.0 sobre InnoDB, 

JDBC nativo con PreparedStatement y JUnit 5\. 

● **Formulación de las Reglas de Negocio Estrictas (RN-01 a** 

**RN-04)**: Acreditación obligatoria por categoría, prevención de 

solapamientos en agenda, fórmulas matemáticas explícitas de 

importes/comisiones y congelación automática preventiva por 

bajas calificaciones o cancelaciones. 

![]()57![]()  
**Roberto Fernández Mañero** 

**![]()**

● **Estrategia de Concurrencia e Integridad**: Elección de 

transacciones ACID con bloqueos explícitos a nivel de fila 

(FOR UPDATE) en el CitaDaoJDBC para invalidar reservas 

dobles simultáneas. 

● **Política de Privacidad y RGPD para IA**: Exigencia de 

anonimización/pseudonimización previa de la Información de 

Identificación Personal (PII) antes de invocar endpoints REST 

externos, fijando un *timeout* máximo de 5 segundos con 

*fallback* manual. 

**1.13.5. ¿Ha cambiado el diseño inicial de tu proyecto como consecuencia de utilizar IA?** 

**Sí, el diseño ha evolucionado de forma sustancial.** La interacción 

con la IA permitió pasar de la idea de un prototipo básico de 

reparaciones a una plataforma integral de gestión de servicios de 

campo (*Field Service Management*). 

Los cambios más importantes derivados de este proceso han sido: 

1\. **Ampliación del catálogo de requisitos:** Se pasó de 

24 requisitos funcionales iniciales a 32, incorporando la 

gestión de notificaciones (RF-25), 

reprogramaciones/cancelaciones (RF-26), pagos y 

retenciones (RF-27), mensajería (RF-28), gestión 

documental (RF-29), seguridad de cuentas (RF-30), 

administración de usuarios (RF-31) y gestión de 

categorías (RF-32). 

2\. **Rediseño completo de la Máquina de Estados:** 

Incorporación de transiciones de excepción y pausa 

(PENDIENTE\_REPUESTO, EN\_DISPUTA, 

CANCELADO\_CLIENTE, CANCELADO\_PRO) para 

dotar de resiliencia al software ante imprevistos en la 

ejecución del servicio. 

3\. **Adición del Módulo de Auditoría de IA:** Creación de 

la tabla dedicada auditoria\_ia en la base de datos 

MySQL para registrar los prompts anonimizados, 

respuestas de la API REST, tasas de aceptación por el 

usuario y tiempos de latencia, asegurando la 

trazabilidad total del sistema. 

![]()58![]()

[image1]: <data:image/png;base64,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>

[image2]: <data:image/png;base64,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+XGv/9qwwAx/nxuq/Gfmv9Pw7zf69wYAuMdyYZq2EgCACQoTAECDwgQA0KAwAQA0KEwAAA0KEwBAg8IEANCgMAEANChMAAANChMAQIPCBADQoDABADQoTAAADQoTAECDwgQA0KAwAQA0KEwAAA0KEwBAg8IEANCgMAEANChMAAANChMAQIPCBADQoDABADQoTAAADQoTAECDwgQA0KAwAQA0KEwAAA0KEwBAg8IEANCgMAEANChMAAANChMAQIPCBADQoDABADQoTAAADQoTAECDwgQA0KAwAQA0KEwAAA0KEwBAg8IEANCgMAEANChMAAANChMAQIPCBADQoDABADQoTAAADQoTAECDwgQA0KAwAQA0KEwAAA0KEwBAg8IEANCgMAEANChMAAANChMAQIPCBADQoDABADQoTAAADQoTAECDwgQA0KAwAQA0KEwAAA0KEwBAg8IEANCgMAEANChMAAANChMAQIPCBADQoDABADQoTAAADQoTAECDwgQA0KAwAQA0KEwAAA0KEwBAg8IEANCgMAEANChMAAANChMAQIPCBADQoDABADQoTAAADQoTAECDwgQA0KAwAQA0KEwAAA0KEwBAg8IEANCgMAEANChMAAANChMAQIPCBADQoDABADQoTAAADQoTAECDwgQA0KAwAQA0KEwAAA0KEwBAg8IEANCgMAEANChMAAANChMAQIPCBADQoDABADQoTAAADQoTAECDwgQA0KAwAQA0KEwAAA0KEwBAg8IEANCgMAEANChMAAANChMAQIPCBADQoDABADQoTAAADQoTAECDwgQA0KAwAQA0KEwAAA0KEwBAg8IEANCgMAEANChMAAANChMAQIPCBADQoDABADQoTAAADQoTAECDwgQA0KAwAQA0KEwAAA0KEwBAg8IEANCgMAEANChMAAANChMAQIPCBADQoDABADQoTAAADQoTAECDwgQA0KAwAQA0KEwAAA0KEwBAg8IEANCgMAEANChMAAANChMAQIPCBADQoDABADQoTAAADQoTAECDwgQA0KAwAQA0KEwAAA0KEwBAg8IEANCgMAEANChMAAANChMAQIPCBADQoDABADQoTAAADQoTAECDwgQA0KAwAQA0KEwAAA0KEwBAg8IEANCgMAEANChMAAANChMAQIPCBADQoDABADQoTAAADQoTAECDwgQA0KAwAQA0KEwAAA0KEwBAg8IEANCgMAEANChMAAANChMAQIPCBADQoDABADQoTAAADQoTAECDwgQA0KAwAQA0KEwAAA0KEwBAg8IEANCgMAEANChMAAANChMAQIPCBADQoDABADQoTAAADQoTAECDwgQA0KAwAQA05MJ0x+hKAAB+747/B9mvQ45jFGOAAAAAAElFTkSuQmCC>

[image3]: <data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAloAAAAFCAYAAACdHELhAAAARklEQVR4Xu3aMQ3AQAwEQfNHkMAyijTh4Lceg91NMdJB2OKi3sj2AQAwKqOe+HsUAACDurGEFgDABqEFALDkhpaPFgDAhjy4zAOBJtJ6+wAAAABJRU5ErkJggg==>

[image4]: <data:image/png;base64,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>

[image5]: <data:image/png;base64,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>

[image6]: <data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAloAAAAFCAYAAACdHELhAAAARklEQVR4Xu3aMQ3AQAwEQfNHkMAyijTh4Lceg91NMdJB2OKi3sj2AQAwKqOe+HsUAACDurGEFgDABqEFALDkhpaPFgDAhjy4zAOBJtJ6+wAAAABJRU5ErkJggg==>

[image7]: <data:image/png;base64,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>

[image8]: <data:image/png;base64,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>

[image9]: <data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAloAAAAFCAYAAACdHELhAAAARklEQVR4Xu3aMQ3AQAwEQfNHkMAyijTh4Lceg91NMdJB2OKi3sj2AQAwKqOe+HsUAACDurGEFgDABqEFALDkhpaPFgDAhjy4zAOBJtJ6+wAAAABJRU5ErkJggg==>

[image10]: <data:image/png;base64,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>

[image11]: <data:image/png;base64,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>

[image12]: <data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAloAAAAFCAYAAACdHELhAAAARklEQVR4Xu3aMQ3AQAwEQfNHkMAyijTh4Lceg91NMdJB2OKi3sj2AQAwKqOe+HsUAACDurGEFgDABqEFALDkhpaPFgDAhjy4zAOBJtJ6+wAAAABJRU5ErkJggg==>

[image13]: <data:image/png;base64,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>

[image14]: <data:image/png;base64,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>

[image15]: <data:image/png;base64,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>