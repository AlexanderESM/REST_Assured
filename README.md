# Banking API Test Framework

Production-ready API test automation framework для тестирования REST API банковских переводов.

## Стек технологий

| Технология | Назначение |
|---|---|
| Java 21 | Язык |
| REST Assured 5.4 | HTTP-клиент для API тестов |
| JUnit 5.10 | Тестовый фреймворк |
| WireMock 3.4 | Stateful mock-сервер |
| AssertJ 3.25 | Fluent assertions + soft assertions |
| Jackson 2.16 | JSON сериализация/десериализация |
| Allure 2.25 | Отчётность |
| Lombok 1.18 | Boilerplate reduction |
| SLF4J 2.0 | Structured logging |
| Spotless | Code formatting |

## Архитектура

```
src/
├── main/java/net/orekhov/banking/     ← Переиспользуемый API-слой
│   ├── client/                         ← API клиенты (BaseClient → UserClient, AccountClient, ...)
│   ├── config/                         ← ApiRoutes, ConfigProvider, HttpHeaders
│   ├── model/
│   │   ├── request/                    ← Request DTO (@JsonInclude NON_NULL)
│   │   └── response/                   ← Response DTO (@JsonIgnoreProperties)
│   └── utils/
│       ├── builder/                    ← Test Data Builders (fluent API)
│       ├── RetryHelper.java            ← Smart retry с exponential backoff
│       └── TestDataGenerator.java      ← Генерация тестовых данных
│
└── test/java/net/orekhov/banking/     ← Тестовый слой
    ├── assertions/                     ← Assertion layer (AccountAssertions, TransferAssertions, ErrorAssertions)
    ├── base/                           ← BaseTest, Specifications
    ├── mock/                           ← BankingMockServer (WireMock + ReentrantLock)
    └── tests/
        ├── positive/                   ← Позитивные сценарии
        ├── negative/                   ← Негативные + auth + headers
        └── advanced/                   ← Идемпотентность, конкурентность, консистентность
```

### Ключевые слои

- **BaseClient** — единая точка отправки запросов. Автоматически добавляет Authorization, X-Request-ID, X-Correlation-ID, таймауты, Allure-фильтр. Все клиенты наследуют его.
- **Assertions Layer** — изолирует проверки от тестов. Fluent API: `TransferAssertions.assertTransfer(tx).isCompleted().hasAmount(1000)`.
- **Builders** — `TransferRequestBuilder.aTransfer().from(1).to(2).amount(500).build()`. Дефолтные валидные значения, переопределение только нужных полей.
- **Mock Server** — stateful WireMock с ReentrantLock для атомарных переводов, поддержкой auth, idempotency, pagination, filtering.

## Запуск

### Все тесты
```bash
mvn clean test
```

### По тегам (Maven profiles)
```bash
mvn test -Ppositive     # только позитивные
mvn test -Pnegative     # только негативные
mvn test -Paddvanced    # идемпотентность, конкурентность, консистентность
```

### С указанием окружения
```bash
mvn test -Dtest.env=dev  # загрузит dev.properties
```

### Allure отчёт
```bash
mvn allure:serve
```

### Проверка форматирования
```bash
mvn spotless:check       # проверить
mvn spotless:apply       # автоисправить
```

## Тестовое покрытие

### Positive (4 теста)
- Успешный перевод + schema validation
- Проверка балансов отправителя/получателя
- Транзакция в истории
- Фильтрация по accountId

### Negative (12 тестов)
- Insufficient funds (422) — полный error contract
- Non-existent account (404)
- Negative amount (параметризация: -1, -100, -0.01)
- Zero amount (400)
- 404 для несуществующего user/account
- 401 — invalid credentials
- 401 — отсутствие Authorization header
- 403 — невалидный/expired token
- Transfer без Idempotency-Key
- Duplicate Idempotency-Key (same payload)
- Duplicate Idempotency-Key (different payload)
- Invalid Content-Type

### Advanced (5 тестов)
- Идемпотентность — повторный запрос не списывает дважды
- Конкурентность — 2 параллельных перевода, один должен упасть
- Консистентность — сумма балансов неизменна
- Консистентность — дельта баланса = amount транзакции
- Pagination

## Примеры запросов/ответов

### POST /auth/login
```json
// Request
{"username": "testuser", "password": "password123"}
// Response 200
{"token": "test-jwt-token-2024", "expiresAt": "2024-01-01T12:00:00Z"}
```

### POST /transfers (с Idempotency-Key header)
```json
// Request
{"fromAccountId": 1, "toAccountId": 2, "amount": 1000.0}
// Response 201
{"id": 1, "fromAccountId": 1, "toAccountId": 2, "amount": 1000.0, "status": "COMPLETED", "idempotencyKey": "uuid"}
```

### Error Response (любой 4xx/5xx)
```json
{"status": 422, "error": "Unprocessable Entity", "message": "Insufficient funds", "path": "/api/v1/transfers", "timestamp": "2024-01-01T12:00:00Z"}
```

---

## Architecture Decisions

### Почему WireMock, а не Testcontainers / реальный сервер?

| Критерий | WireMock | Testcontainers | Реальный сервер |
|---|---|---|---|
| Скорость запуска | ~100ms | ~5-30s | зависит |
| Изоляция | полная | полная | нет |
| Контроль состояния | полный (reset между тестами) | частичный | нет |
| CI/CD | без Docker | нужен Docker | нужна инфраструктура |
| Сложность | средняя | средняя | низкая |

**Выбор:** WireMock — потому что это pet-проект без реального backend. WireMock даёт полный контроль над состоянием, мгновенный запуск, и не требует Docker. В production-проекте с реальным API — Testcontainers для интеграционных тестов, WireMock для contract/unit.

### Почему ReentrantLock, а не synchronized?

`synchronized` блокирует весь объект — все запросы (включая GET) ждут. `ReentrantLock`:
- Блокирует **только transfer-операции** (read-modify-write на двух аккаунтах)
- GET-запросы не блокируются
- `fair=true` — гарантирует FIFO порядок, предотвращает starvation
- Поддерживает `tryLock()` для timeout-based locking

**Где lock НЕ нужен:** create user/account (AtomicInteger + ConcurrentHashMap.put — атомарны для одного ключа), все GET-операции.

**Где lock НУЖЕН:** transfer — read-modify-write на ДВУХ аккаунтах. CAS/compute() не помогут, т.к. нужна атомарность через два ключа.

### Зачем Idempotency-Key?

В реальных платёжных системах (Stripe, PayPal) — это стандарт. Клиент отправляет уникальный ключ в заголовке. Если запрос повторяется (network retry, timeout), сервер возвращает кэшированный результат вместо повторного списания.

**Реализация:** Double-check pattern — сначала проверка вне lock (быстрый путь для 99% запросов), затем внутри lock (race condition guard для параллельных запросов с одним ключом).

### Почему src/main + src/test разделение?

- `src/main` — переиспользуемый API-клиент. Может быть подключен как зависимость в другом проекте
- `src/test` — тестовая инфраструктура (mock, assertions, тесты). Не попадает в production-артефакт
- WireMock в `src/test` — это test-scoped зависимость

### Почему Assertion Layer отдельно от тестов?

- **Переиспользование:** `AccountAssertions.assertBalancesAfterTransfer()` вызывается из 3+ тестов
- **Читаемость:** тест описывает ЧТО проверяем, assertion — КАК
- **Поддержка:** при изменении API правим assertion, не 10 тестов
- **Allure:** `@Step` на assertion-методах — шаги видны в отчёте

### Почему Builders, а не просто конструкторы?

- Дефолтные валидные значения — `aTransfer().build()` уже валидный запрос
- Переопределение только нужного — `aTransfer().amount(-1).build()` для негативного теста
- Читаемость — `aTransfer().from(1).to(2).amount(500)` vs `new TransferRequest(1, 2, 500.0)`

### Retry Strategy

- **Retry:** 5xx, ConnectException, SocketTimeoutException
- **No retry:** 4xx (клиентская ошибка — повтор не поможет)
- **Exponential backoff:** 500ms → 1000ms → 2000ms (предотвращает thundering herd)

### Параллельный запуск

- `junit-platform.properties`: classes sequential, methods concurrent (parallelism=4)
- Каждый тестовый класс запускает свой WireMock на одном порту → `@BeforeAll`/`@AfterAll` per class
- Thread-safe: `TestDataGenerator` использует `UUID.randomUUID()` (thread-safe), `BaseClient.authToken` — volatile

---

## CI/CD

Проект включает GitHub Actions pipeline (`.github/workflows/ci.yml`):

```
code-quality → smoke-tests → regression (positive | negative) → advanced + resilience
```

- **code-quality** — spotless check + compile
- **smoke-tests** — 2 критических теста (`@Tag("smoke")`), gate для regression
- **regression** — positive и negative параллельно (matrix strategy)
- **advanced** — идемпотентность, конкурентность, resilience
- Allure results загружаются как artifacts на каждом этапе

### Запуск по профилям
```bash
mvn test -Psmoke        # 2 smoke-теста (gate)
mvn test -Ppositive     # позитивные
mvn test -Pnegative     # негативные
mvn test -Paddvanced    # advanced + resilience
mvn test -Presilience   # только fault tolerance
mvn test                # все тесты
```

## Fault Injection

Mock-сервер поддерживает программное внедрение сбоев:

```java
mockServer.enableFaultInjection(30, 200); // 30% random 500, 200ms latency
mockServer.disableFaultInjection();        // отключить
```

Тесты в `tests/resilience/`:
- SLA check — ответ < 500ms при нормальных условиях
- 500 handling — клиент корректно получает ошибку
- Latency injection — ответ приходит, но с задержкой

## OpenAPI Specification

Контракт API описан в `src/main/resources/openapi/banking-api.yaml` (OpenAPI 3.0).
JSON-схемы в `src/test/resources/schemas/` валидируют response против контракта.

---

## Known Limitations & Trade-offs

| Ограничение | Причина | Как решить в production |
|---|---|---|
| WireMock вместо реального API | Pet-проект без backend | Testcontainers + реальный сервис |
| Один порт для всех тестов | Простота, sequential classes | Dynamic port allocation per class |
| Idempotency — in-memory store | Достаточно для тестов | Redis/DB в реальном сервисе |
| Auth — hardcoded tokens | Предсказуемость тестов | OAuth2 / JWT validation |
| `postNoAuth()` не thread-safe | volatile token + parallel methods | ThreadLocal или отдельный spec |
| Нет rate limiting | Не нужно для mock | Добавить в mock при необходимости |
| Fault injection — global | Влияет на все endpoints | Per-endpoint fault config |
| Нет database state | WireMock stateful in-memory | Testcontainers + PostgreSQL |

### Когда WireMock, когда Testcontainers?

| Сценарий | Инструмент |
|---|---|
| Contract/unit тесты | WireMock |
| Интеграционные тесты с реальным DB | Testcontainers |
| CI без Docker | WireMock |
| E2E с реальным backend | Testcontainers |
| Fault injection / chaos | WireMock |
| Data migration тесты | Testcontainers |

---

## How to Scale This Project

### Добавление нового сервиса (например, PaymentService)

1. **DTO:** `model/request/PaymentRequest.java`, `model/response/PaymentResponse.java`
2. **Routes:** добавить endpoints в `ApiRoutes.java`
3. **Client:** `PaymentClient extends BaseClient` — 5-10 строк, вся инфраструктура наследуется
4. **Builder:** `PaymentRequestBuilder` с дефолтными значениями
5. **Assertions:** `PaymentAssertions` с fluent API
6. **Mock:** добавить handler в `BankingTransformer`
7. **Tests:** создать `tests/positive/PaymentApiTest.java`

### Масштабирование клиентов

- BaseClient содержит всю инфраструктуру (auth, headers, logging, retry)
- Новый клиент = 1 класс с 3-5 методами-обёртками
- Нет дублирования — изменение в BaseClient применяется ко всем клиентам

### Поддержка тестов

- **Assertion Layer** — при изменении API правим assertion, не 10 тестов
- **Builders** — при добавлении поля в DTO добавляем метод в builder, тесты не ломаются
- **Tags** — новые тесты получают `@Tag`, автоматически попадают в нужный профиль
- **CI pipeline** — smoke → regression → advanced, fail-fast на smoke
