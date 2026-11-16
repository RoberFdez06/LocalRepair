# Refactorización R1: Extracción de utilidades comunes JDBC (JdbcUtils)

## 1. Situación inicial
En las clases de persistencia (`repository/jdbc/*DAOJdbc.java`), la lectura y escritura de tipos complejos (`BigDecimal`, fechas `LocalDateTime`, `LocalDate`, `LocalTime`) y el manejo de tipos primitivos con posible valor nulo (`Integer`) se realizaba de manera repetitiva mediante llamadas manuales y conversiones dispersas:

```java
// Código antes en PresupuestoDAOJdbc.java
p.setHorasEstimadas(rs.getBigDecimal("horas_estimadas"));
p.setFechaEmision(rs.getObject("fecha_emision", LocalDateTime.class));
ps.setObject(10, presupuesto.getFechaCaducidad());
```

## 2. Problema detectado
- **Duplicación de código (*boilerplate*):** En los 19 DAOs JDBC se repiten los patrones de conversión de tipos de datos.
- **Riesgo de conversión y nulos:** El uso de `rs.getInt()` devuelve `0` si el valor en base de datos es `NULL`, perdiendo la semántica de nulidad si no se comprueba explícitamente con `rs.wasNull()`.
- **Inconsistencia de tipos de fecha:** `getObject(..., LocalDateTime.class)` puede fallar o comportarse de forma distinta según la versión del driver MySQL Connector/J frente al estándar `Timestamp`.

## 3. Propuesta de la IA
Extraer una clase utilitaria final `com.localrepair.repository.jdbc.JdbcUtils` que encapsule:
- Métodos seguros de lectura: `getInteger(rs, col)`, `getBigDecimal(rs, col)`, `getLocalDateTime(rs, col)`, `getLocalDate(rs, col)`, `getLocalTime(rs, col)`.
- Métodos seguros de escritura para nulos: `setNullableInt`, `setNullableBigDecimal`, `setNullableTimestamp`, `setNullableDate`.

## 4. Cambios aplicados
1. Creación de `com.localrepair.repository.jdbc.JdbcUtils.java`.
2. Sustitución de las llamadas manuales en los métodos `mapear()` e `insertar()` de los DAOs (ejemplo aplicado en `PresupuestoDAOJdbc.java`).

```java
// Código después en PresupuestoDAOJdbc.java
p.setHorasEstimadas(JdbcUtils.getBigDecimal(rs, "horas_estimadas"));
p.setFechaEmision(JdbcUtils.getLocalDateTime(rs, "fecha_emision"));
p.setFechaCaducidad(JdbcUtils.getLocalDateTime(rs, "fecha_caducidad"));
JdbcUtils.setNullableTimestamp(ps, 10, presupuesto.getFechaCaducidad());
```

## 5. Justificación técnica
- **Principio DRY (*Don't Repeat Yourself*):** Se centraliza el tratamiento de nulos y tipos JDBC en un único punto mantenible.
- **Robustez:** Evita errores sutiles de falsos ceros en claves foráneas o enteros opcionales.
- **Compatibilidad:** Asegura un mapeo uniforme y desacoplado del dialecto JDBC subyacente.

## 5. Alcance final
La refactorización se aplicó a los 18 DAOs que tenían algo migrable. ViviendaDAOJdbc y DashboardDAOJdbc no tenían conversiones de este tipo. Se dejaron sin migrar, a propósito:
- `rs.getBigDecimal(1)` por índice en DashboardDAOJdbc y ValoracionDAOJdbc, porque JdbcUtils lee por nombre de columna.
- `ps.setObject` con parámetros de tipos mixtos en el filtro del marketplace (SolicitudDAOJdbc), donde no se puede elegir un setter concreto.
- `rs.getInt` sobre columnas NOT NULL con campo `int` primitivo, donde no hay nulos que proteger.
Las lecturas y escrituras de fechas y horas pasan a usar `Timestamp`, `Date` y `Time` del driver. Con MySQL y columnas TIMESTAMP, DATE y TIME el resultado es el mismo.
