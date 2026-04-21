# CONTEXT.md

Репозиторий предназначен для воспроизведения доклада VK `Observability as Code` длительностью 35 минут.

## Цель

- показать типовой Spring Boot сервис на Java 21;
- воспроизвести инцидент, начинающийся с `admin` и `actuator`;
- хранить observability contract, tests, dashboards и alerts прямо в репозитории;
- дать воспроизводимый стенд, который запускается одной командой.

## Состав репозитория

- `app/` — Spring Boot приложение.
- `observability-contract/` — декларативный контракт.
- `infrastructure/` — Prometheus, Grafana, Loki, Tempo, Alloy, Postgres, WireMock.
- `jmeter/` — JMX сценарии нагрузки.
- `diagrams/` — PlantUML схемы для доклада.
- `scripts/` — служебные скрипты.

## Легенда

Внутри сервиса живут:

- heavy endpoint `GET /api/v1/dashboard/{id}`;
- admin endpoint `GET /api/v1/admin/status`;
- actuator endpoints `/actuator/health*` и `/actuator/prometheus`.

Инцидентный режим строится вокруг `partnerMode=slow|error` и `transactionMode=hold_connection`.

## Ключевая идея

Observability здесь рассматривается как код:

- контракт лежит в YAML;
- кодовые имена метрик и тегов заданы константами;
- contract tests и ArchUnit rules выполняются в build;
- dashboards, datasources и alerts provisioned без ручного UI.

## Этапы доклада

План веток:

- `vk-oac-v0-baseline`
- `vk-oac-v1-incident`
- `vk-oac-v2-contract`
- `vk-oac-v3-contract-tests`
- `vk-oac-v4-archunit`
- `vk-oac-v5-dashboards-alerts-as-code`
- `vk-oac-v6-final-reference`

