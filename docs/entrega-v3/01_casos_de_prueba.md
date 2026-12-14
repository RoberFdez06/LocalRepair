# Bloque 1. Estrategia y casos de prueba

## 1. Funcionalidades elegidas

Se eligieron cuatro funcionalidades con reglas de negocio claras y con riesgo real si fallan.

| Funcionalidad | Requisitos | Por qué se eligió |
|---|---|---|
| F1. Inicio de sesión y control de acceso | RF-02, RNF-01, RNF-03 | Es la puerta de la aplicación. Un fallo aquí afecta a todos los datos. |
| F2. Revisión de licencias de los técnicos | RN-01, CU-21 | Decide quién puede emitir presupuestos. Hay concurrencia entre administradores y una transacción con tres escrituras. |
| F3. Pago en dos partes y liberación | RN-03 | Mueve dinero. Tiene plazos, estados y reembolsos. |
| F4. Asistente de IA y su auditoría | RF-19, RF-21, RF-22, RF-27, RNF-02, RNF-14 | Depende de un servicio externo que puede fallar y guarda datos que no deben ser personales. |

Se añadieron también viviendas (RF-04) porque exige que cada cliente solo toque lo suyo.

## 2. Reglas de negocio y comportamientos esperados

**F1. Inicio de sesión**
- Correo y contraseña obligatorios. El correo debe tener formato válido y se normaliza a minúsculas sin espacios.
- Correo desconocido y contraseña mala dan el mismo mensaje, para no revelar qué cuentas existen.
- Una cuenta inactiva o bloqueada no entra aunque la contraseña sea correcta.
- Contraseñas con BCrypt. Máximo 71 bytes, que es el límite de BCrypt.
- Nuevo en esta entrega: 5 fallos seguidos bloquean ese correo 5 minutos. Un acierto reinicia la cuenta.

**F2. Revisión de licencias**
- Solo el administrador aprueba o rechaza. Solo se revisa una acreditación PENDIENTE.
- Rechazar exige un motivo de 200 caracteres como máximo.
- Estado, auditoría y aviso al técnico van en una sola transacción. Si algo falla, no queda nada a medias.
- Si dos administradores revisan a la vez, el segundo no pisa al primero.
- Un técnico no puede pedir dos veces la misma acreditación ni pedirla si ya está validada.

**F3. Pago en dos partes**
- Al empezar la obra, el técnico recibe la mitad de su parte. El resto se libera con la conformidad del cliente.
- Si el cliente no dice nada, el resto se libera a los 4 días de terminar la obra, y solo si el pago sigue retenido.
- No se libera dos veces. Con la obra empezada el cliente no puede cancelar.

**F4. Asistente de IA**
- El triaje es del cliente. ServiBot y la redacción del presupuesto son del profesional.
- Si la IA no responde, no se guarda nada en la auditoría y la app sigue en modo manual.
- La auditoría no guarda el texto del usuario, solo un resumen con la longitud.
- Si falla el guardado de la auditoría, el usuario recibe igualmente la respuesta de la IA.
- La respuesta guardada se recorta a 4000 caracteres. Las preguntas a ServiBot admiten 1000.
- La tasa de aceptación refleja lo que decide el usuario. Sin decisión no cuenta como aceptada.

## 3. Tabla de casos de prueba

Tipo: P positiva, N negativa, L límite. Todas las pruebas están en `src/test/java/com/localrepair/` y pasan en la última ejecución.

| ID | Funcionalidad | Tipo | Entrada o situación | Resultado esperado | Prueba automática |
|---|---|---|---|---|---|
| CP01 | Inicio de sesión | P | Correo y contraseña correctos | Se abre sesión con el perfil completo | `AuthServiceTest.loginCorrectoIniciaSesionConElPerfilCompleto` |
| CP02 | Inicio de sesión | L | Correo con espacios y mayúsculas | Se normaliza y entra | `AuthServiceTest.emailConEspaciosYMayusculasSeNormalizaAlEntrar` |
| CP03 | Inicio de sesión | N | Correo vacío o nulo | Se pide rellenar los datos | `AuthServiceTest.loginConEmailVacioONuloPideLosDatos` |
| CP04 | Inicio de sesión | N | Correo mal formado | Se rechaza por validación | `AuthServiceTest.loginConEmailMalFormadoSeRechazaPorValidacion` |
| CP05 | Inicio de sesión | N | Texto de inyección SQL en el correo | Se rechaza y no se abre sesión | `AuthServiceTest.loginConInyeccionSqlNuncaAbreSesion` |
| CP06 | Inicio de sesión | N | Correo inexistente y contraseña mala | Mismo mensaje en los dos casos | `AuthServiceTest.usuarioInexistenteYPasswordErroneaDanElMismoMensaje` |
| CP07 | Inicio de sesión | L | 4 fallos seguidos y luego el acierto | Entra | `AuthServiceTest.cuatroFallosSeguidosNoBloquean` |
| CP08 | Inicio de sesión | N | 5 fallos y el sexto intento con la clave correcta | Rechazado por «Demasiados intentos» | `AuthServiceTest.trasCincoFallosElSextoIntentoSeRechazaAunqueLaClaveSeaCorrecta` |
| CP09 | Inicio de sesión | L | Pasan 5 minutos y 1 segundo del bloqueo | Vuelve a entrar | `AuthServiceTest.elBloqueoSeLevantaCuandoPasaElTiempo` |
| CP10 | Inicio de sesión | N | Correo que no existe repetido 5 veces | Se limita igual y no delata que no existe | `AuthServiceTest.unCorreoQueNoExisteSeLimitaIgualYNoDelataQueNoEstaRegistrado` |
| CP11 | Registro | N | Registrar un correo ya usado | Se informa del duplicado | `AuthServiceTest.registroConEmailDuplicadoLanzaDuplicateKey` |
| CP12 | Registro | N | Mismo correo, pero la base lo detecta al guardar | Rollback y mensaje de duplicado | `AuthServiceTest.duplicadoDetectadoPorLaBaseDeDatosHaceRollback` y `IntegracionMySqlTest.dosUsuariosConElMismoCorreoSeRechazanPorLaClaveUnicaDeMySql` |
| CP13 | Viviendas | P | Crear vivienda con espacios sobrantes | Se guarda recortada y a nombre del cliente de la sesión | `ViviendaServiceMockitoTest.crearRecortaLosEspaciosYLaDejaEnNombreDelClienteDeLaSesion` |
| CP14 | Viviendas | N | Código postal en blanco | Se rechaza sin tocar la base | `ViviendaServiceMockitoTest.crearConCodigoPostalEnBlancoSeRechazaAntesDeTocarLaBase` |
| CP15 | Viviendas | N | Editar o borrar la vivienda de otro cliente | Acceso denegado y no se modifica | `ViviendaServiceMockitoTest.unClienteNoPuedeEditarLaViviendaDeOtro` y `.unClienteNoPuedeEliminarLaViviendaDeOtro` |
| CP16 | Viviendas | L | Editar una vivienda que ya no existe | No encontrada, sin actualizar | `ViviendaServiceMockitoTest.editarUnaViviendaQueYaNoExisteNoLlegaAActualizar` |
| CP17 | Revisión de licencias | P | Aprobar una acreditación pendiente | Queda validada con auditoría y aviso, en una transacción | `AcreditacionRevisionMockitoTest.aprobarValidaLaLicenciaDejaAuditoriaYAvisaAlProfesionalEnUnaSolaTransaccion` |
| CP18 | Revisión de licencias | N | Otro administrador la revisó a la vez | No se pisa su decisión, rollback y sin aviso doble | `AcreditacionRevisionMockitoTest.siOtroAdministradorLaRevisoALaVezNoSePisaSuDecisionNiSeAvisaDosVeces` |
| CP19 | Revisión de licencias | N | Rechazar sin motivo o con motivo en blanco | Se rechaza sin tocar la base | `AcreditacionRevisionMockitoTest.rechazarExigeMotivoYLoRechazaEnBlancoSinTocarLaBase` |
| CP20 | Revisión de licencias | L | Motivo de 200 y de 201 caracteres | El de 200 pasa y el de 201 no | `AcreditacionReenvioTest.motivoDemasiadoLargoNoSePermite` |
| CP21 | Revisión de licencias | N | Falla el aviso a mitad de la transacción | Rollback y error sin detalles internos | `AcreditacionRevisionMockitoTest.siFallaLaNotificacionTodoSeDeshaceYElErrorNoFiltraDetallesInternos` |
| CP22 | Pago | P | El cliente da su conformidad | El pago se libera y la obra pasa a PAGADO | `PagoServiceTest.conformidadLiberaElPagoYPasaAPagado` |
| CP23 | Pago | N | Conformidad dos veces | Se rechaza la segunda, no se libera dos veces | `PagoServiceTest.conformidadDosVecesNoLiberaDosVeces` |
| CP24 | Pago | L | Obra terminada hace 4 días más uno, y otra hace 4 días menos uno | Solo se libera la primera, y solo si el pago está retenido | `PagoServiceTest.liberacionAutomaticaSoloConPagoRetenidoYPasadoElPlazo` y `.liberacionAutomaticaNoTocaObrasSinPagoORecientes` |
| CP25 | Asistente de IA | N | La IA no responde | No se guarda auditoría y se sigue en modo manual | `AsistenteServiceMockitoTest.siLaIANoEstaDisponibleNoSeGuardaNadaEnLaAuditoria` |
| CP26 | Asistente de IA | N | Respuesta de la IA incompleta o con formato roto | Error controlado, nunca `NullPointerException` | `AIServiceClientTest.unaRespuestaIncompletaOMalformadaDejaSeguirEnModoManual` (12 variantes) |
| CP27 | Asistente de IA | L | Respuesta de 9000 caracteres | Se guarda recortada a 4000 | `AsistenteServiceMockitoTest.laRespuestaMuyLargaSeRecortaAntesDeGuardarla` |
| CP28 | Asistente de IA | N | Notas con nombre, teléfono y dirección | La auditoría no contiene ningún dato personal | `AsistenteServiceMockitoTest.laAuditoriaNoGuardaElTextoDelUsuarioSoloUnResumen` |
| CP29 | Asistente de IA | P | Tres sugerencias: una aceptada, una descartada y una sin decidir | Tasa de aceptación del 33 % | `AceptacionIATest.laTasaSigueLasDecisionesDelUsuario` y `IntegracionMySqlTest.laTasaDeAceptacionSeCalculaEnMySqlSegunLasDecisiones` |
| CP30 | Asistente de IA | N | URL de la IA sin HTTPS | No se envía nada ni la clave | `AIServiceClientTest.sinHttpsLaIANoSeUsaNiSeEnviaLaClave` |

El enunciado pide al menos 8 casos. Hay 30, con tipos positivo, negativo y límite en cada funcionalidad.

## 4. Casos que propuso la IA

Se pidió al asistente que, dado el código de cada servicio y las reglas de arriba, propusiera casos que no estuvieran ya cubiertos. Propuso 12. Cada uno se revisó contra el código antes de decidir.

| Caso propuesto | Decisión | Motivo |
|---|---|---|
| Fallos de login por correo y no por IP | Aceptado | Es una app de escritorio sin IP. Se cuenta por correo. Es CP07 a CP10. |
| Un correo inexistente también debe limitarse | Aceptado | Si solo se limitaran los correos que existen, el bloqueo delataría qué cuentas hay. CP10. |
| Normalizar el correo antes de contar fallos | Aceptado | Sin eso, `ANA@x.com` y `ana@x.com` darían 5 intentos cada una. Prueba `elCorreoSeNormalizaAntesDeContarLosFallos`. |
| Dos administradores revisan la misma licencia | Aceptado, con mock | Un hilo real no es repetible. Se simula que el UPDATE condicional devuelve `false`. CP18. |
| Notificación que falla dentro de la transacción | Aceptado | Comprueba que no queda estado, auditoría o aviso a medias. CP21. |
| La auditoría de IA no guarda texto personal | Aceptado | Es RNF-02. CP28. |
| La tasa de aceptación sin decisiones del usuario | Aceptado | Es el error corregido en el Bloque 3. CP29. |
| Respuesta de la IA con JSON válido pero sin el campo `repuestos` | Aceptado | Es el caso que antes acababa en un `NullPointerException` capturado. CP26. |
| Medir el tiempo de respuesta del login para detectar enumeración por temporización | Descartado | Una prueba con tiempos no es repetible y daría falsos fallos. Se anota como limitación en la auditoría. |
| Probar el límite de BCrypt de 72 bytes con emojis | Descartado | Ya existe `AuthServiceTest` con contraseñas largas y con tildes. |
| Probar el SQL del marketplace con filtros combinados | Aplazado | Necesita MySQL con datos. Queda para ampliar la prueba de integración. |
| Pagar con importe negativo | Descartado | El importe sale de un presupuesto ya validado, no de una entrada del usuario. Validado en `Validador.exigirDatosPresupuesto`. |

## 5. Qué no se prueba y por qué

- Las pantallas Swing no tienen pruebas automáticas. Se comprueban a mano. Los botones nuevos de «Me sirve» y «No me sirve» compilan pero no se han visto funcionando en la ventana.
- El SQL de los DAO solo se prueba con la prueba de integración y solo en las partes que se tocaron. El resto se probó a mano contra MySQL en la entrega anterior.
