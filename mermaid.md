# Banking Distributed System — Architecture Diagram

## Legend

| Shape | Meaning |
|-------|---------|
| Rectangle `[ ]` | Microservice / Application |
| Stadium `([ ])` | External system / client |
| Hexagon `{{ }}` | Message broker |
| Cylinder `[( )]` | Database / Object storage |
| Solid arrow `-->` | Primary data flow |
| Dashed arrow `-.->` | Observability / monitoring |

---

```mermaid
flowchart TD
    %% ─────────────────────────────────────────────────────────────────
    %% EXTERNAL
    %% ─────────────────────────────────────────────────────────────────
    CLIENT(["Client / Browser"])
    FX(["api.frankfurter.dev\nExternal FX Rate API"])

    %% ─────────────────────────────────────────────────────────────────
    %% INGRESS
    %% ─────────────────────────────────────────────────────────────────
    subgraph INGRESS ["Ingress Layer"]
        NGINX["nginx : 80\nnginx:alpine\nRoutes: /api/v1/ · /actuator/\n/swagger-ui/ · /v3/api-docs/"]
    end

    %% ─────────────────────────────────────────────────────────────────
    %% API GATEWAY
    %% ─────────────────────────────────────────────────────────────────
    subgraph GW_SG ["API Gateway"]
        GW["api-gateway : 8080\nJWT validation · RBAC enforcement\nInjects: X-User-Id · X-User-Role · X-Username\nOnly component that parses JWTs"]
    end

    %% ─────────────────────────────────────────────────────────────────
    %% MICROSERVICES
    %% ─────────────────────────────────────────────────────────────────
    subgraph SVC ["Microservices"]
        US["user-service : 8081\nIAM · JWT issuance\nPOST /api/v1/auth/register · /login · /refresh · /logout\nGET /api/v1/users/me · PUT /api/v1/users/me\nGET · DELETE · PATCH /api/v1/users/{id}"]
        AS["account-service : 8082\nBank accounts · CRUD · balances · holds\nGET · POST /api/v1/accounts/**\nInternal: GET · PATCH /api/v1/internal/accounts/**\nValidated by X-Internal-Secret header"]
        TS["transaction-service : 8083\nMoney transfers\nPOST · GET /api/v1/transactions/**\nTransactional Outbox Pattern\npoll every 5 s · batch 100 · send timeout 10 s"]
        ES["exchange-service : 8084\nCurrency exchange · FX rate cache TTL 60 s\nGET /api/v1/exchanges/quote · POST /\nTransactional Outbox Pattern\npoll every 5 s · batch 100 · send timeout 10 s"]
        AUS["audit-service : 8085\nImmutable audit logs · PDF receipts to S3\nGET /api/v1/audit/** · /api/v1/reports/**\nKafka consumer · group: audit-service-group\nmanual ack · read_committed · max-poll-records: 10"]
    end

    %% ─────────────────────────────────────────────────────────────────
    %% MESSAGING
    %% ─────────────────────────────────────────────────────────────────
    subgraph MSG ["Messaging"]
        KAFKA{{"Apache Kafka\n:9092 external · :29092 internal\nKRaft — no ZooKeeper\n3 topics · 3 partitions each · replication-factor 1"}}
        KUI["kafka-ui : 9000"]
    end

    %% ─────────────────────────────────────────────────────────────────
    %% DATABASES — single postgres:16-alpine instance
    %% ─────────────────────────────────────────────────────────────────
    subgraph PGDB ["PostgreSQL 16 — single instance : 5432"]
        USDB[("banking_users_db")]
        ASDB[("banking_accounts_db")]
        TSDB[("banking_transactions_db")]
        ESDB[("banking_exchanges_db")]
        AUSDB[("banking_audit_db")]
    end

    %% ─────────────────────────────────────────────────────────────────
    %% OBJECT STORAGE
    %% ─────────────────────────────────────────────────────────────────
    S3[("LocalStack S3 : 4566\nbucket: banking-audit-reports")]

    %% ─────────────────────────────────────────────────────────────────
    %% OBSERVABILITY
    %% ─────────────────────────────────────────────────────────────────
    subgraph OBS ["Observability"]
        PROM["prometheus : 9090\nscrape interval: 15 s · eval interval: 15 s"]
    end

    %% ─────────────────────────────────────────────────────────────────
    %% FLOWS — INGRESS
    %% ─────────────────────────────────────────────────────────────────
    CLIENT -->|"HTTP :80"| NGINX
    NGINX  -->|"HTTP proxy → :8080"| GW
    NGINX  -.->|"HTTP /prometheus/ → :9090 — dev inspection only"| PROM

    %% ─────────────────────────────────────────────────────────────────
    %% FLOWS — GATEWAY → SERVICES
    %% JWT is consumed here; downstream services receive injected headers only
    %% ─────────────────────────────────────────────────────────────────
    GW -->|"HTTP REST :8081\n+ X-User-Id · X-User-Role · X-Username"| US
    GW -->|"HTTP REST :8082"| AS
    GW -->|"HTTP REST :8083"| TS
    GW -->|"HTTP REST :8084"| ES
    GW -->|"HTTP REST :8085"| AUS

    %% ─────────────────────────────────────────────────────────────────
    %% FLOWS — SYNCHRONOUS SERVICE-TO-SERVICE
    %% ─────────────────────────────────────────────────────────────────
    TS -->|"OpenFeign + X-Internal-Secret\nGET · PATCH /api/v1/internal/accounts/**"| AS
    ES -->|"HTTP GET /v1/latest · Spring RestClient"| FX

    %% ─────────────────────────────────────────────────────────────────
    %% FLOWS — KAFKA PRODUCE (via Transactional Outbox)
    %% OutboxPublisher polls every 5 s, publishes in batches of 100
    %% Partition key = aggregateId (guarantees per-entity ordering)
    %% ─────────────────────────────────────────────────────────────────
    TS -->|"Kafka Produce\ntopic: banking.transfers.completed"| KAFKA
    TS -->|"Kafka Produce\ntopic: banking.transfers.failed"| KAFKA
    ES -->|"Kafka Produce\ntopic: banking.audit.exchange"| KAFKA

    %% ─────────────────────────────────────────────────────────────────
    %% FLOWS — KAFKA CONSUME (AuditService)
    %% manual ack in finally block — poison pills are acknowledged and skipped
    %% two-layer idempotency: app-level existsByIdempotencyKey + DB UNIQUE INDEX
    %% ─────────────────────────────────────────────────────────────────
    KAFKA -->|"Kafka Consume · manual ack\ntopic: banking.transfers.completed"| AUS
    KAFKA -->|"Kafka Consume · manual ack\ntopic: banking.transfers.failed"| AUS
    KAFKA -->|"Kafka Consume · manual ack\ntopic: banking.audit.exchange"| AUS

    %% ─────────────────────────────────────────────────────────────────
    %% FLOWS — JDBC (schema managed entirely by Liquibase; ddl-auto=validate)
    %% ─────────────────────────────────────────────────────────────────
    US  -->|"JDBC / Liquibase"| USDB
    AS  -->|"JDBC / Liquibase"| ASDB
    TS  -->|"JDBC / Liquibase"| TSDB
    ES  -->|"JDBC / Liquibase"| ESDB
    AUS -->|"JDBC / Liquibase"| AUSDB

    %% ─────────────────────────────────────────────────────────────────
    %% FLOWS — OBJECT STORAGE
    %% ─────────────────────────────────────────────────────────────────
    AUS -->|"HTTP PUT — PDF receipt upload"| S3

    %% ─────────────────────────────────────────────────────────────────
    %% FLOWS — PROMETHEUS SCRAPING
    %% Each service exposes /actuator/prometheus via micrometer-registry-prometheus
    %% ─────────────────────────────────────────────────────────────────
    PROM -.->|"HTTP GET /actuator/prometheus"| GW
    PROM -.->|"HTTP GET /actuator/prometheus"| US
    PROM -.->|"HTTP GET /actuator/prometheus"| AS
    PROM -.->|"HTTP GET /actuator/prometheus"| TS
    PROM -.->|"HTTP GET /actuator/prometheus"| ES
    PROM -.->|"HTTP GET /actuator/prometheus"| AUS

    %% ─────────────────────────────────────────────────────────────────
    %% FLOWS — KAFKA UI
    %% ─────────────────────────────────────────────────────────────────
    KUI -->|"Kafka Admin API"| KAFKA

    %% ─────────────────────────────────────────────────────────────────
    %% DISCREPANCY — Kafka topic name mismatch between producer and K8s
    %%
    %% TransactionService OutboxEventFactory (line 23) publishes to:
    %%   "banking.transfers.completed"
    %%
    %% But the K8s topic-creator-job (k8s/infrastructure/kafka/topic-creator-job.yml)
    %% creates a topic named:
    %%   "banking.transactions.completed"   ← different prefix ("transactions" vs "transfers")
    %%
    %% AuditService consumes via property ${kafka.topics.transactions-completed}.
    %% If that property resolves to "banking.transactions.completed" in K8s, the
    %% consumer will never receive messages published by the TransactionService producer,
    %% causing silent message loss. Verify both sides resolve to the same topic name.
    %% ─────────────────────────────────────────────────────────────────
```

---

## Custom Metrics Exposed to Prometheus

| Service | Metric |
|---------|--------|
| user-service | `users_registered_total` |
| account-service | `accounts_created_total` · `accounts_closed_total` |
| transaction-service | `transfers_initiated_total` · `transfers_completed_total` · `transfers_failed_total` |
| exchange-service | `exchanges_recorded_total` · `exchanges_failed_total` |
| audit-service | `audit_exchange_events_received_total` · `audit_exchange_events_processed_total` · `audit_exchange_events_duplicate_total` · `audit_exchange_events_failed_total` · `audit_pdf_generated_total` · `audit_transaction_events_received_total` · `audit_transaction_events_processed_total` · `audit_transaction_events_duplicate_total` · `audit_transaction_events_failed_total` |

---

## Startup Order (Docker Compose dependency chain)

```
postgres  ──────────────────────────────────────────────────────►  user-service
                                                                    account-service
                                                                         │
kafka     ──────────────────────────────────────────────────────►  transaction-service ──► audit-service
                                                                    exchange-service               │
localstack ──────────────────────────────────────────────────────────────────────────────────────►┘
                                                                         │
                                                               all healthy ──► api-gateway ──► nginx
```
