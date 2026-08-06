#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/../.." && pwd)"
NEXUS_DIR="$ROOT_DIR/infra/nexus"
JARS_DIR="$ROOT_DIR/third-party/jars"
MANIFEST="$JARS_DIR/manifest.csv"
GENERATED_DIR="$NEXUS_DIR/.generated"
SETTINGS_FILE="$GENERATED_DIR/settings.xml"
NEXUS_URL="${NEXUS_URL:-http://localhost:8082}"
REPOSITORY_NAME="${REPOSITORY_NAME:-jcompany-releases}"
REPOSITORY_ID="${REPOSITORY_ID:-jcompany-nexus}"
MAVEN_REPO_URL="$NEXUS_URL/repository/$REPOSITORY_NAME/"

mkdir -p "$GENERATED_DIR"

echo "Subindo Nexus local em $NEXUS_URL"
docker compose -f "$NEXUS_DIR/docker-compose.yml" up -d

echo "Aguardando Nexus inicializar"
for i in $(seq 1 90); do
  if curl -fsS "$NEXUS_URL/service/rest/v1/status" >/dev/null 2>&1; then
    break
  fi
  sleep 5
  if [ "$i" -eq 90 ]; then
    echo "Nexus nao ficou pronto dentro do tempo esperado." >&2
    exit 1
  fi
done

ADMIN_PASSWORD="$(docker exec jcompany-nexus sh -lc 'cat /nexus-data/admin.password 2>/dev/null || true')"
if [ -z "$ADMIN_PASSWORD" ]; then
  echo "Nao foi possivel ler /nexus-data/admin.password. Se a senha ja foi alterada, exporte NEXUS_PASSWORD." >&2
  ADMIN_PASSWORD="${NEXUS_PASSWORD:-}"
fi
if [ -z "$ADMIN_PASSWORD" ]; then
  echo "Senha do Nexus nao informada." >&2
  exit 1
fi

EULA_FILE="$GENERATED_DIR/eula.json"
if curl -fsS -u "admin:$ADMIN_PASSWORD" -H "Accept: application/json" "$NEXUS_URL/service/rest/v1/system/eula" -o "$EULA_FILE"; then
  if grep -q '"accepted"[[:space:]]*:[[:space:]]*false' "$EULA_FILE"; then
    echo "Aceitando EULA do Nexus via API"
    sed 's/"accepted"[[:space:]]*:[[:space:]]*false/"accepted": true/' "$EULA_FILE" > "$EULA_FILE.accepted"
    curl -fsS -u "admin:$ADMIN_PASSWORD" \
      -H "Content-Type: application/json; charset=UTF-8" \
      -X POST "$NEXUS_URL/service/rest/v1/system/eula" \
      -d @"$EULA_FILE.accepted" >/dev/null
  else
    echo "EULA do Nexus ja aceita"
  fi
fi

cat > "$SETTINGS_FILE" <<EOF_SETTINGS
<settings>
  <servers>
    <server>
      <id>$REPOSITORY_ID</id>
      <username>admin</username>
      <password>$ADMIN_PASSWORD</password>
    </server>
  </servers>
  <profiles>
    <profile>
      <id>$REPOSITORY_ID</id>
      <repositories>
        <repository>
          <id>$REPOSITORY_ID</id>
          <url>$MAVEN_REPO_URL</url>
          <releases><enabled>true</enabled></releases>
          <snapshots><enabled>false</enabled></snapshots>
        </repository>
      </repositories>
      <pluginRepositories>
        <pluginRepository>
          <id>$REPOSITORY_ID</id>
          <url>$MAVEN_REPO_URL</url>
          <releases><enabled>true</enabled></releases>
          <snapshots><enabled>false</enabled></snapshots>
        </pluginRepository>
      </pluginRepositories>
    </profile>
  </profiles>
  <activeProfiles>
    <activeProfile>$REPOSITORY_ID</activeProfile>
  </activeProfiles>
</settings>
EOF_SETTINGS

if ! curl -fsS -u "admin:$ADMIN_PASSWORD" "$NEXUS_URL/service/rest/v1/repositories/$REPOSITORY_NAME" >/dev/null 2>&1; then
  echo "Criando repositorio Maven hosted $REPOSITORY_NAME"
  curl -fsS -u "admin:$ADMIN_PASSWORD" \
    -H "Content-Type: application/json" \
    -X POST "$NEXUS_URL/service/rest/v1/repositories/maven/hosted" \
    -d "{
      \"name\": \"$REPOSITORY_NAME\",
      \"online\": true,
      \"storage\": {
        \"blobStoreName\": \"default\",
        \"strictContentTypeValidation\": true,
        \"writePolicy\": \"ALLOW\"
      },
      \"maven\": {
        \"versionPolicy\": \"RELEASE\",
        \"layoutPolicy\": \"STRICT\",
        \"contentDisposition\": \"ATTACHMENT\"
      }
    }" >/dev/null
else
  echo "Repositorio $REPOSITORY_NAME ja existe"
fi

echo "Publicando artefatos no Nexus"
tail -n +2 "$MANIFEST" | while IFS=, read -r group_id artifact_id version packaging file; do
  [ -n "$group_id" ] || continue
  artifact_file="$JARS_DIR/$file"
  if [ ! -f "$artifact_file" ]; then
    echo "Arquivo nao encontrado: $artifact_file" >&2
    exit 1
  fi

  echo "Deploy $group_id:$artifact_id:$version"
  if [ "$packaging" = "pom" ]; then
    mvn -s "$SETTINGS_FILE" deploy:deploy-file \
      -DgroupId="$group_id" \
      -DartifactId="$artifact_id" \
      -Dversion="$version" \
      -Dpackaging=pom \
      -Dfile="$artifact_file" \
      -DrepositoryId="$REPOSITORY_ID" \
      -Durl="$MAVEN_REPO_URL"
  else
    pom_file="$JARS_DIR/$artifact_id-$version.pom"
    pom_args=()
    if [ -f "$pom_file" ]; then
      pom_args=(-DpomFile="$pom_file")
    else
      pom_args=(-DgeneratePom=true)
    fi
    mvn -s "$SETTINGS_FILE" deploy:deploy-file \
      -DgroupId="$group_id" \
      -DartifactId="$artifact_id" \
      -Dversion="$version" \
      -Dpackaging="$packaging" \
      -Dfile="$artifact_file" \
      "${pom_args[@]}" \
      -DrepositoryId="$REPOSITORY_ID" \
      -Durl="$MAVEN_REPO_URL"
  fi
done

echo "Instalando dependencias legadas com systemPath no Maven local"
mvn install:install-file -DgroupId=org.jboss.seam -DartifactId=jboss-seam -Dversion=2.2.2.Final -Dpackaging=jar -Dfile="$JARS_DIR/jboss-seam-2.2.2.Final.jar" -DpomFile="$JARS_DIR/jboss-seam-2.2.2.Final.pom"
mvn install:install-file -DgroupId=org.jboss.seam -DartifactId=jboss-seam-ioc -Dversion=2.2.2.Final -Dpackaging=jar -Dfile="$JARS_DIR/jboss-seam-ioc-2.2.2.Final.jar" -DpomFile="$JARS_DIR/jboss-seam-ioc-2.2.2.Final.pom"
mvn install:install-file -DgroupId=org.jboss.el -DartifactId=jboss-el -Dversion=1.0_02.CR5 -Dpackaging=jar -Dfile="$JARS_DIR/jboss-el-1.0_02.CR5.jar" -DpomFile="$JARS_DIR/jboss-el-1.0_02.CR5.pom"

echo "Nexus pronto: $MAVEN_REPO_URL"
echo "Settings gerado em: $SETTINGS_FILE"
