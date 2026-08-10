#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"
COMPOSE_FILE="$ROOT_DIR/docker/docker-compose.yml"

if ! command -v docker >/dev/null 2>&1; then
  echo "Docker nao encontrado no PATH."
  exit 1
fi

if ! docker compose version >/dev/null 2>&1; then
  echo "Docker Compose plugin nao encontrado."
  exit 1
fi

if [[ "${1:-}" == "--volumes" || "${1:-}" == "-v" ]]; then
  docker compose -f "$COMPOSE_FILE" down -v
  echo "Containers parados e volumes removidos."
  exit 0
fi

docker compose -f "$COMPOSE_FILE" down
echo "Containers parados. Volume do banco preservado."
echo "Para zerar tambem os volumes, use: ./parar.sh --volumes"
