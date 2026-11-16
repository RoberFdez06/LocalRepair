# Optimización O3: Índice compuesto para los filtros del marketplace

## 1. Situación inicial
El marketplace del profesional (RF-13, CU-13) lo sirve `SolicitudService.listarMarketplace`, que llama a `SolicitudDAOJdbc.listarAbiertasParaProfesional`. Primero se revisó si había una consulta N+1 (categoría, vivienda o presupuestos pedidos uno a uno por solicitud). **No la hay**: el DAO ya trae todo en una sola consulta con `JOIN`, y ni el servicio ni `PanelMarketplace` hacen consultas por fila:

```sql
SELECT s.id_solicitud, s.titulo, c.nombre_categoria, s.urgencia, v.poblacion, s.fecha_creacion,
       (c.requiere_licencia = FALSE OR EXISTS (SELECT 1 FROM acreditaciones_profesional a
        WHERE a.id_profesional = ? AND a.id_categoria = s.id_categoria AND a.estado_validacion = 'VALIDADO')) AS acreditado
FROM solicitudes_averia s
JOIN categorias_servicio c ON c.id_categoria = s.id_categoria
JOIN viviendas v ON v.id_vivienda = s.id_vivienda
WHERE s.estado_solicitud IN ('SOLICITUD_ABIERTA', 'PRESUPUESTADA')
  [AND s.id_categoria = ?] [AND s.urgencia = ?] [AND v.codigo_postal LIKE ?] [AND (s.titulo LIKE ? OR s.descripcion LIKE ?)]
ORDER BY s.urgencia DESC, s.fecha_creacion DESC LIMIT 200
```

Índices que tenía `solicitudes_averia`: `idx_solicitudes_estado (estado_solicitud)`, `idx_solicitudes_categoria (id_categoria)` y los de las claves foráneas. **No había ninguno que combinara estado, categoría y urgencia**, que son justo los filtros del marketplace (lo que el plan llamaba O6).

## 2. Problema detectado
Con 20.003 solicitudes de prueba, `EXPLAIN` mostraba que, al filtrar por categoría, MySQL solo podía usar uno de los dos índices simples:

| Consulta | Índice usado | Filas examinadas (estimación) | Extra |
|---|---|---|---|
| Sin filtros | `idx_solicitudes_estado` (range) | 4.005 | Using filesort |
| Categoría 1 | `idx_solicitudes_categoria` (ref) | 3.295 | Using where |
| Categoría 1 + EMERGENCIA | `idx_solicitudes_categoria` (ref) | 3.295 (filtered 6,8 %) | Using where |

Es decir, para devolver 100 avisos de emergencia de fontanería abiertos leía todas las solicitudes de fontanería (de cualquier estado: pagadas, finalizadas, canceladas...) y descartaba el resto después.

## 3. Propuesta de la IA
El «Asistente de IA en el IDE» propuso un índice compuesto con las columnas en el orden de los filtros de igualdad:

```sql
CREATE INDEX idx_solicitudes_marketplace ON solicitudes_averia (estado_solicitud, id_categoria, urgencia);
```

También comentó dos ideas que **no se aplican**:
- **Borrar `idx_solicitudes_estado`**, porque pasa a ser redundante (es el prefijo del índice nuevo). Tiene sentido, pero no se ha medido su efecto en las escrituras y se prefiere no cambiar más de lo medido. Queda anotado para el v2.
- **Un índice `(estado_solicitud, urgencia, fecha_creacion)` para evitar el `filesort` del `ORDER BY`.** Se descarta: como el estado se filtra con `IN` de dos valores, MySQL sigue necesitando ordenar, y la ordenación de unos pocos miles de filas no es el cuello de botella.

## 4. Cambios aplicados
- `db/schema/01_schema.sql`, tabla `solicitudes_averia`: añadido `INDEX idx_solicitudes_marketplace (estado_solicitud, id_categoria, urgencia)`.
- Base del contenedor `localrepair-db`: se aplicó el mismo `CREATE INDEX` con `docker exec ... mysql` (el script de esquema solo se ejecuta al crear el volumen, así que en una base ya creada hay que lanzarlo a mano).
- No cambia el código Java: la consulta del DAO ya era un único `JOIN` y el índice lo elige MySQL solo.

## 5. Medición y resultados
**Entorno:** MySQL 8.0 en Docker, 20.003 solicitudes de prueba (4.005 en `SOLICITUD_ABIERTA` o `PRESUPUESTADA`), 503 viviendas, 6 categorías. Datos borrados al terminar.

**Método:** programa temporal fuera de `src/` que ejecuta la misma SQL del DAO con **una sola conexión reutilizada** (así se mide la consulta y no la apertura de conexión), 20 ejecuciones de calentamiento y 200 medidas con `System.nanoTime()`. Además, `EXPLAIN` antes y después.

**EXPLAIN después:**

| Consulta | Índice usado | Filas examinadas antes | Filas examinadas después |
|---|---|---|---|
| Sin filtros | `idx_solicitudes_estado` | 4.005 | 4.005 (sin cambio) |
| Categoría 1 | `idx_solicitudes_marketplace` (range) | 3.295 | 612 |
| Categoría 1 + EMERGENCIA | `idx_solicitudes_marketplace` (range) | 3.295 | 101 |

**Tiempos (mediana de 200 ejecuciones):**

| Filtro | Antes | Después | Mejora |
|---|---|---|---|
| Sin filtros (200 filas) | 6,50 ms | 6,22 ms | sin cambio real |
| Zona `280%` (82 filas) | 1,33 ms | 1,38 ms | sin cambio |
| Categoría 1 (200 filas) | 3,47 ms | 1,95 ms | 44 % menos |
| Categoría 1 + EMERGENCIA (100 filas) | 3,53 ms | 1,01 ms | 71 % menos |
| Categoría 1 + EMERGENCIA + zona `280%` (1 fila) | 2,76 ms | 0,74 ms | 73 % menos |

**Lo que hay que tener en cuenta (sin maquillar):**
- El índice solo ayuda cuando el filtro de categoría (y urgencia) llega a la consulta SQL. Hoy `PanelMarketplace` envía al servicio solo el código postal y filtra categoría y urgencia en memoria, así que **en el uso actual de la pantalla la ganancia es nula** (las filas «sin filtros» y «zona» de la tabla). Se aprovechará si la vista pasa esos filtros al DAO, que ya los admite (`FiltroMarketplaceDTO`).
- Medido desde la aplicación (abriendo una conexión por llamada, como hace el DAO), cada carga del marketplace tarda unos 55-60 ms en este equipo, casi todo por abrir la conexión; la mejora del índice es de 1-3 ms dentro de eso.
- No se midió el coste extra en `INSERT`/`UPDATE` de `solicitudes_averia` por mantener un índice más.

## 6. Justificación técnica
- Con el índice compuesto MySQL salta directamente a las solicitudes abiertas de una categoría y urgencia, en lugar de leer todas las de la categoría y descartar: de 3.295 a 101 filas examinadas en el caso más filtrado.
- La mejora crece con el volumen: las solicitudes cerradas (pagadas, finalizadas, canceladas) se acumulan con el tiempo y ya no se leen.
- Es un cambio solo de esquema, sin tocar código ni reglas de negocio, y fácil de deshacer (`DROP INDEX`).
- Se documenta con honestidad que el beneficio en la pantalla actual depende de enviar los filtros a la base de datos.
