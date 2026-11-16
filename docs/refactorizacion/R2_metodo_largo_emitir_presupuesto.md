# Refactorización R2: Descomposición de método largo en PresupuestoService.emitirPresupuesto

## 1. Situación inicial
El método `emitirPresupuesto(PresupuestoDTO dto)` en `PresupuestoService.java` superaba las 45 líneas continuas, combinando en un único bloque:
- Comprobación de rol y validación de precondiciones de profesional, solicitud y acreditación.
- Construcción y asignación de metadatos de la entidad `Presupuesto` (caducidad, estado).
- Gestión transaccional JDBC, concurrencia con `SELECT ... FOR UPDATE`, inserción, actualización de máquina de estados de la solicitud y emisión de notificaciones.

```java
// Código antes en PresupuestoService.java
public Presupuesto emitirPresupuesto(PresupuestoDTO dto) {
    Usuario u = Rbac.exigirRol(RolUsuario.PROFESIONAL);
    // ... validaciones de profesional, solicitud, categoría ...
    Presupuesto p = construir(dto, pro, categoria);
    // ... bloque transaccional largo ...
    return p;
}
```

## 2. Problema detectado
- **Violación del Principio de Responsabilidad Única (SRP):** El método orquestador realizaba directamente validaciones de negocio, ensamblado de entidades y persistencia transaccional.
- **Complejidad ciclomática elevada:** Las múltiples condiciones de salida temprana y bifurcaciones transaccionales dificultaban su comprensión y mantenimiento.
- **Legibilidad reducida:** No se distinguía a simple vista el flujo principal de las reglas secundarias de bloqueo.

## 3. Propuesta de la IA
Aplicar la técnica *Extract Method* dividiendo el flujo en tres fases con responsabilidades claras:
1. `validarPrecondicionesEmision(...)`: verificación de cuenta activa, solicitud en estado presupuestable y acreditación profesional en regla.
2. `construirPresupuestoEmitido(...)`: inicialización del objeto con sus importes, estado `EMITIDO` y caducidad a 72 horas.
3. `persistirEmisionTransaccional(...)`: ejecución del bloque transaccional seguro con bloqueo `FOR UPDATE`, inserción y notificación.

## 4. Cambios aplicados
El método principal quedó reducido a un orquestador legible de 12 líneas:

```java
// Código después en PresupuestoService.java
public Presupuesto emitirPresupuesto(PresupuestoDTO dto) {
    Usuario u = Rbac.exigirRol(RolUsuario.PROFESIONAL);
    if (dto == null) {
        throw new ValidationException("Faltan los datos del presupuesto.");
    }
    Profesional pro = buscarProfesional(u.getIdUsuario());
    SolicitudAveria solicitud = solicitudDAO.buscarPorId(dto.idSolicitud())
        .orElseThrow(() -> new EntityNotFoundException("La solicitud ya no está disponible."));
    CategoriaServicio categoria = buscarCategoria(solicitud.getIdCategoria());

    validarPrecondicionesEmision(pro, solicitud, categoria);
    Presupuesto p = construirPresupuestoEmitido(dto, pro, categoria, solicitud.getIdSolicitud());
    persistirEmisionTransaccional(p, pro, solicitud.getIdSolicitud());

    LOG.info("Presupuesto emitido: id " + p.getIdPresupuesto() + ", solicitud " + p.getIdSolicitud());
    return p;
}
```

## 5. Justificación técnica
- **Claridad cognitiva:** El flujo de alto nivel se lee secuencialmente sin perderse en detalles de implementación SQL.
- **Mantenibilidad:** Si cambian las políticas de validación o la lógica de caducidad, se modifica únicamente el método correspondiente sin alterar la lógica de persistencia.
- **Testabilidad:** Facilita la verificación y pruebas de cada etapa por separado.
