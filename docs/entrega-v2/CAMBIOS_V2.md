# Cambios respecto al documento v1.0 (borrador para el documento v2)

Este archivo recoge todo lo que cambia o se decide al implementar el v1. Roberto compone con esto el documento v2 final.

## 1. Decisiones sobre incoherencias del v1

| Nº | Incoherencia en el v1 | Decisión | Dónde afecta |
|---|---|---|---|
| 1 | Estado final de la obra: `COBRADO` (RF-17) o `PAGADO` (CU-16 y BD) | Se usa **`PAGADO`**. RF-17 se corrige. | Enum `EstadoSolicitud`, BD |
| 2 | Estado de cuenta: `BLOQUEADO` (BD) o `BLOQUEADO_DEFINITIVO` (CU-23) | Se usa **`BLOQUEADO`**. CU-23 FA-02 se corrige. | Enum `EstadoCuenta`, BD |
| 3 | Faltan tablas para RF-30, RF-31 y RF-33 | Se añaden `notificaciones`, `mensajes` y `tokens_recuperacion`. | BD |
| 4 | No se distingue cancelación justificada (RF-18) de injustificada (RN-04) | Tabla nueva `cancelaciones` con `justificada`, `motivo`, `horas_antelacion`, `porcentaje_retencion` e `importe_retenido`. | BD, `CancelacionService` |
| 5 | `comision_plataforma` descrita como porcentaje pero calculada como importe | Se guarda como **importe en euros** (RN-03). | BD, modelo `Presupuesto` |
| 6 | `auditoria_ia` sin latencia | Se añade `latencia_ms`. | BD |
| 7 | RN-05 a RN-11 se citan pero no se definen | Se definen abajo (sección 2). | Servicios |
| 8 | Numeración repetida de RNF-08/09 y de RF | No se renumera en el código. Se corrige en el v2 final. | Documento |

## 2. Reglas de negocio definidas en la implementación

- **RN-05** (ya citada en CU-14): un presupuesto caduca a las 72 h y pasa a `CADUCADO`. Si una solicitud `PRESUPUESTADA` se queda sin ningún presupuesto `EMITIDO` ni `ACEPTADO`, vuelve a `SOLICITUD_ABIERTA` y se avisa al cliente (lo hace la tarea programada cada 15 min y también al abrir el comparador).
- **RN-07 Cancelación (política decidida por Roberto: retención escalonada)**. Sobre el importe total del presupuesto aceptado:
  - Cliente cancela con más de 48 h de antelación: sin retención.
  - Entre 24 h y 48 h: se retiene el 10 %.
  - Con menos de 24 h: se retiene el 30 %.
  - **Retención parcial en el pago**: si el cliente ya había pagado, el pago pasa a `REEMBOLSADO` y se guarda en `pagos.importe_reembolsado` lo devuelto (importe bruto menos `cancelaciones.importe_retenido`). Sin retención, el reembolso es total.
  - Reprogramar con más de 24 h: gratis. Con menos de 24 h no se puede reprogramar: el servicio lanza ValidationException y el cliente tiene que cancelar con la retención que toque.
  - Profesional cancela: no hay retención al cliente (reembolso total). Si es **injustificada** suma al contador de RN-04; si es **justificada** (RF-18) no suma.
- **RF-18 Cancelación justificada (decisión de Roberto: revisión del administrador)**: el profesional indica un motivo obligatorio y si la cancelación es justificada; se guarda tal cual. El administrador puede revisarla después desde el expediente y cambiarla a justificada o injustificada con un motivo (queda en `auditoria_admin`). Si pasa a injustificada se vuelve a evaluar RN-04; si es de los últimos 7 días se ajusta también `cancelaciones_semana`. Pasar a justificada no reactiva la cuenta sola: si estaba congelada, el administrador la reactiva.
- **RN-04**: 3 valoraciones consecutivas < 2.0, o 2 cancelaciones injustificadas del profesional en 7 días, congelan la cuenta. La congelación automática es un `UPDATE` condicionado a `estado_cuenta = 'ACTIVO'`: solo una evaluación escribe el expediente y las notificaciones.
- **CU-23 E-01 (cuenta congelada)**: un profesional en `CONGELADO_REVISION` solo puede terminar las obras ya empezadas (`EN_CAMINO`, `EN_PROCESO`, `PENDIENTE_REPUESTO`); no puede pasar una obra de `CITA_CONFIRMADA` a `EN_CAMINO`, ni explorar el marketplace, ni emitir presupuestos, ni recibir reservas. Un profesional `BLOQUEADO` no mueve ninguna obra.
- **Cierre de la obra (`PAGADO`)**: lo confirma el cliente dando su conformidad, o se libera solo (decisión de Roberto) cuando la obra lleva más de 4 días en `FINALIZADO` con el pago `RETENIDO` y sin disputa: el pago pasa a `LIBERADO`, la obra a `PAGADO` y se avisa al cliente y al profesional. Si no hay pago registrado, la obra se queda en `FINALIZADO`.
- **Disputas (CU-24)**: se pueden abrir desde `CITA_CONFIRMADA`, `EN_CAMINO`, `EN_PROCESO`, `PENDIENTE_REPUESTO` y `FINALIZADO`. `EN_DISPUTA` solo sale por mediación del administrador: a `PAGADO` (pago liberado al profesional) o a `CANCELADO_CLIENTE` (reembolso total al cliente). Si el cliente no registró ningún pago no hay dinero que liberar. Entonces solo se resuelve cancelando la obra sin reembolso. Dar la razón al técnico lanza `ValidationException`. La pantalla desactiva "Liberar pago al profesional" y el botón pasa a "Cancelar obra sin reembolso". La auditoría guarda la acción `DISPUTA_CANCELACION_SIN_PAGO`.
- **Reserva de cita (CU-07)**: dentro de la jornada de 08:00 a 20:00 y con una duración de 1 a 8 horas.
- **Fotos obligatorias al publicar una avería (CU-05, RF-05), decisión de Roberto del 16/11/2026**: el v1 solo pedía título y descripción. Ahora la descripción sigue siendo obligatoria y además hay que subir **al menos 2 fotos JPG o PNG**. Se puede adjuntar un PDF, pero **no cuenta como foto**. Se mantienen el máximo de 10 MB por archivo y la comprobación de firma. La regla está en `SolicitudService` y lanza `ValidationException` ("Sube al menos 2 fotos de la avería. Solo cuentan JPG o PNG, no PDF."). La pantalla de publicar avería deshabilita el botón mientras falte la descripción o las fotos, marca en rojo lo que falta y muestra un contador "N de 2 fotos mínimas". Se cambia también la excepción E-02 de CU-05: faltar fotos es un campo obligatorio más.
  - **Nota sobre los datos de demo**: los datos de demo de `DatosDemo` se insertan por DAO y se saltan la validación de las 2 fotos de `SolicitudService`. Decisión de Roberto del 19/11/2026: se deja así. Desde el 02/12/2026 `--seed` les añade 2 fotos de ejemplo dibujadas por la app a todas las averías de demo, ver el apartado 11. Después se revisará funcionalidad por funcionalidad y archivo por archivo, y todo lo que se salte las reglas se añadirá a este documento.

## 3. Cambios técnicos respecto al diseño v1

- Importes y horas con `BigDecimal` en lugar de `double` (precisión en dinero).
- Tablas nuevas: `cancelaciones`, `notificaciones`, `mensajes`, `tokens_recuperacion`, `auditoria_admin` (motivo de acciones del admin, CU-21 y CU-23) y `adjuntos_solicitud` (fotos de la avería, RF-05 y RF-32).
- Columnas nuevas: `acreditaciones_profesional.motivo_revision`, `id_admin_revisor`, `fecha_revision`; `presupuestos.descripcion`; `solicitudes_averia.fecha_actualizacion`; `auditoria_ia.latencia_ms`; `pagos.importe_reembolsado`.
- BCrypt con la librería `at.favre.lib:bcrypt`. Como BCrypt solo admite 72 bytes, la contraseña tiene un máximo de 71 bytes UTF-8 (mínimo 8 caracteres).
- Sin HikariCP: conexión JDBC simple con `DriverManager` (el diseño mencionaba `DataSource`).
- Build con Maven (el v1 no lo especificaba).
- Las notificaciones por email y SMS (RF-30) están **simuladas**: se guardan como notificación interna y se anota el envío en el log principal (`logs/localrepair.log`), sin datos personales.
- El correo de recuperación de contraseña (RF-33, CU-03) también está simulado: el código se escribe en `logs/correo_simulado.txt`, nunca en el log principal.
- Sin pasarela de pagos: solo registro y estado del pago (ya fuera de alcance en el v1).
- **Zona de cobertura (RF-12, RF-13)**: el marketplace filtra por defecto por los 3 primeros dígitos del código postal base del profesional (si no se indica otro código postal). El **radio en km no se calcula** porque no hay coordenadas (GPS y geolocalización quedan fuera de alcance en el v1); se guarda en el perfil para una versión futura. Cada avería indica si el profesional está acreditado en su categoría; si no lo está se muestra con candado (V-08). **CU-14**: al emitir un presupuesto el servicio comprueba que la avería esté en la zona del técnico, con la misma regla de los 3 dígitos (`SolicitudService.estaEnZona`). Si no lo está lanza `ValidationException`. En el marketplace el botón Ofertar se desactiva con el aviso "Esta avería no está en tu zona de cobertura".
- **Suspensión de cuentas (RF-28)**: además de `usuarios.activo = FALSE`, el id se marca en memoria y el control de roles cierra la sesión abierta de ese usuario en la siguiente acción ("Tu cuenta ha sido suspendida.").
- **Revisión de acreditaciones (CU-21)**: el `UPDATE` solo cambia la acreditación si sigue `PENDIENTE`, para que dos administradores no se pisen.
- **Transacciones**: todas las abren y cierran los servicios con la misma ayuda (`TransaccionUtil`); si una conexión se cierra sin commit, se hace rollback.

## 4. Aplazado o reducido (no se omite en silencio)

| Elemento | Estado | Motivo |
|---|---|---|
| Exportación a PDF (libro técnico y factura simplificada, RF-09 y RF-11) | **Hecho** con OpenPDF (dependencia nueva, aceptada por Roberto). Solo texto y tabla, sin diseño de marca. | Mejora sobre el v1 |
| Notificaciones por email/SMS reales | Simuladas (notificación interna + log). | Fuera de alcance práctico |

El resto del v1 (RF-01 a RF-18, RF-23 a RF-26, RF-28 a RF-33) se implementa. Al cierre se actualiza esta tabla con el estado real.

## 5. IA, matching y PDF (actualizado el 16/11/2026)

- **IA (RF-19, RF-21, RF-22, RNF-02, RNF-04, RNF-14)**: ya hay un cliente HTTP real (`AIServiceClient`, Gson, timeout de 5 s, solo HTTPS), un mock para desarrollo (`AIServiceClientMock`), un anonimizador por expresiones regulares (`Anonimizador`) y una factoría que elige el proveedor con `ai.provider` (`mock`, `http` o `none`). Si falla algo se lanza `AIServiceUnavailableException` y el usuario sigue en modo manual.
- **Límite del anonimizador**: quita email, teléfono, DNI/NIE, direcciones y códigos postales. No quita nombres propios. Por eso la auditoría de IA (RF-27) sigue guardando solo un resumen (tipo de consulta y longitud) y no el texto del usuario. Decisión de Roberto.
- **Matching (RF-20, CU-18)**: `MatchingService` puntúa cercanía por código postal (40 pts), valoración media (30), disponibilidad en los próximos 3 días (20) y tasa de éxito real sobre trabajos cerrados (10). Sin historial vale 5 de 10. Ver `Instrucciones/Cambios para el documento v2.md`, 12.6. Devuelve los 3 mejores. Exige rol CLIENTE y que la solicitud sea suya. Se muestra en el comparador de presupuestos (V-05) como "Técnicos recomendados" mientras la solicitud no tiene cita.
- **Caché de categorías (O1)**: `CategoriaService.listar()` guarda la lista en memoria y la invalida al crear, editar o borrar.
- **Dependencia nueva**: OpenPDF 1.3.43 (`com.github.librepdf:openpdf`) para el PDF.
- **Servicios sin pantalla (comprobado el 16/11/2026)**: existían en servicios y controladores sin vista: gestión de categorías por el administrador (CU-22, RF-29), mensajería entre cliente y profesional (RF-31), reprogramar cita, cambiar contraseña con sesión iniciada y editar el perfil del cliente. Ya no quedan como P2. Las cinco pantallas se programaron hasta el 02/12/2026. Ver la sección 12 de este archivo.
- **Tasa de aceptación de la IA (RF-27)**: `auditoria_ia.aceptado_por_usuario` guarda siempre el valor por defecto. Nadie llama a `AuditoriaIADAO.actualizarAceptado`, así que la métrica aún no refleja decisiones reales. Queda como P2.
- **Triaje y redacción con IA**: tras corregir el cableado, `SolicitudService` y `PresupuestoService` usan el proveedor de `ai.provider` igual que ServiBot.

## 6. Franjas y validaciones de entrada (23/11/2026)

- **Reprogramar cita**: ahora exige la misma franja que reservar. Jornada de 08:00 a 20:00 y duración de 1 a 8 horas. La regla está en un solo sitio, `services/FranjaHoraria`. Antes solo pedía fecha futura e inicio antes que fin.
- **Login**: valida el formato del email antes de consultar la base de datos.
- **Registro**: limita nombre a 100, apellidos a 100 y email a 150 caracteres, como el DDL.
- Decisiones derivadas de la sección 1.8 del v1 (datos incorrectos y valores fuera de rango).

## 7. Marketplace y disputas (26/11/2026)

- **Filtro de zona del marketplace, RF-12 y RF-13**: compara los 3 primeros dígitos del código postal. Si el profesional no escribe ninguno se usa su código postal base. El radio en km de RF-12 no filtra porque no hay coordenadas. La pantalla lo explica junto al campo de zona y busca sola al dejar de escribir.
- **Motivo de la disputa, CU-24**: no tiene columna propia. Se guarda en `auditoria_admin` como "Solicitud N: motivo" al abrir la disputa y también al resolverla. El texto se limita a 230 caracteres para que con el prefijo quepa en los 255 de la columna `motivo` sin cortarse. El cliente y el administrador ven el límite antes de escribir. El detalle que ve el administrador muestra el motivo sin el prefijo.

## 8. NIF en el registro (30/11/2026)

- **NIF al registrarse, RF-01 y CU-01**: el cliente y el técnico lo ponen al crear la cuenta y es obligatorio. Vale un DNI, un NIE o un CIF. La app comprueba la letra o el dígito de control. Se guarda sin espacios ni guiones y en mayúsculas. No se admiten los NIF que empiezan por K, L o M.
- **No se repite**: si ya hay una cuenta con ese NIF no se crea otra. El mensaje sugiere recuperar la contraseña.
- **Base de datos**: columna nueva `nif` en `usuarios`, de tipo `VARCHAR(15)`, `NULL` y `UNIQUE`. El administrador y las cuentas antiguas quedan sin NIF. Una base ya creada se actualiza una sola vez con `db/actualizaciones/01_usuarios_nif.sql`.
- **Privacidad, RNF-02**: el anonimizador también tapa el CIF. Tapa los documentos escritos juntos o con guion.
- **Motivo**: el diseño de la interfaz V-02 pide el campo y el caso límite de registros duplicados del v1 habla de NIF/CIF.

## 9. Verificación simulada de correo y teléfono (30/11/2026)

- **Verificación al crear la cuenta, RF-01, RF-33 y CU-01**: antes de guardar nada se comprueban el correo y el teléfono. La app genera dos códigos distintos de 6 cifras. Uno imita un correo y otro un SMS. No hay envío real.
- **Sin los dos códigos no hay cuenta**: la regla está en `AuthService`, no solo en la pantalla. El registro tiene dos pasos. Primero se validan todos los datos, también el correo y el NIF repetidos, y se generan los códigos. Después se vuelve a validar todo, se comprueban los códigos y solo entonces se crea la cuenta. Ya no existe ningún método que cree la cuenta sin códigos.
- **Reglas de los códigos**: se crean con `SecureRandom`. Caducan a los 10 minutos. Hay 3 intentos y después hay que pedir códigos nuevos. Reenviar invalida los anteriores. Si cambia el correo o el teléfono, los códigos ya no sirven.
- **Solo en memoria**: los códigos no se guardan en la base de datos ni en el log. Tampoco salen al convertir el objeto a texto. Mientras se verifica no se guarda la contraseña en ningún sitio aparte del propio formulario.
- **Teléfono del técnico**: ahora el técnico también escribe su teléfono al registrarse. Se valida igual que el del cliente. En la pantalla va junto al NIF, como en el diseño V-02. No se muestra en otras pantallas.
- **Base de datos**: columna nueva `telefono` en `profesionales`, de tipo `VARCHAR(20)` y `NULL`. Los técnicos antiguos quedan sin teléfono y todo sigue funcionando. Una base ya creada se actualiza una sola vez con `db/actualizaciones/02_profesionales_telefono.sql`.
- **Ventana que imita el correo y el SMS**: enseña los códigos y dice claramente que es una simulación. Se usa al crear la cuenta y al recuperar la contraseña. Sigue el tema claro u oscuro y se maneja con Tab, Enter y Esc.
- **Cambio en recuperar contraseña, CU-03**: antes la app daba siempre el mismo mensaje. Ahora, si el correo no tiene una cuenta activa, avisa de que no hay cuenta con ese correo y no genera nada. Esto revela si un correo tiene cuenta. Se acepta porque es una demostración. El código se sigue guardando en `logs/correo_simulado.txt`, como pidió el autor, y la pantalla sigue diciendo dónde está ese archivo.
- **Motivo**: decisión del autor para que la demostración muestre una verificación de cuenta completa sin depender de un servidor de correo ni de SMS.

## 10. Pago al técnico en dos partes (01/12/2026)

- **Qué cambia respecto al v1, CU-08, RF-11, CU-16, CU-24 y CU-11**: en el v1 el dinero quedaba retenido entero hasta que el cliente daba su conformidad. Ahora el técnico cobra en dos partes. El cliente sigue pagando el 100 % y el dinero queda retenido igual que antes.
- **Primera parte**: cuando el técnico pasa la obra a En proceso recibe un adelanto. Es la mitad de lo que gana él, es decir el importe total menos la comisión. Ejemplo: obra de 100 EUR con 10 de comisión. El técnico gana 90. Recibe 45 al empezar y 45 al final.
- **Céntimos impares**: el adelanto se redondea hacia abajo al céntimo. La segunda parte es lo que gana el técnico menos el adelanto. Así siempre cuadra. Con 90,01 el adelanto es 45,00 y la segunda parte 45,01.
- **Segunda parte**: se paga en los mismos casos en que antes se liberaba el pago. Cuando el cliente da su conformidad, cuando pasan 4 días sin conformidad ni disputa y cuando el administrador da la razón al técnico en una disputa.
- **Devoluciones**: si el administrador da la razón al cliente en una disputa, al cliente se le devuelve todo y el técnico tiene que devolver el adelanto. Lo mismo pasa si el técnico cancela con la obra ya empezada. El cliente solo puede cancelar antes de En proceso, así que su política de retención no cambia.
- **Sin pago no se empieza la obra**: si el cliente no ha pagado o su pago no está retenido, por ejemplo porque está en disputa, el técnico no puede pasar la obra a En proceso. La regla está en `EstadoObraService`. Se avisa al cliente y al técnico. Los avisos se guardan aparte de la operación que se deshace, para que no se pierdan. El cliente tiene el botón Pagar ahora en Mis solicitudes.
- **Solo la primera vez**: el adelanto se manda solo cuando la obra pasa de En camino a En proceso. Si la obra se pausa por un repuesto y vuelve a En proceso, no se manda otra vez. Tampoco se manda al reanudar una obra antigua que empezó sin adelanto.
- **Avisos y pantallas**: los avisos de adelanto, reembolso y devolución dicen los importes. El cliente ve en la ficha de la solicitud lo que ha pagado y lo que se ha adelantado al técnico. El técnico ve en su obra si ha cobrado el adelanto y cuánto le queda, o que falta el pago del cliente. El administrador ve el adelanto en el detalle de la disputa.
- **Base de datos**: dos columnas nuevas en `pagos`. `importe_adelanto` de tipo `DECIMAL(8,2)` con valor 0 por defecto y `fecha_adelanto` de tipo `TIMESTAMP` que puede ser `NULL`. No hace falta un estado de pago nuevo. Una base ya creada se actualiza una sola vez con `db/actualizaciones/03_pagos_adelanto.sql`.
- **Datos antiguos o pago tardío**: un pago sin adelanto cobra todo lo que gana el técnico al liberarse. Si el cliente paga con la obra ya empezada, el aviso al técnico dice que recibe toda su parte al final. No hay lógica especial.
- **Dinero simulado**: como en el v1 no hay pasarela. Solo se guardan los importes y los estados. La devolución del adelanto queda indicada por el pago reembolsado con su adelanto anotado y por el aviso al técnico.
- **Motivo**: el técnico necesita dinero al empezar para comprar los materiales.

## 11. Analítica del administrador por periodos (01/12/2026)

- **Qué cambia respecto al v1, RF-26 y CU-25**: el v1 pedía métricas globales sin decir de qué fechas. Ahora el administrador elige arriba a la derecha entre los últimos 30 días y los últimos 6 meses. Por defecto se ven 6 meses.
- **Periodos**: 30 días son hoy y los 29 días anteriores, comparados con los 30 días de justo antes. 6 meses van desde el día 1 del mes de hace 5 meses hasta hoy, comparados con el mismo tramo movido 6 meses atrás. Estos cálculos están en el servicio, en `services/PeriodosDashboard`.
- **Tarjetas**: facturación total, comisiones acumuladas, averías registradas y tiempo medio de resolución usan solo el periodo elegido. Las barras de volumen por zona también.
- **Comparación**: cada tarjeta dice cuánto cambia frente al periodo anterior. En dinero y averías es un porcentaje con signo, por ejemplo +18,4 %. En el tiempo medio es la diferencia de tiempo con signo y las palabras más rápido o más lento, porque menos tiempo es mejor. El color solo refuerza lo que dice el texto. Si el periodo anterior no tiene datos sale Sin datos del periodo anterior y no se divide por cero.
- **Qué fecha cuenta**: la facturación y las comisiones cuentan por la fecha del pago. Las averías por la fecha en que se publican. Los pagos reembolsados siguen sin contar, como antes.
- **Tiempo medio de resolución**: mide desde que se publica la solicitud hasta su última actualización. Cuenta en el periodo de esa última actualización. Por eso, cuando una obra finalizada pasa a pagada, su fecha cambia y puede pasar a otro periodo.
- **Gráfico de facturación**: tarjeta nueva junto a las barras por zona, como en la captura V-14. Decisión de Roberto: siempre enseña los últimos 6 meses aunque se elija 30 días. Los meses sin cobros valen 0. El eje va en euros o en miles de euros si el máximo llega a 10.000. Está dibujado con Java2D, sin librerías nuevas.
- **Datos de demo**: decisión de Roberto. `DatosDemo` crea una tercera clienta, `cliente3@localrepair.es`, con 6 viviendas en poblaciones distintas. Le añade hasta 23 trabajos ya pagados repartidos en los últimos 11 meses. Pueden salir menos, porque se salta un trabajo si su técnico no está validado en la categoría o ya tenía una cita ese día. Cada obra cae en un día distinto. Los pagos están liberados con el adelanto de la mitad anotado. No hay valoraciones ni cancelaciones, así que no se congela a nadie. Todas las averías de demo llevan 2 fotos de ejemplo, ver más abajo. Las fechas pasadas se guardan con un DAO propio, `HistoricoDemoDAO`, porque los DAO normales ponen la fecha de hoy.
- **Fechas de la demo**: se cuentan hacia atrás desde el día en que se lanza `--seed`. Si la base se sembró hace tiempo, los trabajos más recientes ya no caen en los últimos 30 días.
- **Volver a sembrar**: `--seed` ahora mira cada parte por separado. Si ya existe el administrador no repite los datos básicos. Los trabajos antiguos se dan por hechos cuando Carmen ya tiene solicitudes. Se guardan todos en una sola transacción, así que si algo falla no queda ninguno. Otro `--seed` reutiliza a Carmen y sus viviendas y vuelve a intentarlo sin duplicar. En una base ya creada basta con volver a lanzar `--seed` para añadirlos.
- **Fotos de ejemplo en la demo**: decisión de Roberto del 01/12/2026. `--seed` pone 2 fotos PNG en todas las averías de demo que existan. Son hasta 26, las 3 abiertas y hasta 23 trabajos antiguos de Carmen. Las dibuja la app con Java2D en `DibujoFotoDemo`, con el texto Foto de ejemplo y el título de la avería. No hay imágenes descargadas ni archivos añadidos al repositorio. Se guardan con `FileManager.guardar` en `uploads/averias/`, igual que una foto real, así que se ven las miniaturas. `FotosDemo` decide qué falta. Solo toca averías de la cuenta de demo con el título y la descripción exactos que crea `DatosDemo`. Si una avería ya tiene un archivo subido por una persona no se toca. Si una fila existe pero el archivo se borró del disco, se vuelve a dibujar en la misma ruta sin crear filas nuevas. Si falla una foto se avisa en el log y el resto de la demo queda hecho. Otro `--seed` completa lo que falte sin duplicar.

## 12. Pantallas que faltaban y arreglos (02/12/2026)

- **Categorías del administrador (CU-22, RF-29)**: opción Categorías con tabla y formulario. Borrar una categoría con acreditaciones se rechaza. Commit 87f5ad2.
- **Disputa sin pago (CU-24)**: si el cliente no pagó, la disputa solo se cierra cancelando la obra sin reembolso. Dar la razón al técnico lanza `ValidationException`. La auditoría guarda una acción propia. Commit c5488eb.
- **Zona al emitir presupuesto (CU-14)**: el servicio comprueba los 3 primeros dígitos del código postal igual que el marketplace. El botón Ofertar se desactiva fuera de zona. Mismo commit.
- **Cambiar contraseña y Mi perfil del cliente (RF-03)**: diálogo en el pie del menú para los tres roles y pantalla Mi perfil del cliente. `AuthService.cambiarPassword` ahora lanza `ValidationException` con el campo `actual` o `nueva` y ya no `AccessDeniedException`. La nueva debe ser distinta de la actual. Commit 02db490.
- **Cambiar fecha de una cita (CU-11, RF-10, RF-18)**: diálogo compartido por cliente y técnico. Conserva la duración. Límites sin arreglar. Las franjas son de 1 hora. El técnico no da causa justificada al reprogramar. No hay límite de veces. Commit b1fc000.
- **Mensajes entre cliente y técnico (RF-31)**: diálogo desde Mis solicitudes y Mis obras. Pendientes sin decidir. El técnico solo entra desde Mis obras, así que no ve lo que el cliente escribe antes de aceptar su presupuesto. El servicio no mira el estado de la solicitud ni del presupuesto. No hay contador de no leídos ni refresco. Commit a1a3657.
- **Pruebas**: 401 según la última ejecución del 02/12/2026.
- Ninguna de estas pantallas se ha visto en la aplicación real.

## 13. Cierre del 02/12/2026

- **Pedir reenvío (CU-21 E-01)**: el administrador pide al técnico que vuelva a enviar un documento que no se ve. Motivo obligatorio de hasta 200 caracteres, aviso al técnico y auditoría. La acreditación sigue PENDIENTE. El técnico no puede resubir mientras esté pendiente. Dos salidas posibles. Dejar cambiar el documento pendiente, o que el administrador rechace y el técnico reenvíe. No hubo tiempo de cerrarlo.
- **Copias de seguridad (RNF-15)**: scripts en `scripts/backup` y `scripts/restore` para Windows y Linux, con guía en el README. Se lanzan a mano.
- **Licencias**: script `db/actualizaciones/04_categorias_licencia.sql`. Todas las categorías piden licencia.
- **Aviso de avería**: el título ahora es "Nueva avería en tu zona y categoría".
- **Demo con dos zonas**: 417 y 410. Manuel vive en 41010. En la zona 410 solo hay fontanero. Hay que vaciar la base y volver a crearla con `--seed`.
- **Numeración**: en el v2 los RNF-08 y RNF-09 de usabilidad pasan a RNF-16 y RNF-17.
- **No programado y sus motivos**:
  - CU-16 no guarda la ubicación. La app es de escritorio y el v1 deja GPS y rastreo fuera de alcance. Se guarda solo la hora.
  - Sin pantalla de reintento si se pierde MySQL. La app muestra el error en un diálogo y el usuario repite la acción. No hubo tiempo.
  - La cobertura del 80 % no se mide. No se añadió JaCoCo porque no estaba en el stack del v1. Se probaron las reglas críticas con JUnit. Es una diferencia con RNF-09.
  - Sin enlace de recuperar contraseña en el registro repetido. No hubo tiempo.
  - Sin comprobar la firma real del archivo. Demasiado trabajo para un proyecto de clase. Se comprueban extensión y tamaño.
- Ninguna de estas novedades se ha visto en la aplicación real.
