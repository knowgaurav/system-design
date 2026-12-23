#!/usr/bin/env bash
set -euo pipefail

usage() {
  cat <<'EOF'
Usage: ./scripts/new-topic.sh <category> <topic-slug> [--code] [--refs]

Creates a new topic folder using the template matching the current track branch
(lld, hld, or concurrency).

Examples:
  ./scripts/new-topic.sh 02-design-patterns strategy
  ./scripts/new-topic.sh 03-machine-coding parking-lot --code --refs
  ./scripts/new-topic.sh 01-primitives mutex --code
EOF
  exit 1
}

if [[ $# -lt 2 ]]; then
  usage
fi

CATEGORY="$1"
SLUG="$2"
shift 2

WITH_CODE=false
WITH_REFS=false

for arg in "$@"; do
  case "$arg" in
    --code) WITH_CODE=true ;;
    --refs) WITH_REFS=true ;;
    *) echo "Unknown flag: $arg" >&2; usage ;;
  esac
done

BRANCH="$(git rev-parse --abbrev-ref HEAD)"
TEMPLATE="templates/${BRANCH}.md"

if [[ ! -f "$TEMPLATE" ]]; then
  echo "Error: Current branch '${BRANCH}' has no topic template (${TEMPLATE})." >&2
  echo "Switch to a track branch first: git checkout lld | hld | concurrency" >&2
  exit 1
fi

TARGET_DIR="${CATEGORY}/${SLUG}"
if [[ -e "$TARGET_DIR" ]]; then
  echo "Error: '${TARGET_DIR}' already exists." >&2
  exit 1
fi

# Convert kebab-case slug to Title Case (e.g., parking-lot -> Parking Lot)
TITLE="$(echo "$SLUG" | tr '-' ' ' | awk '{for(i=1;i<=NF;i++) $i=toupper(substr($i,1,1)) substr($i,2)}1')"

mkdir -p "$TARGET_DIR"
sed "s/{{TOPIC_TITLE}}/${TITLE}/g" "$TEMPLATE" > "${TARGET_DIR}/README.md"

if [[ "$WITH_REFS" == true ]]; then
  mkdir -p "${TARGET_DIR}/references"
  touch "${TARGET_DIR}/references/.gitkeep"
fi

if [[ "$WITH_CODE" == true ]]; then
  mkdir -p "${TARGET_DIR}/src" "${TARGET_DIR}/tests"
  touch "${TARGET_DIR}/src/.gitkeep" "${TARGET_DIR}/tests/.gitkeep"
  cat <<'EOF' > "${TARGET_DIR}/Makefile"
.PHONY: run test clean

run:
	@echo "Add your run command here"

test:
	@echo "Add your test command here"

clean:
	@echo "Add your cleanup command here"
EOF
fi

echo "Created topic: ${TARGET_DIR} (branch: ${BRANCH})"
echo "Next: add a row for '${TITLE}' to the Learning Tracker in README.md."
