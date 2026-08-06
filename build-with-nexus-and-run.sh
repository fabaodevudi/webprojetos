#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"
JCOMPANY_DIR="$ROOT_DIR/Code Group/Ibrowse/Jcompany"
DOCKER_DIR="$ROOT_DIR/Code Group/docker"
SETTINGS_FILE="$ROOT_DIR/infra/nexus/.generated/settings.xml"

bash "$ROOT_DIR/infra/nexus/bootstrap-nexus.sh"

cd "$JCOMPANY_DIR/webprojetos_comuns"
mvn -s "$SETTINGS_FILE" clean install

cd "$JCOMPANY_DIR/webprojetos_modelo"
mvn -s "$SETTINGS_FILE" clean install

cd "$JCOMPANY_DIR/webprojetos"
mvn -s "$SETTINGS_FILE" clean package -DskipTests

cd "$DOCKER_DIR"
docker compose up -d --force-recreate

echo "Aplicacao disponivel em http://localhost:8080/webprojetos"
echo "Nexus disponivel em http://localhost:8082"
