# BankApplication

Dos microservicios Spring Boot 2.4.2 / Java 11 que se comunican de forma asíncrona por RabbitMQ.

| Servicio | Puerto | Entidades | Base de datos |
|---|---|---|---|
| `client` (client-service) | 8001 | `Person` → `Client`, `OutboxEvent` | `client_db` |
| `account` (account-service) | 8000 | `Account`, `Transaction`, `ClientReplica` | `account_db` |

```mermaid
flowchart LR
    U[API REST] --> C[client-service]
    U --> A[account-service]
    C -- "misma transacción" --> CDB[(client_db<br/>client + outbox_event)]
    C -- "OutboxRelay<br/>publisher confirms" --> X{{exchange client.events<br/>topic}}
    X -- "client.*" --> Q[[account.client-events]]
    Q --> A
    Q -. "rechazo / reintentos agotados" .-> DLX{{client.events.dlx}} --> DLQ[[account.client-events.dlq]]
    A --> ADB[(account_db<br/>client_replica, account, transactions)]
```

## Cómo ejecutar

**Con Docker (Postgres + RabbitMQ + ambos servicios):**

```bash
docker compose up -d --build
# client-service  http://localhost:8001   account-service http://localhost:8000
# RabbitMQ UI     http://localhost:15672  (bank / bank)
```

`BaseDatos.sql` crea las dos bases y su esquema al iniciar Postgres. Los servicios arrancan con el perfil `docker` y `ddl-auto=validate`, así que Hibernate falla al arrancar si el esquema no coincide con las entidades. Los puertos del host se pueden cambiar con `CLIENT_HOST_PORT`, `ACCOUNT_HOST_PORT`, `POSTGRES_HOST_PORT`, `RABBITMQ_HOST_PORT` y `RABBITMQ_UI_HOST_PORT`. Las credenciales del compose son valores de desarrollo y se sobrescriben con variables de entorno.

**Local (H2 en memoria):** `cd client && mvn spring-boot:run` (igual en `account`). Si no hay broker, el client sigue funcionando y deja los eventos pendientes en el outbox.

**Tests:** `mvn clean verify` en cada módulo (JDK 11 o superior). `sampleTest.java` contiene el test de la plantilla, F5 (unitario de la entidad `Client`) y F6 (integración con MockMvc + H2).

**Postman:** `postman/BankApplication.postman_collection.json` recorre el flujo completo con asserts (`npx newman run postman/BankApplication.postman_collection.json`).

## API

| Método | Ruta | Respuesta |
|---|---|---|
| GET | `/api/clients`, `/api/clients/{id}` | 200 / 404 |
| POST | `/api/clients` | 201 + `Location` / 400 / 409 (DNI duplicado) |
| PUT | `/api/clients/{id}` | 200 (password opcional: si viene, se re-hashea) |
| PATCH | `/api/clients/{id}` `{"isActive":false}` | 200 |
| DELETE | `/api/clients/{id}` | 204 |
| GET | `/api/accounts`, `/api/accounts/{id}` | 200 / 404 |
| POST | `/api/accounts` | 201 + `Location` / 409 (número duplicado) / 422 (cliente inexistente o inactivo) |
| PUT | `/api/accounts/{id}` | 200 / 422 (cambiar de cliente, o cambiar el saldo inicial con movimientos) |
| PATCH | `/api/accounts/{id}` `{"isActive":false}` | 200 |
| DELETE | `/api/accounts/{id}` | 204 / 422 si tiene movimientos (se desactiva en su lugar) |
| GET | `/api/transactions`, `/api/transactions/{id}` | 200 / 404 |
| POST | `/api/transactions` `{"accountId":1,"amount":-50}` | 201 / 422 `Saldo no disponible` / 422 cuenta inactiva |
| PUT | `/api/transactions/{id}` | 200, solo el último movimiento de la cuenta |
| DELETE | `/api/transactions/{id}` | 204, solo el último movimiento (anulación) |
| GET | `/api/transactions/clients/{clientId}/report?dateTransactionStart=yyyy-MM-dd&dateTransactionEnd=yyyy-MM-dd` | 200 / 400 (rango o formato inválido) / 404 |

- **Movimientos:** `amount > 0` es un depósito y `amount < 0` un retiro. `type` es opcional (`DEPOSIT`/`WITHDRAWAL`, también acepta `Depósito`/`Retiro`); si se envía, tiene que coincidir con el signo del monto. La fecha la asigna el servidor.
- **Tipos de cuenta:** `SAVINGS` o `CHECKING` (también acepta `Ahorros` y `Corriente`).
- **Reporte:** devuelve un elemento por cuenta del cliente, con los datos del cliente, el saldo inicial, el saldo disponible actual, los totales de depósitos y retiros del rango y el detalle de movimientos (fecha, tipo, monto y saldo resultante). El rango es inclusivo en días completos.
- **Errores:** todos usan el mismo formato (Spring Boot 2, por lo que no hay `ProblemDetail`):

```json
{ "timestamp": "2026-12-11T19:29:17.94-05:00", "status": 422, "error": "Unprocessable Entity",
  "message": "Saldo no disponible", "path": "/api/transactions",
  "errors": [ { "field": "amount", "message": "..." } ] }
```

Convención: 400 para entrada mal formada o inválida, 404 para un recurso inexistente, 409 para duplicados y conflictos de concurrencia, 422 para reglas de negocio y 500 con un mensaje genérico. Nunca se exponen stack traces (`server.error.include-stacktrace=never`).

## Decisiones de diseño

| Tema | Decisión | Alternativas y por qué no |
|---|---|---|
| Herencia `Person` → `Client` | `@MappedSuperclass` (la que ya traía la plantilla): una sola tabla `client` sin joins | `@Inheritance(JOINED)` obliga a un join en cada lectura; `SINGLE_TABLE` añade un discriminador. Ambas solo compensan si se consulta `Person` de forma polimórfica, y aquí no hay otro subtipo. |
| Concurrencia en saldos | Bloqueo pesimista `SELECT … FOR UPDATE` (`findByIdForUpdate`, timeout de 5 s) dentro de `@Transactional` | Con `@Version` optimista, una cuenta con mucha concurrencia genera muchos reintentos o errores 409. Un `UPDATE … SET balance = balance + :x WHERE balance + :x >= 0` atómico rinde más, pero reparte la regla entre SQL y dominio. `TransactionConcurrencyTest` lanza 6 retiros simultáneos y comprueba que solo pasan 3 (sin el lock pasan los 6). |
| Saldo | Columna `account.balance` como saldo vigente (O(1)) y `transaction.balance` como foto del saldo tras cada movimiento | Calcularlo con `SUM` crece con el historial; derivarlo del último movimiento exige igualmente bloquear la cuenta. Hay además un `CHECK (balance >= 0)` en BD como última defensa. |
| Inmutabilidad del libro | Solo se puede corregir o anular el **último** movimiento de una cuenta, y no se puede eliminar una cuenta con movimientos | Editar un movimiento intermedio invalidaría los saldos de todos los posteriores. En producción se usarían movimientos de reverso (ver propuestas). |
| Mensajería | RabbitMQ con topic exchange `client.events`, eventos `ClientCreated/Updated/Deleted`, cola durable por consumidor, DLX/DLQ y mensajes persistentes en JSON con un type id lógico (`ClientEvent`) | Kafka da orden por partición y replay, pero para tres tipos de evento y dos servicios RabbitMQ es más simple. No se comparte ninguna clase Java entre servicios. |
| Entrega fiable | **Transactional outbox**: el evento se guarda en la misma transacción que el cliente y `OutboxRelay` lo publica con *publisher confirms* y `mandatory`, así que un mensaje no enrutable se reintenta | Publicar directamente tras el commit pierde eventos si el broker está caído (probado: con el broker detenido, el alta responde 201 y el evento se publica al volver el broker). |
| Idempotencia y orden | Cada evento lleva `version` (el `@Version` del cliente; el borrado usa versión + 1). La réplica guarda `lastVersion` y descarta duplicados o eventos atrasados; el borrado deja un *tombstone* | Una tabla de `eventId` procesados detecta duplicados, pero no resuelve el desorden entre consumidores concurrentes. |
| Reintentos | 4 intentos con backoff exponencial (1 s, 2 s, 4 s, máximo 10 s) y después la DLQ. Los mensajes mal formados van directos a la DLQ, sin reintentos | |
| Reporte | 3 consultas fijas: réplica del cliente, cuentas y movimientos del rango con `join fetch`, agrupados en memoria. Índice `(account_id, transaction_date)`. Hay un test que lo comprueba con las estadísticas de Hibernate | |
| Compatibilidad con la plantilla | Se conservan clases, firmas de controllers y servicios, y los constructores de DTOs que usa `sampleTest` (y previsiblemente el `mainTest` de `make submit`). Los DTOs usan `BigDecimal`, enums y `LocalDateTime`, con constructores de compatibilidad para las firmas antiguas | Por eso hay un DTO por recurso, en vez de request y response separados: los campos de solo lectura (`id`, `balance`, `date`) son `READ_ONLY` y `password` es `WRITE_ONLY`, así que nunca se serializa. |

## Patrones

- **Capas** Controller → Service (interfaz e implementación) → Repository (Spring Data JPA), con inyección por constructor y sin lógica de negocio en los controllers.
- **DTO + Mapper**: `ClientMapper`, `AccountMapper` y `TransactionMapper`, manuales porque MapStruct no está en el pom.
- **Builder**: `@SuperBuilder` de Lombok en las entidades (por la herencia `Base` → `Person` → `Client`) y `@Builder` en los DTOs del reporte.
- **Strategy**: `TransactionStrategy` con `DepositStrategy` y `WithdrawalStrategy`, elegidas por `TransactionStrategyResolver`. Concentra las reglas por tipo de movimiento (por ejemplo, un futuro cupo diario de retiro).
- **Observer / Publisher**: `ClientServiceImpl` publica un `ClientEvent` con `ApplicationEventPublisher`; `ClientEventOutboxWriter` lo escucha (`@EventListener` con `Propagation.MANDATORY`) y lo escribe en el outbox; `OutboxRelay` lo publica en RabbitMQ y `ClientEventListener` lo consume.
- **Transactional Outbox**, **Idempotent Consumer** y **Dead Letter Channel** en la mensajería.

## Rendimiento, escalabilidad y resiliencia

**Implementado**
- `BigDecimal(19,2)` para montos, validado a 2 decimales (no se redondea dinero en silencio).
- Bloqueo por fila solo de la cuenta afectada y transacciones cortas; `open-in-view=false`.
- Reporte sin N+1, con índices en `account(client_id)` y `transactions(account_id, transaction_date)`.
- Outbox con confirmaciones del broker, orden de publicación preservado y entrega *at-least-once*.
- Consumidor idempotente y tolerante al desorden, con reintentos con backoff y DLQ.
- Validación de cuentas y movimientos sin llamadas síncronas a client-service: account sigue operando aunque client esté caído.
- Health checks de Actuator (`/actuator/health/liveness` y `readiness`) usados por Docker; imágenes multi-stage que corren con usuario no root.
- Servicios sin estado: se pueden escalar horizontalmente detrás de un balanceador (el consumidor admite `max-concurrency: 4`).

**Propuesto (no implementado)**
- Varias instancias de client-service: hoy cada una ejecuta su relay y puede publicar duplicados (el consumidor los descarta). Lo correcto es `SELECT … FOR UPDATE SKIP LOCKED` en el outbox o ShedLock, más una purga periódica de eventos publicados.
- Paginación (`Pageable`) en los listados y un límite máximo de días por reporte; caché de reportes de periodos cerrados.
- Flyway o Liquibase para versionar el esquema en lugar de `BaseDatos.sql` + `validate`.
- Movimientos de reverso en lugar de anular el último; claves de idempotencia (`Idempotency-Key`) en `POST /api/transactions` para reintentos de los clientes.
- Circuit breaker y rate limiting (Resilience4j o un API gateway); observabilidad con métricas Prometheus, trazas distribuidas (OpenTelemetry) y logs JSON con correlation id.
- Herramienta para reprocesar la DLQ y alertas sobre su tamaño.
- Seguridad: autenticación OAuth2/JWT, TLS, secretos en un vault y auditoría de cambios. Los clientes de banca usarían borrado lógico en lugar de borrado físico.
- Read replicas o CQRS para reportes pesados; particionar `transactions` por fecha cuando crezca el volumen.

## Notas sobre la plantilla

- `lombok.version` se sube a 1.18.30 en ambos poms: la 1.18.16 que trae Boot 2.4.2 no compila en JDK 16 o superior. Es una dependencia solo de compilación y el bytecode sigue siendo Java 11.
- Dependencias añadidas: `spring-boot-starter-amqp`, `spring-boot-starter-actuator`, `postgresql` (runtime) y `spring-security-crypto` (solo BCrypt, en client). No se cambió la versión de Spring Boot ni la de Java.
- `.mvn/settings.xml`, en la raíz, redirige Maven Central a un mirror de CloudFront. No se usa al compilar cada módulo desde su carpeta; conviene revisar su origen antes de usarlo.
