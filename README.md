# AniTrack Monorepo

Backend em Java/Spring Boot para acompanhamento de midias, com API principal, processamento assincrono de notificacoes e observabilidade pronta para uso.

## Visao Geral

Este repositorio esta organizado em tres modulos Maven:

- `shared-contracts`: contratos compartilhados (DTOs/eventos) entre servicos.
- `core-api`: API principal (autenticacao, catalogo, follows, reviews, ranking, notificacoes e tracking).
- `notification-worker`: consumidor assincrono para processar eventos e consolidar notificacoes.

Infra local via `docker-compose`:

- PostgreSQL (`:5432`)
- RabbitMQ + painel (`:5672` e `:15672`)
- Core API (`:8080`)
- Prometheus (`:9090`)
- Grafana (`:3000`)

## Stack Tecnica

- Java 21
- Spring Boot 3.3.4
- Spring Data JPA + Flyway
- RabbitMQ (mensageria)
- PostgreSQL
- Micrometer + Prometheus + Grafana
- Maven (multi-modulo)

## Pre-requisitos

- JDK 21
- Maven 3.9+
- Docker + Docker Compose

## Subir Tudo com Docker

```bash
docker compose up --build -d
```

Endpoints uteis apos subir:

- API: `http://localhost:8080`
- Swagger: `http://localhost:8080/swagger-ui.html`
- Health (readiness): `http://localhost:8080/actuator/health/readiness`
- RabbitMQ UI: `http://localhost:15672` (`anitrack` / `anitrack`)
- Prometheus: `http://localhost:9090`
- Grafana: `http://localhost:3000` (`admin` / `admin`)

Para derrubar o ambiente:

```bash
docker compose down
```

Para derrubar removendo volumes:

```bash
docker compose down -v
```

## Rodar Localmente sem Docker para Apps Java

Voce pode deixar apenas banco e broker no Docker:

```bash
docker compose up -d postgres rabbitmq
```

Depois executar os servicos:

```bash
mvn -pl core-api -am spring-boot:run
mvn -pl notification-worker -am spring-boot:run
```

## Build e Testes

Build completo:

```bash
mvn clean verify
```

Testes de um modulo:

```bash
mvn -pl core-api test
mvn -pl notification-worker test
```

## Variaveis de Ambiente Relevantes

`core-api`:

- `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`
- `SPRING_RABBITMQ_HOST`, `SPRING_RABBITMQ_PORT`, `SPRING_RABBITMQ_USERNAME`, `SPRING_RABBITMQ_PASSWORD`
- `JWT_SECRET`
- `ANILIST_BASE_URL`
- `RATE_LIMIT_DISTRIBUTED_ENABLED` (habilita rate limit distribuido)

`notification-worker`:

- `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`
- `SPRING_RABBITMQ_HOST`, `SPRING_RABBITMQ_PORT`, `SPRING_RABBITMQ_USERNAME`, `SPRING_RABBITMQ_PASSWORD`

## Estrutura de Pastas

```text
.
|-- core-api/
|-- notification-worker/
|-- shared-contracts/
|-- ops/                  # Prometheus/Grafana e documentos operacionais
|-- docker-compose.yml
`-- pom.xml               # agregador Maven
```

## Notas Praticas

- O projeto ja inclui migracoes Flyway no `core-api`.
- O worker depende de eventos publicados pela API no RabbitMQ.
- Em ambiente local, os defaults dos `application.yml` ja apontam para `localhost`.
