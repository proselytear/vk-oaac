# Observability as Code Demo

Репозиторий воспроизводит доклад VK `Observability as Code` для Java backend-аудитории: Spring Boot сервис, воспроизводимый инцидент, observability-контракт, тесты контракта и весь monitoring stack как код.

## 1. TL;DR

Один командный запуск всего стенда:

```bash
docker compose up --build -d
```

Если вы переключаетесь между stage-ветками доклада, перед повторным стартом
сделайте полную пересборку окружения, чтобы старые provisioned dashboards не
оставались в Grafana:

```bash
docker compose down -v
docker compose up --build -d
```

Дальше откройте:

- App: `http://localhost:8080`
- Grafana: `http://localhost:3000` (`admin` / `admin`)
- Prometheus: `http://localhost:9090`
- Loki: `http://localhost:3100`
- Tempo: `http://localhost:3200`
- WireMock: `http://localhost:8089`

## 2. Что за стенд

В сервисе есть три ключевых endpoint-а:

- `GET /api/v1/dashboard/{id}` — heavy endpoint: SQL + Partner API.
- `GET /api/v1/admin/status` — лёгкий admin endpoint, но с походом в БД.
- `GET /actuator/health` и `GET /actuator/prometheus` — operational surface.

Архитектура выдержана в 3-tier стиле: `Transport -> Business -> Data/Integration`.

## 3. Как воспроизвести инцидент

Базовые запросы:

```bash
curl "http://localhost:8080/api/v1/dashboard/dash-001"
curl "http://localhost:8080/api/v1/admin/status"
curl "http://localhost:8080/actuator/health/readiness"
```

Partner modes:

- `partnerMode=normal`
- `partnerMode=slow`
- `partnerMode=error`

Transaction modes:

- `transactionMode=release_before_http`
- `transactionMode=hold_connection`

Инцидентная ручка:

```bash
curl "http://localhost:8080/api/v1/dashboard/dash-001?partnerMode=slow&transactionMode=hold_connection"
```

Нагрузка для демонстрации:

```bash
make load-partner-slow
```

Эффект, который нужно показать на сцене:

- heavy трафик держит Tomcat threads и JDBC connections;
- деградируют `admin/status` и `actuator/health`;
- `/actuator/prometheus` запаздывает, и monitoring “слепнет”.

## 4. Где смотреть в Grafana

Provisioning целиком лежит в `infrastructure/grafana/`.

Готовые dashboards:

- `OAAC RED Overview`
- `OAAC Saturation & Queueing`
- `OAAC JVM, Health and Logs`

Куда смотреть:

- RED: request rate, latency p95, error rate по heavy/admin/actuator.
- USE: `tomcat_threads_busy`, `hikaricp_connections_pending`, partner latency.
- Health: p99 для `/actuator/health.*`.
- Logs: JSON-логи с `traceId`.

Tempo datasource тоже provisioned, поэтому traces доступны без ручной настройки UI.

## 5. Контракт observability

Контракт лежит в:

- `observability-contract/observability-contract.yml`
- `app/src/main/java/io/github/proselyte/oaac/observability/MetricsContract.java`

Что в контракте:

- обязательные метрики RED + USE;
- правила low-cardinality;
- инварианты `counter == timer_count`;
- лог-структура с `traceId` и `spanId`;
- обязательные бизнес-спаны.

## 6. Как запустить тесты контракта

Через Dockerized Gradle:

```bash
make test
make itest
```

Что проверяется:

- обязательные метрики существуют после вызовов;
- raw path не попадает в tags;
- ArchUnit принуждает `@Observed` на entrypoints;
- smoke-интеграция поднимает сервис и валидирует `/actuator/prometheus`.

## 7. Переключение по веткам

`main` соответствует финальной reference-версии.

План веток:

| Ветка | Что показывает |
| --- | --- |
| `vk-oac-v0-baseline` | 3-tier сервис и базовые метрики |
| `vk-oac-v1-incident` | включён воспроизводимый инцидент |
| `vk-oac-v2-contract` | observability contract добавлен |
| `vk-oac-v3-contract-tests` | контракт проверяется тестами |
| `vk-oac-v4-archunit` | entrypoints обязаны быть observable |
| `vk-oac-v5-dashboards-alerts-as-code` | dashboards и alerts в repo |
| `vk-oac-v6-final-reference` | финальная reference-версия |

## 8. JMeter

JMX-планы лежат в `jmeter/`.

Команды:

```bash
make load-smoke
make load-mix
make load-partner-slow
```

Если нужен ручной запуск:

```bash
./scripts/run-load.sh mix
```

При необходимости образ JMeter можно переопределить:

```bash
JMETER_IMAGE=justb4/jmeter:5.5 ./scripts/run-load.sh mix
```

## 9. Диаграммы

PlantUML-диаграммы лежат в `diagrams/`.

Генерация PNG и SVG:

```bash
make gen-diagrams
```

Скрипт использует Docker-образ PlantUML и пишет рендеры в `diagrams/rendered/`.

## 10. FAQ

Почему readiness с кэшем, а не частый DB-check:

- потому что сам monitoring не должен выжигать Hikari pool во время деградации.

Почему CPU не главный сигнал:

- потому что сценарий демонстрирует thread/connection saturation и external wait, а не CPU burn.

Почему raw path запрещён:

- потому что `uri=/api/v1/dashboard/123` мгновенно ломает cardinality budget.
