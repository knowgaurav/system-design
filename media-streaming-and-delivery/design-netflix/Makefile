PKG := design_netflix
DEMO_FLOWS := ingestion discovery
HEALTH_URLS := $(foreach port,8000 8100 8200 8201 8300 8400 8600 8601 8700,http://127.0.0.1:$(port)/health)
LINE_BUDGET := 850

LOG_DIR := logs
HONCHO_PID := $(LOG_DIR)/honcho.pid
COMPOSE := $(if $(wildcard docker-compose.yml),docker compose,)
READABILITY_CHECK := ../../.agents/skills/sd-prototype-builder/assets/check_readability.py

.PHONY: help up up-bg infra-up wait-healthy down check fmt trace demo

help:
	@echo "make up               start everything in the foreground (watch traces live)"
	@echo "make up-bg            start everything in the background and wait until healthy"
	@echo "make down             stop all services and infra"
	@echo "make demo             run every flow demo in order: $(DEMO_FLOWS)"
	@echo "make demo-<flow>      run clients/demo_<flow>.py"
	@echo "make exp-<name>       run experiments/<name>.py"
	@echo "make trace TRACE=id   print one trace merged across all processes"
	@echo "make check            lint, format check, strict type check, readability budgets"
	@echo "make fmt              auto-format and auto-fix lint"

up: infra-up
	.venv/bin/honcho start

up-bg: infra-up
	uv run python clients/processes.py start
	@$(MAKE) --no-print-directory wait-healthy

infra-up:
	@uv sync --quiet
	@mkdir -p $(LOG_DIR)
	@rm -f $(LOG_DIR)/*.jsonl $(LOG_DIR)/honcho.out
	@uv run python clients/seed.py
	@if [ -n "$(COMPOSE)" ]; then $(COMPOSE) up -d --wait; fi

wait-healthy:
	@for url in $(HEALTH_URLS); do \
	  attempts=0; \
	  until curl -sf "$$url" > /dev/null; do \
	    attempts=$$((attempts + 1)); \
	    if [ $$attempts -ge 60 ]; then echo "Timed out waiting for $$url"; exit 1; fi; \
	    sleep 0.5; \
	  done; \
	done; echo "All services healthy"

down:
	uv run python clients/processes.py stop
	@if [ -n "$(COMPOSE)" ]; then $(COMPOSE) down -v; fi

check:
	uv run ruff check .
	uv run ruff format --check .
	uv run pyright
	uv run python $(READABILITY_CHECK) src/$(PKG) clients experiments --line-budget $(LINE_BUDGET)

fmt:
	uv run ruff format .
	uv run ruff check --fix .

trace:
	@if [ -z "$(TRACE)" ]; then echo "Usage: make trace TRACE=<trace_id>"; exit 1; fi
	@uv run python -m $(PKG).tracing $(TRACE)

demo:
	@for flow in $(DEMO_FLOWS); do $(MAKE) --no-print-directory demo-$$flow || exit 1; done

demo-%:
	uv run python clients/demo_$*.py

exp-%:
	TRACE_SAMPLE_RATE=0 uv run python experiments/$*.py
