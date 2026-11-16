# Wireframes / prototipo de interfaz (V-01 a V-14)

Capturas del prototipo Figma Make "UI Design for LocalRepair".
Son la referencia visual de las vistas Swing + FlatLaf. Hay que parecerse a ellas:
misma estructura, mismos componentes, mismos textos y colores.

Estilo general: ventana con barra superior (logo LocalRepair, rol y usuario, campana de
avisos, interruptor "Modo oscuro"), menú lateral con etiqueta V-xx en cada opción, zona
central con tarjetas y tablas, pie con estado "Conectado · FlatLaf Light".
Colores: azul #2563EB (acción), verde #10B981 (éxito/acreditado), fondo claro gris,
modo oscuro Dark Slate (#0F172A, #1E293B). Insignias de urgencia: EMERGENCIA rojo,
URGENTE_24H naranja, NORMAL verde.

| Pantalla | Rol | Fichero | Qué muestra |
|---|---|---|---|
| V-01 | Todos | V-01_login_claro.jpg | Login: correo, contraseña, "Recordarme", "Recuperar contraseña", cuentas demo (Cliente, Profesional, Administrador), enlace a registro, panel azul con 3 ventajas |
| V-02 | Todos | V-02_registro.jpg | Crear cuenta: pestañas Cliente/Profesional, nombre, apellidos, email, NIF, teléfono, contraseña (mín. 8), Volver / Crear cuenta |
| V-03 | Cliente | V-03_dashboard_cliente.jpg | Dashboard: 3 tarjetas (solicitudes activas, próximas citas, reparaciones completadas), banner comparador, tabla de últimas solicitudes con insignias de urgencia y estado |
| V-04 | Cliente | V-04_publicar_averia.jpg | Publicar avería: vivienda, título, descripción, urgencia (3 tarjetas), zona de imágenes, panel lateral "Triaje asistido por IA" |
| V-05 | Cliente | V-05_comparador_presupuestos.jpg | Comparador de presupuestos: tarjetas por técnico, "Mejor precio", desglose mano de obra/materiales, valoración, acreditación, Ver Detalle / Aceptar y Agendar |
| V-06 | Cliente | V-06_agendar_pago.jpg | Agendar intervención: calendario, franjas horarias (ocupadas bloqueadas, RN-02), resumen con importe retenido y pago en garantía (escrow), Confirmar cita y pago |
| V-07 | Cliente | V-07_libro_tecnico.jpg | Libro técnico de la vivienda: selector de vivienda, ficha del inmueble, línea de tiempo de intervenciones con factura PDF y materiales, Exportar expediente PDF |
| V-08 | Profesional | V-08_marketplace_profesional.jpg | Marketplace: filtros (zona, radio, categoría con candado si no acreditado, urgencia), tabla de averías, panel de detalle con Ver Detalle / Ofertar |
| V-09 | Profesional | V-09_emitir_presupuesto.jpg | Emitir presupuesto: licencia validada (RN-01), horas x tarifa, materiales, notas técnicas con "Redactar con IA", resumen económico con comisión 10 % y neto (RN-03) |
| V-10 | Profesional | V-10_agenda_profesional.jpg | Agenda diaria: línea horaria, tabla de citas con estado y Seguimiento, hoja de ruta, aviso de prevención de solapamientos (RN-02) |
| V-11 | Profesional | V-11_seguimiento_obra.jpg | Seguimiento de obra: pasos ACEPTADO, EN_CAMINO, EN_PROCESO, FINALIZADO, COBRADO, ficha de la avería, chat ServiBot de soporte técnico |
| V-12 | Admin | V-12_verificacion_credenciales.jpg | Verificación de credenciales: tabla de solicitudes pendientes, visor del certificado, Rechazar / Aprobar |
| V-13 | Admin | V-13_gestion_cuentas.jpg | Gestión de cuentas: filtros por estado, tabla con valoración y cancelaciones, historial, Reactivar / Congelar / Bloquear (RN-04) |
| V-14 | Admin | V-14_analitica_ia.jpg | Analítica: facturación, comisiones, averías, tiempo de respuesta, volumen por zona, facturación mensual, auditoría de interacciones con la IA |

Notas:
- Las cifras y nombres son datos de ejemplo, sirven para la semilla de la demo.
- Faltan V-xx del modo oscuro; se resuelve con el tema Dark Slate de FlatLaf.
- Si una captura choca con la especificación v1, manda la especificación y se avisa a Roberto.
