# Cambios para el documento de análisis y diseño v2

## 1. Cómo usar este documento

Fecha: 26/11/2026.

Compara el documento v1 de esta carpeta con la aplicación. El v1 no se ha modificado.

Sale de una revisión en cuatro partes. Funcionales, casos de uso, datos y calidad. Se hizo leyendo el código y no usando la aplicación.

- Las rutas de Java parten de `src/main/java/com/localrepair/`. Las demás parten de la raíz del proyecto.
- Donde pone `Motivo: pendiente de confirmar` no hay ninguna razón escrita. El posible motivo es solo una propuesta. Hay que contestarla en la sección 9 antes de pasarla al v2.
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

1. No hay pantalla para gestionar categorías y comisiones. CU-22 y RF-29.
2. No hay pantalla de mensajería. RF-31.
3. No hay pantalla para reprogramar una cita. RF-10, RF-18 y CU-11.
4. Los técnicos recomendados enseñan una distancia en km que no se calcula. Son valores fijos. CU-18.
5. La aceptación de las respuestas de la IA nunca se registra. RF-27.
6. Faltan el diagrama entidad relación y el diagrama de clases. Sección 1.9.5.
7. La cobertura de pruebas del 80 % no se mide. RNF-09.
8. La optimización O1 no tiene una medición que se pueda demostrar.
9. El README describe clases y pantallas que no existen.
10. El cliente y el administrador no pueden editar su perfil. Nadie puede cambiar su contraseña con la sesión abierta. RF-03.
11. No se guarda la hora de cada cambio de estado de la obra. CU-16.
12. La zona del profesional no se aplica a los avisos ni al presupuestar. CU-05 y CU-14.
13. No existe el campo NIF o CIF. Sección 1.8.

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

- Estado: parcial.
- Pide: consultar y cambiar datos, contacto y preferencias.
- Falta: el cliente y el administrador no pueden editar su perfil. No hay pantalla para cambiar la contraseña. El profesional sí tiene pantalla y el tema claro u oscuro funciona.
- Tamaño: pequeño o medio.
- Evidencia: `services/UsuarioService.java:41-95`, `views/cliente/PanelDashboard.java:130`, `controllers/GeneralController.java:30`, `controllers/AuthController.java:30`.

#### 3.2 RF-10, RF-18 y CU-11 Reprogramar una cita

- Estado: parcial.
- Pide: cancelar o cambiar la fecha de una cita. Para cliente y profesional.
- Falta: cancelar funciona. Reprogramar existe en el servicio y en los controladores pero ninguna pantalla lo usa. La revisión de cancelaciones justificadas por el administrador sí existe.
- Tamaño: medio. Sirve un botón Cambiar fecha que reutilice el calendario de reservar.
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

- Estado: no cumple.
- Pide: crear, cambiar y borrar categorías. Fijar licencia y porcentaje de comisión.
- Falta: hay servicio y controlador pero no hay pantalla. El menú del administrador no tiene esa opción. Las categorías solo vienen de la carga inicial. La comisión no se puede cambiar desde la aplicación.
- Tamaño: medio.
- Evidencia: `services/CategoriaService.java`, `controllers/AdminController.java:97-109`, `views/admin/PanelesAdmin.java:13-18`, `db/seeds/01_categorias.sql`, `docs/entrega-v2/CAMBIOS_V2.md:69`.

#### 3.5 RF-31 Mensajería entre cliente y profesional

- Estado: no cumple.
- Pide: un chat ligado a una solicitud.
- Falta: existen el servicio, la tabla `mensajes` y el controlador. No hay pantalla.
- Tamaño: medio. Sirve un botón Mensajes en la ficha y en Mis obras.
- Evidencia: `services/MensajeriaService.java:70-82`, `controllers/GeneralController.java:53-57`, `docs/entrega-v2/CAMBIOS_V2.md:69`.

#### 3.6 RF-32 Archivos y adjuntos

- Estado: parcial.
- Pide: validar formato y tamaño y guardar fotos, comprobantes de pago y licencias.
- Falta: no se guardan archivos de comprobante de pago. Fotos y licencias sí.
- Tamaño: pequeño. También se puede aceptar como cambio.
- Evidencia: `util/FileManager.java:22` y `:76-87`, `services/SolicitudService.java:197-215`, `services/AcreditacionService.java:71`.

#### 3.7 RF-33 Recuperación y verificación de cuenta

- Estado: parcial.
- Pide: contraseña olvidada, códigos temporales y verificar correo o teléfono.
- Falta: la recuperación funciona con un código de 30 minutos. No se verifica el correo ni el teléfono.
- Motivo: pendiente de confirmar.
- Posible motivo: no hay servidor de correo real. Motivo 8 de la sección 9.
- Tamaño: medio.
- Evidencia: `services/RecuperacionService.java:51-117`, `docs/entrega-v2/CAMBIOS_V2.md:46`.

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
- Falta: hay 23 clases de prueba. El informe del 26/11/2026 a las 08:41 da 254 pruebas sin fallos ni errores. Los flujos críticos tienen pruebas. El porcentaje no se mide porque el `pom.xml` no tiene JaCoCo. El README lo deja para más adelante. No hay pruebas de controladores ni de acceso a datos.
- Sin pruebas propias: AcreditacionService, AdminService, AsistenteService, AuditoriaIAService, CategoriaService, MensajeriaService, NotificacionService, PdfService, UsuarioService, ViviendaService, AIServiceClient, AIServiceFactory y AsistenteIAManual.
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

- Estado: parcial.
- Pide: avisar a los técnicos de la categoría y de la zona. Presupuestar solo averías de la zona. Filtrar el marketplace por la zona.
- Falta: el aviso sale por categoría sin mirar la zona. Al emitir un presupuesto no se comprueba la zona. El servicio admite también solicitudes ya presupuestadas. El radio en km no filtra. En el marketplace solo se envía el código postal a la consulta. Categoría y urgencia se filtran en memoria.
- Tamaño: pequeño para aplicar el código postal en avisos y presupuestos. Grande para un radio real sin coordenadas.
- Evidencia: `services/SolicitudService.java:125-129` y `:288-298`, `services/PresupuestoService.java:246-251`, `views/profesional/PanelMarketplace.java:199` y `:335`, `docs/entrega-v2/CAMBIOS_V2.md:48` y `:82`.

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
- Falta: la cercanía se decide por parecido del código postal. RN-11 no está definida con ese nombre en ningún documento del v2.
- Visto al comprobar el código: la pantalla dice Distancia aproximada en km. Ese número es fijo según el código postal. Puede ser 2, 12, 30 o 50. No se mide ninguna distancia. Además el texto con el detalle de puntos no enseña los puntos de éxito.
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

- Estado: no cumple.
- Pide: no dejar registrar dos veces el mismo NIF o CIF.
- Falta: el campo no existe. El modelo de datos del v1 tampoco lo define.
- Tamaño: medio. Roberto tiene que decidir.
- Motivo: pendiente de confirmar.
- Posible motivo: el modelo del v1 no tiene columna NIF y las columnas del profesional son obligatorias. Falta decidir si se añade el NIF. Motivo 29 de la sección 9.
- Evidencia: `views/auth/VistaRegistro.java:55-62`, `views/admin/CeldasAdmin.java:46`.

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

- Estado: parcial.
- Pide: lo que enseña la captura, con selector de 30 días o 6 meses y gráfico mensual.
- Falta: no hay selector ni gráfico mensual de facturación. La tasa de aceptación no cambia nunca.
- Motivo: pendiente de confirmar.
- Posible motivo: falta de tiempo. Motivo 31 de la sección 9.
- Tamaño: medio.
- Evidencia: `views/admin/PanelDashboard.java:48-62` y `:99`.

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
- La aplicación: exige al menos 2 fotos JPG o PNG. Un PDF se puede adjuntar pero no cuenta. El aviso a técnicos sale por categoría y no por zona.
- Decisión de Roberto del 16/11/2026. La fuente no explica por qué. Fuentes `docs/entrega-v2/CAMBIOS_V2.md:34` y `docs/SUPERVISION.md` punto P1.
- Dos fotos obligatorias. Motivo: pendiente de confirmar.
- Posible motivo: que el técnico vea la avería antes de dar precio. Motivo 2 de la sección 9.
- Aviso sin zona. Motivo: pendiente de confirmar.
- Posible motivo: no se calcula el radio y el filtro por código postal no se llevó a los avisos. Motivo 3 de la sección 9.
- Evidencia: `services/SolicitudService.java:267-298`.

### 4.3 Zona de cobertura, RF-12, CU-12 y alcance 1.2.3

- El v1 decía: códigos postales o radio en km.
- La aplicación: usa un solo código postal base y compara los 3 primeros dígitos. El radio se guarda pero no filtra.
- Motivo escrito: no hay coordenadas y la geolocalización está fuera de alcance. El radio se guarda para una versión futura.
- Evidencia: `services/UsuarioService.java:73-81`, `services/SolicitudService.java:222-238`, `docs/entrega-v2/CAMBIOS_V2.md:48` y `:82`.

### 4.4 Estados de la obra, RF-17, CU-16 paso 3 y V-11

- El v1 decía: RF-17 usa ACEPTADO al principio y COBRADO al final.
- La aplicación: empieza en CITA_CONFIRMADA y acaba en PAGADO. El técnico solo avanza hasta FINALIZADO. PAGADO llega con la conformidad del cliente o solo a los 7 días.
- Motivo de PAGADO escrito: RF-17 y CU-16 se contradecían y la base usa PAGADO. `docs/entrega-v2/CAMBIOS_V2.md:9`.
- Quitar ACEPTADO. Motivo: pendiente de confirmar.
- Posible motivo: ACEPTADO es un estado del presupuesto y CU-16 y la base usan CITA_CONFIRMADA. Motivo 4 de la sección 9.
- Cierre por el cliente. Motivo: pendiente de confirmar. La decisión está escrita sin explicación en `docs/entrega-v2/CAMBIOS_V2.md:31`.
- Posible motivo: pagar solo con el cliente conforme sin dejar el dinero retenido para siempre. Motivo 5 de la sección 9.
- Evidencia: `enums/EstadoSolicitud.java`, `models/SolicitudAveria.java:20-27`, `services/EstadoObraService.java:40-115`.

### 4.5 Cuenta congelada, CU-23 E-01

- El v1 decía: se puede terminar la obra que esté EN_PROCESO.
- La aplicación: se pueden terminar las obras EN_CAMINO, EN_PROCESO y PENDIENTE_REPUESTO. Una cuenta bloqueada no mueve ninguna.
- Motivo escrito: la fuente cuenta esos tres estados como obras ya empezadas. `docs/entrega-v2/CAMBIOS_V2.md:30`.
- Evidencia: `services/EstadoObraService.java:44-45` y `:91-94`, `services/AgendaService.java:184-189`.

### 4.6 Matching, RF-20, alcance 1.2.3, clase AIServiceClient y sección 1.11

- El v1 decía: la IA recomienda técnicos por cercanía, agenda, valoración y tasa de éxito. `AIServiceClient` tendría `recomendarProfesionales` y se llamaría a una API por HTTP.
- La aplicación: calcula en local con `MatchingService`. Reparte 40 puntos a la cercanía por código postal, 30 a la valoración, 20 a la agenda de 3 días y 10 a las cancelaciones de la semana. Devuelve 3 técnicos. El cliente solo los ve y no puede hacer nada con ellos. El cliente HTTP solo hace triaje, redacción y ServiBot con envío síncrono. La configuración de serie usa el simulador y la API real no se ha probado.
- La fórmula está documentada en `docs/entrega-v2/CAMBIOS_V2.md:66`. No dice por qué se calcula en local.
- Cálculo local. Motivo: pendiente de confirmar.
- Posible motivo: no enviar datos personales ni de agenda y tener una fórmula que se explica y se prueba. Motivo 6 de la sección 9.
- Cambio en la tasa de éxito. Motivo: pendiente de confirmar.
- Posible motivo: no hay datos de éxito por trabajo. Motivo 7 de la sección 9.
- Evidencia: `services/MatchingService.java:65-116`, `services/ai/AIServiceClient.java:43-84`, `config/config.properties:9`.

### 4.7 Notificaciones, RF-30 y CU-23 paso 5

- El v1 decía: avisos internos y correo o SMS. La congelación se avisa por correo. También avisos por mensajes recibidos.
- La aplicación: campana interna. El envío externo solo se anota en el log. No hay avisos de mensajes.
- Motivo escrito: el envío real queda fuera de alcance práctico. `docs/entrega-v2/CAMBIOS_V2.md:45` y `:58`.
- Evidencia: `services/NotificacionService.java:31-37`, `views/VentanaPrincipal.java:293-329`, `services/PenalizacionService.java:313-321`.

### 4.8 Recuperar contraseña, CU-03

- El v1 decía: enviar un código temporal seguro.
- La aplicación: genera el código y lo escribe en un buzón simulado.
- Motivo: pendiente de confirmar. La fuente solo describe la simulación.
- Posible motivo: no hay servidor de correo real. Motivo 8 de la sección 9.
- Evidencia: `views/auth/VistaRecuperar.java:171-209`, `controllers/AuthController.java:34`, `docs/entrega-v2/CAMBIOS_V2.md:46`.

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
- Posible motivo: contar los 7 días del pago y el tiempo medio de resolución de RF-26. Motivo 18 de la sección 9.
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
- La aplicación: no pide NIF. Al técnico le pide tarifa, radio y código postal.
- Motivo: pendiente de confirmar.
- Posible motivo: el modelo del v1 no tiene columna NIF y las columnas del profesional son obligatorias. Falta decidir si se añade el NIF. Motivo 29 de la sección 9.
- Evidencia: `views/auth/VistaRegistro.java:55-62`.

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

- Qué es: a los 7 días en FINALIZADO sin disputa el pago se libera y la obra pasa a PAGADO.
- Motivo: pendiente de confirmar. Es una decisión de Roberto sin explicación escrita.
- Posible motivo: pagar solo con el cliente conforme sin dejar el dinero retenido para siempre. Motivo 5 de la sección 9.
- Evidencia: `services/PagoService.java:264-317`, `docs/entrega-v2/CAMBIOS_V2.md:31`.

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

- Qué es: si la categoría no pide licencia se puede presupuestar sin acreditación.
- Motivo: pendiente de confirmar.
- Posible motivo: la base tiene la columna `requiere_licencia`. Motivo 9 de la sección 9.
- Evidencia: `services/PresupuestoService.java:237`, `services/SolicitudService.java:293-298`.

### 5.8 Cuenta bloqueada sin acceso

- Qué es: una cuenta BLOQUEADO no puede iniciar sesión.
- Motivo: pendiente de confirmar.
- Posible motivo: el bloqueo es definitivo. Motivo 10 de la sección 9.
- Evidencia: `services/AuthService.java:179-182`.

### 5.9 Pago al reservar y botón Pagar ahora

- Qué es: el pago se pide justo después de reservar. Si falla se puede pagar desde la lista.
- Motivo: pendiente de confirmar.
- Posible motivo: CU-08 pide retener el pago desde la aceptación y se evitan citas sin pagar. Motivo 16 de la sección 9.
- Evidencia: `views/cliente/PanelReservaCita.java:260-266`, `views/cliente/PanelMisSolicitudes.java:183`.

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

- Qué es: un cliente simulado, un modo manual y un buzón de correo en un archivo.
- Por qué el simulador: la fuente dice que es para desarrollo.
- Por qué el modo manual: RNF-14 pide seguir a mano si la IA falla.
- Buzón simulado. Motivo: pendiente de confirmar.
- Posible motivo: no hay servidor de correo real. Motivo 8 de la sección 9.
- Evidencia: `services/ai/AIServiceClientMock.java`, `services/ai/AsistenteIAManual.java`, `docs/entrega-v2/CAMBIOS_V2.md:46` y `:64`.

### 5.20 Optimizaciones O1 y O3

- Qué es: caché de categorías e índice del marketplace.
- Por qué: reducir consultas y tiempos. La evidencia de O1 es débil y se explica en la sección 8.
- Evidencia: `services/CategoriaService.java:24-87`, `db/schema/01_schema.sql:109`, `docs/entrega-v2/CAMBIOS_V2.md:67`.

### 5.21 Datos de demostración

- Qué es: datos de ejemplo que se cargan por los DAO y se saltan la regla de las 2 fotos.
- Motivo: pendiente de confirmar. Roberto decidió el 19/11/2026 dejarlo así por ahora. No consta la razón.
- Posible motivo: no tener que preparar fotos de ejemplo. Motivo 35 de la sección 9.
- Evidencia: `util/DatosDemo.java:15-26`, `App.java:55`, `docs/entrega-v2/CAMBIOS_V2.md:35`.

## 6. Eliminado o sustituido

Las funciones sin pantalla no se han eliminado. Quedan como P2 en `docs/entrega-v2/CAMBIOS_V2.md:69`.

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
| Tabla `mensajes` | Sin pantalla | `db/schema/01_schema.sql:247-262` |
| Métodos de modelos | Existen sin que nadie los llame | `models/Cliente.java:7-15`, `models/Profesional.java:8-19`, `models/SolicitudAveria.java:30` |

Tampoco hay scripts para migrar la base. Una base antigua obliga a borrar el volumen `localrepair_data`.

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
| Cambios para el v2 | Parcial | Dice que RF-31 y RF-29 se implementan y luego que no tienen pantalla | `docs/entrega-v2/CAMBIOS_V2.md:60` y `:69` |
| Cambios para el v2 | Igual | Dice que RN-05 a RN-11 se definen abajo. Solo se definen RN-05 y RN-07 y se describe RN-04 | `docs/entrega-v2/CAMBIOS_V2.md:15` |
| Cambios para el v2 | Igual | Faltan notas sobre el motivo del matching sin IA, Portainer, la cobertura sin medir, el tema claro, el NIF y las pestañas de V-13 | `docs/entrega-v2/CAMBIOS_V2.md` |
| Explicación del proyecto | Con errores | Dice que hay una sola optimización y hay tres. Cita un archivo de instrucciones que no se sube | `docs/EXPLICACION_PROYECTO.md:612` |
| Copia de la especificación | Con errores | Cita un archivo de instrucciones que no se sube | `docs/entrega-v1/especificacion-completa-v1.md:7` |
| Secretos | Cumple | Solo hay claves de desarrollo por defecto y correos de prueba. Los archivos sensibles se ignoran | `.gitignore:6-28` |

## 9. Motivos que Roberto debe confirmar

Contesta sí o no a cada uno. Si es no, escribe tu motivo. Todo lo que aparece aquí es una propuesta.

1. Cambio de nombre a LocalRepair. Posible motivo: el diseño de pantallas ya usaba LocalRepair y el v1 usa `com.localrepair` en la sección 1.12. Sí o no.
2. Dos fotos obligatorias. Posible motivo: que el técnico vea la avería antes de dar precio. Sí o no.
3. Aviso por categoría sin zona. Posible motivo: no se calcula el radio y el filtro por código postal no se llevó a los avisos. Sí o no.
4. La obra empieza en CITA_CONFIRMADA y no en ACEPTADO. Posible motivo: ACEPTADO es un estado del presupuesto y CU-16 y la base usan CITA_CONFIRMADA. Sí o no.
5. Cierre por conformidad del cliente o a los 7 días. Posible motivo: pagar solo con el cliente conforme sin dejar el dinero retenido para siempre. Sí o no.
6. Matching en local y por código postal. Posible motivo: no enviar datos personales ni de agenda y tener una fórmula que se explica y se prueba. Sí o no.
7. Cancelaciones de la semana como tasa de éxito. Posible motivo: no hay datos de éxito por trabajo. Sí o no.
8. Recuperación simulada y sin verificar correo ni teléfono. Posible motivo: no hay servidor de correo real. Sí o no.
9. Presupuestar sin acreditación en categorías sin licencia. Posible motivo: la base tiene la columna `requiere_licencia`. Sí o no.
10. La cuenta bloqueada no entra. Posible motivo: el bloqueo es definitivo. Sí o no.
11. Citas de 08:00 a 20:00 y de 1 a 8 horas. Posible motivo: una jornada laboral normal. Sí o no.
12. Reabrir la solicitud sin presupuestos. Posible motivo: que pueda recibir ofertas nuevas. Sí o no.
13. Retención del 10 % y del 30 %. Posible motivo: compensar al técnico cuando se avisa con poco margen. Sí o no.
14. El administrador revisa las cancelaciones justificadas. Posible motivo: que el técnico no pueda evitar la congelación marcándolo todo como justificado. Sí o no.
15. Estados que permiten disputa. Posible motivo: reclamar desde que hay cita hasta que se cierra el pago. Sí o no.
16. Pago justo al reservar. Posible motivo: CU-08 pide retener el pago desde la aceptación y se evitan citas sin pagar. Sí o no.
17. `Validador` propio en vez de `StringUtils`. Posible motivo: no añadir otra librería. Sí o no.
18. Columna `fecha_actualizacion`. Posible motivo: contar los 7 días del pago y el tiempo medio de resolución de RF-26. Sí o no.
19. Índice de presupuestos por profesional. Posible motivo: acelerar la lista de presupuestos propios. Sí o no.
20. Índice de valoraciones. Posible motivo: leer rápido las últimas valoraciones para RN-04. Sí o no.
21. Controladores agrupados por rol. Posible motivo: que cada vista use un solo controlador. Sí o no.
22. `Usuario` sin `validarPassword`. Posible motivo: dejar BCrypt y la seguridad en los servicios. Sí o no.
23. Métodos de `Profesional` sin usar. Posible motivo: los servicios comparan el estado de la cuenta directamente. Sí o no.
24. `PresupuestoService` recibe un DTO. Posible motivo: la vista no monta el modelo y el servicio pone tarifa, caducidad y estado. Sí o no.
25. `PenalizacionService` con más dependencias. Posible motivo: necesita guardar el expediente y avisar. Sí o no.
26. Nombres `insertar` y `buscarPorId`. Posible motivo: se necesita el identificador creado y `Optional` evita nulos. Sí o no.
27. Carga de 6 categorías. Posible motivo: que la aplicación funcione nada más levantar la base. Sí o no.
28. Arranque en tema claro. Posible motivo: las capturas de diseño son claras. Sí o no.
29. Registro sin NIF y con datos extra del técnico. Posible motivo: el modelo del v1 no tiene columna NIF y las columnas del profesional son obligatorias. Falta decidir si se añade el NIF. Sí o no.
30. Pestañas nuevas en Cuentas. Posible motivo: CU-24 no tenía pantalla en el diseño. Sí o no.
31. Panel sin selector de periodo ni gráfico mensual. Posible motivo: falta de tiempo. Sí o no.
32. Sin Portainer. Posible motivo: con un solo contenedor no hace falta. Sí o no.
33. Empaquetado con `maven-shade`. Posible motivo: tener un solo archivo para ejecutar. Sí o no.
34. Pantallas dejadas como P2. Posible motivo: falta de tiempo. Sí o no.
35. Datos de demo que se saltan reglas. Posible motivo: no tener que preparar fotos de ejemplo. Sí o no.
36. Transacciones en los servicios con `TransaccionUtil`. Posible motivo: no repetir el mismo código y que ninguna operación quede a medias. Sí o no.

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
