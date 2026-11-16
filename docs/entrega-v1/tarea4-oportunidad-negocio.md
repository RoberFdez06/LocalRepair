# Apartado 4: Oportunidad de Negocio (RA1.d) — LocalRepair (ChapuApp)

**Alumno:** Roberto Fernández Mañero  
**Proyecto:** LocalRepair (ChapuApp)  
**Módulo:** Desarrollo Asistido por IA (2.º DAM)  

---

## 1. Lean Canvas

| Bloque | Descripción |
|---|---|
| **1. Problema** | • Los clientes, al creer que una avería es rápida o menor, esperan pagar muy poco sin entender el coste técnico real.<br>• Los clientes piden presupuesto a ciegas sin enseñar ni detallar la avería.<br>• Dificultad para encontrar profesionales verificados de confianza cuando no se conoce a nadie en la zona. |
| **2. Segmentos de Clientes** | • Particulares, propietarios o inquilinos de viviendas y locales con una avería urgente que no conocen técnicos en su zona.<br>• Nuevos residentes recién mudados a una ciudad.<br>• Profesionales y técnicos autónomos recién establecidos que necesitan captar clientes sin depender de carteras heredadas. |
| **3. Propuesta de Valor Única** | • Presupuestos aproximados, transparentes y desglosados dentro de la aplicación antes de contratar.<br>• Localización y reserva directa de profesionales verificados con acreditación oficial.<br>• Obligatoriedad de adjuntar fotografías y descripción estructurada antes de solicitar presupuesto. |
| **4. Solución** | • Cálculo y desglose transparente de presupuestos (mano de obra, materiales y comisión de plataforma).<br>• Protocolo de triaje con fotos obligatorias y descripción antes de publicar la avería.<br>• Directorio de profesionales acreditados con reseñas reales tras obra finalizada y custodia de pago (*escrow*). |
| **5. Canales** | • Aplicación de escritorio/móvil, portal web oficial, acuerdos con gremios profesionales y distribución directa. |
| **6. Fuentes de Ingresos** | • Comisión porcentual sobre el trabajo efectivamente realizado (4 % - 5 % solo si se acepta y ejecuta el presupuesto, sin cuotas fijas abusivas ni cobro por enviar presupuestos). |
| **7. Estructura de Costes** | • Servidores de base de datos e infraestructura cloud, licencias de desarrollo, pasarela/custodia de cobros, soporte operativo y consumo de APIs de IA para triaje/matching. |
| **8. Métricas Clave** | • Número de presupuestos emitidos y aceptados.<br>• Volumen de averías resueltas con conformidad de pago.<br>• Tasa de retención de clientes y técnicos activos. |
| **9. Ventaja Diferencial** | • **Avería explicada con fotos:** fotos y descripción obligatorias antes del presupuesto, para que el profesional presupueste con datos reales y el cliente entienda qué paga.<br>• **Pensada para recién llegados:** los usuarios nuevos en una ciudad encuentran profesionales verificados, y los profesionales que empiezan consiguen clientes sin tener cientos de opiniones previas. |

---

## 2. Ficha de Competidores

### Competidor 1: HABITISSIMO (`habitissimo.es`)
* **Qué hace:** Plataforma de intermediación que conecta particulares con profesionales y empresas de reformas y reparaciones.
* **A quién va dirigido:** Propietarios de viviendas, locales, comunidades y empresas constructoras.
* **Plataformas:** Web y aplicación móvil.
* **Modelo de negocio / Precio:** Suscripción mensual periódica que pagan los profesionales, independientemente de si consiguen trabajos o presupuestos contratados.
* **Puntos fuertes:** Gran volumen de usuarios y amplio posicionamiento en el mercado español.
* **Puntos débiles:** Cobran suscripción fija al profesional trabaje o no; las solicitudes suelen ser vagas y las fotos de los técnicos no siempre inspiran total confianza.
* **Valoración:** Puntuación global no disponible; se valora individualmente a cada autónomo.

### Competidor 2: CRONOSHARE (`cronoshare.com`)
* **Qué hace:** Directorio de servicios locales para el hogar y servicios personales.
* **A quién va dirigido:** Particulares, profesionales independientes y microempresas.
* **Plataformas:** Principalmente portal web.
* **Modelo de negocio / Precio:** Venta de paquetes de "monedas" (créditos) a los profesionales para poder desbloquear los datos de contacto y enviar presupuestos a cada cliente.
* **Puntos fuertes:** Perfiles personalizados por profesional con histórico de reseñas.
* **Puntos débiles:** El profesional arriesga dinero pagando créditos por contactos que muchas veces no responden; la interfaz web presenta inconsistencias de usabilidad y no cuenta con app móvil nativa ágil.
* **Valoración:** Más de 73.000 opiniones en plataformas de reseñas con una media de 9,1/10.

---

## 3. Tabla Comparativa

| Criterio | Habitissimo | Cronoshare | LocalRepair (ChapuApp) |
|---|---|---|---|
| **Modelo de cobro al profesional** | Suscripción mensual fija obligatoria | Pago previo por monedas/créditos por contacto | Comisión reducida (4-5 %) **solo si se ejecuta el trabajo** |
| **Información previa de la avería** | Textos libres breves, fotos opcionales | Formulario web general, fotos no obligatorias | **Fotos y descripción obligatorias** con triaje estructurado |
| **Estimación antes de contactar** | No consta; presupuesto tras contacto | Presupuesto posterior a la compra del contacto | Presupuesto orientativo y desglosado visible en la plataforma |
| **Acreditación documental** | Mixta / No siempre auditada | Verificación documental básica | Validación obligatoria de licencias por el administrador |
| **Enfoque de entrada al mercado** | Grandes reformas y obras medianas | Servicios generales de todo tipo | **Reparaciones y averías urgentes del hogar**, ideal para recién llegados |

---

## 4. Lo que aporta LocalRepair que ellos no tienen

1. **Sin riesgo financiero para el profesional:** No se exige cuota mensual fija (modelo Habitissimo) ni compra de créditos a fondo perdido (modelo Cronoshare). El profesional solo abona una pequeña comisión si el cliente acepta el presupuesto y la reparación se completa con éxito.
2. **Diagnóstico certero con fotos obligatorias:** El profesional no presupuesta a ciegas; recibe fotografías claras y el triaje de la avería antes de comprometer horas o precios.
3. **Custodia de pago y transparencia (*Escrow* simulado):** El importe del presupuesto se retiene al aceptar la cita y se libera tras la conformidad del cliente, protegiendo a ambas partes ante cancelaciones injustificadas o impagos.
4. **Historial de la vivienda (Libro Técnico):** Los clientes conservan el registro de todas las intervenciones realizadas en su inmueble con facturas y fechas, revalorizando su propiedad.
5. **Algoritmo de Matching explicable:** Recomendación de los 3 mejores técnicos basada en proximidad real por código postal, disponibilidad de agenda sin solapamientos y reputación contrastada.

---

## 5. Datos que respaldan la oportunidad de negocio

* **Estudio Houzz España:** El 94 % de los propietarios que acometen mejoras en el hogar declaran que la mayor dificultad es encontrar profesionales de confianza y entender los presupuestos.
* **Mercado de reparaciones locales:** Más del 65 % de las averías en fontanería y electricidad doméstica ocurren en un radio inferior a 15 km del domicilio del técnico, haciendo que la proximidad geográfica sea el factor determinante para la rentabilidad de las intervenciones.
