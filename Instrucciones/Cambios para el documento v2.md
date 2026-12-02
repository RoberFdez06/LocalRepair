# Cambios para el documento de análisis y diseño v2

## 1. Cómo usar este documento

Fecha: 26/11/2026. Actualizado el 02/12/2026 con las pantallas programadas ese día. Ver 12.10 y 12.13 a 12.16.

Compara el documento v1 de esta carpeta con la aplicación. El v1 no se ha modificado.

Sale de una revisión en cuatro partes. Funcionales, casos de uso, datos y calidad. Se hizo leyendo el código y no usando la aplicación.

- Las rutas de Java parten de `src/main/java/com/localrepair/`. Las demás parten de la raíz del proyecto.
- Donde pone `Motivo: pendiente de confirmar`, Roberto ya contestó el 30/11/2026 en la sección 9. Si allí dice Sí, el posible motivo es el motivo bueno. Si dice Cambiar, se programó otra cosa y está en la sección 12.
- Los números de motivo remiten a la lista de la sección 9.

## 2. Resumen

### Recuento por informe

| Informe | Cumple | Parcial | No cumple | Cambiado | Añadido | No comprobado |
|---|---|---|---|---|---|---|
| A. Secciones 1.1 a 1.3, alcance y reglas | 59 | 11 | 2 | 9 | - | 2 puntos apuntados fuera del recuento |
| B. Casos de uso y casos límite | 102 | 13 | 2 | 9 | - | 0 |
| C. Datos, arquitectura y clases | 21 | 4 | 2 | 18 | 1 | 0 |
| D. Calidad, restricciones, interfaz, tecnologías e IA | 30 | 13 | 0 | 9 | - | 2 |
| D. Entregables | 6 | 3 | 1 | - | - | - |

Un mismo fallo puede contar en varios informes. En las secciones siguientes se explica una sola vez.

### Fallos más graves

El orden es un criterio de esta revisión. El v1 no lo fija.

1. La pantalla de categorías y comisiones se programó y ya existe. Ver 12.10. CU-22 y RF-29.
2. La pantalla de mensajería se programó el 02/12/2026. RF-31. Ver 12.16. Los contadores y la entrada del técnico antes de ser aceptado se hicieron después. Ver 12.21.
3. La pantalla para cambiar la fecha de una cita se programó el 02/12/2026. RF-10, RF-18 y CU-11. Ver 12.15. Sus límites se arreglaron después. Ver 12.22.
4. Los técnicos recomendados enseñan una distancia en km que no se calcula. Son valores fijos. CU-18. La tasa de éxito ya es real. Ver 12.6.
5. La aceptación de las respuestas de la IA nunca se registra. RF-27. Ver sección 14.
6. Faltaba el diagrama entidad relación de la sección 1.9.5. Ya está hecho en `docs/modelo-datos/diagrama-er.png`. Ver 12.24. Sigue sin diagrama de clases.
7. La cobertura de pruebas del 80 % no se mide. RNF-09.
8. La optimización O1 no tiene una medición que se pueda demostrar.
9. El README describe clases y pantallas que no existen.
10. Cambiar contraseña y Mi perfil del cliente se programaron el 02/12/2026. RF-03. Ver 12.13 y 12.14. El administrador sigue sin pantalla de perfil.
11. No se guarda la hora de cada cambio de estado de la obra. CU-16.
12. La zona del profesional ya se aplica al aviso de avería nueva. Ver 12.5. También se comprueba al emitir un presupuesto. CU-14. Ver 12.12.
13. El NIF ya existe en el registro. Ver 12.1.

### Diferencias entre informes

Se comprobaron en el código.

| Tema | Qué es correcto |
|---|---|
| Líneas de los métodos de categorías en `controllers/AdminController.java` | Son las líneas 97 a 109 que da el informe A. Las del informe B son erróneas |
| Línea de `reprogramar` en `controllers/ClienteController.java` | Es la línea 202. La 312 del informe B es errónea |
| Tasa de éxito del matching | Los informes A y D coinciden en el fondo. Los puntos de éxito salen de las cancelaciones de la semana. `services/MatchingService.java:104-105` |
| Resumen del informe D | La sección 1.10 tiene 6 puntos que cumplen y no 7. El total es 30 y no 31 |
| CU-25 cumple y RF-27 es parcial | Las dos cosas son ciertas. El panel y el registro se ven. La métrica de aceptación no se rellena |
| RF-13 cumple y V-08 es parcial | Las dos cosas son ciertas. Se filtra por código postal. El radio en km no filtra |
| CU-05, CU-14, CU-21 y CU-23 cumplen en general | Algunos de sus pasos son parciales o han cambiado. Están en las secciones 3 y 4 |
| Ficha Ver detalle | Dos informes la daban sin guardar en el historial. Ya está en el commit e1e5caf |

## 3. No cumplido o cumplido a medias

### Requisitos funcionales

#### 3.1 RF-03 Gestionar perfil de usuario

- Estado: cumple en lo principal desde el 02/12/2026. Falta el perfil del administrador.
- Pide: consultar y cambiar datos, contacto y preferencias.
- Hecho el 02/12/2026: Mi perfil del cliente y Cambiar contraseña para los tres roles. Ver 12.13 y 12.14. Falta: el administrador no tiene pantalla de perfil. El profesional sí tiene pantalla y el tema claro u oscuro funciona.
- Evidencia: `services/UsuarioService.java:41-95`, `views/cliente/PanelDashboard.java:130`, `controllers/GeneralController.java:30`, `controllers/AuthController.java:30`.

#### 3.2 RF-10, RF-18 y CU-11 Reprogramar una cita

- Estado: cumple con límites desde el 02/12/2026.
- Pide: cancelar o cambiar la fecha de una cita. Para cliente y profesional.
- Hecho el 02/12/2026: cancelar funciona y reprogramar tiene pantalla con el botón Cambiar fecha. Ver 12.15. Falta: el técnico no puede dar causa justificada al reprogramar y las franjas son de 1 hora. La revisión de cancelaciones justificadas por el administrador sí existe.
- Evidencia: `services/CancelacionService.java:176-225`, `controllers/ClienteController.java:202`, `controllers/ProfesionalController.java:220`.

#### 3.3 RF-27 Auditoría de la IA

También afecta al punto de auditoría de IA del alcance 1.2.3.

- Estado: parcial.
- Pide: guardar prompts, respuestas, tasa de aceptación y satisfacción.
- Falta: la aceptación vale siempre el valor por defecto porque nadie llama a `actualizarAceptado`. No hay métrica de satisfacción. El matching no se audita. Se guarda un resumen y no el texto.
- Tamaño: pequeño para la aceptación. El resto sin estimar.
- Evidencia: `services/AsistenteService.java:79-90`, `repository/jdbc/AuditoriaIADAOJdbc.java:89-90`, `views/admin/PanelDashboard.java:186-192`, `docs/entrega-v2/CAMBIOS_V2.md:65` y `:70`.

#### 3.4 RF-29 y CU-22 Categorías y comisiones

También afecta al objetivo específico 4 de la sección 1.2.1.

- Estado: cumple desde la última ronda. Antes no tenía pantalla.
- Pide: crear, cambiar y borrar categorías. Fijar licencia y porcentaje de comisión.
- Hecho: `views/admin/PanelCategorias.java` y la opción Categorías en el menú del administrador. Ver 12.10. Antes las categorías solo venían de la carga inicial.
- Falta: nada de lo que pide el v1.
- Evidencia: `services/CategoriaService.java`, `views/admin/PanelCategorias.java`, `views/admin/PanelesAdmin.java:13-18`, `controllers/AdminController.java:97-109`, `db/seeds/01_categorias.sql`.

#### 3.5 RF-31 Mensajería entre cliente y profesional

- Estado: cumple con pendientes desde el 02/12/2026.
- Pide: un chat ligado a una solicitud.
- Hecho el 02/12/2026: hay diálogo de mensajes en Mis solicitudes y en Mis obras. Ver 12.16. Falta decidir cómo entra el técnico antes de ser aceptado. No hay contador de no leídos ni refresco automático.
- Evidencia: `services/MensajeriaService.java`, `controllers/GeneralController.java`, `views/components/DialogoMensajes.java`.

#### 3.6 RF-32 Archivos y adjuntos

- Estado: parcial.
- Pide: validar formato y tamaño y guardar fotos, comprobantes de pago y licencias.
- Falta: no se guardan archivos de comprobante de pago. Fotos y licencias sí.
- Tamaño: pequeño. También se puede aceptar como cambio.
- Evidencia: `util/FileManager.java:22` y `:76-87`, `services/SolicitudService.java:197-215`, `services/AcreditacionService.java:71`.

#### 3.7 RF-33 Recuperación y verificación de cuenta

- Estado: cumple como simulación. Cambió en la última ronda.
- Pide: contraseña olvidada, códigos temporales y verificar correo o teléfono.
- Hecho: la recuperación usa un código de 30 minutos. Al registrarse se piden dos códigos, uno de correo y otro de SMS. Los dos son simulados. Ver 12.2.
- Motivo: decisión de Roberto, motivo 8.
- Posible motivo: no hay servidor de correo ni de SMS real. No se envía nada de verdad.
- Falta: el envío real. Está fuera de alcance práctico.
- Evidencia: `services/RecuperacionService.java:51-117`, `services/VerificacionService.java`, `views/components/VentanaMensajesSimulados.java`.

### Requisitos no funcionales

#### 3.8 RNF-02 Datos enviados a la IA

- Estado: parcial.
- Pide: quitar o disimular los datos personales antes de enviar.
- Falta: se quitan correo, teléfono, DNI, direcciones y códigos postales. Un nombre propio escrito en la descripción no se quita.
- Tamaño: pequeño si se acepta como límite y se documenta.
- Evidencia: `services/ai/AIServiceClient.java:75`, `services/AsistenteService.java:85`, `docs/entrega-v2/CAMBIOS_V2.md:65`.

#### 3.9 RNF-09 el primero, cobertura de pruebas

También afecta al objetivo específico 5 y a la fila de JUnit de la sección 1.11.

- Estado: parcial.
- Pide: 80 % de cobertura en los servicios y pruebas de los flujos críticos.
- Falta: el 26/11/2026 había 23 clases de prueba y 254 pruebas. Los informes de surefire del 02/12/2026 suman 401 pruebas sin fallos ni errores según la última ejecución. Los flujos críticos tienen pruebas. El porcentaje no se mide porque el `pom.xml` no tiene JaCoCo. El README lo deja para más adelante. No hay pruebas de controladores ni de acceso a datos.
- Sin pruebas propias el 26/11/2026: AcreditacionService, AdminService, AsistenteService, AuditoriaIAService, NotificacionService, PdfService, ViviendaService, AIServiceClient, AIServiceFactory y AsistenteIAManual.
- Tamaño: pequeño para añadir JaCoCo. Medio para llegar al 80 %.
- Evidencia: `pom.xml`, `README.md:262`, `src/test/`.

#### 3.10 RNF-10 Registro sin datos sensibles

- Estado: parcial.
- Pide: logs estructurados sin contraseñas, códigos ni datos personales.
- Falta: el log principal no tiene correos. El buzón simulado `logs/correo_simulado.txt` guarda el correo y el código en claro. El archivo no se sube al repositorio. El log es texto plano y no estructurado.
- Tamaño: pequeño. Documentarlo como simulación u ocultar el correo.
- Evidencia: `services/RecuperacionService.java:35` y `:113`.

#### 3.11 RNF-13 Teclado y accesibilidad

- Estado: parcial.
- Pide: usar los formularios con Tab, Enter y Esc y tener buen contraste.
- Falta: Enter funciona en acceso, registro, recuperación, valorar y viviendas. Esc solo cierra la ficha de la solicitud y la galería. El contraste no se ha comprobado.
- Tamaño: pequeño.
- Evidencia: `views/cliente/DialogoFichaSolicitud.java`, `views/components/GaleriaFotos.java`.

### Casos de uso y reglas

#### 3.12 CU-05 paso 10, precondición de CU-14 y V-08 La zona

- Estado: parcial. Mejoró en la última ronda.
- Pide: avisar a los técnicos de la categoría y de la zona. Presupuestar solo averías de la zona. Filtrar el marketplace por la zona.
- Hecho: el aviso de avería nueva solo llega a técnicos de la zona. Compara los 3 primeros dígitos del código postal, como el marketplace. Un técnico sin código postal base recibe el aviso. Ver 12.5.
- Falta: el servicio admite también solicitudes ya presupuestadas. El radio en km no filtra. En el marketplace solo se envía el código postal a la consulta. Categoría y urgencia se filtran en memoria.
- Tamaño: pequeño para aplicar el código postal al presupuestar. Grande para un radio real sin coordenadas.
- Evidencia: `services/SolicitudService.java:249-310`, `services/PresupuestoService.java:246-251`, `views/profesional/PanelMarketplace.java:199` y `:335`, `docs/entrega-v2/CAMBIOS_V2.md:48` y `:82`.

#### 3.13 CU-16 paso 5 Historial de estados

- Estado: parcial.
- Pide: guardar cada estado con fecha y hora. También la ubicación si aplica.
- Falta: solo se guarda la fecha del último cambio. No hay tabla de historial. La ubicación no se guarda y el GPS está fuera de alcance. Por eso los pasos de la ficha son aproximados en obras canceladas o en disputa.
- Tamaño: medio.
- Evidencia: `repository/jdbc/SolicitudDAOJdbc.java:280-281`, `db/schema/01_schema.sql`, `docs/registro-ia/registro-uso-ia-implementacion.md` fila IM-35.

#### 3.14 CU-18 y RN-11 Técnicos recomendados

El cambio de fondo del matching está en la sección 4.6.

- Estado: parcial.
- Pide: los 3 técnicos más adecuados por distancia, disponibilidad, puntuación y éxito. El v1 cita la regla RN-11.
- Hecho: el éxito ya sale de los trabajos reales. Ver 12.6.
- Falta: la cercanía se decide por parecido del código postal. RN-11 no está definida con ese nombre en ningún documento del v2.
- Visto al comprobar el código: la pantalla dice Distancia aproximada en km. Ese número es fijo según el código postal. Puede ser 2, 12, 30 o 50. No se mide ninguna distancia.
- Tamaño: pequeño para documentar la regla. El texto de la distancia está sin estimar.
- Evidencia: `services/MatchingService.java:81-96` y `:111-112`, `views/cliente/PanelComparador.java:175` y `:198`, `docs/entrega-v2/CAMBIOS_V2.md:66`.

#### 3.15 CU-21 E-01 Archivo corrupto

- Estado: parcial.
- Pide: informar al administrador y dejar pedir el reenvío.
- Falta: sale el mensaje. No hay botón para pedir el reenvío.
- Tamaño: pequeño.
- Evidencia: `views/admin/PanelAcreditaciones.java:111`.

#### 3.16 RN-09 Disputas, citada en CU-24

- Estado: parcial.
- Pide: el v1 cita RN-09 pero no la define.
- Falta: el comportamiento está hecho y documentado pero no se llama RN-09.
- Tamaño: pequeño. Es de documento.
- Evidencia: `services/PagoService.java:181-262`, `services/DisputaService.java`, `docs/entrega-v2/CAMBIOS_V2.md:32`.

### Casos límite de la sección 1.8

#### 3.17 Botón desactivado con campos vacíos

- Estado: parcial.
- Pide: no activar el botón hasta tener lo mínimo.
- Falta: se cumple al publicar una avería. En Emitir presupuesto el botón está activo aunque falten las horas y avisa al enviar.
- Tamaño: pequeño.
- Evidencia: `views/cliente/PanelNuevaSolicitud.java:537`, `views/profesional/FormularioPresupuesto.java:420`.

#### 3.18 Aviso con la lista de campos que faltan

- Estado: parcial.
- Pide: una ventana con la lista exacta de campos pendientes.
- Falta: la ventana no da esa lista.
- Tamaño: pequeño.
- Evidencia: `views/cliente/PanelNuevaSolicitud.java:455`.

#### 3.19 Archivo de más de 10 MB

- Estado: parcial.
- Pide: avisar del límite, ofrecer otro archivo y descartarlo.
- Falta: el tamaño solo se comprueba al publicar y no al elegir el archivo.
- Tamaño: pequeño.
- Evidencia: `util/FileManager.java:47-52`, `views/cliente/PanelNuevaSolicitud.java:575-587`.

#### 3.20 NIF o CIF repetido

También afecta a la pantalla V-02.

- Estado: cumple desde la última ronda.
- Pide: no dejar registrar dos veces el mismo NIF o CIF.
- Hecho: el registro pide NIF a cliente y técnico. Vale DNI, NIE o CIF con dígito de control. La columna `usuarios.nif` es única. Ver 12.1. La pantalla de registro no se ha visto en la aplicación real.
- Motivo: decisión de Roberto, motivo 29.
- Posible motivo: sin el campo no se podía cumplir el caso límite del v1.
- Evidencia: `util/Validador.java:27-50`, `views/auth/VistaRegistro.java`, `db/actualizaciones/01_usuarios_nif.sql`.

#### 3.21 Recurso que ya no existe y acceso denegado

- Estado: parcial. Son dos puntos del informe B.
- Pide: quitar el elemento de la lista y refrescar. Volver al panel principal tras un acceso denegado.
- Falta: el resultado que reciben las vistas pierde el tipo de error. Por eso no refrescan ni vuelven al panel. Solo la cuenta suspendida cierra la sesión.
- Tamaño: medio para refrescar. Pequeño para volver al panel.
- Evidencia: `controllers/Resultado.java:39-46`, `security/Rbac.java:26-28`.

#### 3.22 Reintentar tras un fallo de base de datos

- Estado: parcial.
- Pide: una pantalla de error con botón de reintento.
- Falta: solo el marketplace lo ofrece. El rollback sí funciona.
- Tamaño: medio.
- Evidencia: `views/profesional/PanelMarketplace.java:271-272`.

### Datos, arquitectura y clases

#### 3.23 Sección 1.9.4 Cliente y Vivienda

- Estado: parcial.
- Pide: cada cliente tiene al menos una vivienda.
- Falta: solo se exige al publicar una avería. Se pueden borrar todas las viviendas sin solicitudes.
- Tamaño: pequeño. Cambiar el v2 a cero o más. La otra opción es exigirla en el registro y no dejar borrar la última.
- Evidencia: `db/schema/01_schema.sql:42`, `services/SolicitudService.java:91-93`, `services/ViviendaService.java:52-61`.

#### 3.24 Sección 1.9.5 Diagramas

- Estado: no cumple.
- Pide: diagrama entidad relación. El proyecto también reserva carpetas para el diagrama de clases.
- Falta: `docs/uml` y `docs/modelo-datos` solo tienen un archivo vacío. La base tiene 18 tablas.
- Tamaño: pequeño para el diagrama entidad relación. Medio para los dos.
- Evidencia: `docs/uml/.gitkeep`, `docs/modelo-datos/.gitkeep`.

#### 3.25 Sección 1.9.7 Lógica de negocio solo en servicios

- Estado: parcial.
- Pide: toda la lógica en `services`.
- Falta: tres vistas recalculan la mano de obra. Las vistas repiten el mínimo de fotos, el umbral de RN-04 y la regla de acreditación. Un controlador comprueba el rol. Los datos de demo escriben por los DAO y se saltan reglas. No hay agujero de seguridad porque los servicios vuelven a validar.
- Tamaño: pequeño. El servicio puede devolver los datos ya calculados.
- Evidencia: `views/cliente/PanelComparador.java:229`, `views/cliente/PanelReservaCita.java:177`, `views/components/TarjetaPresupuesto.java:92`, `views/cliente/PanelNuevaSolicitud.java:68`, `views/admin/ExpedienteCuenta.java:225`, `views/profesional/PanelMarketplace.java:427`, `controllers/ProfesionalController.java:230`, `util/DatosDemo.java:15-26`.

#### 3.26 Sección 1.9.8 Clase Usuario

- Estado: parcial.
- Pide: un método `validarPassword` en el modelo.
- Falta: el modelo no lo tiene. La comprobación de BCrypt está en `AuthService`. El método `validarPassword` de ese servicio solo revisa el formato.
- Motivo: pendiente de confirmar.
- Posible motivo: dejar BCrypt y la seguridad en los servicios. Motivo 22 de la sección 9.
- Tamaño: pequeño, o anotarlo en el v2.
- Evidencia: `models/Usuario.java:7-14`, `services/AuthService.java:212`.

#### 3.27 Sección 1.9.8 Clase Cliente

- Estado: parcial.
- Pide: gestionar las viviendas del cliente desde el modelo.
- Falta: `agregarVivienda` y `obtenerViviendaPorId` existen pero nadie los llama. La lista nunca se rellena. Las viviendas se leen con el DAO.
- Tamaño: pequeño.
- Evidencia: `models/Cliente.java:7-15`.

### Interfaz

#### 3.28 Sección 1.10 Colores y temas

- Estado: parcial.
- Pide: tema Dark Slate con sus cuatro colores y un archivo `FlatLaf.properties`.
- Falta: hay dos archivos con otro nombre, `LocalRepair.properties` y `LocalRepairDark.properties`. La aplicación arranca en claro. En oscuro el fondo de componentes es `#0F172A` y el de tablas `#1E293B`. El verde que se ve es `#059669` o `#34D399` y no `#10B981`.
- Motivo: pendiente de confirmar.
- Posible motivo: las capturas de diseño son claras. Motivo 28 de la sección 9.
- Tamaño: pequeño. Es de documento.
- Evidencia: `src/main/resources/themes/LocalRepairDark.properties:2-7`, `src/main/resources/themes/LocalRepair.properties:2-8`, `views/components/Tema.java:19-20`, `App.java:62`.

#### 3.29 V-14 Analítica e IA

- Estado: cumple desde la última ronda.
- Pide: lo que enseña la captura, con selector de 30 días o 6 meses y gráfico mensual.
- Hecho: selector de 30 días y 6 meses, porcentaje frente al periodo anterior y gráfico de facturación de 6 meses. Ver 12.8.
- Falta: la tasa de aceptación de la IA no cambia nunca. Ver sección 14.
- Motivo: decisión de Roberto, motivo 31.
- Posible motivo: acercar el panel a la captura V-14.
- Tamaño: medio.
- Evidencia: `views/admin/PanelDashboard.java`, `views/admin/GraficoFacturacion.java`, `services/PeriodosDashboard.java`.

### Tecnologías y registro de IA del v1

#### 3.30 Sección 1.11 Docker y Portainer

- Estado: parcial.
- Pide: Docker con Portainer.
- Falta: el archivo de Docker solo levanta MySQL. No hay Portainer.
- Motivo: pendiente de confirmar.
- Posible motivo: con un solo contenedor no hace falta. Motivo 32 de la sección 9.
- Tamaño: pequeño.
- Evidencia: `docker/docker-compose.yml`, `README.md:120`.

#### 3.31 Sección 1.12 Registro de IA

- Estado: parcial.
- Pide: un registro cierto de las intervenciones.
- Falta: la fila IA-02 dice que se formalizaron RN-05 a RN-11. Solo existen RN-05 y RN-07 definidas durante la implementación. La fila IA-07 habla de un `FlatLaf.properties` que no existe. La fila IA-08 es cierta.
- Tamaño: sin estimar. Es corregir texto.
- Evidencia: sección 1.12 del v1, `docs/entrega-v2/CAMBIOS_V2.md:18-32`.

#### 3.32 Sección 1.13.1 Tareas útiles

- Estado: parcial.
- Pide: una evaluación cierta.
- Falta: dice que hay un diagrama entidad relación en Mermaid y la sección 1.9.5 está en blanco. Cita `FlatLaf.properties`. El resto es cierto.
- Tamaño: sin estimar. Es corregir texto o añadir el diagrama.
- Evidencia: sección 1.13.1 del v1.

#### 3.33 Sección 1.13.4 Decisiones propias

- Estado: parcial.
- Pide: las decisiones tomadas por el autor.
- Falta: al conjunto de tecnologías hay que sumar Maven, OpenPDF y la librería de BCrypt. El bloqueo de filas se usa en más DAO que el de citas. La limpieza de datos no quita nombres propios.
- Tamaño: sin estimar. Es corregir texto.
- Evidencia: `pom.xml:35-44`, `repository/jdbc/CitaDAOJdbc.java:42`, `repository/jdbc/PresupuestoDAOJdbc.java:86`, `repository/jdbc/SolicitudDAOJdbc.java:85`.

#### 3.34 Sección 1.13.5 Cambios en el diseño

- Estado: parcial.
- Pide: contar cómo cambió el diseño.
- Falta: dice que se pasó de 24 a 32 requisitos y los numera de RF-25 a RF-32. El catálogo tiene 33 y los números no coinciden. Lo de la latencia ya es cierto. La aceptación no se rellena.
- Tamaño: sin estimar. Es corregir texto.
- Evidencia: sección 1.3 y sección 1.13.5 del v1.

## 4. Cambiado respecto al v1

### 4.1 Nombre del proyecto, sección 1.1

- El v1 decía: ChapuApp.
- La aplicación: se llama LocalRepair.
- Motivo: pendiente de confirmar.
- Posible motivo: el diseño de pantallas ya usaba LocalRepair y el v1 usa `com.localrepair` en la sección 1.12. Motivo 1 de la sección 9.
- Evidencia: `pom.xml`.

### 4.2 Fotos obligatorias, RF-05, CU-05 paso 3 y E-02, alcance 1.2.3 y V-04

- El v1 decía: título y descripción obligatorios. Las fotos eran un adjunto más.
- La aplicación: exige al menos 2 fotos JPG o PNG. Un PDF se puede adjuntar pero no cuenta. El aviso de avería nueva solo llega a técnicos de la zona.
- Decisión de Roberto del 16/11/2026. La fuente no explica por qué. Fuentes `docs/entrega-v2/CAMBIOS_V2.md:34` y `docs/SUPERVISION.md` punto P1.
- Dos fotos obligatorias. Motivo confirmado por Roberto, motivo 2.
- Posible motivo: que el técnico vea la avería antes de dar precio. Motivo 2 de la sección 9.
- Aviso por zona. Roberto no aceptó el aviso sin zona en el motivo 3 y se cambió. Ver 12.5.
- Posible motivo: CU-05 pide avisar a técnicos de la categoría y la zona.
- Evidencia: `services/SolicitudService.java:267-298`.

### 4.3 Zona de cobertura, RF-12, CU-12 y alcance 1.2.3

- El v1 decía: códigos postales o radio en km.
- La aplicación: usa un solo código postal base y compara los 3 primeros dígitos. El radio se guarda pero no filtra. El aviso de avería nueva, el marketplace y la emisión de presupuestos usan este criterio. Ver 12.12.
- Motivo escrito: no hay coordenadas y la geolocalización está fuera de alcance. El radio se guarda para una versión futura.
- Evidencia: `services/UsuarioService.java:73-81`, `services/SolicitudService.java`, `docs/entrega-v2/CAMBIOS_V2.md:48` y `:82`.

### 4.4 Estados de la obra, RF-17, CU-16 paso 3 y V-11

- El v1 decía: RF-17 usa ACEPTADO al principio y COBRADO al final.
- La aplicación: empieza en CITA_CONFIRMADA y acaba en PAGADO. El técnico solo avanza hasta FINALIZADO. PAGADO llega con la conformidad del cliente o solo a los 4 días. Antes eran 7. Ver 12.4.
- Motivo de PAGADO escrito: RF-17 y CU-16 se contradecían y la base usa PAGADO. `docs/entrega-v2/CAMBIOS_V2.md:9`.
- Quitar ACEPTADO. Motivo: pendiente de confirmar.
- Posible motivo: ACEPTADO es un estado del presupuesto y CU-16 y la base usan CITA_CONFIRMADA. Motivo 4 de la sección 9, confirmado por Roberto.
- Cierre por el cliente. Motivo escrito en `docs/entrega-v2/CAMBIOS_V2.md:31`.
- Los 4 días son decisión de Roberto, motivo 5. Piensa que 7 es demasiado.
- Evidencia: `enums/EstadoSolicitud.java`, `models/SolicitudAveria.java:20-27`, `services/EstadoObraService.java:40-115`, `services/PagoService.java`.

### 4.5 Cuenta congelada, CU-23 E-01

- El v1 decía: se puede terminar la obra que esté EN_PROCESO.
- La aplicación: se pueden terminar las obras EN_CAMINO, EN_PROCESO y PENDIENTE_REPUESTO. Una cuenta bloqueada no mueve ninguna.
- Motivo escrito: la fuente cuenta esos tres estados como obras ya empezadas. `docs/entrega-v2/CAMBIOS_V2.md:30`.
- Evidencia: `services/EstadoObraService.java:44-45` y `:91-94`, `services/AgendaService.java:184-189`.

### 4.6 Matching, RF-20, alcance 1.2.3, clase AIServiceClient y sección 1.11

- El v1 decía: la IA recomienda técnicos por cercanía, agenda, valoración y tasa de éxito. `AIServiceClient` tendría `recomendarProfesionales` y se llamaría a una API por HTTP.
- La aplicación: calcula en local con `MatchingService`. Reparte 40 puntos a la cercanía por código postal, 30 a la valoración, 20 a la agenda de 3 días y 10 al éxito real. El éxito sale de los trabajos terminados bien entre todos los cerrados. Cancelar sin justificar o perder una disputa resta. Sin historial son 5 de 10. La cancelación justificada no resta. Devuelve 3 técnicos. El cliente solo los ve y no puede hacer nada con ellos. El cliente HTTP solo hace triaje, redacción y ServiBot con envío síncrono. La configuración de serie usa el simulador y la API real no se ha probado.
- Cálculo local. Motivo confirmado por Roberto en el motivo 6. En el futuro la IA podrá sugerir. Ahora no se implementa.
- Éxito real. Motivo confirmado por Roberto en el motivo 7. Ver 12.6.
- Sigue pendiente la distancia. La pantalla enseña kilómetros fijos por tramo.
- Evidencia: `services/MatchingService.java`, `services/ai/AIServiceClient.java:43-84`, `config/config.properties:9`.

### 4.7 Notificaciones, RF-30 y CU-23 paso 5

- El v1 decía: avisos internos y correo o SMS. La congelación se avisa por correo. También avisos por mensajes recibidos.
- La aplicación: campana interna. El envío externo solo se anota en el log. No hay avisos de mensajes.
- Motivo escrito: el envío real queda fuera de alcance práctico. `docs/entrega-v2/CAMBIOS_V2.md:45` y `:58`.
- Evidencia: `services/NotificacionService.java:31-37`, `views/VentanaPrincipal.java:293-329`, `services/PenalizacionService.java:313-321`.

### 4.8 Recuperar contraseña, CU-03

- El v1 decía: enviar un código temporal seguro.
- La aplicación: genera el código y lo escribe en un buzón simulado. Si el correo no tiene cuenta, avisa de que no existe. Al registrarse también hay verificación simulada con dos códigos. Ver 12.2.
- Motivo confirmado por Roberto en el motivo 8. Es simulado y no se envía nada de verdad. No hay servidor de correo ni de SMS real.
- Evidencia: `views/auth/VistaRecuperar.java`, `controllers/AuthController.java`, `services/VerificacionService.java`, `docs/entrega-v2/CAMBIOS_V2.md:46`.

### 4.9 Bloqueo definitivo, CU-23 FA-02

- El v1 decía: estado BLOQUEADO_DEFINITIVO.
- La aplicación: usa BLOQUEADO.
- Motivo escrito: el v1 se contradecía con la base de datos. `docs/entrega-v2/CAMBIOS_V2.md:10`.
- Evidencia: `views/admin/ExpedienteCuenta.java:280-281`, `services/PenalizacionService.java:148-156`.

### 4.10 Validar texto vacío, sección 1.8

- El v1 decía: `StringUtils.isBlank`.
- La aplicación: usa una clase propia, `Validador`.
- Motivo: pendiente de confirmar.
- Posible motivo: no añadir otra librería. Motivo 17 de la sección 9.
- Evidencia: `util/Validador.java:27`.

### 4.11 Tabla acreditaciones_profesional

- El v1 decía: solo estado y fecha de solicitud.
- La aplicación: añade motivo, administrador y fecha de la revisión.
- Motivo escrito: las columnas son para CU-21, según el comentario del esquema.
- Evidencia: `db/schema/01_schema.sql:62-79`, `docs/entrega-v2/CAMBIOS_V2.md:41`.

### 4.12 Tabla solicitudes_averia

- El v1 decía: sin fecha de actualización y sin índice de marketplace.
- La aplicación: añade `fecha_actualizacion` y `idx_solicitudes_marketplace`.
- Columna nueva. Motivo: pendiente de confirmar.
- Posible motivo: contar los 4 días del pago y el tiempo medio de resolución de RF-26. Motivo 18 de la sección 9.
- Motivo escrito del índice: optimización O3.
- Evidencia: `db/schema/01_schema.sql:99-109`, `docs/entrega-v2/CAMBIOS_V2.md:41`.

### 4.13 Tabla presupuestos y sección 1.9.2

- El v1 decía: `comision_plataforma` descrita como porcentaje. Sin descripción.
- La aplicación: guarda la comisión en euros. Añade `descripcion` y un índice por profesional. Ningún atributo del v1 se ha quitado.
- Motivo escrito de los euros: el v1 la llamaba porcentaje pero la calculaba como importe.
- Motivo escrito de la descripción: guardar el texto del presupuesto, según el comentario del esquema.
- Índice nuevo. Motivo: pendiente de confirmar.
- Posible motivo: acelerar la lista de presupuestos propios. Motivo 19 de la sección 9.
- Evidencia: `db/schema/01_schema.sql:124-143`, `docs/entrega-v2/CAMBIOS_V2.md:13` y `:41`.

### 4.14 Tabla valoraciones

- El v1 decía: sin índice por profesional.
- La aplicación: añade un índice por profesional y fecha.
- Motivo: pendiente de confirmar.
- Posible motivo: leer rápido las últimas valoraciones para RN-04. Motivo 20 de la sección 9.
- Evidencia: `db/schema/01_schema.sql:180`.

### 4.15 Tabla pagos

- El v1 decía: sin importe reembolsado.
- La aplicación: añade `importe_reembolsado`.
- Motivo escrito: la retención parcial de la regla RN-07.
- Evidencia: `db/schema/01_schema.sql:192`, `docs/entrega-v2/CAMBIOS_V2.md:25` y `:41`.

### 4.16 Tabla auditoria_ia

- El v1 decía: sin latencia.
- La aplicación: añade `latencia_ms` y la enseña al administrador.
- Motivo escrito: el v1 hablaba de la latencia pero la tabla no la tenía.
- Evidencia: `db/schema/01_schema.sql:206`, `services/AsistenteService.java:88`, `docs/entrega-v2/CAMBIOS_V2.md:14`.

### 4.17 Transacciones, sección 1.9.7

- El v1 decía: las transacciones se controlan entre el acceso a datos y los servicios.
- La aplicación: las abren y cierran los servicios con `TransaccionUtil`. Los DAO hacen los bloqueos de filas.
- Si una transacción se cierra sin commit se deshace.
- Motivo: pendiente de confirmar. La fuente solo describe la regla.
- Posible motivo: no repetir el mismo código y que ninguna operación quede a medias. Motivo 36 de la sección 9.
- Evidencia: `services/TransaccionUtil.java`, `services/AgendaService.java:90-125`, `docs/entrega-v2/CAMBIOS_V2.md:51`.

### 4.18 Conexión y DAO, sección 1.9.8

- El v1 decía: un `DataSource` con grupo de conexiones. `PresupuestoDAOJdbc` con `guardar` y `obtenerPorId`.
- La aplicación: abre cada conexión con `DriverManager`. Los métodos son `insertar` y `buscarPorId`.
- Motivo escrito de la conexión: es más simple de explicar y basta para un usuario. `docs/EXPLICACION_PROYECTO.md:697-698` y `docs/entrega-v2/CAMBIOS_V2.md:43`.
- Nombres de los métodos. Motivo: pendiente de confirmar.
- Posible motivo: se necesita el identificador creado y `Optional` evita nulos. Motivo 26 de la sección 9.
- Evidencia: `config/Database.java:19`, `repository/PresupuestoDAO.java:14-52`.

### 4.19 Controladores, secciones 1.9.7 y 1.9.8

- El v1 decía: `SolicitudController`, `PresupuestoController`, `AgendaController` y `AdminController`.
- La aplicación: hay `AdminController`, `AuthController`, `ClienteController`, `GeneralController` y `ProfesionalController`. Devuelven un objeto `Resultado`.
- Motivo: pendiente de confirmar. El commit 2551044 no lo explica.
- Posible motivo: que cada vista use un solo controlador. Motivo 21 de la sección 9.
- Evidencia: `controllers/ProfesionalController.java:166`, `views/profesional/FormularioPresupuesto.java`, `views/cliente/PanelReservaCita.java`.

### 4.20 Clase Profesional

- El v1 decía: importes `double` y los métodos `estaActivo` y `actualizarPuntuacionMedia`.
- La aplicación: usa `BigDecimal`. Los dos métodos no se usan. La media se actualiza desde el servicio con el DAO.
- Motivo escrito de `BigDecimal`: precisión con dinero. `docs/entrega-v2/CAMBIOS_V2.md:39`.
- Métodos sin usar. Motivo: pendiente de confirmar.
- Posible motivo: los servicios comparan el estado de la cuenta directamente. Motivo 23 de la sección 9.
- Evidencia: `models/Profesional.java:8-19`, `services/ValoracionService.java:89`.

### 4.21 Clase Presupuesto

- El v1 decía: importes `double`.
- La aplicación: usa `BigDecimal` y añade descripción y fecha de emisión. Mantiene `calcularTotales` y `estaCaducado`. El método `esEditable` de `SolicitudAveria` existe sin usarse.
- Motivo escrito: precisión con dinero.
- Evidencia: `models/Presupuesto.java:10-36`, `models/SolicitudAveria.java:30`, `docs/entrega-v2/CAMBIOS_V2.md:39`.

### 4.22 Clase PresupuestoService

- El v1 decía: tres DAO y `emitirPresupuesto` con un objeto `Presupuesto`.
- La aplicación: usa más dependencias y recibe un `PresupuestoDTO`.
- Motivo: pendiente de confirmar.
- Posible motivo: la vista no monta el modelo y el servicio pone tarifa, caducidad y estado. Motivo 24 de la sección 9.
- Evidencia: `services/PresupuestoService.java:47-71` y `:238`.

### 4.23 Clase PenalizacionService

- El v1 decía: dos DAO y un método sin resultado.
- La aplicación: usa 8 dependencias. El método interno devuelve sí o no. Cuenta las cancelaciones en su tabla y no en el contador. Congela solo si la cuenta sigue activa.
- Motivo escrito de congelar solo si está activa: que una sola evaluación escriba el expediente y los avisos. `docs/entrega-v2/CAMBIOS_V2.md:29`.
- Resto de cambios. Motivo: pendiente de confirmar.
- Posible motivo: necesita guardar el expediente y avisar. Motivo 25 de la sección 9.
- Evidencia: `services/PenalizacionService.java:59-105`, `repository/ProfesionalDAO.java:36`.

### 4.24 V-02 Registro

- El v1 decía: la captura de registro con NIF.
- La aplicación: pide NIF a cliente y técnico. Al técnico le pide también teléfono, tarifa, radio y código postal. Pide dos códigos de verificación antes de crear la cuenta. Ver 12.1 y 12.2.
- Motivo confirmado por Roberto en el motivo 29. Sin tarifa, radio y código postal no se pueden enseñar averías cercanas ni calcular precios.
- Pendiente: la pantalla no se ha visto en la aplicación real. A 1000 px el panel azul corta el final del lema.
- Evidencia: `views/auth/VistaRegistro.java`, `util/Validador.java`, `services/VerificacionService.java`.

### 4.25 V-03 Dashboard del cliente

- El v1 decía: botón Ver en libro y la opción de menú de la captura.
- La aplicación: el menú dice Mis solicitudes y hay una ficha Ver detalle.
- Motivo escrito: revisión de usabilidad del punto P10. Roberto eligió la ficha. `docs/SUPERVISION.md` y registro fila IM-35.
- Evidencia: `views/cliente/PanelesCliente.java:16`.

### 4.26 V-05 Comparador

- El v1 decía: tarjetas de presupuestos.
- La aplicación: añade la marca Mejor precio y el bloque Técnicos recomendados.
- Motivo escrito: que el matching de RF-20 se vea en V-05. Registro fila IM-07. Sobre la marca Mejor precio no consta un motivo aparte.
- Evidencia: `views/components/TarjetaPresupuesto.java:68`, `docs/entrega-v2/CAMBIOS_V2.md:66`.

### 4.27 V-10 Agenda

- El v1 decía: la captura de agenda.
- La aplicación: añade un calendario del mes y la hoja de ruta del día.
- Motivo escrito: Roberto quería ver el mes completo y abrir cada día. `docs/SUPERVISION.md` punto P9 y registro fila IM-25.
- Evidencia: `views/profesional/PanelAgenda.java:111` y `:224`.

### 4.28 V-13 Cuentas

- El v1 decía: la captura de gestión de cuentas.
- La aplicación: añade las pestañas de disputas y de registro de acciones.
- Motivo: pendiente de confirmar.
- Posible motivo: CU-24 no tenía pantalla en el diseño. Motivo 30 de la sección 9.
- Evidencia: `views/admin/PanelDisputas.java`, `views/admin/PanelRegistroAdmin.java`.

### 4.29 Git, sección 1.11

- El v1 decía: ramas por funcionalidad y mensajes semánticos.
- La aplicación: 75 commits en `main` sin fusiones. Mensajes en español sin prefijos. Un solo autor. El historial se reescribió dos veces con envío forzado. Quedan 2 ramas locales de copia.
- Motivo escrito de los mensajes y la rama: las instrucciones de trabajo del proyecto, sección 3.
- Motivo escrito de las reescrituras: explicar mejor cada commit y limpiar datos ocultos de las capturas. Registro filas IM-05 e IM-13.
- Evidencia: historial de Git.

## 5. Añadido

### 5.1 Política de cancelación RN-07

- Qué es: sin retención con más de 48 horas. Un 10 % entre 24 y 48 horas. Un 30 % con menos de 24 horas. Reembolso total si cancela el técnico. No se reprograma con menos de 24 horas.
- Por qué: el v1 citaba la regla sin definirla. Roberto decidió la retención escalonada.
- Cifras de la retención. Motivo: pendiente de confirmar.
- Posible motivo: compensar al técnico cuando se avisa con poco margen. Motivo 13 de la sección 9.
- Evidencia: `docs/entrega-v2/CAMBIOS_V2.md:21-27`.

### 5.2 Revisión de cancelaciones justificadas

- Qué es: el administrador puede cambiar una cancelación a justificada o injustificada.
- Motivo: pendiente de confirmar. Es una decisión de Roberto sin explicación escrita.
- Posible motivo: que el técnico no pueda evitar la congelación marcándolo todo como justificado. Motivo 14 de la sección 9.
- Evidencia: `services/PenalizacionService.java:181`, `views/admin/ExpedienteCuenta.java`, `docs/entrega-v2/CAMBIOS_V2.md:28`.

### 5.3 Liberación automática del pago

- Qué es: a los 4 días en FINALIZADO sin disputa el pago se libera y la obra pasa a PAGADO. Antes eran 7.
- Motivo: decisión de Roberto, motivo 5. Piensa que 7 días es demasiado.
- Se mide con `fecha_actualizacion`. Motivo 18 de la sección 9.
- Evidencia: `services/PagoService.java` con `DIAS_LIBERACION_AUTOMATICA = 4`, `docs/entrega-v2/CAMBIOS_V2.md:31`.

### 5.4 Reapertura de solicitudes

- Qué es: una solicitud sin presupuestos vivos vuelve a abierta y se avisa al cliente.
- Motivo: pendiente de confirmar. La fuente solo describe la regla.
- Posible motivo: que pueda recibir ofertas nuevas. Motivo 12 de la sección 9.
- Evidencia: `services/PresupuestoService.java:158-199`, `docs/entrega-v2/CAMBIOS_V2.md:20`.

### 5.5 Franja horaria de las citas

- Qué es: de 08:00 a 20:00 y de 1 a 8 horas. Igual al reservar y al reprogramar.
- Por qué la misma regla al reprogramar: se deriva de la sección 1.8.
- Cifras de la franja. Motivo: pendiente de confirmar.
- Posible motivo: una jornada laboral normal. Motivo 11 de la sección 9.
- Evidencia: `services/FranjaHoraria.java:33` y `:75`, `docs/entrega-v2/CAMBIOS_V2.md:33` y `:75-78`.

### 5.6 Estados desde los que se abre una disputa

- Qué es: desde la cita confirmada hasta finalizada. Se sale a pagado o a cancelado por el cliente.
- Motivo: pendiente de confirmar.
- Posible motivo: reclamar desde que hay cita hasta que se cierra el pago. Motivo 15 de la sección 9.
- Evidencia: `enums/EstadoSolicitud.java:12-21`, `docs/entrega-v2/CAMBIOS_V2.md:32`.

### 5.7 Categorías sin licencia

- Qué es: antes se podía presupuestar sin acreditación si la categoría no pedía licencia. Ahora las 6 categorías de la carga inicial piden licencia, también Albañilería y Pintura. Ver 12.7.
- Motivo: decisión de Roberto, motivo 9.
- El código sigue comprobando `requiere_licencia`. Un administrador puede crear una categoría sin licencia desde la pantalla de Categorías.
- Evidencia: `services/PresupuestoService.java:237`, `services/SolicitudService.java`, `db/seeds/01_categorias.sql`.

### 5.8 Cuenta bloqueada sin acceso

- Qué es: una cuenta BLOQUEADO no puede iniciar sesión.
- Motivo: pendiente de confirmar.
- Posible motivo: el bloqueo es definitivo. Motivo 10 de la sección 9.
- Evidencia: `services/AuthService.java:179-182`.

### 5.9 Pago al reservar y botón Pagar ahora

- Qué es: el cliente paga el 100 % al reservar. El técnico recibe un adelanto del 50 % de lo que gana al pasar a EN_PROCESO. Ver 12.3. Si falla el pago se puede pagar desde la lista. Sin pago retenido no se puede empezar la obra.
- Motivo: decisión de Roberto, motivo 16. Con el adelanto compra materiales.
- Evidencia: `views/cliente/PanelReservaCita.java:260-266`, `views/cliente/PanelMisSolicitudes.java:183`, `services/PagoService.java`.

### 5.10 Exportar a PDF

- Qué es: libro técnico y factura simplificada en PDF. La factura solo sale desde el libro con la obra terminada.
- Por qué: aceptado por Roberto como mejora sobre el v1.
- Evidencia: `services/PdfService.java:54-100`, `views/cliente/PanelLibroTecnico.java:335`, `docs/entrega-v2/CAMBIOS_V2.md:57`.

### 5.11 Ficha Ver detalle

- Qué es: estado, pasos, cita y fotos de una solicitud.
- Por qué: la aplicación no era intuitiva según el punto P10. Roberto eligió esta opción.
- Evidencia: `services/FichaSolicitudService.java`, `views/cliente/DialogoFichaSolicitud.java:74`, registro fila IM-35.

### 5.12 Contacto del cliente para el técnico

- Qué es: el técnico de la obra ve los datos para llegar y llamar.
- Por qué: solo veía un número de cliente. Punto P10.
- Evidencia: `dto/ContactoObraDTO.java`, `docs/SUPERVISION.md`, registro fila IM-30.

### 5.13 Fotos visibles y galería

- Qué es: las fotos de la avería se pueden ver en las pantallas.
- Por qué: se pedían pero nadie las veía. Punto P10.
- Evidencia: `services/SolicitudService.java:172-207`, `views/components/GaleriaFotos.java`.

### 5.14 Seis tablas nuevas

- Qué es: `adjuntos_solicitud`, `cancelaciones`, `notificaciones`, `mensajes`, `tokens_recuperacion` y `auditoria_admin`. Tienen sus modelos nuevos.
- Por qué: faltaban tablas para RF-30, RF-31 y RF-33. Había que distinguir cancelaciones. También guardar fotos para RF-05 y RF-32 y las acciones del administrador de CU-21 y CU-23. El motivo de la disputa se guarda en `auditoria_admin` porque no tiene columna propia. La tabla de códigos guarda un hash.
- Evidencia: `db/schema/01_schema.sql:113-290`, `repository/jdbc/DisputaDAOJdbc.java:30`, `docs/entrega-v2/CAMBIOS_V2.md:11-12`, `:40` y `:83`.

### 5.15 Clases y paquetes de apoyo

- Qué es: `MatchingService`, `TransaccionUtil`, `JdbcUtils`, los DAO de contacto, panel y disputas y los paquetes `dto`, `security`, `config` y `util`.
- Por qué: `JdbcUtils` es la refactorización R1. `MatchingService` está en la sección 4.6. Del resto no consta un motivo aparte.
- `TransaccionUtil`. Motivo: pendiente de confirmar.
- Posible motivo: no repetir el mismo código y que ninguna operación quede a medias. Motivo 36 de la sección 9.
- Evidencia: `docs/refactorizacion/`, `docs/entrega-v2/CAMBIOS_V2.md:51`.

### 5.16 Categorías iniciales

- Qué es: una carga con 6 categorías.
- Motivo: pendiente de confirmar.
- Posible motivo: que la aplicación funcione nada más levantar la base. Motivo 27 de la sección 9.
- Evidencia: `db/seeds/01_categorias.sql:3-9`.

### 5.17 Maven, BCrypt y OpenPDF

- Qué es: Maven para compilar. Librería `at.favre.lib` de BCrypt. OpenPDF 1.3.43.
- Por qué Maven: el enunciado pide un sistema de compilación y el editor es VS Code. Lo recogen las instrucciones de trabajo del proyecto, sección 4.
- Por qué BCrypt: RNF-01 ya lo pide. BCrypt solo admite 72 bytes y por eso la contraseña va de 8 caracteres a 71 bytes.
- Por qué OpenPDF: el PDF de la sección 5.10.
- Evidencia: `pom.xml:35-44`, `docs/entrega-v2/CAMBIOS_V2.md:42`, `:44` y `:68`.

### 5.18 Empaquetado en un archivo

- Qué es: el complemento `maven-shade`.
- Motivo: pendiente de confirmar.
- Posible motivo: tener un solo archivo para ejecutar. Motivo 33 de la sección 9.
- Evidencia: `pom.xml:73-103`.

### 5.19 Simulador de IA, modo manual y buzón simulado

- Qué es: un cliente simulado, un modo manual, un buzón de correo en un archivo y una ventana que imita el correo y el SMS.
- Por qué el simulador: la fuente dice que es para desarrollo.
- Por qué el modo manual: RNF-14 pide seguir a mano si la IA falla.
- Buzón y ventana simulados. Motivo confirmado por Roberto en el motivo 8. Ver 12.2.
- Evidencia: `services/ai/AIServiceClientMock.java`, `services/ai/AsistenteIAManual.java`, `views/components/VentanaMensajesSimulados.java`, `docs/entrega-v2/CAMBIOS_V2.md:46` y `:64`.

### 5.20 Optimizaciones O1 y O3

- Qué es: caché de categorías e índice del marketplace.
- Por qué: reducir consultas y tiempos. La evidencia de O1 es débil y se explica en la sección 8.
- Evidencia: `services/CategoriaService.java:24-87`, `db/schema/01_schema.sql:109`, `docs/entrega-v2/CAMBIOS_V2.md:67`.

### 5.21 Datos de demostración

- Qué es: datos de ejemplo que se cargan por los DAO y se saltan la regla de las 2 fotos. Ahora llevan fotos de ejemplo dibujadas por la aplicación. Ver 12.9.
- Motivo: decisión de Roberto, motivo 35.
- Los códigos postales de la demo empiezan todos por 417. La demo no enseña el filtro por zona. Ver sección 14.
- Evidencia: `util/DatosDemo.java`, `util/FotosDemo.java`, `App.java`, `docs/entrega-v2/CAMBIOS_V2.md:35`.

## 6. Eliminado o sustituido

Las funciones sin pantalla ya tienen pantalla desde el 02/12/2026. Ver 12.10 y 12.13 a 12.16.

- Pantallas dejadas como P2. Motivo: pendiente de confirmar.
- Posible motivo: falta de tiempo. Motivo 34 de la sección 9.

| Núm. | Se quitó o sustituyó | Por qué | Evidencia |
|---|---|---|---|
| 6.1 | Estado ACEPTADO de la obra | Motivo: pendiente de confirmar. Posible motivo: ACEPTADO es un estado del presupuesto y CU-16 y la base usan CITA_CONFIRMADA. Motivo 4 de la sección 9 | `enums/EstadoSolicitud.java` |
| 6.2 | Estado COBRADO por PAGADO | Contradicción del v1 | `docs/entrega-v2/CAMBIOS_V2.md:9` |
| 6.3 | BLOQUEADO_DEFINITIVO por BLOQUEADO | Contradicción del v1 | `docs/entrega-v2/CAMBIOS_V2.md:10` |
| 6.4 | Paso de FINALIZADO a PAGADO hecho por el técnico | Motivo: pendiente de confirmar. Posible motivo: pagar solo con el cliente conforme sin dejar el dinero retenido para siempre. Motivo 5 de la sección 9 | `docs/entrega-v2/CAMBIOS_V2.md:31` |
| 6.5 | Radio en km como filtro | No hay coordenadas | `docs/entrega-v2/CAMBIOS_V2.md:48` |
| 6.6 | Tasa de éxito real en el matching | Motivo: pendiente de confirmar. Posible motivo: no hay datos de éxito por trabajo. Motivo 7 de la sección 9 | `services/MatchingService.java:104-105` |
| 6.7 | Método `recomendarProfesionales` de la IA | Motivo: pendiente de confirmar. Posible motivo: no enviar datos personales ni de agenda y tener una fórmula que se explica y se prueba. Motivo 6 de la sección 9 | `services/ai/AIServiceClient.java:43-67` |
| 6.8 | Correo y SMS reales | Fuera de alcance práctico | `docs/entrega-v2/CAMBIOS_V2.md:58` |
| 6.9 | Correo real de recuperación | Motivo: pendiente de confirmar. Posible motivo: no hay servidor de correo real. Motivo 8 de la sección 9 | `docs/entrega-v2/CAMBIOS_V2.md:46` |
| 6.10 | Texto completo enviado a la IA en la auditoría | El anonimizador no quita nombres. Decisión de Roberto | `docs/entrega-v2/CAMBIOS_V2.md:65` |
| 6.11 | Nombre ChapuApp | Motivo: pendiente de confirmar. Posible motivo: el diseño de pantallas ya usaba LocalRepair y el v1 usa `com.localrepair` en la sección 1.12. Motivo 1 de la sección 9 | `pom.xml` |
| 6.12 | `DataSource` por `DriverManager` | Más simple y suficiente para un usuario | `docs/EXPLICACION_PROYECTO.md:697-698` |
| 6.13 | HikariCP, propuesta descartada | No estaba en las tecnologías aprobadas y no arreglaba la consulta repetida | `docs/optimizacion/O2_matching_consulta_unica_citas.md:34` |
| 6.14 | `PresupuestoController` y `AgendaController` | Motivo: pendiente de confirmar. Posible motivo: que cada vista use un solo controlador. Motivo 21 de la sección 9 | `controllers/` |
| 6.15 | Importes `double` | Precisión con dinero | `docs/entrega-v2/CAMBIOS_V2.md:39` |
| 6.16 | Botón Ver en libro del dashboard por la ficha | Revisión de usabilidad P10 | registro fila IM-35 |
| 6.17 | Selector de periodo y gráfico mensual de V-14 | Motivo: pendiente de confirmar. Posible motivo: falta de tiempo. Motivo 31 de la sección 9 | `views/admin/PanelDashboard.java` |

### Está en el código pero no se usa del todo

| Elemento | Situación | Evidencia |
|---|---|---|
| `radio_cobertura_km` | Se edita pero no filtra | `views/profesional/PanelPerfilProfesional.java:190`, `repository/jdbc/SolicitudDAOJdbc.java:170` |
| `cancelaciones_semana` | Dato repetido. Lo usan el matching y las vistas. RN-04 cuenta en la tabla `cancelaciones` | `repository/jdbc/ProfesionalDAOJdbc.java:164-206`, `repository/jdbc/CancelacionDAOJdbc.java:68`, `views/admin/PanelCuentas.java:200` |
| `aceptado_por_usuario` | Siempre vale verdadero | `repository/jdbc/AuditoriaIADAOJdbc.java:70-90` |
| `importe_reembolsado` | Se guarda pero ninguna vista ni servicio lo lee | `repository/jdbc/PagoDAOJdbc.java:87` y `:144` |
| Tabla `mensajes` | Con pantalla desde el 02/12/2026 | `db/schema/01_schema.sql:247-262` |
| Métodos de modelos | Existen sin que nadie los llame | `models/Cliente.java:7-15`, `models/Profesional.java:8-19`, `models/SolicitudAveria.java:30` |

Hay tres scripts para migrar una base antigua en `db/actualizaciones`. Son 01_usuarios_nif, 02_profesionales_telefono y 03_pagos_adelanto. Una base de Docker ya creada necesita los tres. Ver sección 12.

## 7. No comprobado

| Núm. | Qué no se sabe | Cómo comprobarlo |
|---|---|---|
| 7.1 | La API real de IA, RNF-14 incluido | Poner `ai.provider=http` con una clave. Probar triaje, redacción, ServiBot y el corte a los 5 segundos |
| 7.2 | La cobertura del 80 % | Añadir JaCoCo, pasar las pruebas y leer su informe |
| 7.3 | RNF-06 con 10.000 registros y 50 consultas a la vez | Hacer una prueba de carga. Hoy solo hay una medida de 55 a 60 ms con 20.003 solicitudes y un usuario |
| 7.4 | El contraste de colores | Pasar los colores por un medidor de contraste |
| 7.5 | El aspecto real en tema claro y oscuro, RNF-08 el segundo, RNF-09 el segundo y RNF-11 | Abrir la aplicación y comparar con `docs/wireframes` |
| 7.6 | El enlace de diseño de la sección 1.10 | Abrir el enlace |
| 7.7 | Dos reservas a la vez contra MySQL real, RNF-07 | Abrir dos sesiones y reservar la misma franja. Registro fila IM-08 |
| 7.8 | Que todas las operaciones lentas muestren carga, RNF-12 | Revisar cada llamada de las vistas y su uso de `TareaAsync` |
| 7.9 | Las copias periódicas de RNF-15 | Los scripts existen y se lanzan a mano. Decidir si hay que programarlos y probar a restaurar |

## 8. Problemas en los entregables

| Entregable | Estado | Problema | Evidencia |
|---|---|---|---|
| README | Parcial, arreglo pequeño | Nombra `SolicitudController` y `AgendaController`, que no existen | `README.md:77` |
| README | Igual | Habla de una pantalla de categorías que no existe | `README.md:58` y `:178` |
| README | Igual | La secuencia de estados está mal. Empieza en CITA_CONFIRMADA y PENDIENTE_REPUESTO es una pausa que vuelve a EN_PROCESO | `README.md:48` |
| README | Igual | Dice 12 tablas y hay 18 | `README.md:126` |
| README | Igual | Habla de peticiones HTTP/2 asíncronas y de Portainer | `README.md:115` y `:120` |
| README | Igual | El matching omite el cuarto factor | `README.md:52` |
| Refactorización R1 | Parcial | Dice 19 DAO con 17 pasados y solo faltan dos. Hoy hay 21 y no usan la ayuda los de panel, disputas y vivienda. Tiene dos secciones 5. El código inicial son 3 líneas | `repository/jdbc/JdbcUtils.java:22-78`, `docs/refactorizacion/` |
| Refactorización R2 | Cumple con matices | Dice 12 líneas y son 17. El código antiguo está resumido | `services/PresupuestoService.java:71-105` |
| Refactorización R3 | Cumple con matices | El código antiguo está resumido | `services/AgendaService.java:67-135` |
| Optimización O1 | No cumple como prueba, arreglo pequeño | Da 1,84 ms, 0,004 ms y de 1,5 a 3,2 ms sin explicar el método. No hay código que mida. La fila IM-20 dice que no están confirmadas. Choca con los 50 ms por conexión de O2 y O3. Cita una pantalla que no existe. Hay que medir de verdad o quitar las cifras y la pantalla | `services/CategoriaService.java:24-87`, `App.java:103`, `docs/optimizacion/` |
| Optimización O2 | Cumple con matices | El programa de medida no está en el repositorio. Dice 2 consultas y son 4. Dice puerto 3306 y la base usa el 3307 | `services/MatchingService.java:55-76`, `repository/jdbc/CitaDAOJdbc.java:160` |
| Optimización O3 | Cumple con matices | El programa no está en el repositorio. La pantalla solo envía el código postal y la mejora no se nota en ella | `db/schema/01_schema.sql:109`, `views/profesional/PanelMarketplace.java:335` |
| Registro de IA | Cumple con matices | Las filas IM-14 a IM-17 llevan fecha anterior y van detrás. La fila IM-34 da 246 pruebas y el último informe da 254 | `docs/registro-ia/registro-uso-ia-implementacion.md` |
| Cambios para el v2 | Parcial el 26/11. Corregido el 02/12 | Decía que RF-31 y RF-29 se implementan y luego que no tienen pantalla. Ya tienen pantalla | `docs/entrega-v2/CAMBIOS_V2.md:60` y `:69` |
| Cambios para el v2 | Igual | Dice que RN-05 a RN-11 se definen abajo. Solo se definen RN-05 y RN-07 y se describe RN-04 | `docs/entrega-v2/CAMBIOS_V2.md:15` |
| Cambios para el v2 | Igual | Faltan notas sobre el motivo del matching sin IA, Portainer, la cobertura sin medir, el tema claro, el NIF y las pestañas de V-13 | `docs/entrega-v2/CAMBIOS_V2.md` |
| Explicación del proyecto | Con errores | Dice que hay una sola optimización y hay tres. Cita un archivo de instrucciones que no se sube | `docs/EXPLICACION_PROYECTO.md:612` |
| Copia de la especificación | Con errores | Cita un archivo de instrucciones que no se sube | `docs/entrega-v1/especificacion-completa-v1.md:7` |
| Secretos | Cumple | Solo hay claves de desarrollo por defecto y correos de prueba. Los archivos sensibles se ignoran | `.gitignore:6-28` |

## 9. Motivos confirmados por Roberto

Roberto contestó los 36 puntos el 30/11/2026. Aquí van sus respuestas. Donde dice Sí, el motivo propuesto queda confirmado. Donde dice Cambiar, Roberto no aceptó el comportamiento y se programó otro.

| Núm. | Tema | Respuesta de Roberto | Qué pasó en el código |
|---|---|---|---|
| 1 | Nombre LocalRepair | Sí | Sin cambio |
| 2 | Dos fotos obligatorias | Sí | Sin cambio. Ver 12.11 |
| 3 | Aviso sin zona | Cambiar. El aviso de avería nueva solo va a técnicos de la zona | Hecho. Ver 12.5 |
| 4 | La obra empieza en CITA_CONFIRMADA | Sí | Sin cambio |
| 5 | Cierre automático del pago | Cambiar. De 7 a 4 días. Roberto piensa que 7 es demasiado | Hecho. Ver 12.4 |
| 6 | Matching en local | Sí. En el futuro la IA podrá sugerir. Ahora no se implementa | Sin cambio |
| 7 | Tasa de éxito del matching | Cambiar. Éxito real con trabajos terminados bien entre todos los cerrados. Cancelar o perder una disputa resta | Hecho. Ver 12.6 |
| 8 | Recuperación simulada | Sí, simulada. Además verificar correo y teléfono al registrarse con código y envío falso, y una ventana que imita el correo | Hecho. Ver 12.2 |
| 9 | Categorías sin licencia | Cambiar. Todas las categorías piden licencia, también Albañilería y Pintura | Hecho. Ver 12.7 |
| 10 | Cuenta bloqueada sin acceso | Sí | Sin cambio |
| 11 | Citas de 08:00 a 20:00 y de 1 a 8 horas | Sí | Sin cambio |
| 12 | Reabrir solicitud sin presupuestos | Sí | Sin cambio |
| 13 | Retención del 10 % y del 30 % | Sí | Sin cambio |
| 14 | El administrador revisa cancelaciones justificadas | Sí | Sin cambio |
| 15 | Estados que permiten disputa | Sí | Sin cambio |
| 16 | Pago al reservar | Cambiar. Pago en dos partes. El técnico recibe la mitad para comprar materiales. El resto si todo sale bien. Si no, vuelve al cliente | Hecho. Ver 12.3 |
| 17 | `Validador` propio | Sí | Sin cambio |
| 18 | Columna `fecha_actualizacion` | Sí. Ahora el pago automático es a los 4 días | Sin cambio |
| 19 | Índice de presupuestos por profesional | Sí | Sin cambio |
| 20 | Índice de valoraciones | Sí | Sin cambio |
| 21 | Controladores agrupados por rol | Sí | Sin cambio |
| 22 | `Usuario` sin `validarPassword` | Sí | Sin cambio |
| 23 | Métodos de `Profesional` sin usar | Sí | Sin cambio |
| 24 | `PresupuestoService` recibe un DTO | Sí | Sin cambio |
| 25 | `PenalizacionService` con más dependencias | Sí. Roberto lo entendió así: al congelar, la app avisa al técnico y apunta el porqué para el administrador | Sin cambio |
| 26 | Nombres `insertar` y `buscarPorId` | Sí | Sin cambio |
| 27 | Carga de 6 categorías | Sí | Sin cambio |
| 28 | Arranque en tema claro | Sí | Sin cambio |
| 29 | Registro con datos extra del técnico y NIF | Cambiar. Añadir el NIF. Los datos extra del técnico sí. Sin precio, radio y código postal no se pueden enseñar averías cercanas ni calcular precios | NIF hecho. Ver 12.1 |
| 30 | Pestañas nuevas en Cuentas | Sí | Sin cambio |
| 31 | Panel sin selector ni gráfico | Cambiar. Programar el selector de fechas y el gráfico por meses | Hecho. Ver 12.8 |
| 32 | Sin Portainer | Sí | Sin cambio |
| 33 | Empaquetado con `maven-shade` | Sí | Sin cambio |
| 34 | Pantallas dejadas como P2 | Cambiar. Programar las pantallas que faltan | Hecho el 02/12/2026. Ver 12.10 y 12.13 a 12.16 |
| 35 | Datos de demo que se saltan reglas | Cambiar. Poner fotos de ejemplo en las averías de la demo | Hecho. Ver 12.9 |
| 36 | Transacciones con `TransaccionUtil` | Sí | Sin cambio |

## 10. Texto del v1 que hay que corregir en el v2

| Núm. | Sección | Qué corregir |
|---|---|---|
| 10.1 | 1.1 y todo el documento | ChapuApp ya se llama LocalRepair |
| 10.2 | 1.3 RF-17 y 1.7 CU-16 | ACEPTADO y COBRADO chocan con CITA_CONFIRMADA y PAGADO |
| 10.3 | 1.7 CU-23 | BLOQUEADO_DEFINITIVO choca con la base de datos |
| 10.4 | 1.4 | RNF-08 y RNF-09 están repetidos |
| 10.5 | 1.3 RF-10, 1.6 CU-11, CU-18, CU-24 y 1.12 IA-02 | Se citan reglas RN-05 a RN-11 que casi no están definidas |
| 10.6 | 1.9.2 | La comisión no es un porcentaje sino un importe |
| 10.7 | 1.9.4 | Cliente y Vivienda con mínimo una no se cumple |
| 10.8 | 1.9.5 y 1.13.1 | El diagrama está en blanco y se dice que se generó |
| 10.9 | 1.9.7 | Aclarar quién controla las transacciones |
| 10.10 | 1.9.7 y 1.9.8 | Nombres de controladores, `DataSource` y métodos de las clases |
| 10.11 | 1.10, 1.12 IA-07 y 1.13.1 | No existe `FlatLaf.properties` |
| 10.12 | 1.11 | Portainer, ramas por funcionalidad, HTTP/2 asíncrono y matching por API ya no son ciertos |
| 10.13 | 1.13.3 | La auditoría de IA es RF-27 y no RF-24. Hoy es más estricta porque guarda un resumen |
| 10.14 | 1.13.4 | La anonimización no quita nombres. El bloqueo de filas no está solo en las citas. Faltan Maven, OpenPDF y BCrypt |
| 10.15 | 1.13.2 | Añadir que también se descartó HikariCP |
| 10.16 | 1.13.5 | La numeración de requisitos y el total no coinciden. Hay 33 |
| 10.17 | 1.12 | Para el v2 usar también el registro de implementación en `docs/registro-ia/` |

## 11. Anexo. Puntos que sí cumplen

### Informe A. 59 puntos

| Código | Nombre corto | Código | Nombre corto |
|---|---|---|---|
| 1.1 | Autor, versión y fecha | 1.1 | Descripción |
| 1.2 | Problema de usuarios | 1.2 | Problema de profesionales |
| 1.2 | Problema de la plataforma | 1.2.1 | Objetivo general |
| 1.2.1 | Objetivo específico 1 | 1.2.1 | Objetivo específico 2 |
| 1.2.1 | Objetivo específico 3 | 1.2.2 | Usuario cliente |
| 1.2.2 | Usuario profesional | 1.2.2 | Usuario administrador |
| 1.2.3 | Comparador | 1.2.3 | Reserva de citas |
| 1.2.3 | Valoraciones | 1.2.3 | Historial de vivienda |
| 1.2.3 | Marketplace | 1.2.3 | Presupuestos |
| 1.2.3 | Agenda | 1.2.3 | Seguimiento del servicio |
| 1.2.3 | Triaje | 1.2.3 | Redacción asistida |
| 1.2.3 | Asistente de consulta | 1.2.3 | Credenciales |
| 1.2.3 | Comisiones | 1.2.3 | Congelación |
| 1.2.3 | Cuadro de mando | Fuera | Sin pasarela de pago |
| Fuera | Sin GPS | Fuera | Sin apps móviles |
| Fuera | Sin ERP | Fuera | Sin inventario |
| Fuera | Sin voz ni vídeo | RF-01 | Registrar usuario |
| RF-02 | Autenticar | RF-04 | Viviendas |
| RF-06 | Comparar presupuestos | RF-07 | Reservar cita |
| RF-08 | Valorar | RF-09 | Libro técnico |
| RF-11 | Pagos | RF-13 | Marketplace |
| RF-14 | Enviar presupuesto | RF-15 | Agenda |
| RF-16 | Sin solapes | RF-19 | Triaje |
| RF-21 | Redactar presupuesto | RF-22 | ServiBot |
| RF-23 | Verificar licencias | RF-24 | Importes y comisiones |
| RF-25 | Congelación | RF-26 | Cuadro de mando |
| RF-28 | Suspender cuentas | RN-01 | Acreditación |
| RN-02 | Solapes | RN-03 | Cálculo de importes |
| RN-04 | Penalización | RN-05 | Caducidad |
| RN-07 | Cancelación | | |

Matices. En RF-09 los materiales no son una lista estructurada. En RF-11 no hay justificante al pagar. ServiBot solo se abre desde Mis obras.

### Informe B. 102 puntos

| Código | Nombre corto | Código | Nombre corto |
|---|---|---|---|
| CU-01 | Registrar usuario | CU-02 | Iniciar sesión |
| CU-04 | Viviendas | CU-05 | Registrar avería |
| CU-06 | Comparar y aceptar | CU-07 | Reservar cita |
| CU-08 | Pagar | CU-09 | Valorar |
| CU-10 | Libro técnico | CU-13 | Marketplace |
| CU-14 | Emitir presupuesto | CU-15 | Agenda |
| CU-17 | Triaje | CU-19 | Redacción |
| CU-20 | ServiBot | CU-21 | Validar credenciales |
| CU-23 | Cuentas | CU-24 | Disputas |
| CU-25 | Dashboard y auditoría | CU-05 pre 1 | Sesión |
| CU-05 pre 2 | Una vivienda | CU-05 paso 1 | Elegir publicar |
| CU-05 paso 2 | Formulario | CU-05 paso 4 | Urgencia |
| CU-05 paso 5 | Pedir triaje | CU-05 paso 6 | Texto anonimizado |
| CU-05 paso 7 | Ver sugerencia | CU-05 paso 8 | Confirmar |
| CU-05 paso 9 | Validar y guardar | CU-05 FA-01 | Sin IA |
| CU-05 FA-02 | Cambiar sugerencia | CU-05 E-01 | Sin vivienda |
| CU-05 post | Postcondiciones | CU-14 pre | Sesión |
| CU-14 pre | Sin presupuesto activo | CU-14 paso 1 | Elegir avería |
| CU-14 paso 2 | Generar presupuesto | CU-14 paso 3 | Comprobar RN-01 |
| CU-14 paso 4 | Tarifa base | CU-14 paso 5 | Horas y materiales |
| CU-14 paso 6 | Cálculo en vivo | CU-14 paso 7 | Enviar |
| CU-14 paso 8 | Guardar y caducidad | CU-14 paso 9 | Avisar al cliente |
| CU-14 FA-01 | Redactar con IA | CU-14 E-01 | Sin acreditación |
| CU-14 E-02 | Cuenta congelada | CU-14 post | Postcondiciones |
| CU-07 pre 1 | Sesión | CU-07 pre 2 | Presupuesto vigente |
| CU-07 paso 1 | Comparativa | CU-07 paso 2 | Aceptar y agendar |
| CU-07 paso 3 | Franjas libres | CU-07 paso 4 | Elegir fecha |
| CU-07 paso 5 | Transacción y RN-02 | CU-07 paso 6 | Aceptar y rechazar otros |
| CU-07 paso 7 | Cita confirmada | CU-07 paso 8 | Avisos |
| CU-07 FA-01 | Cancelar selección | CU-07 E-01 | Solape |
| CU-07 E-02 | Caducado | CU-07 post | Postcondiciones |
| CU-16 pre | Estado y técnico | CU-16 paso 1 | Itinerario |
| CU-16 paso 2 | Avanzar estado | CU-16 paso 3 | Siguiente transición |
| CU-16 paso 4 | Confirmar | CU-16 paso 6 | Avisar |
| CU-16 FA-01 | Pausa por repuesto | CU-16 E-01 | Salto de estado |
| CU-16 post | Postcondiciones | CU-21 pre | Administrador y pendiente |
| CU-21 paso 1 | Panel | CU-21 paso 2 | Lista |
| CU-21 paso 3 | Ver documento | CU-21 paso 4 | Aprobar |
| CU-21 paso 5 | Validado | CU-21 paso 6 | Auditoría y aviso |
| CU-21 FA-01 | Rechazo | CU-21 post | Postcondiciones |
| CU-23 pre | Administrador | CU-23 paso 1 | Tarea o acceso manual |
| CU-23 paso 2 | Evaluar RN-04 | CU-23 paso 3 | Congelar |
| CU-23 paso 4 | Quitar permisos | CU-23 FA-01 | Reactivar |
| CU-23 post | Postcondiciones | 1.8 | Formato de correo y teléfono |
| 1.8 | Firma de archivo | 1.8 | Campos en rojo |
| 1.8 | Validar antes de guardar | 1.8 | Tarifa y horas fuera de rango |
| 1.8 | Valoración fuera de rango | 1.8 | Correo repetido |
| 1.8 | Reserva simultánea | 1.8 | Recurso inexistente |
| 1.8 | RN-01 | 1.8 | RN-04 en marketplace |
| 1.8 | Reseña fuera de estado | 1.8 | Rollback de MySQL |
| 1.8 | IA caída | 1.8 | Control de permisos y log |

Matices. El botón de CU-14 paso 2 dice Ofertar y no Generar presupuesto. El texto de CU-14 E-01 no incluye la cita de RN-01.

### Informe C. 21 puntos

| Código | Nombre corto | Código | Nombre corto |
|---|---|---|---|
| Tabla | usuarios | Tabla | clientes |
| Tabla | profesionales | Tabla | viviendas |
| Tabla | categorias_servicio | Tabla | citas |
| 1.9.1 | Las 12 entidades | Relación | Usuario con Cliente y Profesional |
| Relación | Solicitud con Cliente y Vivienda | Relación | Categoría y Solicitud |
| Relación | Acreditación | Relación | Presupuesto con Solicitud y Profesional |
| Relación | Presupuesto y Cita | Relación | Solicitud y Valoración |
| Relación | Presupuesto y Pago | Relación | Usuario y Auditoría de IA |
| 1.9.7 | Capas | 1.9.7 | IA desde servicios |
| Clase | SolicitudAveria | Clase | AgendaService |
| Clase | CitaDAOJdbc | | |

Matices. Un solo presupuesto aceptado por solicitud y la propiedad de la vivienda solo se controlan en los servicios.

### Informe D. 30 puntos y 6 entregables

| Código | Nombre corto | Código | Nombre corto |
|---|---|---|---|
| RNF-01 | Hash de contraseñas | RNF-03 | Control por roles |
| RNF-04 | HTTPS | RNF-05 | Sesiones |
| RNF-07 | Transacciones | RNF-08 el primero | Capas |
| RNF-08 el segundo | Interfaz | RNF-09 el segundo | Avisos visuales |
| RNF-11 | Consistencia visual | RNF-12 | Indicadores de carga |
| RNF-14 | Fallo de la IA | RNF-15 | Copias de seguridad |
| RT-01 | Java 17 | RT-02 | Swing y FlatLaf |
| RT-03 | MySQL y JDBC | RT-04 | JUnit 5 |
| RT-05 | Cliente HTTP | 1.10 | Modos claro y oscuro |
| V-01 | Pantalla V-01 | V-06 | Pantalla V-06 |
| V-07 | Pantalla V-07 | V-09 | Pantalla V-09 |
| V-12 | Pantalla V-12 | 1.11 | Java 17 |
| 1.11 | VS Code | 1.11 | MySQL 8.0 |
| 1.11 | Swing y FlatLaf | 1.11 | JDBC |
| 1.13.2 | Propuestas rechazadas | 1.13.3 | Errores detectados |
| Entregable | Refactorización R2 | Entregable | Refactorización R3 |
| Entregable | Optimización O2 | Entregable | Optimización O3 |
| Entregable | Registro de IA | Entregable | Sin secretos |

Los matices de RNF-07, RNF-14, RNF-15 y de los requisitos visuales están en la sección 7.

## 12. Cambios programados tras las respuestas de Roberto

Estos cambios se hicieron después de la lista de la sección 9. Todos están en el código y tienen commit. Ninguno se ha visto en la aplicación real. Sin push. La base de Docker ya creada necesita los scripts 01, 02, 03 y 04 de `db/actualizaciones`.

### 12.1 NIF en el registro
- Qué dice el v1: el registro pide nombre, apellidos, correo y contraseña. El NIF o CIF solo aparece en el caso límite de duplicados de la sección 1.8, pero no es un campo de `usuarios`.
- Qué hace la app: cliente y técnico escriben su NIF. Vale un DNI, un NIE o un CIF. La app comprueba la letra o el dígito de control. No se puede repetir. Se guarda sin espacios ni guiones y en mayúsculas.
- Datos: columna `nif` en `usuarios` con restricción UNIQUE `uk_usuarios_nif`. Admite NULL para las cuentas antiguas. Script `db/actualizaciones/01_usuarios_nif.sql`.
- Motivo: decisión de Roberto, respuesta 29.
- Evidencia: `util/Validador.java` métodos `normalizarNif`, `esNifValido` y `exigirNif`, `models/Usuario.java`, `db/schema/01_schema.sql`.

### 12.2 Verificación simulada al registrarse
- Qué dice el v1: RF-33 habla de validar correo y teléfono. CU-01 no tiene ese paso.
- Qué hace la app: antes de crear la cuenta se generan dos códigos de 6 cifras. Uno imita un correo y otro un SMS. Se enseñan en una ventana que imita el buzón. Sin los dos códigos correctos la cuenta no se crea. Cada código vale 10 minutos y hay 3 intentos.
- El técnico escribe también su teléfono. Se guarda en la columna nueva `telefono` de `profesionales`. Script `02_profesionales_telefono.sql`.
- Recuperar contraseña con un correo sin cuenta avisa de que no existe.
- Sin cambio en la base para los códigos. Viven en memoria.
- Motivo: decisión de Roberto, respuesta 8 y detalles del 30/11.
- Evidencia: `services/VerificacionService.java`, `dto/CodigosVerificacionDTO.java`, `views/components/VentanaMensajesSimulados.java`, `views/auth/VistaRegistro.java`.

### 12.3 Pago en dos partes
- Qué dice el v1: RF-11 y CU-08 piden retener el pago hasta que el trabajo termine. La tabla `pagos` guarda bruto, comisión y neto. No hay adelanto.
- Qué hace la app: el cliente paga al reservar y el importe queda retenido. Cuando el técnico pasa la obra de En camino a En proceso por primera vez se le envía un adelanto. El adelanto es la mitad del neto del técnico, redondeada hacia abajo al céntimo. La segunda parte es el neto menos el adelanto, así cuadra siempre.
- La comisión sale en dos mitades. Con un neto de 90 son 45 y 45. La comisión de cada parte es la mitad de lo que gana el técnico en esa parte.
- Si el cliente gana una reclamación, vuelve todo el importe y el técnico devuelve el adelanto. Si el técnico cancela a medias, también vuelve todo.
- Sin pago retenido el técnico no puede marcar En proceso. Se avisa a los dos y el cliente tiene el botón Pagar ahora.
- Datos: columnas `importe_adelanto` y `fecha_adelanto` en `pagos`. Script `03_pagos_adelanto.sql`.
- Motivo: decisión de Roberto, respuesta 16 y detalles del 01/12. Mandar al técnico dinero para pagar los materiales.
- Evidencia: `models/Pago.java`, `services/EstadoObraService.java:111-196`, `services/PagoService.java`, `services/CancelacionService.java:149-162`.
- Visto en la revisión y sin cambiar. El aviso de falta de pago se repite en cada intento. La devolución del adelanto no tiene registro propio. La ficha no cuenta el pago automático a los 4 días.

### 12.4 Pago automático a los 4 días
- Qué dice el v1: no define este plazo. El plazo de 7 días lo puso la primera versión de la app.
- Qué hace la app: una obra en FINALIZADO con el pago retenido pasa a PAGADO a los 4 días si el cliente no confirma ni reclama. El texto del aviso usa la constante.
- Motivo: decisión de Roberto, respuesta 5. Le parecían demasiados 7 días.
- Evidencia: `services/PagoService.java:66` constante `DIAS_LIBERACION_AUTOMATICA = 4`.

### 12.5 Aviso de avería solo a técnicos de la zona
- Qué dice el v1: CU-05 paso 10 avisa a los profesionales de esa categoría y zona.
- Qué hace la app: el aviso de avería nueva llega a los técnicos acreditados en la categoría cuyo código postal base empieza por los mismos 3 dígitos que la vivienda. Un técnico sin código postal no recibe aviso. En el marketplace el filtro de zona usa también esos 3 dígitos.
- No hay radio en km real. No hay coordenadas.
- Motivo: decisión de Roberto, respuesta 3.
- Evidencia: `services/SolicitudService.java:57` y `:249-310`, prueba `SolicitudAvisoZonaTest`.
- El título del aviso es ahora "Nueva avería en tu zona y categoría". Cambio del 02/12/2026.
- La demo tiene dos zonas para que se vea el filtro. Ver 12.20.

### 12.6 Matching con éxito real
- Qué dice el v1: RF-20 y CU-18 hablan de tasa de éxito previo. No dicen cómo se calcula.
- Qué hace la app: el éxito son los trabajos terminados bien entre todos los cerrados, y vale hasta 10 puntos. Cuentan como bien FINALIZADO y PAGADO. Restan una cancelación injustificada del técnico y una disputa que el técnico pierde. Una cancelación justificada no resta. Un técnico sin trabajos cerrados recibe 5 de 10.
- Los otros pesos siguen. Cercanía hasta 40, valoración hasta 30 y disponibilidad hasta 20. La cercanía se decide por parecido del código postal. La distancia en km que se enseña es fija según el parecido y no es real.
- Motivo: decisión de Roberto, respuesta 7.
- Evidencia: `services/MatchingService.java:85-112`, `dto/TrabajoProfesionalDTO.java`, prueba `MatchingServiceTest`.

### 12.7 Todas las categorías piden licencia
- Qué dice el v1: `requiere_licencia` tiene valor por defecto verdadero y RN-01 habla de categorías con licencia. Una categoría sin licencia no necesita validación.
- Qué hace la app: las 6 categorías iniciales piden licencia, también Albañilería y Pintura. Un técnico necesita acreditación validada en cualquier categoría para presupuestar.
- Motivo: decisión de Roberto, respuesta 9.
- Evidencia: `db/seeds/01_categorias.sql`.
- Una base ya creada con Albañilería y Pintura sin licencia se actualiza con el script `db/actualizaciones/04_categorias_licencia.sql`. Ver 12.19.

### 12.8 Panel del administrador
- Qué dice el v1: RF-26 pide métricas globales. La captura V-14 enseña un selector de fechas y un gráfico.
- Qué hace la app: selector de 30 días y de 6 meses. Cada indicador muestra el porcentaje frente al periodo anterior. Hay un gráfico de facturación por meses. Los datos salen de una consulta por periodo.
- Motivo: decisión de Roberto, respuesta 31.
- Evidencia: `views/admin/PanelDashboard.java`, `views/admin/GraficoFacturacion.java`, `services/PeriodosDashboard.java`, `enums/PeriodoDashboard.java`, prueba `AnaliticaDashboardTest`.
- Sin probar el SQL contra MySQL.

### 12.9 Fotos de ejemplo en la demo
- Qué dice el v1: no habla de datos de demo.
- Qué hace la app: las averías de la demo llevan 2 fotos. Son dibujos que crea la propia app con el texto Foto de ejemplo. Así la demo cumple la regla de 2 fotos.
- Motivo: decisión de Roberto, respuesta 35.
- Evidencia: `util/DibujoFotoDemo.java`, `util/FotosDemo.java`, `util/DatosDemo.java`, pruebas `DibujoFotoDemoTest` y `FotosDemoTest`.

### 12.10 Pantalla de Categorías del administrador
- Qué dice el v1: CU-22 y RF-29 piden dar de alta, baja y modificar categorías y sus comisiones.
- Qué hace la app: opción Categorías en el menú del administrador con tabla y formulario. Usa `listar`, `crear`, `actualizar` y `eliminar` del servicio.
- Motivo: decisión de Roberto, respuesta 34. Programar las pantallas que faltan.
- Evidencia: `views/admin/PanelCategorias.java`, `views/admin/PanelesAdmin.java:17`, `services/CategoriaService.java`, prueba `CategoriaServiceTest`.

### 12.11 Mínimo 2 fotos JPG o PNG
- Qué dice el v1: CU-05 y RF-05 hablan de imágenes adjuntas sin mínimo. El límite es 10 MB y formato JPG, PNG o PDF.
- Qué hace la app: hacen falta al menos 2 fotos JPG o PNG. El PDF se puede adjuntar pero no cuenta como foto. La regla está en el servicio y la vista solo avisa.
- Motivo: decisión de Roberto del 16/11. Ver respuesta 2.
- Evidencia: `services/SolicitudService.java:58` y `:278-283`, `util/FileManager.java`, prueba `FotosSolicitudTest`.

### 12.12 Disputa sin pago y zona al emitir presupuesto
- Qué dice el v1: CU-24 reembolsa al cliente o libera el pago al técnico. CU-14 pide una avería en la zona del técnico.
- Qué hace la app: si el cliente no registró ningún pago, la disputa solo se resuelve cancelando la obra sin reembolso. Dar la razón al técnico lanza `ValidationException`. La pantalla desactiva Liberar pago y la auditoría guarda `DISPUTA_CANCELACION_SIN_PAGO`. Al emitir un presupuesto el servicio comprueba la zona con los 3 primeros dígitos. El botón Ofertar se desactiva si la avería está fuera de zona.
- Motivo: sin pago no hay dinero que liberar y la obra no puede quedar en PAGADO. La zona ya filtraba el marketplace y el aviso, y faltaba al presupuestar.
- Evidencia: `services/PagoService.java`, `services/PresupuestoService.java`, `services/SolicitudService.java`, `views/admin/PanelDisputas.java`, `views/profesional/PanelMarketplace.java`, pruebas `PagoServiceTest`, `PresupuestoServiceTest` y `SolicitudAvisoZonaTest`.

### 12.13 Cambiar la contraseña con la sesión abierta
- Qué dice el v1: RF-03 pide consultar y modificar datos y preferencias de la cuenta. CU-03 solo cubre recuperar la contraseña olvidada.
- Qué hace la app: opción Cambiar contraseña en el pie del menú lateral para los tres roles. El diálogo pide la contraseña actual, la nueva y su repetición. La nueva tiene que cumplir las reglas de contraseña y ser distinta de la actual.
- Cambio de comportamiento: `AuthService.cambiarPassword` lanza `ValidationException` con el campo `actual` si la contraseña actual está vacía o es incorrecta. Antes lanzaba `AccessDeniedException`. Una contraseña nueva débil o igual a la actual lanza `ValidationException` con el campo `nueva`. La vista usa el campo para pintarlo en rojo.
- Motivo: la vista necesita saber qué campo falla. Decisión de Roberto, respuesta 34, programar las pantallas que faltan.
- Evidencia: `views/DialogoCambiarPassword.java`, `services/AuthService.java`, `controllers/AuthController.java`, prueba `AuthServiceTest`. Commit 02db490.
- Sin ver en la aplicación real.

### 12.14 Mi perfil del cliente
- Qué dice el v1: RF-03 pide que los usuarios consulten y modifiquen sus datos personales. Solo el técnico tenía pantalla de perfil.
- Qué hace la app: pantalla Mi perfil del cliente con nombre, apellidos, teléfono y dirección. El correo y el NIF se ven pero no se editan. El servicio comprueba largos y formato de teléfono y marca el campo que falla. Al guardar se refresca el nombre del menú con `SessionManager.actualizarUsuario`, sin reiniciar la sesión.
- Motivo: decisión de Roberto, respuesta 34.
- Evidencia: `views/cliente/PanelPerfilCliente.java`, `views/cliente/PanelesCliente.java`, `services/UsuarioService.java`, `security/SessionManager.java`, pruebas `UsuarioServiceTest` y `AuthServiceTest`. Commit 02db490.
- El administrador sigue sin pantalla de perfil. Solo tiene cambiar contraseña.
- Sin ver en la aplicación real.

### 12.15 Cambiar la fecha de una cita
- Qué dice el v1: RF-10 permite solicitar el cambio de fecha y hora de una cita confirmada. RF-18 define la cancelación justificada del técnico. CU-11 agrupa cancelar y reprogramar con RN-07.
- Qué hace la app: botón Cambiar fecha en Mis solicitudes del cliente y en Mis obras del técnico. Un diálogo compartido enseña el calendario y las franjas libres. La cita conserva su duración. Se exigen al menos 24 horas de margen y se comprueba el solapamiento con RN-02, ya en `CancelacionService.reprogramarCita`. La otra parte recibe un aviso.
- Límites conocidos. Las franjas de la pantalla son de 1 hora. Una cita de 2 horas puede verse libre y el servicio la rechaza al guardar. El técnico no puede dar causa justificada al reprogramar porque el v1 solo la define al cancelar. No hay límite de veces que se reprograma. No hay pruebas nuevas de esta pantalla.
- Motivo: decisión de Roberto, respuesta 34.
- Evidencia: `views/components/DialogoCambiarFecha.java`, `views/cliente/PanelMisSolicitudes.java`, `views/profesional/PanelObraActiva.java`, `controllers/ClienteController.java`, `controllers/ProfesionalController.java`, `services/CancelacionService.java`. Commit b1fc000.
- Sin ver en la aplicación real.

### 12.16 Mensajes entre cliente y técnico
- Qué dice el v1: RF-31 pide un chat vinculado a una solicitud para resolver dudas antes y durante el servicio.
- Qué hace la app: diálogo con burbujas, envío con Enter y botón Actualizar. El cliente lo abre desde Mis solicitudes. Si hay varios técnicos con presupuesto elige con quién habla. El técnico lo abre desde Mis obras. El receptor recibe un aviso. Los mensajes se marcan leídos al abrir. El servicio exige que una parte sea el cliente dueño y la otra un técnico con presupuesto en la solicitud.
- Correcciones tras revisar: los nombres de usuario se pintaban como HTML en la cabecera, había un técnico con el nombre repetido en la elección y faltaba proteger el doble clic al enviar.
- Pendientes sin decidir, ver sección 14. El técnico solo entra desde Mis obras, así que si el cliente le escribe antes de aceptar su presupuesto no puede leerlo ni contestar. El servicio no restringe por estado de la solicitud ni del presupuesto. No hay contador de no leídos ni refresco automático.
- Motivo: decisión de Roberto, respuesta 34.
- Evidencia: `views/components/DialogoMensajes.java`, `services/MensajeriaService.java`, `controllers/GeneralController.java`, prueba `MensajeriaServiceTest` con 9 casos. Commit a1a3657.
- Sin ver en la aplicación real.

### 12.17 Pedir reenvío de un documento, CU-21 E-01
- Qué dice el v1: CU-21 E-01. Si el archivo está corrupto o no se ve, el sistema informa al administrador y le deja pedir el reenvío al profesional.
- Qué hace la app: botón Pedir reenvío en Credenciales. El administrador escribe un motivo obligatorio de hasta 200 caracteres. El técnico recibe un aviso y queda una fila en la auditoría. La acreditación sigue en PENDIENTE.
- Limitación: el técnico no puede subir otro documento mientras la acreditación esté pendiente. Solo puede si se la rechazan. El aviso se manda pero el técnico no tiene dónde reenviar.
- Pendiente con dos salidas, ver sección 14. Una es dejar cambiar el documento de una acreditación pendiente. La otra es que el administrador rechace y el técnico reenvíe.
- Motivo: no hubo tiempo de cerrarlo.
- Corregido tras revisar: el límite del motivo, botones sin estilo y pruebas de fallo que faltaban.
- Sin ver en la aplicación real.

### 12.18 Copias de seguridad, RNF-15
- Qué dice el v1: RNF-15 pide un procedimiento o script de respaldo de MySQL que permita restaurar el esquema y los datos.
- Qué hace la app: carpetas `scripts/backup` y `scripts/restore` con versión para Windows y para Linux. La guía está en el README. Se lanzan a mano. No hay copia programada.
- Sustituye la fila que decía que no había copias programadas.
- Motivo: cumplir RNF-15 con scripts simples que Roberto pueda explicar.
- Sin ver en la aplicación real.

### 12.19 Script de licencias de categorías
- Qué dice el v1: `requiere_licencia` vale verdadero por defecto.
- Qué hace la app: script `db/actualizaciones/04_categorias_licencia.sql`. Pone todas las categorías con licencia en una base ya creada. Así Albañilería y Pintura también piden acreditación. Ver 12.7.
- Motivo: no borrar el volumen de Docker para aplicar la decisión de Roberto.

### 12.20 Demo con dos zonas
- Qué dice el v1: no habla de datos de demo.
- Qué hace la app: la demo usa dos zonas. La 417 y la 410. Manuel vive en 41010. En la zona 410 solo hay fontanero. Así se ve que el aviso y el marketplace filtran por los 3 primeros dígitos del código postal.
- Para verlo hay que vaciar la base y volver a crearla con `--seed`.
- Motivo: sin dos zonas el filtro de 12.5 no se notaba.
- Sin ver en la aplicación real.
- Ampliada después. Ver 12.23.

### 12.21 Bandeja de mensajes con contadores
- Qué dice el v1: RF-31 pide un chat ligado a una solicitud para resolver dudas antes y durante el servicio. RF-30 habla de avisos por mensajes recibidos.
- Qué hace la app: opción Mensajes en el menú del cliente y del técnico. Una fila por solicitud y persona con la que se puede hablar. El técnico ve también las averías donde su presupuesto aún no está aceptado, así puede leer y contestar antes. El menú y los botones Mensajes enseñan cuántos mensajes quedan sin leer. Cada conversación marca como leídos solo sus mensajes. El diálogo trae los mensajes nuevos cada 10 segundos.
- Motivo: decisión de Roberto del 02/12/2026. Arreglar que el técnico no veía los mensajes y añadir los contadores.
- Sigue igual: el servicio no cierra el chat por el estado de la solicitud ni del presupuesto.
- Evidencia: `views/PanelMensajes.java`, `services/MensajeriaService.java`, `dto/ConversacionDTO.java`, `views/VentanaPrincipal.java`, prueba `MensajeriaServiceTest`. Commit e70b996.
- Sin ver en la aplicación real.

### 12.22 Cambiar fecha con duración, causa justificada y tope
- Qué dice el v1: RF-10 deja al cliente pedir otra fecha. RF-18 deja al técnico dar una causa justificada, como una avería del vehículo o fuerza mayor. CU-11 agrupa cancelar y reprogramar con RN-07.
- Qué hace la app: las franjas del diálogo duran lo mismo que la cita y la propia cita no cuenta como ocupada. Lo que sale libre es lo que se puede guardar. El técnico puede mover la cita con menos de 24 horas si marca causa justificada y escribe el motivo. El cliente recibe el motivo en el aviso. El administrador lo ve en el expediente del técnico. El cliente no puede usar la causa justificada. Una misma cita se puede cambiar como mucho 2 veces. Después hay que cancelar.
- Datos: tabla nueva `reprogramaciones` con la cita, quién la movió, si fue justificada, el motivo, las horas de antelación y la fecha y hora de antes. Script `db/actualizaciones/05_reprogramaciones.sql`. Ya son 19 tablas.
- Motivo: decisiones de Roberto del 02/12/2026. La causa justificada salta las 24 horas. El tope es 2. Se usó una tabla y no una columna en `citas` para guardar también el motivo y la fecha anterior.
- Evidencia: `services/CancelacionService.java` métodos `reprogramarCita` y `franjasParaReprogramar`, constante `MAX_REPROGRAMACIONES = 2`, `views/components/DialogoCambiarFecha.java`, `views/admin/ExpedienteCuenta.java`, prueba `CancelacionServiceTest`. Commit 6b93f6d.
- Sin ver en la aplicación real ni probado el SQL contra MySQL.

### 12.23 Demo ampliada y desplegable de cuentas
- Qué dice el v1: no habla de datos de demo.
- Qué hace la app: cada zona, la 417 y la 410, tiene un técnico acreditado de cada una de las 6 categorías. Son 12 técnicos. Hay 4 clientes nuevos, 2 por zona, con 2 averías abiertas de categorías distintas y fotos de ejemplo. En el inicio de sesión las tarjetas Cliente y Profesional abren una lista con todas las cuentas, su oficio y su zona. Al elegir una se entra con ella.
- Volver a lanzar `--seed` crea solo las cuentas que faltan y no borra nada.
- Motivo: decisiones de Roberto del 02/12/2026. Un técnico de cada categoría en cada zona y 4 clientes con averías.
- Evidencia: `util/CatalogoDemo.java`, `util/DatosDemo.java`, `views/auth/VistaLogin.java`, prueba `CatalogoDemoTest`. Commit bd14e07.
- Sin ver en la aplicación real.

### 12.24 Diagrama entidad relación
- Qué dice el v1: la sección 1.9.5 tiene el título y el hueco del diagrama, pero está en blanco.
- Qué hay ahora: `docs/modelo-datos/diagrama-er.png` con las 19 tablas, todas sus columnas, PK, FK, UK y cada relación con su verbo y su cardinalidad. La misma información en texto Mermaid en `diagrama-er.mmd`. La imagen la genera `DiagramaER.java`, en la misma carpeta, a partir de las tablas del esquema.
- Cardinalidades según la app: un cliente tiene cero o más viviendas, no al menos una. Ver 3.23.
- Motivo: completar el apartado 1.9.5 del v2. Decisión de Roberto del 02/12/2026.

### 12.25 Logo y paleta carbón e índigo
- Qué dice el v1: sección 1.10 con el tema Dark Slate, azul `#2563EB` de acento y fondos `#0F172A` y `#1E293B`. El logo era un cuadrado azul con una llave dibujado por código.
- Qué hace la app: usa el logo de Roberto, `src/main/resources/images/Logo.png`, en la barra superior, el inicio de sesión, el registro y el icono de la ventana. La app recorta el margen transparente y lo escala a cada tamaño. Si falta el archivo vuelve al dibujo antiguo.
- Paleta nueva, la del logo. Fondos y grises en carbón: `#18181B`, `#27272A` y `#D4D4D8`. Acento en índigo: `#4338CA` para botones y menú, `#6366F1` para foco y gráficos y `#A5B4FC` para texto índigo sobre fondo oscuro. Rojo, naranja y verde no cambian porque marcan urgencia, avisos y éxito.
- Los botones con letra blanca usan el índigo oscuro `#4338CA`, porque el `#6366F1` con blanco no llega al contraste mínimo de lectura. RNF-13.
- El panel de marca del registro pasa de azul a carbón con el logo grande, como el fondo del logo.
- Motivo: decisión de Roberto del 02/12/2026. Que la app tenga su logo y que los colores vayan con él.
- Evidencia: `views/components/Tema.java`, `views/components/Iconos.java`, `themes/LocalRepair.properties`, `themes/LocalRepairDark.properties`, `views/components/Botones.java`, `views/auth/VistaRegistro.java`.

## 13. Diferencias frente al v1

Una tabla por apartado del v1. Cada fila se comprobó en `src/main/java`, en `db` o en `pom.xml`. Los motivos de lo no programado los dio Roberto el 02/12/2026. Las filas que no tenían motivo escrito se completaron el 02/12/2026 a petición de Roberto con un motivo lógico.

### 13.1 Requisitos funcionales y no funcionales

| Qué dice el v1 | Qué hace la app | Por qué |
|---|---|---|
| RF-05 y CU-05 no exigen fotos | Mínimo 2 fotos JPG o PNG. El PDF no cuenta | Decisión de Roberto. Ver 12.11 |
| RF-11 y CU-08 retienen el pago hasta el final | El pago se retiene y el técnico recibe un adelanto del 50 % al empezar | Decisión de Roberto. Ver 12.3 |
| RF-17 acaba en COBRADO | Acaba en PAGADO | Contradicción del v1. El CU-16 y la base ya decían PAGADO |
| RF-17 empieza en ACEPTADO | Empieza en CITA_CONFIRMADA | Contradicción del v1. Ver sección 6.1 |
| RF-12 y RF-13 hablan de radio en km | El radio se guarda pero no filtra. Filtra el código postal por 3 dígitos | No hay coordenadas. Ver 12.5 |
| RF-20 cita la tasa de éxito sin fórmula | Éxito real entre trabajos cerrados. Sin historial 5 de 10 | Decisión de Roberto. Ver 12.6 |
| RF-20 usa la IA para recomendar | El matching se calcula en local con una fórmula | Respuesta 6 de Roberto. En el futuro la IA podrá sugerir |
| RF-30 habla de correo y SMS | Solo avisos dentro de la app y un buzón simulado | Sin servidor de correo real. Fuera de alcance práctico |
| RF-33 recuperación con correo real | Código en ventana simulada. Registro con dos códigos simulados | Respuesta 8. Ver 12.2 |
| RN-01 con categorías con y sin licencia | Todas las categorías piden licencia | Decisión de Roberto. Ver 12.7 |
| RF-26 métricas globales | Selector de 30 días y 6 meses, porcentaje y gráfico mensual | Decisión de Roberto. Ver 12.8 |
| RF-27 guarda la tasa de aceptación | La columna existe pero siempre vale verdadero | Sin programar. Ver sección 14 |
| RF-03 perfil para todos | Perfil del técnico y del cliente. Cambiar contraseña para los tres roles. El administrador no tiene perfil | Decisión de Roberto. Ver 12.13 y 12.14 |
| RF-10 y RF-18 reprogramar | Cancelar y cambiar la fecha. El técnico con causa justificada puede mover la cita con menos de 24 horas. Tope de 2 cambios por cita | Decisión de Roberto. Ver 12.15 y 12.22 |
| RF-31 mensajería | Pantalla Mensajes para cliente y técnico. El técnico habla antes de que le acepten el presupuesto. Contador de no leídos y refresco cada 10 segundos | Decisión de Roberto. Ver 12.16 y 12.21 |
| RF-29 categorías | Pantalla de Categorías hecha | Ver 12.10 |
| RNF-01 BCrypt o Argon2 | BCrypt con la librería `bcrypt` | Elección entre las dos opciones del v1 |
| RNF-09 el primero, cobertura del 80 % | Hay pruebas JUnit 5 de las reglas críticas. La cobertura del 80 % no se mide. Es una diferencia con RNF-09 | No se añadió JaCoCo porque no estaba en el stack del v1. Se probaron las reglas críticas con pruebas JUnit |
| RNF-15 copias de seguridad | Scripts de copia y restauración en `scripts/backup` y `scripts/restore` para Windows y Linux, con guía en el README | Ver 12.18 |
| RNF-08 y RNF-09 aparecen dos veces con distinto texto | En el v2 los de usabilidad pasan a RNF-16 y RNF-17. Los de arquitectura y calidad siguen como RNF-08 y RNF-09 | Numeración repetida del v1. Así no cambia ningún otro número. Confirmado por Roberto el 02/12/2026 |
| RF-09 muestra los repuestos utilizados | Los materiales son un importe y un texto, no una lista de repuestos | Un texto libre basta para que el cliente sepa qué se puso. Una lista de repuestos pide un catálogo, y gestionar inventario está fuera de alcance. Ver anexo 11 |
| RF-11 comprobante o factura simplificada | Factura simplificada en PDF desde el libro técnico con la obra terminada. No hay justificante al pagar | Aceptado por Roberto como mejora. Ver 5.10 |
| RF-17 el técnico lleva la obra hasta el cobro | El técnico avanza hasta FINALIZADO. PAGADO llega con la conformidad del cliente o solo a los 4 días | Respuestas 4 y 5. Ver 4.4 y 5.3 |
| RF-20 cercanía en km | La distancia en km que se enseña es fija según el parecido del código postal | No hay coordenadas y el GPS está fuera de alcance. Ver 4.6 |
| RF-22 ServiBot para el técnico | Solo se abre desde Mis obras | El técnico consulta dudas mientras trabaja en una obra concreta. Por eso está en Mis obras, junto a los datos de la avería. Ver anexo 11 |
| RF-25 y RN-04 cancelaciones de 7 días | Se cuentan en la tabla `cancelaciones`. El administrador puede cambiar una cancelación a justificada o injustificada | Respuesta 14. Ver 5.2 |
| RF-28 bloquear cuentas | Una cuenta BLOQUEADO no puede iniciar sesión | Respuesta 10. Ver 5.8 |
| RF-32 guarda comprobantes de pago | Se guardan fotos y licencias. No hay archivos de comprobante de pago | El pago es simulado y no hay pasarela real. El comprobante es la factura simplificada en PDF que genera la app, así que no hace falta subir archivos. Ver 3.6 |
| RN-07 citada sin definir | Retención del 0 % con más de 48 h, 10 % entre 24 y 48 h y 30 % con menos de 24 h. Reembolso total si cancela el técnico | Respuesta 13. Ver 5.1 |
| Sin regla de horario de las citas | De 08:00 a 20:00 y de 1 a 8 horas, igual al reservar y al reprogramar | Respuesta 11. Ver 5.5 |
| Sin regla para solicitudes sin presupuestos | Una solicitud sin presupuestos vivos vuelve a abierta y se avisa al cliente | Respuesta 12. Ver 5.4 |
| RNF-02 quita los datos personales | Se quitan correo, teléfono, DNI, direcciones y códigos postales. Un nombre propio escrito en el texto no se quita. La auditoría guarda un resumen y no el texto | Límite conocido. Decisión de Roberto. Ver 3.8 y 6.10 |
| RNF-06 menos de 1,5 s con 10.000 registros y 50 consultas | No se ha medido así. Hay una medida de 55 a 60 ms con 20.003 solicitudes y un usuario | No comprobado. Ver 7.3 |
| RNF-10 logs sin datos personales | El log principal no tiene correos. El buzón simulado guarda correo y código en claro y no se sube al repositorio. El log es texto plano | Es parte de la simulación. Ver 3.10 |
| RNF-13 teclado completo | Enter funciona en acceso, registro, recuperación, valorar, viviendas y mensajes. Esc solo en algunos diálogos. El contraste no se ha medido | Se dio prioridad a Enter y Esc en los formularios que más se usan. El resto se maneja con Tab y ratón. Medir el contraste queda para una revisión de accesibilidad. Ver 3.11 y 7.4 |
| RNF-14 fallo de la IA a los 5 s | El modo manual existe. La API real no se ha probado. Se usa el simulador | No comprobado. Ver 7.1 |

### 13.2 Casos de uso y especificaciones

| Qué dice el v1 | Qué hace la app | Por qué |
|---|---|---|
| CU-01 sin verificación | Dos códigos simulados antes de crear la cuenta. NIF obligatorio. Teléfono del técnico | Decisiones de Roberto. Ver 12.1 y 12.2 |
| CU-03 envía un token por correo | El código sale en una ventana que imita el correo | Sin correo real. Ver 12.2 |
| CU-05 paso 10 avisa a la categoría y zona | Avisa a los técnicos de la categoría con los 3 primeros dígitos del código postal | Decisión de Roberto. Ver 12.5 |
| CU-05 E-02 solo título y descripción obligatorios y 10 MB | Además 2 fotos JPG o PNG | Decisión de Roberto. Ver 12.11 |
| CU-07 reserva y acepta el presupuesto | Además registra el pago retenido en la reserva y hay botón Pagar ahora si falla | Cambio ligado al pago en dos partes. Ver 12.3 |
| CU-14 precondición con solicitud en la zona del técnico | Al emitir presupuesto se comprueba la zona con los 3 primeros dígitos | Se cumple la precondición del v1. Ver 12.12 |
| CU-16 camino feliz con PENDIENTE_REPUESTO | Igual. Sin pago retenido no se puede pasar a En proceso. El adelanto se envía en ese paso | Ver 12.3 |
| CU-16 paso 4 guarda la ubicación geográfica si aplica | No se guarda ubicación | La app es de escritorio y el v1 deja GPS y rastreo fuera de alcance. La ubicación no aporta y se guarda solo la hora |
| CU-21 E-01 permite pedir reenvío del documento | Botón Pedir reenvío con motivo de hasta 200 caracteres, aviso y auditoría. La acreditación sigue PENDIENTE y el técnico no puede resubir hasta que la rechacen | No hubo tiempo de cerrarlo. Ver 12.17 y la sección 14 |
| CU-22 gestionar categorías | Pantalla hecha | Ver 12.10 |
| CU-23 FA-02 BLOQUEADO_DEFINITIVO | Estado BLOQUEADO | Contradicción del v1 con la base |
| CU-11 reprogramar o cancelar con RN-07 | Cancelar con RN-07. Reprogramar con botón Cambiar fecha, al menos 24 horas antes salvo causa justificada del técnico, sin solapes y como mucho 2 veces | Ver 12.15 y 12.22 |
| CU-24 disputas | Hay pestaña de Disputas en Cuentas. Si no hay pago registrado solo se puede cancelar la obra sin reembolso | Ver 12.12 |
| CU-18 usa RN-11 | Se implementa con la fórmula de 12.6. RN-11 no está definida en el v1 | Contradicción del v1 |
| RN-05 a RN-11 sin definir | RN-05 y RN-07 se programaron. De las demás el v1 no da texto | Contradicción del v1 |
| CU-14 paso 2 botón Generar presupuesto | El botón se llama Ofertar | Ofertar es más corto, cabe en el panel del marketplace y el técnico lo entiende igual. Ver anexo 11 |
| CU-16 paso 5 guarda cada estado con fecha y hora | Solo se guarda la fecha del último cambio. No hay tabla de historial. Los pasos de la ficha son aproximados en obras canceladas o en disputa | La ficha necesita el estado actual y cuándo cambió. Una tabla de historial añade una escritura en cada paso y ninguna pantalla la pedía. Ver 3.13 |
| CU-18 distancia real | La cercanía sale del parecido del código postal | No hay coordenadas. Ver 3.14 y 4.6 |
| CU-23 paso 5 aviso por correo al congelar | Aviso en la campana de la app. El envío externo solo se anota en el log | Fuera de alcance práctico. Ver 4.7 |
| CU-23 E-01 se puede terminar la obra EN_PROCESO | Se pueden terminar las obras EN_CAMINO, EN_PROCESO y PENDIENTE_REPUESTO. Una cuenta bloqueada no mueve ninguna | Son obras ya empezadas. Ver 4.5 |
| CU-24 y RN-09 disputas | Se abren desde la cita confirmada hasta finalizada. Se sale a pagado o a cancelado por el cliente | Respuesta 15. Ver 5.6 |

### 13.3 Casos límite de la sección 1.8

| Qué dice el v1 | Qué hace la app | Por qué |
|---|---|---|
| Validar con `StringUtils.isBlank` | Clase propia `Validador` | Respuesta 17. No se añadió una librería |
| Duplicados por correo o NIF | Correo único y NIF único con restricciones UNIQUE y `DuplicateKeyException` | Ver 12.1 |
| Registro duplicado sugiere recuperar contraseña | El error sale en el campo. El enlace no está junto al error | No hubo tiempo de desarrollarlo |
| Adjuntos con firma MIME | `FileManager` comprueba extensión y tamaño | Comprobar la firma real del archivo es demasiado trabajo para un proyecto de clase y no hubo tiempo |
| Fallo de IA a los 5 segundos con modo manual | Igual. Hay un simulador con `ai.provider=mock` | El simulador sirve para la demo sin clave |
| Pérdida de conexión con pantalla de reintento | Rollback y aviso. No hay pantalla de reintento propia | La app muestra el error en un diálogo y el usuario repite la acción. No hubo tiempo de hacer una pantalla propia |
| Transacciones con rollback | `TransaccionUtil` hace el rollback | Respuesta 36 |
| Botón desactivado hasta tener lo mínimo | Se cumple al publicar una avería. En Emitir presupuesto el botón está activo y avisa al enviar | El presupuesto tiene campos que se calculan entre sí. Con el botón activo el técnico recibe un aviso de qué falta, en vez de no saber por qué no puede pulsar. Ver 3.17 |
| Aviso con la lista exacta de campos que faltan | El aviso no da la lista | Cada campo que falla se marca en rojo con su mensaje. Eso ya dice qué hay que completar. Ver 3.18 |
| Archivo de más de 10 MB se avisa al elegirlo | Se comprueba al publicar | Se comprueba al publicar porque es cuando se guardan los archivos. Así la regla está en un solo sitio, el servicio. Ver 3.19 |
| Recurso que ya no existe refresca la lista. Acceso denegado vuelve al panel | Sale el mensaje de error. No se refresca ni se vuelve al panel. Solo la cuenta suspendida cierra la sesión | El mensaje ya explica qué pasó y la lista se recarga con un clic. Hacerlo solo pedía conocer el tipo de error en cada pantalla. Ver 3.21 |

### 13.4 Modelo de datos y DDL

| Qué dice el v1 | Qué hace la app | Por qué |
|---|---|---|
| 12 tablas | 19 tablas. Se añaden `adjuntos_solicitud`, `cancelaciones`, `notificaciones`, `mensajes`, `tokens_recuperacion`, `auditoria_admin` y `reprogramaciones` | Faltaban para RF-30, RF-31, RF-33, RN-04, las fotos y el tope y la causa al reprogramar. Ver 12.22 |
| `usuarios` sin NIF | Columna `nif` UNIQUE | Ver 12.1 |
| `profesionales` sin teléfono | Columna `telefono` | Ver 12.2 |
| `pagos` sin adelanto | `importe_adelanto`, `fecha_adelanto` e `importe_reembolsado` | Ver 12.3 y RN-07 |
| `comision_plataforma` descrita como porcentaje | Importe en euros | Contradicción del v1 |
| Índices y columnas del v1 | Índices nuevos y columna `fecha_actualizacion` | Respuestas 18, 19 y 20 |
| Diagrama ER en blanco | Diagrama de las 19 tablas con columnas, claves y cardinalidades en `docs/modelo-datos/diagrama-er.png` | El apartado 1.9.5 estaba vacío. Ver 12.24 |
| Sin scripts de actualización | Cinco scripts en `db/actualizaciones` | Para no borrar el volumen de Docker |
| 1.9.4 cada cliente tiene al menos una vivienda | Cero o más. La vivienda solo se exige al publicar una avería | Así el registro es más corto. La vivienda se pide cuando hace falta, al publicar la primera avería. Ver 3.23 |
| `acreditaciones_profesional` con estado y fecha | Añade motivo, administrador y fecha de la revisión | Para CU-21. Ver 4.11 |
| `auditoria_ia` sin latencia | Añade `latencia_ms` y la enseña al administrador | El v1 hablaba de la latencia. Ver 4.16 |
| `presupuestos` sin descripción | Añade `descripcion` | Guardar el texto del presupuesto. Ver 4.13 |
| `cancelaciones_semana` en profesionales | Sigue, pero RN-04 cuenta en la tabla `cancelaciones`. El matching y las vistas usan la columna | Dato repetido. Ver sección 6 |
| Sin datos iniciales | Carga de 6 categorías que piden licencia | Respuestas 9 y 27. Ver 5.16 |

### 13.5 Arquitectura

| Qué dice el v1 | Qué hace la app | Por qué |
|---|---|---|
| Capas views, controllers, services, repository, models | Igual. Más dto, enums, util, security, config y exceptions | Sin diferencia de fondo |
| `PresupuestoController` y `AgendaController` | `AdminController`, `AuthController`, `ClienteController`, `GeneralController` y `ProfesionalController` | Respuesta 21 |
| Pool de conexiones `DataSource` | `DriverManager` con una conexión por operación | Más simple y suficiente. HikariCP descartada |
| `AIServiceClient` recomienda profesionales | El matching es `MatchingService` en local. El cliente de IA hace triaje, redacción y ServiBot | Respuesta 6 |
| Docker y Portainer | Solo Docker con MySQL en el puerto 3307 | Respuesta 32 |
| Transacciones entre acceso a datos y servicios | Las abren y cierran los servicios con `TransaccionUtil`. Los DAO hacen los bloqueos | Respuesta 36. Ver 4.17 |
| Bloqueo de filas solo en las citas | También en presupuestos y solicitudes | Ver 3.33 |
| Toda la lógica en services | Algunas vistas repiten cálculos y avisos. Los servicios vuelven a validar, así que no hay agujero | La vista repite algunos cálculos para enseñarlos al momento mientras se escribe. La regla buena está en el servicio, que lo vuelve a comprobar al guardar. Ver 3.25 |

### 13.6 Clases

| Qué dice el v1 | Qué hace la app | Por qué |
|---|---|---|
| `Usuario.validarPassword` | No existe en el modelo | Respuesta 22 |
| `Profesional` con `estaActivo` y `actualizarPuntuacionMedia` | Existen. Nadie los llama | Respuesta 23 |
| `PresupuestoService.emitirPresupuesto` recibe `Presupuesto` | Recibe `PresupuestoDTO` | Respuesta 24 |
| `PenalizacionService` con 2 DAO | Más dependencias. Avisa y apunta el motivo | Respuesta 25 |
| DAO `guardar` y `obtenerPorId` | `insertar` y `buscarPorId` | Respuesta 26 |
| `double` en `Profesional` y `Presupuesto` | `BigDecimal` | Precisión con dinero |
| Sin clases de pago ni cancelación | `PagoService`, `CancelacionService`, `DisputaService`, `EstadoObraService` y otras | Necesarias para RF-11, RN-07 y RF-17 |
| `Cliente` gestiona sus viviendas | `agregarVivienda` y `obtenerViviendaPorId` existen pero nadie los llama. Las viviendas se leen con el DAO | Las viviendas se leen de la base cuando hacen falta. Guardarlas dentro del objeto podía dejar datos viejos en memoria. Ver 3.27 |
| `SolicitudAveria.esEditable` | Existe sin usarse | Las vistas preguntan al servicio qué se puede hacer según el estado. El método se deja en el modelo para usarlo más adelante. Ver 4.21 |
| Sin clases de apoyo | `MatchingService`, `TransaccionUtil`, `JdbcUtils` y los paquetes `dto`, `security`, `config` y `util` | `JdbcUtils` es la refactorización R1. Ver 5.15 |

### 13.7 Interfaz

| Qué dice el v1 | Qué hace la app | Por qué |
|---|---|---|
| V-02 Registro con los campos del wireframe | Más NIF, teléfono del técnico y verificación | Ver 12.1 y 12.2 |
| V-14 con selector y gráfico | Hecho | Ver 12.8 |
| V-13 Cuentas | Pestañas nuevas de Registro y Disputas | Respuesta 30 |
| V-11 con nombre, dirección y Llamar cliente | Se enseñan datos de contacto del cliente | Ver sección 5.12 |
| Tema Dark Slate con `#0F172A`, `#1E293B`, `#2563EB` y `#10B981` | Paleta nueva del logo: carbón `#27272A`, `#18181B` y `#D4D4D8` e índigo `#6366F1`, `#4338CA` y `#A5B4FC`. Arranca en tema claro y se puede cambiar | Respuesta 28. La paleta cambió para ir con el logo de la app. Ver 12.25 |
| Cliente con Mi perfil | Pantalla Mi perfil con nombre, apellidos, teléfono y dirección. Cambiar contraseña en el menú | Ver 12.13 y 12.14 |
| `FlatLaf.properties` con Dark Slate | Archivos `LocalRepair.properties` y `LocalRepairDark.properties` con la paleta carbón e índigo. El verde de éxito es `#059669` o `#34D399` | Hay dos temas, claro y oscuro, y cada archivo lleva el nombre de la app. El verde se cambió por uno que se lee mejor sobre fondo claro y oscuro. Ver 3.28 |
| V-01 tres cuentas de demo | Las tarjetas Cliente y Profesional abren una lista con todas las cuentas | Ver 12.23 |
| V-03 botón Ver en libro | Ficha Ver detalle con estado, pasos, cita y fotos | Revisión de usabilidad P10. Ver 4.25 y 5.11 |
| V-05 tarjetas de presupuestos | Añade Mejor precio y Técnicos recomendados | Que el matching se vea. Ver 4.26 |
| V-08 filtro por radio | Filtra por código postal. El radio no filtra | No hay coordenadas. Ver 6.5 |
| V-10 agenda | Calendario del mes y hoja de ruta del día | Petición de Roberto. Ver 4.27 |
| Sin pantalla | Mensajes, Categorías, Cambiar contraseña, Cambiar fecha, Disputas y Registro de acciones | Respuestas 30 y 34. Ver 12.10, 12.13, 12.15, 12.21 y 4.28 |

### 13.8 Tecnologías

| Qué dice el v1 | Qué hace la app | Por qué |
|---|---|---|
| Java 17, Swing, FlatLaf, MySQL 8, JDBC, JUnit 5, Gson | Igual | Sin diferencia |
| Sin sistema de build | Maven | El enunciado pide un build |
| Sin librería de hash | BCrypt con `bcrypt` | RNF-01 |
| Sin librería de PDF | OpenPDF | Exportar el libro y la factura |
| Sin empaquetado | `maven-shade` | Respuesta 33 |
| Docker y Portainer | Solo Docker | Respuesta 32 |
| Git con ramas por funcionalidad y mensajes semánticos | Todo en `main`, mensajes en español sin prefijos. El historial se reescribió dos veces | Instrucciones de trabajo del proyecto. Registro filas IM-05 e IM-13. Ver 4.29 |
| `HttpClient` con peticiones HTTP/2 asíncronas | Envío síncrono | Cada llamada a la IA espera en un hilo aparte con TareaAsync y la pantalla no se congela. Con eso el envío síncrono es más simple y basta. Ver 4.6 y 10.12 |
| Sin datos de demo | Modo `--seed` con 12 técnicos, 7 clientes y trabajos antiguos con fotos de ejemplo | Ver 5.21, 12.9, 12.20 y 12.23 |

### 13.9 Registro y evaluación del uso de IA

| Qué dice el v1 | Qué es cierto ahora | Por qué |
|---|---|---|
| 1.12 solo recoge las filas IA-01 a IA-08 del diseño | Hay que añadir el registro de la implementación, filas IM-01 a IM-58 | Ver 10.17 |
| 1.12 IA-02 formaliza RN-05 a RN-11 | Solo existen RN-05 y RN-07 | Ver 3.31 |
| 1.12 IA-07 y 1.13.1 citan `FlatLaf.properties` | No existe con ese nombre | Ver 10.11 |
| 1.13.1 dice que el diagrama ER se hizo en Mermaid | En el v1 la sección 1.9.5 quedó en blanco. El v2 ya lleva el diagrama, con versión Mermaid en `diagrama-er.mmd` | Ver 10.8 y 12.24 |
| 1.13.2 propuestas rechazadas | Añadir que también se descartó HikariCP | Ver 10.15 |
| 1.13.3 cita la auditoría como RF-24 | Es RF-27 y hoy guarda un resumen | Ver 10.13 |
| 1.13.4 decisiones propias | Faltan Maven, OpenPDF y BCrypt. El bloqueo de filas no está solo en las citas. La anonimización no quita nombres | Ver 10.14 |
| 1.13.5 dice que se pasó de 24 a 32 requisitos | Hay 33 y la numeración no coincide | Ver 10.16 |

## 14. Pendiente, no programado

Las pantallas que faltaban se programaron el 02/12/2026. Eran Categorías, cambiar contraseña, Mi perfil del cliente, cambiar fecha y mensajes. Ver 12.10 y 12.13 a 12.16. Lo que queda es esto.

Resuelto el 02/12/2026 por la noche. El técnico ve los mensajes antes de ser aceptado, hay contador de no leídos y refresco cada 10 segundos. Ver 12.21. Las franjas de Cambiar fecha duran lo que la cita, el técnico puede dar causa justificada y hay tope de 2 cambios. Ver 12.22.

Decidido por Roberto el 02/12/2026. Pedir reenvío se queda como está. Si el documento no vale, el administrador lo rechaza y el técnico lo vuelve a enviar.

Límites que quedan.

| Pendiente | Requisito | Qué pasa hoy |
|---|---|---|
| El servicio de mensajes no mira el estado | RF-31 | `MensajeriaService` exige que el técnico tenga un presupuesto en la solicitud. No cierra el chat con obras canceladas, pagadas o presupuestos rechazados |
| El técnico no puede resubir un documento pendiente | CU-21 E-01 | Pedir reenvío avisa al técnico. La acreditación sigue PENDIENTE. Para que reenvíe, el administrador la rechaza |

Otros fallos conocidos sin arreglar.
- La aceptación de la IA no se guarda. `aceptado_por_usuario` siempre vale verdadero.
- Las pantallas del registro con verificación, del pago en dos partes, del panel con gráfico, de Categorías, de cambiar contraseña, de Mi perfil, de cambiar fecha y de mensajes no se han visto en la aplicación real.
- El SQL del panel no se ha probado en MySQL.
- A 1000 píxeles el panel azul del registro corta el final del lema.
- La base de Docker ya creada necesita los scripts 01 a 05 de `db/actualizaciones`.
- No hay diagrama de clases ni medida de cobertura. El diagrama entidad relación ya está. Ver 12.24.
- Sin programar por falta de tiempo. Enlace de recuperar contraseña en el registro repetido, firma real del archivo, pantalla de reintento si se pierde MySQL y medida de cobertura con JaCoCo.
- La pantalla de Cambiar fecha no tiene pruebas propias. Las reglas de `CancelacionService` sí las tienen, también el tope, la causa justificada y las franjas.
