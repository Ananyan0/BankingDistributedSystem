# Banking Distributed System

A production-style banking platform built as a Spring Boot 3.5 microservices monorepo. Nginx is the front-facing reverse proxy, Spring Cloud Gateway handles JWT validation and RBAC enforcement, Apache Kafka streams async events between services, and all five service databases live on a single PostgreSQL instance.

| Service | Port | Role |
|---|---|---|
| Nginx | :80 | Front-facing reverse proxy |
| API Gateway | :8080 | Single ingress — JWT validation, RBAC, routing |
| UserService | :8081 | IAM — JWT issuance, registration, login, refresh |
| AccountService | :8082 | Bank accounts — CRUD, balances, holds |
| TransactionService | :8083 | Money transfers — transactional outbox pattern |
| ExchangeService | :8084 | Currency exchange — external FX rates, outbox pattern |
| AuditService | :8085 | Immutable audit logs, PDF receipts to S3 |

---

## Architecture

### Diagram 1 — Architecture Overview

> All ports, topic names, database names, and URLs are extracted directly from `docker-compose.yml` and each service's `application.yml`.

```mermaid
graph TD
    classDef entry    fill:#264653,color:#fff,stroke:#1d3a45
    classDef gateway  fill:#e9c46a,color:#000,stroke:#c8a93a
    classDef service  fill:#457b9d,color:#fff,stroke:#2e5f7a
    classDef database fill:#6d4c41,color:#fff,stroke:#5a3d33
    classDef kafka    fill:#f4a261,color:#000,stroke:#d98a4a
    classDef external fill:#2a9d8f,color:#fff,stroke:#1f7a6e
    classDef monitor  fill:#8ecae6,color:#000,stroke:#6baed1

    Client([Client])

    subgraph Entry["Entry Layer"]
        Nginx["Nginx\n:80"]
    end

    subgraph GWLayer["Gateway Layer"]
        GW["API Gateway\n:8080\nJWT validation + RBAC enforcement\nInjects X-User-Id, X-User-Role, X-Username\ninto every forwarded request"]
    end

    subgraph SvcLayer["Microservices"]
        US["UserService\n:8081\nIAM / JWT issuance"]
        AS["AccountService\n:8082\nBank accounts\nTwo filter chains: public + internal"]
        TS["TransactionService\n:8083\nMoney transfers\nTransactional outbox pattern"]
        ES["ExchangeService\n:8084\nCurrency exchange\nTransactional outbox pattern"]
        AuS["AuditService\n:8085\nImmutable audit logs\nPDF receipts to S3"]
    end

    subgraph PGLayer["PostgreSQL  :5432 — single instance, five databases"]
        UDB[(banking_users_db)]
        ADB[(banking_accounts_db)]
        TDB[(banking_transactions_db)]
        EDB[(banking_exchanges_db)]
        AuDB[(banking_audit_db)]
    end

    subgraph KafkaLayer["Kafka  :9092 external  /  :29092 container-internal"]
        TC[banking.transfers.completed]
        TF[banking.transfers.failed]
        AE[banking.audit.exchange]
    end

    FX["Frankfurter API\nhttps://api.frankfurter.dev\nExternal FX rates"]
    S3["LocalStack S3  :4566\nBucket: banking-audit-reports\nPDF receipt storage"]
    Prom["Prometheus\n:9090"]

    Client -->|"HTTP :80"| Nginx

    Nginx -->|"proxy  /api/v1/**"| GW
    Nginx -->|"proxy  /actuator/**  /swagger-ui/**  /v3/api-docs/**"| GW
    Nginx -.->|"proxy  /prometheus/**"| Prom
    Nginx -.->|"proxy  /localstack/**"| S3

    GW -->|"REST  /api/v1/auth/**  /api/v1/users/**"| US
    GW -->|"REST  /api/v1/accounts/**"| AS
    GW -->|"REST  /api/v1/transactions/**"| TS
    GW -->|"REST  /api/v1/exchanges/**"| ES
    GW -->|"REST  /api/v1/audit/**  /api/v1/reports/**"| AuS

    US -->|JDBC| UDB
    AS -->|JDBC| ADB
    TS -->|JDBC| TDB
    ES -->|JDBC| EDB
    AuS -->|JDBC| AuDB

    TS -->|"Feign REST — X-Internal-Secret header\nGET + PATCH /api/v1/internal/accounts/**"| AS

    TS -->|"Kafka produce  acks=all  idempotent"| TC
    TS -->|"Kafka produce  acks=all  idempotent"| TF
    ES -->|"Kafka produce  acks=all  idempotent"| AE

    TC -->|"Kafka consume\ngroup: audit-service-group\nisolation: read_committed\nack: MANUAL_IMMEDIATE"| AuS
    TF -->|"Kafka consume\ngroup: audit-service-group\nisolation: read_committed\nack: MANUAL_IMMEDIATE"| AuS
    AE -->|"Kafka consume\ngroup: audit-service-group\nisolation: read_committed\nack: MANUAL_IMMEDIATE"| AuS

    ES -->|"HTTP RestClient  GET /latest"| FX
    AuS -->|"S3 PutObject  PDF receipts"| S3

    Prom -->|"scrape /actuator/prometheus"| GW
    Prom -->|"scrape /actuator/prometheus"| US
    Prom -->|"scrape /actuator/prometheus"| AS
    Prom -->|"scrape /actuator/prometheus"| TS
    Prom -->|"scrape /actuator/prometheus"| ES
    Prom -->|"scrape /actuator/prometheus"| AuS

    class Nginx entry
    class GW gateway
    class US,AS,TS,ES,AuS service
    class UDB,ADB,TDB,EDB,AuDB database
    class TC,TF,AE kafka
    class FX,S3 external
    class Prom monitor
```

---

### Diagram 2 — Key Request Flows

Each flow starts from the client and traces the full path through every touched service, showing both synchronous (REST/Feign) and asynchronous (Kafka outbox) legs.

```mermaid
sequenceDiagram
    autonumber
    participant C  as Client
    participant N  as Nginx :80
    participant GW as API Gateway :8080
    participant US as UserService :8081
    participant AS as AccountService :8082
    participant TS as TransactionService :8083
    participant ES as ExchangeService :8084
    participant Au as AuditService :8085
    participant PG as PostgreSQL :5432
    participant K  as Kafka
    participant FX as Frankfurter API
    participant S3 as LocalStack S3 :4566

    rect rgb(220, 240, 255)
        Note over C,S3: Flow 1 — User Registration (public endpoint, no JWT required)
        C->>N: POST /api/v1/auth/register {username, email, password}
        N->>GW: HTTP proxy
        Note over GW: Public route — JWT filter skipped
        GW->>US: POST /api/v1/auth/register (no X-User-* headers)
        US->>PG: INSERT user → banking_users_db (password BCrypt-12 hashed)
        PG-->>US: user row committed
        US-->>GW: 201 Created {userId, accessToken, refreshToken}
        GW-->>N: 201 Created
        N-->>C: 201 Created {tokens}
    end

    rect rgb(220, 255, 220)
        Note over C,S3: Flow 2 — Account Creation (JWT required, CUSTOMER role)
        C->>N: POST /api/v1/accounts  [Authorization: Bearer JWT]
        N->>GW: HTTP proxy
        GW->>GW: Validate JWT signature + expiry
        Note over GW: Injects X-User-Id, X-User-Role: CUSTOMER, X-Username
        GW->>AS: POST /api/v1/accounts\nX-User-Id: {uuid}  X-User-Role: CUSTOMER
        Note over AS: publicFilterChain reads gateway headers into SecurityContext
        AS->>PG: INSERT account → banking_accounts_db
        PG-->>AS: account committed
        AS-->>GW: 201 Created {accountNumber, balance, currency, status}
        GW-->>N: 201 Created
        N-->>C: 201 Created {accountNumber}
    end

    rect rgb(255, 240, 220)
        Note over C,S3: Flow 3 — Money Transfer (sync Feign + transactional outbox → Kafka → Audit)
        C->>N: POST /api/v1/transactions  [Bearer JWT]
        N->>GW: HTTP proxy
        GW->>GW: Validate JWT, inject X-User-* headers
        GW->>TS: POST /api/v1/transactions\nX-User-Id: {uuid}  X-User-Role: CUSTOMER
        TS->>AS: [Feign] GET /api/v1/internal/accounts/{sourceAcct}\nX-Internal-Secret: ***
        Note over AS: internalFilterChain validates X-Internal-Secret, grants ROLE_INTERNAL
        AS-->>TS: 200 OK {balance, status}
        TS->>AS: [Feign] PATCH /api/v1/internal/accounts/{sourceAcct}/balance  DEBIT\nX-Internal-Secret: ***
        AS->>PG: UPDATE balance → banking_accounts_db
        PG-->>AS: source balance debited
        AS-->>TS: 200 OK {newBalance}
        TS->>AS: [Feign] PATCH /api/v1/internal/accounts/{destAcct}/balance  CREDIT\nX-Internal-Secret: ***
        AS->>PG: UPDATE balance → banking_accounts_db
        PG-->>AS: destination balance credited
        AS-->>TS: 200 OK {newBalance}
        TS->>PG: INSERT transaction + outbox_event → banking_transactions_db (single TX)
        PG-->>TS: both rows committed atomically
        TS-->>GW: 201 Created {transactionId, status: COMPLETED}
        GW-->>N: 201 Created
        N-->>C: 201 Created {transactionId}

        loop OutboxPublisher polls every 5 s (OUTBOX_POLL_INTERVAL_MS)
            TS->>PG: SELECT unpublished outbox_events WHERE published = false
            TS->>K: produce → banking.transfers.completed (acks=all, idempotent, retries=3)
            Note over K: On transfer failure the same poller produces to banking.transfers.failed
            K-->>Au: consume (group: audit-service-group, isolation: read_committed)
            Au->>PG: INSERT audit_log → banking_audit_db
            Au->>S3: PutObject PDF receipt → banking-audit-reports
            Note over Au: ack.acknowledge() called in finally block — no infinite redelivery
        end
    end

    rect rgb(255, 220, 255)
        Note over C,S3: Flow 4 — Currency Exchange (EMPLOYEE role, external FX API, async audit)
        C->>N: POST /api/v1/exchanges  [Bearer JWT, EMPLOYEE role]
        N->>GW: HTTP proxy
        GW->>GW: Validate JWT, enforce EMPLOYEE or ADMIN role via @PreAuthorize
        GW->>ES: POST /api/v1/exchanges\nX-User-Id: {uuid}  X-User-Role: EMPLOYEE
        ES->>FX: GET https://api.frankfurter.dev/latest?from=USD&to=EUR
        Note over FX: Public API — no auth. Rate cached for 60 s (FX_RATE_CACHE_TTL_MS).
        FX-->>ES: 200 OK {rates: {EUR: 0.9234}}
        ES->>PG: INSERT exchange + outbox_event → banking_exchanges_db (single TX)
        PG-->>ES: both rows committed atomically
        ES-->>GW: 201 Created {exchangeId, fromAmount, toAmount, rate}
        GW-->>N: 201 Created
        N-->>C: 201 Created {exchangeId}

        loop OutboxPublisher polls every 5 s (OUTBOX_POLL_INTERVAL_MS)
            ES->>PG: SELECT unpublished outbox_events WHERE published = false
            ES->>K: produce → banking.audit.exchange (acks=all, idempotent, retries=3)
            K-->>Au: consume (group: audit-service-group, isolation: read_committed)
            Au->>PG: INSERT audit_log → banking_audit_db
            Au->>S3: PutObject PDF receipt → banking-audit-reports
        end
    end
```
