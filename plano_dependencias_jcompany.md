# Plano de Distribuicao das Dependencias jCompany

Data: 2026-08-06

## Objetivo

Garantir que o projeto WebProjetos consiga ser buildado e executado por outra pessoa sem depender do ambiente local atual, especialmente do `~/.m2` ja populado com bibliotecas legadas do jCompany/Powerlogic.

Como o jCompany esta descontinuado, o projeto precisa oferecer uma estrategia reproduzivel para resolver os JARs proprietarios usados pelos POMs.

Este plano cobre dois cenarios:

- Caminho simples para avaliacao tecnica: JARs versionados no proprio repositorio.
- Caminho profissional/corporativo: dependencias publicadas em Nexus ou Artifactory.

## Situacao Atual

O Docker atual resolve o runtime:

- PostgreSQL 15.
- Tomcat 7 com Java 8.
- WireMock para API externa de membros.

Mas o build ainda depende do Maven local:

- `webprojetos_comuns`
- `webprojetos_modelo`
- `webprojetos`

O `docker-compose.yml` monta o WAR ja gerado:

```text
../Ibrowse/Jcompany/webprojetos/target/webprojetos-1.0.war:/usr/local/tomcat/webapps/webprojetos.war
```

Portanto, se o avaliador clonar o projeto sem as libs jCompany no `~/.m2`, o build pode falhar antes de chegar no Docker.

## Caminho 1 - Simples para Avaliacao Offline

### Ideia

Versionar os JARs legados dentro do projeto e fornecer um script que instala esses JARs no reposititorio Maven local de quem clonou.

E o caminho mais simples para uma prova tecnica porque:

- nao exige Nexus;
- nao exige token;
- nao exige VPN;
- funciona offline;
- reduz atrito para o avaliador.

### Estrutura Recomendada

```text
third-party/
  README.md
  jars/
    jcompany_comuns-5.5.6.jar
    jcompany_modelo-5.5.6.jar
    jcompany_controle_jsf-5.5.6.jar
    jcompany_visao-5.5.6.jar
    jcompany_visao_jsfw2-5.5.6.jar
    jcompany_doc_visao-5.5.6.jar
    jcompany_service-5.5.6.jar
    jcompany_jsecurity_jar-5.5.6.jar
    plc-maven-plugin-5.5.6.jar
    demais-jars-legados-necessarios.jar
  install-third-party-libs.sh
build-and-run.sh
```

### Passo 1 - Levantar a Lista de Dependencias Proprietarias

Mapear nos POMs todos os artefatos que nao estao em repositorios Maven publicos.

Comando util:

```bash
rg -n "powerlogic|jcompany|systemPath|plc-maven-plugin" "Code Group/Ibrowse/Jcompany" -g "pom.xml"
```

Dependencias esperadas:

- `powerlogic.jcompany:jcompany_comuns`
- `powerlogic.jcompany:jcompany_modelo`
- `powerlogic.jcompany:jcompany_visao`
- `powerlogic.jcompany:jcompany_visao_jsfw2`
- `powerlogic.jcompany:jcompany_doc_visao`
- `powerlogic.jcompany:jcompany_controle_jsf`
- `powerlogic.jcompany:jcompany_service`
- `powerlogic.jcompany.production:jcompany_jsecurity_jar`
- `powerlogic.jcompany.maven:plc-maven-plugin`

### Passo 2 - Copiar os JARs para `third-party/jars`

Origem provavel:

```text
~/.m2/repository/powerlogic/
```

Exemplo:

```bash
mkdir -p third-party/jars
cp ~/.m2/repository/powerlogic/jcompany/jcompany_comuns/5.5.6/jcompany_comuns-5.5.6.jar third-party/jars/
```

Repetir para todos os JARs proprietarios usados no build.

### Passo 3 - Criar Script de Instalacao Local

Arquivo:

```text
third-party/install-third-party-libs.sh
```

Conteudo sugerido:

```bash
#!/usr/bin/env bash
set -euo pipefail

BASE_DIR="$(cd "$(dirname "$0")" && pwd)"
JARS_DIR="$BASE_DIR/jars"

install_jar() {
  local group_id="$1"
  local artifact_id="$2"
  local version="$3"
  local file="$4"

  echo "Instalando $group_id:$artifact_id:$version"
  mvn install:install-file \
    -DgroupId="$group_id" \
    -DartifactId="$artifact_id" \
    -Dversion="$version" \
    -Dpackaging=jar \
    -Dfile="$JARS_DIR/$file"
}

install_jar powerlogic.jcompany jcompany_comuns 5.5.6 jcompany_comuns-5.5.6.jar
install_jar powerlogic.jcompany jcompany_modelo 5.5.6 jcompany_modelo-5.5.6.jar
install_jar powerlogic.jcompany jcompany_visao 5.5.6 jcompany_visao-5.5.6.jar
install_jar powerlogic.jcompany jcompany_visao_jsfw2 5.5.6 jcompany_visao_jsfw2-5.5.6.jar
install_jar powerlogic.jcompany jcompany_doc_visao 5.5.6 jcompany_doc_visao-5.5.6.jar
install_jar powerlogic.jcompany jcompany_controle_jsf 5.5.6 jcompany_controle_jsf-5.5.6.jar
install_jar powerlogic.jcompany jcompany_service 5.5.6 jcompany_service-5.5.6.jar
install_jar powerlogic.jcompany.production jcompany_jsecurity_jar 5.5.6 jcompany_jsecurity_jar-5.5.6.jar
install_jar powerlogic.jcompany.maven plc-maven-plugin 5.5.6 plc-maven-plugin-5.5.6.jar

echo "Dependencias legadas instaladas com sucesso."
```

Observacao:

- A lista final deve bater exatamente com as dependencias declaradas nos POMs.
- Se algum artefato tiver versao diferente, ajustar o script para refletir o POM real.

### Passo 4 - Criar Script Unico de Build e Deploy

Arquivo:

```text
build-and-run.sh
```

Conteudo sugerido:

```bash
#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"
JCOMPANY_DIR="$ROOT_DIR/Code Group/Ibrowse/Jcompany"
DOCKER_DIR="$ROOT_DIR/Code Group/docker"

bash "$ROOT_DIR/third-party/install-third-party-libs.sh"

cd "$JCOMPANY_DIR/webprojetos_comuns"
mvn clean install

cd "$JCOMPANY_DIR/webprojetos_modelo"
mvn clean install

cd "$JCOMPANY_DIR/webprojetos"
mvn clean package -DskipTests

cd "$DOCKER_DIR"
docker compose up -d --force-recreate

echo "Aplicacao disponivel em http://localhost:8080/webprojetos"
```

### Passo 5 - Atualizar README

Adicionar uma secao:

```text
## Build reproduzivel com dependencias legadas

Este projeto usa jCompany 5.5.6, framework legado/descontinuado.
Para simplificar a avaliacao offline, os JARs necessarios foram empacotados em `third-party/jars`.

Execute:

./build-and-run.sh
```

### Criterios de Aceite

- Uma maquina limpa com Java 8, Maven e Docker consegue executar `./build-and-run.sh`.
- Os modulos `webprojetos_comuns`, `webprojetos_modelo` e `webprojetos` compilam.
- O WAR e gerado em `webprojetos/target/webprojetos-1.0.war`.
- `docker compose up -d` sobe Tomcat, PostgreSQL e WireMock.
- `http://localhost:8080/webprojetos/soa/app/ping` retorna `OK`.
- Login `admin/admin` abre a tela inicial.

### Pontos de Atencao

- O repositorio Git ficara maior.
- Os JARs legados passam a ser versionados.
- Para uma entrega tecnica, isso e aceitavel quando o objetivo e reduzir atrito e o framework esta morto/descontinuado.

## Caminho 2 - Profissional com Nexus ou Artifactory

### Ideia

Publicar os JARs legados em um repositorio Maven privado. O projeto nao versiona binarios proprietarios; os POMs apenas apontam para o repositorio corporativo.

Este e o padrao mais profissional para empresas porque:

- separa codigo-fonte de artefatos binarios;
- centraliza dependencias internas;
- facilita CI/CD;
- permite governanca de versoes;
- evita depender do `~/.m2` de uma maquina especifica.

### Estrutura Recomendada

```text
infra/
  nexus/
    docker-compose.yml
    README.md
    settings.xml.example
    publish-jcompany-libs.sh
third-party/
  jars/
    jcompany_comuns-5.5.6.jar
    ...
```

Mesmo usando Nexus, manter `third-party/jars` temporariamente facilita a carga inicial dos artefatos.

### Passo 1 - Subir Nexus em Docker

Arquivo:

```text
infra/nexus/docker-compose.yml
```

Conteudo sugerido:

```yaml
version: "3.8"

services:
  nexus:
    image: sonatype/nexus3:latest
    container_name: jcompany-nexus
    ports:
      - "8082:8081"
    volumes:
      - nexus-data:/nexus-data

volumes:
  nexus-data:
```

Subir:

```bash
cd infra/nexus
docker compose up -d
```

Pegar senha inicial:

```bash
docker exec jcompany-nexus cat /nexus-data/admin.password
```

Acessar:

```text
http://localhost:8082
```

Usuario inicial:

```text
admin
```

### Passo 2 - Criar Repositorio Maven Hosted

No painel do Nexus:

- `Repositories`
- `Create repository`
- `maven2 hosted`
- Name: `maven-releases`
- Version policy: `Release`
- Deployment policy: `Allow redeploy`

URL final:

```text
http://localhost:8082/repository/maven-releases/
```

### Passo 3 - Criar Usuario de Deploy

Criar usuario:

```text
deployer
```

Permissoes minimas:

- deploy/upload no `maven-releases`;
- browse/read no `maven-releases`.

Para ambiente simples/local, pode usar o proprio `admin`, mas nao e o ideal para ambiente corporativo.

### Passo 4 - Criar `settings.xml.example`

Arquivo:

```text
infra/nexus/settings.xml.example
```

Conteudo:

```xml
<settings>
  <servers>
    <server>
      <id>nexus</id>
      <username>deployer</username>
      <password>SENHA_AQUI</password>
    </server>
  </servers>
</settings>
```

O avaliador copiaria para:

```text
~/.m2/settings.xml
```

Ou usaria com:

```bash
mvn -s infra/nexus/settings.xml ...
```

### Passo 5 - Publicar os JARs

Arquivo:

```text
infra/nexus/publish-jcompany-libs.sh
```

Conteudo sugerido:

```bash
#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/../.." && pwd)"
JARS_DIR="$ROOT_DIR/third-party/jars"
NEXUS_URL="${NEXUS_URL:-http://localhost:8082/repository/maven-releases/}"
REPOSITORY_ID="${REPOSITORY_ID:-nexus}"

deploy_jar() {
  local group_id="$1"
  local artifact_id="$2"
  local version="$3"
  local file="$4"

  echo "Publicando $group_id:$artifact_id:$version"
  mvn deploy:deploy-file \
    -DgroupId="$group_id" \
    -DartifactId="$artifact_id" \
    -Dversion="$version" \
    -Dpackaging=jar \
    -Dfile="$JARS_DIR/$file" \
    -DrepositoryId="$REPOSITORY_ID" \
    -Durl="$NEXUS_URL"
}

deploy_jar powerlogic.jcompany jcompany_comuns 5.5.6 jcompany_comuns-5.5.6.jar
deploy_jar powerlogic.jcompany jcompany_modelo 5.5.6 jcompany_modelo-5.5.6.jar
deploy_jar powerlogic.jcompany jcompany_visao 5.5.6 jcompany_visao-5.5.6.jar
deploy_jar powerlogic.jcompany jcompany_visao_jsfw2 5.5.6 jcompany_visao_jsfw2-5.5.6.jar
deploy_jar powerlogic.jcompany jcompany_doc_visao 5.5.6 jcompany_doc_visao-5.5.6.jar
deploy_jar powerlogic.jcompany jcompany_controle_jsf 5.5.6 jcompany_controle_jsf-5.5.6.jar
deploy_jar powerlogic.jcompany jcompany_service 5.5.6 jcompany_service-5.5.6.jar
deploy_jar powerlogic.jcompany.production jcompany_jsecurity_jar 5.5.6 jcompany_jsecurity_jar-5.5.6.jar
deploy_jar powerlogic.jcompany.maven plc-maven-plugin 5.5.6 plc-maven-plugin-5.5.6.jar

echo "Publicacao concluida."
```

Executar:

```bash
bash infra/nexus/publish-jcompany-libs.sh
```

### Passo 6 - Configurar POMs para Usar Nexus

Adicionar nos POMs ou em um POM pai:

```xml
<repositories>
  <repository>
    <id>nexus</id>
    <url>http://localhost:8082/repository/maven-releases/</url>
  </repository>
</repositories>

<pluginRepositories>
  <pluginRepository>
    <id>nexus</id>
    <url>http://localhost:8082/repository/maven-releases/</url>
  </pluginRepository>
</pluginRepositories>
```

Observacao:

- Como o projeto hoje nao tem POM pai agregador, a configuracao teria que ser repetida nos tres POMs ou introduzida em um POM pai.
- O `plc-maven-plugin` precisa estar tambem em `pluginRepositories`.

### Automacao Implementada

O fluxo Nexus automatizado fica disponivel em:

```bash
bash build-with-nexus-and-run.sh
```

Esse comando:

- sobe o Nexus local em `http://localhost:8082`;
- aceita a EULA do Nexus Community Edition via API;
- cria automaticamente o repositorio `jcompany-releases`;
- publica os artefatos listados em `third-party/jars/manifest.csv`;
- gera `infra/nexus/.generated/settings.xml`;
- instala localmente os tres JARs usados via `systemPath`;
- compila os modulos Maven usando o Nexus;
- sobe o Docker da aplicacao.

Arquivos criados para o fluxo:

```text
infra/nexus/docker-compose.yml
infra/nexus/bootstrap-nexus.sh
infra/nexus/settings.xml.example
infra/nexus/README.md
third-party/jars/manifest.csv
build-with-nexus-and-run.sh
```

### Passo 7 - Opcional: Nexus no Docker Principal

Nao recomendado para avaliacao simples, mas possivel:

```yaml
nexus:
  image: sonatype/nexus3:latest
  container_name: jcompany-nexus
  ports:
    - "8082:8081"
  volumes:
    - nexus-data:/nexus-data
```

Problema:

- O Nexus precisa estar pronto antes do Maven baixar dependencias.
- A criacao de repositorio/usuario nao e automatica por padrao.
- Isso aumenta o tempo e a complexidade do setup.

### Criterios de Aceite

- Nexus sobe em `http://localhost:8082`.
- Repositorio `maven-releases` existe.
- Usuario de deploy consegue publicar artefatos.
- Todos os JARs jCompany/Powerlogic aparecem no Nexus.
- Uma maquina sem os artefatos no `~/.m2` consegue buildar apontando para o Nexus.
- O build gera o WAR e o Docker sobe a aplicacao.

### Pontos de Atencao

- Mais profissional, porem menos simples.
- Exige credencial.
- Exige Nexus disponivel durante o build.
- Para avaliacao tecnica, pode ser excesso de infraestrutura.

## Recomendacao Final

Para esta entrega, usar o Caminho 1 como fluxo principal:

```bash
./build-and-run.sh
```

E documentar o Caminho 2 como alternativa profissional:

```text
Em ambiente corporativo, as dependencias legadas do jCompany devem ser publicadas em Nexus/Artifactory.
Para simplificar a avaliacao offline, este repositorio inclui os JARs legados em third-party/jars.
```

Essa abordagem comunica duas coisas importantes:

- Pragmatismo: o avaliador consegue rodar rapido.
- Maturidade tecnica: o projeto reconhece o padrao correto para ambiente corporativo.

## Ordem Recomendada de Implementacao

1. Criar `third-party/jars`.
2. Copiar os JARs jCompany/Powerlogic usados pelos POMs.
3. Criar `third-party/install-third-party-libs.sh`.
4. Criar `build-and-run.sh`.
5. Validar em uma pasta limpa usando um Maven local vazio, se possivel.
6. Atualizar README com o caminho simples.
7. Criar `infra/nexus` apenas como documentacao/opcional.
8. Se houver tempo, adicionar scripts de publicacao para Nexus.

## Checklist Final

- [ ] JARs legados copiados para `third-party/jars`.
- [ ] Script de instalacao local criado.
- [ ] Script unico de build/deploy criado.
- [ ] README atualizado.
- [ ] Build testado sem depender do `.m2` atual.
- [ ] Docker sobe com WAR gerado pelo script.
- [ ] Endpoint `/soa/app/ping` retorna `OK`.
- [ ] Login `admin/admin` abre a home.
- [ ] Plano Nexus opcional documentado.
