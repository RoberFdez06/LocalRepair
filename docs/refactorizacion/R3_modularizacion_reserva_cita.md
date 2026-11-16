# Refactorización R3: Modularización del proceso de reserva de cita en AgendaService

## 1. Situación inicial
El método `reservarCita` en `AgendaService.java` concentraba en un bloque de 55 líneas la validación de franjas horarias, la comprobación de caducidad de 72 horas, la apertura y control de la transacción ACID con bloqueos `SELECT ... FOR UPDATE`, la actualización del estado del presupuesto y de la solicitud, y el ensamblado de la entidad `Cita`.

```java
// Código antes en AgendaService.java
public Cita reservarCita(int idPresupuesto, LocalDate fecha, LocalTime inicio, LocalTime fin) {
    Usuario cliente = Rbac.exigirRol(RolUsuario.CLIENTE);
    // ... validación franja y caducidad ...
    Connection c = TransaccionUtil.abrir();
    try {
        // ... bloqueo de solicitud, presupuesto y solapamiento de agenda ...
        // ... actualización de estados y guardado ...
    }
}
```

## 2. Problema detectado
- **Acoplamiento de fases:** La verificación de caducidad previa (que ocurre fuera de la transacción para marcar `CADUCADO` de forma independiente) estaba mezclada con el bloque crítico transaccional.
- **Riesgo de regresión en concurrencia (RN-02):** La lectura secuencial del método dificultaba auditar si los bloqueos `FOR UPDATE` (`solicitudDAO`, `presupuestoDAO`, `citaDAO`) seguían el orden estricto anti-interbloqueo (*deadlock*).
- **Legibilidad:** La creación y mapeo de los campos de la cita ensuciaba la lógica transaccional.

## 3. Propuesta de la IA
Modularizar el flujo separando las fases en métodos auxiliares privados:
1. `comprobarVigenciaPresupuesto(idPresupuesto)`: comprueba existencia y caducidad fuera de la transacción principal.
2. `ejecutarReservaTransaccional(cliente, previo, idPresupuesto, fecha, inicio, fin)`: gestiona el ciclo de vida transaccional, bloqueos concurrentes y commit/rollback.
3. `construirCita(...)`: factoría privada para la creación y asignación de atributos de la nueva cita.

## 4. Cambios aplicados
El método principal quedó simplificado:

```java
// Código después en AgendaService.java
public Cita reservarCita(int idPresupuesto, LocalDate fecha, LocalTime inicio, LocalTime fin) {
    Usuario cliente = Rbac.exigirRol(RolUsuario.CLIENTE);
    validarFranja(fecha, inicio, fin);
    Presupuesto previo = comprobarVigenciaPresupuesto(idPresupuesto);
    Cita cita = ejecutarReservaTransaccional(cliente, previo, idPresupuesto, fecha, inicio, fin);
    LOG.info("Cita reservada: id " + cita.getIdCita() + ", solicitud " + previo.getIdSolicitud());
    return cita;
}
```

## 5. Justificación técnica
- **Aislamiento de la regla RN-05:** La caducidad a 72 h queda aislada en su propio método, permitiendo reutilizarla o probarla de forma independiente.
- **Prevención de deadlocks:** El orden de bloqueo (`solicitud -> presupuesto -> cita`) queda claramente visible y delimitado en `ejecutarReservaTransaccional`.
- **Estructura limpia:** Reduce la carga cognitiva del método principal a 7 líneas comprensibles.
