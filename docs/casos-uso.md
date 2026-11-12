# Catálogo y Especificación de Casos de Uso - LocalRepair

**Proyecto:** LocalRepair  
**Autor:** Roberto Fernández Mañero  
**Versión:** v1.0 (05/10/2026)

---

## 1. Actores del Sistema

| Actor | Tipo | Descripción |
| :--- | :--- | :--- |
| **Cliente** | Humano (Externo) | Usuario particular o gestor de inmuebles que utiliza la plataforma para dar de alta sus propiedades, registrar incidencias o averías, comparar las propuestas económicas recibidas, agendar citas con los técnicos, abonar los servicios y mantener un registro del libro técnico de sus viviendas. |
| **Profesional** | Humano (Externo) | Especialista acreditado en uno o varios oficios. Define su zona de cobertura geográfica y tarifa por hora, consulta averías abiertas en el marketplace, emite presupuestos desglosados, organiza su agenda e itinerario diario y actualiza los estados del trabajo. |
| **Administrador** | Humano (Interno) | Personal interno encargado del control operativo de la plataforma. Se encarga de la verificación de licencias profesionales, la configuración de categorías y comisiones, la gestión administrativa de cuentas, la mediación de disputas y el análisis de métricas de negocio. |
| **Sistema de IA** | Sistema (Automático) | Servicio encargado de procesar peticiones asistidas para el triaje autónomo de averías, la recomendación inteligente de técnicos, la formalización de borradores de presupuestos y la atención de consultas técnicas mediante ServiBot. |

---

## 2. Catálogo General de Casos de Uso

| ID Caso de Uso | Actor Principal | Nombre del Caso de Uso | Descripción Resumida |
| :--- | :--- | :--- | :--- |
| **CU-01** | Cliente / Profesional | Registrar usuario | Permite crear una nueva cuenta en la plataforma seleccionando el rol correspondiente y aportando los datos personales o profesionales. |
| **CU-02** | Cliente / Pro / Admin | Iniciar sesión | Permite acceder al sistema mediante credenciales validadas, aplicando el control de acceso basado en roles (RBAC). |
| **CU-03** | Cliente / Profesional | Recuperar contraseña | Permite restablecer la clave de acceso mediante el envío y validación de un token temporal seguro. |
| **CU-04** | Cliente | Gestionar viviendas | Permite dar de alta, consultar y modificar las propiedades sobre las que se registran las solicitudes de avería. |
| **CU-05** | Cliente | Registrar solicitud de avería | Permite publicar una incidencia adjuntando descripción, fotos, ubicación y grado de urgencia. |
| **CU-06** | Cliente | Comparar y aceptar presupuesto | Permite examinar las propuestas recibidas en formato tarjeta y seleccionar la opción idónea. |
| **CU-07** | Cliente | Reservar y confirmar cita | Permite elegir una franja horaria disponible en la agenda del técnico para fijar la intervención. |
| **CU-08** | Cliente | Efectuar pago del servicio | Permite registrar el pago del presupuesto aceptado, manteniendo el importe retenido hasta la finalización conforme del trabajo. |
| **CU-09** | Cliente | Valorar y reseñar servicio | Permite otorgar una calificación y redactar un comentario una vez completada la intervención. |
| **CU-10** | Cliente | Consultar libro técnico de la vivienda | Permite revisar el historial cronológico de reparaciones, repuestos utilizados y profesionales que han intervenido en la propiedad. |
| **CU-11** | Cliente / Profesional | Gestionar cancelación o reprogramación | Permite solicitar la modificación o anulación de una cita aplicando las reglas y retenciones de la política de cancelación. |
| **CU-12** | Profesional | Configurar perfil y cobertura | Permite definir especialidades técnicas, radio o códigos postales de actuación y la tarifa base por hora. |
| **CU-13** | Profesional | Explorar marketplace de trabajos | Permite consultar y filtrar las averías abiertas publicadas en su zona geográfica de cobertura. |
| **CU-14** | Profesional | Emitir presupuesto desglosado | Permite elaborar y enviar propuestas económicas detallando estimación de horas, precio/hora y coste de repuestos, verificando su acreditación previa (RN-01). |
| **CU-15** | Profesional | Gestionar agenda e itinerario | Permite visualizar en un calendario las citas confirmadas y la hoja de ruta diaria, previniendo solapamientos de horario (RN-02). |
| **CU-16** | Profesional | Actualizar estado de la obra | Permite controlar el avance secuencial en la máquina de estados del servicio. |
| **CU-17** | Sistema de IA | Triar avería automáticamente | Analiza la descripción de una incidencia para sugerir de forma autónoma la categoría, el nivel de urgencia y los repuestos orientativos. |
| **CU-18** | Sistema de IA | Recomendar técnicos (Matching) | Evalúa distancia, disponibilidad, puntuación y tasa de éxito para sugerir los 3 profesionales más idóneos al cliente. |
| **CU-19** | Sistema de IA | Asistir en redacción de presupuestos | Convierte apuntes técnicos o notas esquemáticas redactadas por el profesional en propuestas formales escritas en lenguaje claro. |
| **CU-20** | Profesional / Sistema IA | Consultar asistente técnico (ServiBot) | Permite al técnico resolver dudas sobre normativas vigentes, esquemas de montaje y secuencias de diagnóstico. |
| **CU-21** | Administrador | Validar credenciales profesionales | Permite revisar y aprobar o rechazar la documentación y certificaciones aportadas por los técnicos por categoría (RN-01). |
| **CU-22** | Administrador | Gestionar categorías y comisiones | Permite crear, modificar y configurar los tipos de servicio, fijando licencias requeridas y el porcentaje de comisión de la plataforma (RN-03). |
| **CU-23** | Administrador | Administrar cuentas y congelaciones | Permite consultar, activar, suspender o bloquear usuarios, gestionando las congelaciones preventivas por penalización automática (RN-04). |
| **CU-24** | Administrador | Gestionar disputas y mediaciones | Permite auditar trabajos en conflicto para dictaminar el reembolso al cliente o la liberación del pago retenido al profesional. |
| **CU-25** | Administrador | Consultar dashboard y auditoría de IA | Muestra un cuadro de mando analítico con indicadores globales del negocio y el registro de auditoría de interacciones con IA. |

---

## 3. Especificación Detallada de Casos de Uso Críticos

### CU-05 - Registrar solicitud de avería

* **Identificador:** CU-05
* **Nombre:** Registrar solicitud de avería
* **Actor o actores:** Cliente (Principal), Sistema de IA (Secundario)
* **Objetivo:** Permitir al cliente dar de alta una nueva incidencia en el hogar asociada a una de sus propiedades, clasificando su urgencia y descripción.
* **Precondiciones:**
  1. El cliente debe haber iniciado sesión en la plataforma.
  2. Debe existir al menos una vivienda registrada en el perfil del cliente.

#### Flujo Principal
1. El cliente selecciona la opción de publicar una nueva solicitud de avería.
2. El sistema muestra el formulario de registro y el listado de propiedades del cliente.
3. El cliente elige la vivienda afectada e introduce el título, la descripción detallada del problema y adjunta imágenes explicativas.
4. El cliente selecciona el nivel de urgencia estimado (`NORMAL`, `URGENTE_24H` o `EMERGENCIA`).
5. El cliente solicita la verificación previa mediante triaje de IA.
6. El sistema envía el texto de la avería al servicio de IA (anonimizando datos personales) para inferir la categoría técnica y confirmar la urgencia.
7. El sistema muestra la sugerencia de categoría y repuestos orientativos generada por la IA.
8. El cliente confirma los datos de la solicitud.
9. El sistema valida la integridad de los datos, asigna el estado `SOLICITUD_ABIERTA` y persiste la avería en la base de datos.
10. El sistema muestra un mensaje de confirmación y notifica a los profesionales acreditados en esa categoría y zona de cobertura.

#### Flujos Alternativos
* **FA-01 (Sin asistencia de IA):** En el paso 5, el cliente omite la verificación por IA o la API de IA no responde (tiempo de espera $> 5\text{ s}$). El sistema activa el modo manual, permitiendo al cliente seleccionar la categoría del desplegable sin bloquear la publicación.
* **FA-02 (Modificación de sugerencia de IA):** En el paso 7, el cliente no está de acuerdo con la categoría o urgencia inferida por la IA y la modifica manualmente antes de guardar.

#### Excepciones
* **E-01:** Si el cliente no ha registrado previamente ninguna propiedad, el sistema detiene el flujo, informa del requisito y redirige al caso de uso **CU-04 (Gestionar viviendas)**.
* **E-02:** Si faltan campos obligatorios (título o descripción) o los archivos adjuntos superan el tamaño máximo permitido (10 MB), el sistema muestra un mensaje de error explícito y no guarda la solicitud.

#### Postcondiciones
* La solicitud de avería queda registrada en estado `SOLICITUD_ABIERTA` asociada a la vivienda del cliente.
* La incidencia pasa a estar visible en el marketplace para los profesionales de la zona.

---

### CU-14 - Emitir presupuesto desglosado

* **Identificador:** CU-14
* **Nombre:** Emitir presupuesto desglosado
* **Actor o actores:** Profesional
* **Objetivo:** Permitir a un técnico elaborar y enviar una propuesta económica formal para una solicitud de avería abierta.
* **Precondiciones:**
  1. El profesional debe haber iniciado sesión.
  2. Debe existir una solicitud de avería en estado `SOLICITUD_ABIERTA` en la zona de cobertura del profesional.
  3. El profesional no debe haber enviado previamente un presupuesto activo para la misma solicitud.

#### Flujo Principal
1. El profesional accede al marketplace de trabajos y selecciona una solicitud de avería.
2. El profesional pulsa la opción "Generar presupuesto".
3. El sistema verifica que el profesional cuenta con la acreditación validada por un administrador para la categoría de la avería (RN-01).
4. El sistema despliega el formulario de presupuesto, cargando automáticamente la tarifa por hora base configurada en el perfil del técnico.
5. El profesional introduce la estimación de horas de mano de obra y el coste desglose de materiales o repuestos necesarios.
6. El sistema calcula en tiempo real el importe total y la comisión de la plataforma aplicando la fórmula oficial (RN-03):
   $$\text{Importe Total} = (\text{Horas Estimadas} \times \text{Tarifa Hora}) + \text{Coste Materiales}$$
   $$\text{Comisión Plataforma} = \text{Importe Total} \times \frac{\text{Porcentaje Comisión Categoría}}{100}$$
7. El profesional confirma y envía el presupuesto.
8. El sistema guarda la propuesta en estado `EMITIDO` vinculándola a la solicitud y fija su caducidad en 72 horas (RN-05).
9. El sistema notifica al cliente la recepción de una nueva propuesta económica.

#### Flujos Alternativos
* **FA-01 (Asistencia de IA en redacción):** En el paso 5, el profesional introduce anotaciones técnicas esquemáticas y pulsa "Redactar con IA". El sistema genera una propuesta formal y estructurada lista para revisión y envío.

#### Excepciones
* **E-01:** Si el profesional NO está validado en la categoría de la avería, el sistema interrumpe el proceso, bloquea el formulario y muestra la alerta: *"Acceso denegado: Requiere acreditación validada para esta categoría (RN-01)"*.
* **E-02:** Si el profesional tiene la cuenta en estado `CONGELADO_REVISION`, el sistema impide la emisión del presupuesto (RN-04).

#### Postcondiciones
* El presupuesto queda registrado y visible para el cliente en el comparador de propuestas.
* Se actualiza el estado de la solicitud a `PRESUPUESTADA`.

---

### CU-07 - Reservar y confirmar cita

* **Identificador:** CU-07
* **Nombre:** Reservar y confirmar cita
* **Actor o actores:** Cliente
* **Objetivo:** Permitir al cliente aceptar una propuesta de presupuesto y agendar una cita bloqueando la franja horaria en la agenda del profesional.
* **Precondiciones:**
  1. El cliente debe haber iniciado sesión.
  2. La solicitud debe tener al menos un presupuesto en estado `EMITIDO` y no caducado.

#### Flujo Principal
1. El cliente accede a la vista comparativa de presupuestos de su solicitud.
2. El cliente selecciona el presupuesto del profesional deseado y pulsa "Aceptar y agendar".
3. El sistema solicita al servicio de agenda las franjas horarias libres del profesional.
4. El cliente selecciona una fecha y tramo horario para la intervención.
5. El sistema inicia una transacción en base de datos (`SELECT ... FOR UPDATE`) y comprueba que el técnico no tenga compromisos previos en esa franja (RN-02).
6. El sistema procesa la reserva, cambia el estado del presupuesto a `ACEPTADO`, rechaza automáticamente los demás presupuestos competidores y bloquea el hueco en la agenda del técnico.
7. El sistema cambia el estado del servicio a `CITA_CONFIRMADA`.
8. El sistema muestra la confirmación al cliente y emite una notificación prioritaria al profesional.

#### Flujos Alternativos
* **FA-01:** El cliente decide cancelar la selección antes de confirmar la fecha. El sistema aborta la operación sin modificar estados ni reservas.

#### Excepciones
* **E-01 (Solapamiento de agenda - RN-02):** Si durante la confirmación se detecta que el profesional ha recibido otra reserva en esa misma franja horaria, el sistema realiza un *rollback*, cancela la operación y notifica al cliente: *"La franja horaria seleccionada ya no está disponible. Por favor, elija otro horario"*.
* **E-02:** Si el presupuesto ha superado el tiempo límite de validez (72 horas), el sistema lo marca como `CADUCADO` e impide la reserva.

#### Postcondiciones
* La cita queda agendada e inamovible en el calendario del profesional.
* Los demás presupuestos de la solicitud pasan a estado `RECHAZADO`.

---

### CU-16 - Actualizar estado de la obra

* **Identificador:** CU-16
* **Nombre:** Actualizar estado de la obra
* **Actor o actores:** Profesional
* **Objetivo:** Permitir al técnico registrar el avance secuencial de la intervención según la máquina de estados del servicio.
* **Precondiciones:**
  1. El servicio debe encontrarse en estado `CITA_CONFIRMADA` o posterior.
  2. El profesional asignado debe estar autenticado.

#### Flujo Principal
1. El profesional consulta su itinerario diario de trabajo.
2. El profesional selecciona la obra en curso y pulsa "Avanzar estado".
3. El sistema evalúa el estado actual y muestra la siguiente transición válida según el flujo secuencial:
   $$\text{CITA\_CONFIRMADA} \rightarrow \text{EN\_CAMINO} \rightarrow \text{EN\_PROCESO} \rightarrow \text{FINALIZADO} \rightarrow \text{PAGADO}$$
4. El profesional confirma el cambio de estado (ej. de `EN_CAMINO` a `EN_PROCESO`).
5. El sistema registra el nuevo estado en la base de datos junto con la marca temporal (*timestamp*).
6. El sistema envía una notificación automática al cliente informando del avance de la intervención.

#### Flujos Alternativos
* **FA-01 (Pausa por pendiente de repuesto):** Si durante la fase `EN_PROCESO` el técnico necesita adquirir una pieza no disponible, selecciona la opción "Pausar obra". El sistema cambia el estado a `PENDIENTE_REPUESTO` hasta que el técnico reanude el servicio a `EN_PROCESO`.

#### Excepciones
* **E-01 (Intento de salto de estado):** Si el profesional intenta forzar un cambio de estado no permitido por la máquina de estados (ej. pasar de `EN_CAMINO` a `FINALIZADO` sin pasar por `EN_PROCESO`), el sistema deniega la acción y muestra un error de transición inválida.

#### Postcondiciones
* El historial del servicio actualiza su estado operativo y notifica a las partes interesadas.

---

### CU-21 - Validar credenciales profesionales

* **Identificador:** CU-21
* **Nombre:** Validar credenciales profesionales
* **Actor o actores:** Administrador
* **Objetivo:** Verificar la documentación legal y acreditaciones presentadas por los técnicos para habilitar o denegar su capacidad de ofertar en categorías específicas (RN-01).
* **Precondiciones:**
  1. El administrador debe estar autenticado.
  2. Debe existir al menos una solicitud de acreditación pendiente de revisión de un profesional.

#### Flujo Principal
1. El administrador accede al panel de "Verificación de Profesionales".
2. El sistema muestra la lista de técnicos con documentación pendiente, detallando categoría solicitada, número de colegiado/licencia y archivos adjuntos (certificados en PDF/imagen).
3. El administrador selecciona un registro y examina los documentos cargados a través del visor del sistema.
4. El administrador valida la autenticidad de la documentación y selecciona "Aprobar Acreditación".
5. El sistema actualiza el estado de la acreditación del profesional para esa categoría a `VALIDADO`.
6. El sistema registra la auditoría administrativa (ID de administrador, fecha y motivo) y notifica al profesional de su habilitación.

#### Flujos Alternativos
* **FA-01 (Rechazo de acreditación):** En el paso 4, el administrador detecta documentación ilegible, caducada o insuficiente. Selecciona "Rechazar Acreditación" e introduce el motivo del rechazo. El sistema guarda el estado `RECHAZADO` y envía una notificación al técnico para que subsane la documentación.

#### Excepciones
* **E-01:** Si el archivo adjunto está corrupto o no se puede visualizar, el sistema informa al administrador y permite solicitar el reenvío del documento al profesional.

#### Postcondiciones
* El profesional queda habilitado para emitir presupuestos exclusivamente en la categoría aprobada (RN-01).

---

### CU-23 - Administrar cuentas y congelaciones

* **Identificador:** CU-23
* **Nombre:** Administrar cuentas y congelaciones
* **Actor o actores:** Administrador (Principal), Sistema / Tarea Periódica (Secundario)
* **Objetivo:** Aplicar medidas disciplinarias o preventivas sobre las cuentas de usuarios, incluyendo la congelación automática por penalizaciones (RN-04).
* **Precondiciones:**
  1. El administrador debe estar autenticado en el sistema.

#### Flujo Principal
1. El sistema ejecuta una tarea periódica de evaluación o el administrador accede manualmente al módulo de "Gestión de Cuentas".
2. El sistema evalúa el historial reciente de los profesionales activos buscando incumplimientos de la RN-04:
   * Acumular 3 valoraciones consecutivas inferiores a 2.0 estrellas.
   * Acumular 2 cancelaciones injustificadas en un periodo de 7 días.
3. Si se detecta un técnico que cumple las condiciones, el sistema actualiza automáticamente su estado a `CONGELADO_REVISION`.
4. El sistema revoca de forma inmediata la capacidad del técnico para explorar el marketplace y emitir nuevos presupuestos.
5. El sistema genera un expediente de revisión en el panel del administrador y notifica al técnico por correo electrónico con los detalles de la suspensión preventiva.

#### Flujos Alternativos
* **FA-01 (Reactivación manual por Administrador):** El administrador revisa el expediente congelado, analiza las alegaciones del técnico y decide reactivar la cuenta. El sistema cambia el estado a `ACTIVO` y restablece sus permisos.
* **FA-02 (Bloqueo definitivo):** Tras la revisión, el administrador confirma mala praxis grave y cambia el estado a `BLOQUEADO`.

#### Excepciones
* **E-01:** Si durante el proceso de congelación automática el técnico se encuentra en medio de una obra en estado `EN_PROCESO`, el sistema permite la finalización y cobro de ese servicio específico, pero le prohíbe aceptar nuevos trabajos.

#### Postcondiciones
* La cuenta del profesional queda restringida en estado `CONGELADO_REVISION`, impidiendo la captación de nuevos clientes en la plataforma.

---

## 4. Casos Límite y Situaciones Excepcionales

### Datos incorrectos o formato inválido
* **Escenario:** El usuario introduce un correo electrónico con sintaxis errónea, un número de teléfono con letras, o intenta adjuntar un archivo con formato no permitido (ej. `.exe` o `.bat` en lugar de `.jpg`, `.png` o `.pdf`).
* **Comportamiento del sistema:** El sistema valida el formato de entrada mediante expresiones regulares (Regex) y comprobación de firma MIME de archivos antes de procesar la solicitud. Si detecta inconsistencias, detiene el envío, resalta los campos afectados en rojo en la interfaz gráfica mediante componentes FlatLaf y muestra un mensaje contextual explícito.
* **Manejo técnico:** Disparo de `ValidationException` en la capa de control/servicio, impidiendo cualquier llamada a la capa de persistencia (DAO).

### Campos vacíos o datos incompletos
* **Escenario:** Un cliente intenta publicar una solicitud de avería omitiendo el título o la descripción, o un profesional intenta emitir un presupuesto sin especificar la estimación de horas de mano de obra.
* **Comportamiento del sistema:** El botón de acción permanece deshabilitado hasta cumplir los requisitos mínimos del formulario. En caso de forzar el envío, el sistema cancela la operación y despliega un diálogo de advertencia (Modal Dialog) indicando la lista exacta de campos obligatorios pendientes de cumplimentar.
* **Manejo técnico:** Validación mediante utilidades de la capa Service (`StringUtils.isBlank()`). No se genera ninguna entidad parcial en memoria ni en la base de datos MySQL.

### Valores fuera de rango o límites fuera de norma
* **Escenario:**
  * Un profesional introduce una tarifa por hora negativa ($-50\text{ \euro/h}$) o una estimación de horas igual a cero en un presupuesto.
  * Un cliente intenta otorgar una valoración de 0 estrellas o mayor a 5 estrellas.
  * Un cliente intenta adjuntar imágenes que superan el tamaño máximo establecido (10 MB).
* **Comportamiento del sistema:** El sistema evalúa los límites numéricos y de tamaño. Para montos o tarifas fuera del rango permitido ($0,01 \le \text{Tarifa} \le 500,00$), la aplicación muestra un mensaje de restricción. Para archivos excedidos, informa del límite y ofrece la opción de seleccionar otro archivo.
* **Manejo técnico:** Disparo de `InvalidValueRangeException` y descarte del archivo en memoria mediante control de flujo en la clase `FileManager`.

### Registros duplicados y concurrencia
* **Escenario:**
  * Un nuevo usuario intenta registrarse utilizando un correo electrónico que ya existe en la base de datos.
  * Dos clientes intentan aceptar simultáneamente presupuestos diferentes para un mismo profesional en la misma fecha y franja horaria.
* **Comportamiento del sistema:**
  * En el registro, el sistema verifica la unicidad de credenciales e informa que el usuario ya está dado de alta, sugiriendo la recuperación de contraseña.
  * En la reserva de cita, el primer cliente que confirme bloquea la franja horaria. El segundo cliente recibe un aviso inmediato indicando que la franja seleccionada ya no está disponible (RN-02).
* **Manejo técnico:**
  * Unicidad de datos controlada por restricciones `UNIQUE` en la base de datos MySQL (`DuplicateKeyException`).
  * Concurrencia de agenda controlada mediante transacciones ACID con bloqueo explícito de filas (`SELECT ... FOR UPDATE`) y lanzamiento de `AgendaConflictException`.

### Usuarios y recursos inexistentes
* **Escenario:** Un usuario intenta acceder a una solicitud de avería, propiedad o presupuesto que ha sido eliminado por otro usuario o mediante un proceso administrativo, o intenta interactuar con un usuario cuya cuenta ha sido dada de baja.
* **Comportamiento del sistema:** La aplicación detecta que el identificador (ID) no devuelve registros en la base de datos relacional. Actualiza la vista eliminando el recurso del listado y despliega un aviso indicando que el elemento ya no está disponible.
* **Manejo técnico:** Captura de `EntityNotFoundException` en la capa Service y refresco automático de las tablas de la interfaz Swing.

### Operaciones no permitidas y violaciones de Reglas de Negocio
* **Escenario:**
  * **Violación de RN-01:** Un profesional intenta enviar un presupuesto a una avería de la categoría Climatización sin poseer la acreditación validada por un administrador para dicha categoría.
  * **Violación de RN-04:** Un profesional cuya cuenta se encuentra en estado `CONGELADO_REVISION` intenta acceder al marketplace de trabajos para ofertar en nuevas solicitudes.
  * **Violación de ciclo de vida:** Un cliente intenta emitir una reseña sobre un servicio que se encuentra en estado `EN_PROCESO` o `CANCELADO`.
* **Comportamiento del sistema:** El sistema bloquea el acceso a los formularios de acción. Si se intenta realizar la operación por vía directa o manipulación de la UI, la capa de servicio deniega la transacción y notifica el motivo de la restricción legal/operativa.
* **Manejo técnico:** Disparo de excepciones específicas del dominio: `UnaccreditedProfessionalException` (RN-01), `AccountFrozenException` (RN-04) e `InvalidStateTransitionException`.

### Errores de conexión y fallos en servicios externos
* **Escenario:**
  * Pérdida de conexión con la base de datos MySQL durante la navegación o en medio de una transacción.
  * Caída o tiempo de respuesta excesivo ($> 5\text{ s}$) de la API externa de Inteligencia Artificial durante el triaje o la recomendación de técnicos.
* **Comportamiento del sistema:**
  * **Fallo en MySQL:** El sistema cancela la transacción en curso (ejecutando un *rollback* automático) y muestra una pantalla de error de red con opción de reintento.
  * **Fallo en API de IA (Degradación elegante):** El sistema cancela la petición al servicio externo sin congelar la interfaz gráfica de Swing y activa el modo de procesamiento manual. El cliente o profesional puede continuar completando la avería o el presupuesto seleccionando las categorías y datos de forma manual.
* **Manejo técnico:** Captura de `SQLException` con reversión de transacción, y manejo de `TimeoutException` / `AIServiceUnavailableException` mediante el patrón de *fallback* manual.

### Problemas de permisos y Control de Acceso (RBAC)
* **Escenario:** Un usuario con rol `CLIENTE` intenta acceder por manipulación de código a métodos de la interfaz de administración (como la verificación de licencias o el panel de comisiones), o un `PROFESIONAL` intenta modificar los datos de una vivienda que no le pertenece.
* **Comportamiento del sistema:** El sistema verifica las credenciales de sesión y el rol activo antes de ejecutar cualquier método en el controlador o servicio. Si la verificación falla, se deniega la acción, se registra el evento en los logs de seguridad y se devuelve al usuario a su panel principal.
* **Manejo técnico:** Lanzamiento de `AccessDeniedException` por parte del módulo de seguridad y auditoría en el archivo de registros del sistema.