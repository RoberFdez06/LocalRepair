# Optimización O2: Matching con una sola consulta de agenda (fin del N+1)

## 1. Situación inicial
`MatchingService.calcularRecomendaciones` (RF-20, CU-18) puntúa a todos los profesionales activos y acreditados en la categoría de la avería. Para el criterio de disponibilidad (20 pts) necesita saber cuántas citas no canceladas tiene cada candidato en los próximos 3 días. Antes de la optimización lo pedía a la base de datos **dentro del bucle**, una vez por profesional:

```java
for (Profesional pro : candidatos) {
    // ... cercanía y valoración ...
    List<Cita> citasProximas = citaDAO.listarPorProfesionalEntre(pro.getIdUsuario(), hoy, finVentana);
    double puntosDisponibilidad = citasProximas.size() <= 2 ? 20.0 : (citasProximas.size() <= 5 ? 10.0 : 0.0);
    // ...
}
```

Y en `CitaDAOJdbc` cada llamada abre su propia conexión:

```sql
SELECT id_cita, id_presupuesto, id_profesional, id_cliente, fecha_intervencion, hora_inicio, hora_fin, estado_cita
FROM citas WHERE id_profesional = ? AND fecha_intervencion BETWEEN ? AND ? AND estado_cita <> 'CANCELADA'
ORDER BY fecha_intervencion, hora_inicio
```

## 2. Problema detectado
- **Consulta N+1:** con N candidatos se ejecutan 1 + N consultas (1 para la lista de profesionales y N para las agendas). Con 102 candidatos son 103 consultas.
- **Una conexión nueva por consulta:** la aplicación no usa pool (cada `Database.getConnection()` abre una conexión TCP y se autentica). En el entorno de medida abrir conexión cuesta unos 50 ms, así que el coste crece en línea recta con el número de profesionales.
- **Se traen filas que no se usan:** solo hace falta el número de citas, pero se mapeaban objetos `Cita` completos.

## 3. Propuesta de la IA
El «Asistente de IA en el IDE» propuso:
1. Añadir a `CitaDAO` un método `contarCitasPorProfesionalEntre(List<Integer> ids, LocalDate desde, LocalDate hasta)` que devuelva un `Map<idProfesional, número de citas>`.
2. Implementarlo en `CitaDAOJdbc` con **una sola consulta** `COUNT(*) ... WHERE id_profesional IN (?, ?, ...) GROUP BY id_profesional`, generando solo los marcadores `?` y pasando todos los valores con `PreparedStatement` (nunca concatenando valores).
3. En `MatchingService`, llamar a ese método una vez antes del bucle y leer del mapa con `getOrDefault(id, 0)`.

También sugirió añadir un pool de conexiones (HikariCP) para abaratar todas las consultas. **Se descarta** en esta intervención: es una dependencia nueva que no está en el stack aprobado (restricciones del proyecto, apartado de stack) y habría que preguntarlo antes; además no arregla el N+1, solo lo hace más barato.

## 4. Cambios aplicados
`CitaDAO` (interfaz): nuevo método. Se declara `default` con la versión sencilla (recorre los profesionales uno a uno) para que los dobles de prueba que ya implementan la interfaz sigan compilando sin cambios; `CitaDAOJdbc` lo sustituye por la consulta única.

```java
default Map<Integer, Integer> contarCitasPorProfesionalEntre(List<Integer> idsProfesional, LocalDate desde,
                                                             LocalDate hasta) { ... }
```

`CitaDAOJdbc`:

```java
StringBuilder marcas = new StringBuilder();
for (int i = 0; i < idsProfesional.size(); i++) {
    marcas.append(i == 0 ? "?" : ", ?");
}
String sql = "SELECT id_profesional, COUNT(*) AS total FROM citas WHERE id_profesional IN (" + marcas + ") "
    + "AND fecha_intervencion BETWEEN ? AND ? AND estado_cita <> 'CANCELADA' GROUP BY id_profesional";
// ps.setInt(...) por cada id, después las dos fechas
```

`MatchingService.calcularRecomendaciones`:

```java
List<Integer> ids = candidatos.stream().map(Profesional::getIdUsuario).toList();
Map<Integer, Integer> citasPorProfesional = citaDAO.contarCitasPorProfesionalEntre(ids, hoy, finVentana);
...
int citasProximas = citasPorProfesional.getOrDefault(pro.getIdUsuario(), 0);
double puntosDisponibilidad = citasProximas <= 2 ? 20.0 : (citasProximas <= 5 ? 10.0 : 0.0);
```

La fórmula de puntuación no cambia. El fake `CitaDAOFake` de `MatchingServiceTest` implementa el método nuevo devolviendo un mapa vacío.

## 5. Medición y resultados
**Entorno:** MySQL 8.0 en Docker (`localrepair-db`), datos de prueba temporales: 102 profesionales activos acreditados en Fontanería, 4.000 presupuestos y 4.000 citas repartidas entre 50 días atrás y 9 días adelante (1 de cada 7 canceladas), 20.003 solicitudes. Los datos se borraron al terminar y los contadores `AUTO_INCREMENT` se dejaron como estaban.

**Método:** programa temporal fuera de `src/` que llama a `new MatchingService().calcularRecomendaciones(1, "28001")` con `System.nanoTime()`: 10 ejecuciones de calentamiento y 50 medidas.

| Métrica | Antes (N+1) | Después (consulta única) | Mejora |
|---|---|---|---|
| Consultas SQL por recomendación | 103 (1 + 102) | 2 | 98 % menos |
| Tiempo medio | 5.923,9 ms | 122,2 ms | ~48 veces más rápido |
| Mediana | 5.920,3 ms | 122,0 ms | |
| Percentil 95 | 6.280,4 ms | 136,0 ms | |

**Plan de ejecución** de la consulta nueva (`EXPLAIN`): usa el índice existente `idx_citas_agenda (id_profesional, fecha_intervencion, ...)` con acceso `range`, sin recorrer la tabla.

**Mismo resultado:** se comprobó con los 102 candidatos que el mapa de la consulta nueva es igual (`equals`) al conteo hecho profesional a profesional con el método antiguo, y el top 3 devuelto antes y después es idéntico (ids 27, 79 y 75 con 82,8, 78,1 y 58,1 puntos). `MatchingServiceTest` sigue pasando.

**Aviso sobre las cifras absolutas:** en el equipo de medida abrir una conexión JDBC cuesta unos 50 ms (el puerto 3306 del contenedor se alcanza a través del reenvío de Docker Desktop), por eso el «antes» es tan alto. En un equipo con la conexión más rápida los tiempos absolutos serán menores, pero la proporción se mantiene: el coste antes crece con el número de profesionales y después es constante (2 consultas).

## 6. Justificación técnica
- Elimina un N+1 real: el número de consultas ya no depende de cuántos profesionales haya en la categoría.
- La consulta sigue usando `PreparedStatement`: los `?` se generan según el tamaño de la lista y todos los valores van como parámetros, así que no hay riesgo de inyección SQL.
- El SQL sigue en la capa `repository/jdbc` y la regla de puntuación sigue en el servicio (arquitectura en capas, RNF-08).
- Cambio pequeño y fácil de explicar; no añade dependencias.
