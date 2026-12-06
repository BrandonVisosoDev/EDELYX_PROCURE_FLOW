# Contexto para Qwen

## Stack y convenciones

- Java 21, Spring Boot 4.2.0 y Maven.
- JJWT 0.12.6; Jackson 3 usa paquetes `tools.jackson.*`.
- ProcureFlow es un monolito modular; el código de identidad vive bajo `com.procureflow.identity`.
- DTOs nuevos usan `record`; Lombok se usa para getters, setters y constructores requeridos.

## Modelo de identidad

- `User` tiene `email`, `passwordHash`, `fullName`, `role`, `department`, `active` (`Boolean`) y `createdAt`.
- `User.role` es `Role` y se persiste con `@Enumerated(EnumType.STRING)` como `VARCHAR(20)`.
- El getter de `active` es `getActive()`.
- `RefreshToken` persiste `tokenHash`, `user`, `expiresAt` (`LocalDateTime`) y `revoked`; no persiste el token en claro.
- La migración de referencia es `V2__create_identity_tables.sql`.

## JWT y credenciales

- El secreto JWT se lee desde `JWT_SECRET`; no agregar secretos literales a `application.properties` ni al repositorio.
- `.env` está ignorado por Git y puede contener configuración local. No leer, copiar ni subir sus valores.
- El access token dura cinco minutos (`app.jwt.expiration-ms=300000`); el refresh token dura siete días, se guarda con SHA-256 y se rota/revoca.
- El filtro debe convertir el rol del claim a autoridad Spring Security con prefijo `ROLE_`.
- El usuario inicial `ADMIN` se crea de forma idempotente, usa BCrypt y requiere `BOOTSTRAP_ADMIN_PASSWORD` si aún no existe un administrador; `BOOTSTRAP_ADMIN_EMAIL` se puede personalizar y tiene un valor local predeterminado.
- El test de carga de contexto desactiva el bootstrap y usa una clave solo de prueba.

## Verificación

- Ejecutar `./mvnw clean test`.
- Si una prueba falla, revisar primero el contrato real de entidades, repositorios y migración; no asumir nombres de campos.
- No guardar credenciales reales en pruebas, documentación o código. Las claves fijas de pruebas deben ser explícitamente ficticias y nunca reutilizarse fuera de tests.
