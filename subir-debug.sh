#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"
SETTINGS_FILE="$ROOT_DIR/infra/nexus/.generated/settings.xml"

if ! command -v docker >/dev/null 2>&1; then
  echo "Docker nao encontrado no PATH."
  exit 1
fi

if ! docker compose version >/dev/null 2>&1; then
  echo "Docker Compose plugin nao encontrado."
  exit 1
fi

if ! command -v mvn >/dev/null 2>&1; then
  echo "Maven nao encontrado no PATH."
  exit 1
fi

bash "$ROOT_DIR/infra/nexus/bootstrap-nexus.sh"

mvn -s "$SETTINGS_FILE" -f "$ROOT_DIR/webprojetos_comuns/pom.xml" clean install
mvn -s "$SETTINGS_FILE" -f "$ROOT_DIR/webprojetos_modelo/pom.xml" clean install
mvn -s "$SETTINGS_FILE" -f "$ROOT_DIR/webprojetos/pom.xml" clean package -DskipTests

docker compose -f "$ROOT_DIR/docker/docker-compose.yml" up -d --force-recreate

echo
echo "Aplicacao: http://localhost:8080/webprojetos/"
echo "Remote debug: localhost:7001"
echo "Config IntelliJ/Eclipse: Remote JVM Debug, host localhost, porta 7001"
