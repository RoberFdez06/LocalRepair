# Bloque 2C. Informe de cobertura con JaCoCo

## 1. Cómo se generó

JaCoCo 0.8.12 está en el `pom.xml`. Al lanzar `mvn test` genera el informe en `target/site/jacoco/index.html` y el CSV en `target/site/jacoco/jacoco.csv`.

Capturas del informe, tomadas de esa ejecución con 469 pruebas en verde:

- `img/jacoco-resumen.png`: todos los paquetes.
- `img/jacoco-services.png`: las clases del paquete de servicios.

![Resumen de JaCoCo por paquete](img/jacoco-resumen.png)

## 2. Resultado

| Paquete | Líneas cubiertas | Instrucciones | Ramas |
|---|---|---|---|
| `security` | 66 de 68 | 98 % | 87 % |
| `enums` | 32 de 33 | 97 % | sin ramas |
| `dto` | 22 de 29 | 82 % | 100 % |
| `models` | 410 de 504 | 80 % | 50 % |
| **`services`** | **1886 de 2372 (79,5 %)** | **76 %** | **77 %** |
| `util` | 450 de 732 | 68 % | 64 % |
| `exceptions` | 38 de 54 | 68 % | sin ramas |
| `config` | 35 de 64 | 62 % | 50 % |
| `services.ai` | 70 de 135 | 49 % | 43 % |
| `repository.jdbc` | 6 de 1898 | 0 % | 0 % |
| `controllers` | 0 de 219 | 0 % | 0 % |
| `views.*` (6 paquetes) | 0 de 9.400 | 0 % | 0 % |
| **Total** | **3014 de 15.560 (19,4 %)** | **18 %** | **22 %** |

## 3. Interpretación

**El total engaña.** El 19,4 % sale de mezclar dos tipos de código muy distintos.

- Las pantallas Swing (`views`, unas 9.400 líneas) y los controladores no se prueban de forma automática. Las pantallas se prueban a mano. Los controladores solo reenvían la llamada al servicio y devuelven un `Resultado`. Entre los dos suman más de la mitad de las líneas del proyecto, y por eso bajan tanto el total.
- La lógica de negocio está en `services`, y ahí la cobertura es del 79,5 % de las líneas y del 77 % de las ramas. Es el dato que mejor representa la calidad de las pruebas.

**Los DAO JDBC salen al 0 % en la ejecución normal.** Es esperado: su SQL necesita MySQL y `mvn test` no lo usa, para que cualquiera pueda ejecutarlo sin Docker. El SQL se prueba con `mvn test -Pintegracion`, pero solo en las consultas que se tocaron en esta entrega (`UsuarioDAOJdbc.insertar` y `AuditoriaIADAOJdbc`). Es una laguna conocida.

**Lo mejor cubierto es lo más sensible.** `Rbac` y `SessionManager` están al 100 %. Son el control de roles y la sesión.

## 4. Clases con poca cobertura y qué se hizo

| Clase | Cobertura de líneas | Valoración |
|---|---|---|
| `PdfService` | 0 % (0 de 79) | Genera el PDF del libro técnico con OpenPDF. No se probó. Es el hueco de lógica más grande. Pendiente. |
| `AIServiceFactory` | 0 % (0 de 8) | Elige el proveedor de IA según la configuración. Pendiente, es pequeña. |
| `AdminService` | 39 % (27 de 70) | Panel del administrador. Pendiente. |
| `PenalizacionService` | 53 % (92 de 175) | Congela cuentas por bajo rendimiento (RN-04). Tiene 92 líneas probadas, pero la tarea programada y varias ramas no. Pendiente. |
| `AIServiceClient` | 46 % | Subió de 0 % a 46 % con `AIServiceClientTest`. La parte que falta es la llamada HTTP real, que necesita un servidor HTTPS. Se deja sin probar a propósito. |
| `AcreditacionService` | de 33 % a 72 % | Se añadieron 9 pruebas con Mockito en `AcreditacionRevisionMockitoTest`. |
| `ViviendaService` | de 0 % a 70 % | Se añadieron 6 pruebas con Mockito en `ViviendaServiceMockitoTest`. |
| `AsistenteService` | de 16 % a 96 % | Se añadieron 8 pruebas con Mockito y 5 de aceptación. |
| `AuthService` | 94 % | Se añadieron 7 pruebas del límite de intentos. |

Antes de esta entrega, `services` estaba en el 74,4 % de líneas y el total en el 18,1 %. Subieron a 79,5 % y 19,4 %.

## 5. Limitaciones de la cobertura

La cobertura mide qué líneas se ejecutan, no si las pruebas comprueban lo correcto. Para no fiarse solo del número:

- Se hizo una prueba de mutación en el Bloque 3: se reintrodujo el error de la tasa de aceptación y las pruebas lo detectaron (2 fallos).
- Las pruebas con Mockito verifican resultados y no solo llamadas. Por ejemplo, comprueban que ante un fallo no se hace `commit`, que no se guarda texto personal y que no se pisa la decisión de otro administrador.
- Se evitó simular lo que se quiere comprobar. `AceptacionIATest` usa un DAO en memoria con estado y no un mock, para comprobar el resultado final (la tasa) y no cuántas veces se llamó a un método.

Un 79,5 % en servicios no significa que el 20,5 % restante tenga errores, ni que el 79,5 % esté libre de ellos.
