SHELL := /bin/bash
ROOT_DIR := $(dir $(abspath $(lastword $(MAKEFILE_LIST))))
DOCKER_SOCKET := $(if $(wildcard /var/run/docker.sock),/var/run/docker.sock,$(HOME)/.docker/run/docker.sock)
GRADLE := docker run --rm -e HOME=/tmp -e GRADLE_USER_HOME=/tmp/gradle -e GRADLE_OPTS=-Dorg.gradle.native=false -u $$(id -u):$$(id -g) -v "$(ROOT_DIR):/workspace" -w /workspace gradle:8.14.4-jdk21 gradle
GRADLE_ITEST := docker run --rm -e HOME=/tmp -e GRADLE_USER_HOME=/tmp/gradle -e GRADLE_OPTS=-Dorg.gradle.native=false -e DOCKER_HOST=unix:///var/run/docker.sock -v "$(DOCKER_SOCKET):/var/run/docker.sock" -v "$(ROOT_DIR):/workspace" -w /workspace gradle:8.14.4-jdk21 gradle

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
	$(GRADLE) --no-daemon :app:test

itest:
	$(GRADLE_ITEST) --no-daemon :app:integrationTest

load-smoke:
	./scripts/run-load.sh smoke

load-mix:
	./scripts/run-load.sh mix

load-partner-slow:
	./scripts/run-load.sh partner-slow

gen-diagrams:
	./scripts/generate-diagrams.sh
