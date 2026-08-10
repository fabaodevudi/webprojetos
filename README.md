# WebProjetos - jCompany 5.5.6 / PostgreSQL

Sistema de gestao de projetos implementado sobre jCompany 5.5.6, JSF 1.2, Trinidad, Struts/Seam, Hibernate 3 e Tomcat 7 com Java 8.

O projeto foi organizado para build e deploy local com Docker, PostgreSQL, WireMock e Nexus local para dependencias legadas do jCompany.

## Estrutura

- `webprojetos_comuns`: entidades, DTOs, gateways e contratos compartilhados.
- `webprojetos_modelo`: regras de negocio, DAOs, facade e servicos de aplicacao.
- `webprojetos`: aplicacao web JSF/jCompany e endpoints REST.
- `docker`: Tomcat 7, PostgreSQL e WireMock.
- `infra/nexus`: automacao do Nexus local e publicacao dos JARs legados.
- `third-party/jars`: JARs legados versionados para reproduzir o build.

## Subir Tudo

Na raiz do repositorio:

```bash
bash build-with-nexus-and-run.sh
```

Esse script executa o fluxo completo:

1. Sobe o Nexus local em `http://localhost:8082`.
2. Cria o repositorio Maven `jcompany-releases`.
3. Publica os JARs legados de `third-party/jars`.
4. Compila `webprojetos_comuns`, `webprojetos_modelo` e `webprojetos`.
5. Sobe PostgreSQL, WireMock e Tomcat via Docker Compose.

Ao final, acesse:

- Sistema: `http://localhost:8080/webprojetos/`
- Login de desenvolvimento: `admin` / `admin`
- Nexus local: `http://localhost:8082`
- WireMock: `http://localhost:8081`

## Subir Somente a Aplicacao

Se o WAR ja estiver gerado:

```bash
cd docker
docker compose up -d --force-recreate
```

O Compose sobe:

- `jcompany-db`: PostgreSQL 15, database `webprojetos`.
- `jcompany-tomcat`: Tomcat 7 na porta `8080`.
- `jcompany-membro-mock`: WireMock na porta `8081`.

## Build Manual

Quando o Nexus local ja estiver configurado, use o `settings.xml` gerado pela automacao:

```bash
mvn -s infra/nexus/.generated/settings.xml -f webprojetos_comuns/pom.xml clean install
mvn -s infra/nexus/.generated/settings.xml -f webprojetos_modelo/pom.xml clean install
mvn -s infra/nexus/.generated/settings.xml -f webprojetos/pom.xml clean package -DskipTests
```

O WAR gerado fica em:

```text
webprojetos/target/webprojetos-1.0.war
```

## GitHub Actions

O repositorio possui CI em:

```text
.github/workflows/ci.yml
```

A esteira executa em `push` e `pull_request` para `main`:

1. Configura Java 8.
2. Sobe Nexus local no runner.
3. Publica os JARs legados de `third-party/jars`.
4. Compila `webprojetos_comuns`.
5. Executa `clean install` em `webprojetos_modelo`, incluindo testes e JaCoCo.
6. Valida o gate do JaCoCo.
7. Gera o WAR de `webprojetos`.
8. Publica o WAR como artifact do workflow.

Validação local equivalente:

```bash
mvn -s infra/nexus/.generated/settings.xml -f webprojetos_comuns/pom.xml clean install -DskipTests
mvn -s infra/nexus/.generated/settings.xml -f webprojetos_modelo/pom.xml clean install
mvn -s infra/nexus/.generated/settings.xml -f webprojetos/pom.xml clean package -DskipTests
```

No modulo `webprojetos_modelo`, a suíte atual executa 50 testes e o JaCoCo valida `ProjetoAS` e `CalculadoraRiscoProjeto`.

## Telas Principais

- Projetos: `http://localhost:8080/webprojetos/f/n/projetosmdt`
- Cadastro tabular de membros: `http://localhost:8080/webprojetos/f/n/membrostab`
- Selecao de membros: `http://localhost:8080/webprojetos/f/n/membrossel`

## Endpoints REST

A API REST usa JAX-RS / RESTEasy em `/webprojetos/soa/*`.

- `GET /webprojetos/soa/app/ping`
- `GET /webprojetos/soa/app/portfolio`
- `GET /webprojetos/soa/membro`
- `GET /webprojetos/soa/membro/{id}`
- `POST /webprojetos/soa/membro`

## Banco de Dados

O ambiente Docker usa PostgreSQL com:

- Host interno: `db`
- Porta local: `5432`
- Database: `webprojetos`
- Usuario: `postgres`
- Senha: `samae`

Scripts de referencia:

- `webprojetos_modelo/src/main/database/001_schema_postgresql.sql`
- `webprojetos_modelo/src/main/database/001_webprojetos_projetos_oracle.sql`
- `webprojetos_modelo/src/main/database/002_migracao_risco_legado.sql`
- `webprojetos_modelo/src/main/database/003_membro_id_externo_oracle.sql`
- `webprojetos_modelo/src/main/database/003_migracao_projeto_membro_papel_oracle.sql`

## Observacoes

- As dependencias proprietarias/legadas ficam versionadas em `third-party/jars` para permitir reproducao do build sem ambiente corporativo antigo.
- A automacao do Nexus gera credenciais e `settings.xml` em `infra/nexus/.generated`, que nao deve ser versionado.
- Os diretorios `target` dos modulos Maven nao sao versionados.
