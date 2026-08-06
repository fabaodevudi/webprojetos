# Nexus Local Automatizado

Este diretorio sobe um Nexus local e publica automaticamente as dependencias legadas necessarias para buildar o WebProjetos.

## Uso Rapido

Na raiz do projeto:

```bash
bash build-with-nexus-and-run.sh
```

O script faz:

- sobe o Nexus em `http://localhost:8082`;
- espera a inicializacao;
- le a senha inicial em `/nexus-data/admin.password`;
- aceita a EULA do Nexus Community Edition via API;
- cria o repositorio Maven hosted `jcompany-releases`;
- gera `infra/nexus/.generated/settings.xml`;
- publica os artefatos listados em `third-party/jars/manifest.csv`;
- instala localmente os JARs que o POM legado usa via `systemPath`;
- compila os tres modulos Maven;
- sobe Tomcat, PostgreSQL e WireMock.

## Artefatos Publicados

A lista fica em:

```text
third-party/jars/manifest.csv
```

Os arquivos binarios ficam em:

```text
third-party/jars/
```

## Observacao Sobre `systemPath`

O POM legado do modulo web usa `systemPath` para:

- `org.jboss.seam:jboss-seam`
- `org.jboss.seam:jboss-seam-ioc`
- `org.jboss.el:jboss-el`

Por isso o bootstrap tambem executa `mvn install:install-file` para esses tres artefatos. Isso preserva o POM original e evita uma alteracao estrutural maior no legado.

## Variaveis Opcionais

```bash
NEXUS_URL=http://localhost:8082
REPOSITORY_NAME=jcompany-releases
REPOSITORY_ID=jcompany-nexus
NEXUS_PASSWORD=senha-admin-ja-alterada
```

Se o Nexus ja tiver sido inicializado antes e a senha inicial nao existir mais, informe:

```bash
NEXUS_PASSWORD=sua_senha bash infra/nexus/bootstrap-nexus.sh
```
