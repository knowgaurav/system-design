PKG := design_tinder
DEMO_FLOWS := profile discovery matching messaging
HEALTH_URLS := http://127.0.0.1:8000/health http://127.0.0.1:8100/health http://127.0.0.1:8200/health http://127.0.0.1:8300/health http://127.0.0.1:8400/health http://127.0.0.1:8501/health http://127.0.0.1:8502/health
LINE_BUDGET := 1050

LOG_DIR := logs
HONCHO_PID := $(LOG_DIR)/honcho.pid
COMPOSE := $(if $(wildcard docker-compose.yml),docker compose,)
READABILITY_CHECK := ../.agents/skills/sd-prototype-builder/assets/check_readability.py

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
	nohup .venv/bin/honcho start > $(LOG_DIR)/honcho.out 2>&1 & echo $$! > $(HONCHO_PID)
	@$(MAKE) --no-print-directory wait-healthy

infra-up:
	@uv sync --quiet
	@mkdir -p $(LOG_DIR)
	@rm -f $(LOG_DIR)/*.jsonl $(LOG_DIR)/honcho.out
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
	@if [ -f $(HONCHO_PID) ]; then kill $$(cat $(HONCHO_PID)) 2>/dev/null || true; rm -f $(HONCHO_PID); fi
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
	uv run python experiments/$*.py
