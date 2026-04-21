# JMeter Scenarios

В каталоге лежат три JMX-плана для доклада:

- `smoke.jmx` — один проход по heavy/admin/health/prometheus.
- `mix-traffic.jmx` — смешанный поток запросов для RED/USE графиков.
- `partner-slow.jmx` — инцидентный сценарий с `partnerMode=slow` и `transactionMode=hold_connection`.

Быстрый запуск через Docker-образ JMeter:

```bash
./scripts/run-load.sh smoke
./scripts/run-load.sh mix
./scripts/run-load.sh partner-slow
```

При необходимости можно переопределить host/port:

```bash
JMETER_HOST=host.docker.internal JMETER_PORT=8080 ./scripts/run-load.sh mix
```

