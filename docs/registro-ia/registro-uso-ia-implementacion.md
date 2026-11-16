# Registro de uso de IA en la implementación

| ID | Fecha | Tarea | Herramienta IA | Objetivo | Resultado | Decisión tomada |
|---|---|---|---|---|---|---|
| IM-01 | 16/11/2026 | Cliente de IA, anonimizador, mock y factoría | Asistente de IA en el IDE | Cubrir RF-19, RF-21, RF-22, RNF-02 y RNF-14 | Primera versión no compilaba: el DTO de triaje tenía otra forma y el cliente HTTP devolvía el mock aunque la API respondiera bien | Reescribir `AIServiceClient` con Gson y HTTPS. Corregir el mock. Mantener el resumen en la auditoría porque el anonimizador no quita nombres |
| IM-02 | 16/11/2026 | Matching de profesionales (RF-20) | Asistente de IA en el IDE | Recomendar los 3 mejores técnicos | Fórmula ponderada en Java, pero sin control de rol ni de propietario y con excepciones genéricas | Añadir `Rbac`, comprobar propietario y usar `EntityNotFoundException` |
| IM-03 | 16/11/2026 | Exportar libro técnico a PDF | Asistente de IA en el IDE | Exportar expediente y factura (RF-09, RF-11) | La primera versión solo mostraba un aviso falso de "PDF generado" y no compilaba | Crear `PdfService` con OpenPDF, método en el controlador y diálogo para elegir dónde guardar |
| IM-04 | 16/11/2026 | Pruebas JUnit de la IA, matching, validador, RBAC y estados | Asistente de IA en el IDE | Cubrir reglas críticas (RNF-09) | Dos clases de test no compilaban (métodos de `Validador` que no existen, fake de DAO incompleto) | Ajustar los tests a la API real. 15 pruebas en verde |
