PKG := design_live_comments
DEMO_FLOWS := post fanout reconnect playback
HEALTH_URLS := http://127.0.0.1:8000/health http://127.0.0.1:8101/health http://127.0.0.1:8102/health http://127.0.0.1:8103/health http://127.0.0.1:8201/health http://127.0.0.1:8202/health
export UV_CACHE_DIR := $(CURDIR)/.venv/uv-cache

.PHONY: help sync up up-bg infra-up wait-healthy down check fmt trace demo inspect inspect-redis
help:
	@echo "make up-bg | demo | demo-<flow> | exp-<name> | trace TRACE=id | inspect | inspect-redis | check | down"
sync:
	uv sync --locked
infra-up: sync
	uv run python scripts/manage.py infra
up: infra-up
	.venv/bin/honcho start
up-bg: sync
	uv run python scripts/manage.py up
wait-healthy:
	uv run python scripts/manage.py health
down:
	.venv/bin/python scripts/manage.py down
check:
	uv run ruff check src clients experiments scripts
	uv run ruff format --check src clients experiments scripts
	uv run pyright
fmt:
	uv run ruff check --fix src clients experiments scripts
	uv run ruff format src clients experiments scripts
trace:
	uv run python -m $(PKG).tracing $(TRACE)
demo:
	@for flow in $(DEMO_FLOWS); do $(MAKE) --no-print-directory demo-$$flow || exit 1; done
demo-%:
	uv run python clients/demo_$*.py
exp-%:
	TRACE_SAMPLE_RATE=0 uv run python experiments/$*.py
inspect:
	uv run python scripts/show_storage.py
inspect-redis:
	uv run python scripts/manage.py inspect-redis
