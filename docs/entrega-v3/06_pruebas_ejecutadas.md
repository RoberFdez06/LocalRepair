# Pruebas ejecutadas: capturas

Resultado de la ejecución completa: **473 pruebas, 0 fallos** (469 con `mvn clean test` y 4 de integración con `mvn test -Pintegracion`, contra MySQL 8 real en la base `localrepair_test`).

## 1. Salida de Maven

Las pruebas nuevas de esta entrega (JUnit 5, Mockito e integración) y el total.

![Salida de Maven](img/tests-consola.png)

## 2. Muestra de todas las pruebas

Cada clase de prueba con sus primeros casos. Se generó desde los informes de surefire (`target/surefire-reports`), no a mano.

![Muestra de las pruebas](img/tests-muestra.png)

## 3. Pruebas más importantes para la seguridad

Se eligieron las clases que comprueban control de acceso, sesión, contraseñas, límite de intentos, recuperación de cuenta, validación de entradas, datos personales y transacciones. Aquí aparecen todos sus casos.

| Aspecto de seguridad | Clase | Qué demuestra |
|---|---|---|
| Autenticación | `AuthServiceTest` | Mismo mensaje para correo desconocido y contraseña mala. Hash BCrypt. 5 fallos bloquean el correo. Inyección SQL en el login se rechaza. |
| Autorización | `RbacTest`, `SessionManagerTest`, `ViviendaServiceMockitoTest`, `AcreditacionRevisionMockitoTest` | Rol incorrecto da acceso denegado. Sesión inactiva caduca. Un cliente no toca lo de otro. Solo el administrador revisa licencias. |
| Recuperación de cuenta | `RecuperacionServiceTest` | Token caducado, reutilizado o inventado se rechaza. Se guarda solo el hash. |
| Validación de datos | `ValidadorTest` | Formatos de email, teléfono, DNI, NIE y CIF. Campos vacíos. |
| Datos personales y IA | `AnonimizadorTest`, `AsistenteServiceMockitoTest` | La IA no recibe DNI, email ni teléfono. La auditoría no guarda el texto del usuario. |
| Errores y transacciones | `AcreditacionRevisionMockitoTest`, `IntegracionMySqlTest` | Si algo falla se deshace todo y el error no filtra detalles internos. La clave única de MySQL rechaza el correo repetido. |

![Pruebas de seguridad](img/tests-seguridad.png)

## 4. Cómo repetirlo

```bash
mvn clean test
mvn test -Pintegracion
```
