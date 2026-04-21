SHELL := /bin/bash
ROOT_DIR := $(dir $(abspath $(lastword $(MAKEFILE_LIST))))

define RUN_GRADLE
set -euo pipefail; \
if command -v /usr/libexec/java_home >/dev/null 2>&1; then \
  JAVA21_HOME="$$(/usr/libexec/java_home -v 21)"; \
  export JAVA_HOME="$$JAVA21_HOME"; \
  export PATH="$$JAVA_HOME/bin:$$PATH"; \
fi; \
export GRADLE_OPTS="-Dorg.gradle.native=false"; \
./gradlew --no-daemon $(1)
endef

.PHONY: up down up-infra logs test itest load-smoke load-mix load-partner-slow gen-diagrams

up:
	docker compose up -d --build

down:
	docker compose down -v

up-infra:
	docker compose -f infrastructure/docker-compose.yml up -d

logs:
	docker compose logs -f app prometheus grafana alloy

test:
	bash -lc '$(call RUN_GRADLE,:app:test)'

itest:
	bash -lc '$(call RUN_GRADLE,:app:integrationTest)'

load-smoke:
	./scripts/run-load.sh smoke

load-mix:
	./scripts/run-load.sh mix

load-partner-slow:
	./scripts/run-load.sh partner-slow

gen-diagrams:
	./scripts/generate-diagrams.sh
