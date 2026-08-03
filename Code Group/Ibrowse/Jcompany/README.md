# WebProjetos - jCompany 5.5.6 no Tomcat

Sistema legado de gestao de projetos implementado sobre jCompany 5.5.6, JSF 1.2, Trinidad, Struts/Seam, Hibernate 3 e Tomcat 7 com Java 8.

## Estado Atual

Validado em 2026-08-03:

- Aplicacao sobe no Tomcat em `http://localhost:8080/webprojetos/`.
- Login de desenvolvimento funciona com `admin/admin`.
- Caso de uso de projetos abre em `/webprojetos/f/n/projetosmdt`.
- RESTEasy 2.3.6 funciona em `/webprojetos/soa/*`.
- API mock externa de membros roda em WireMock na porta local `8081`.
- Banco de desenvolvimento atual e Oracle XE no Docker.

## Como Subir

Na raiz deste repositorio:

```bash
mvn clean package -Dmaven.test.skip=true -f "Code Group/Ibrowse/Jcompany/webprojetos/projeto-pom.xml"
cd "Code Group/docker"
docker compose up -d --force-recreate
```

O compose sobe:

- `jcompany-db`: Oracle XE 11g em `localhost:1521`.
- `jcompany-tomcat`: Tomcat 7 em `localhost:8080`.
- `jcompany-membro-mock`: WireMock em `localhost:8081`.

O WAR montado no Tomcat e:

```text
Code Group/Ibrowse/Jcompany/webprojetos/target/webprojetos-1.0.war
```

## Banco

O ambiente funcional atual usa Oracle XE, schema `DB_CONTABILIDADE`.

Scripts versionados:

- `webprojetos_modelo/src/main/database/001_webprojetos_projetos_oracle.sql`
- `webprojetos_modelo/src/main/database/003_membro_id_externo_oracle.sql`
- `webprojetos_modelo/src/main/database/001_schema_postgresql.sql` permanece como referencia de portabilidade, nao como ambiente validado atual.

A migration `003_membro_id_externo_oracle.sql` adiciona a coluna `MEMBRO.ID_EXTERNO`, necessaria para sincronizar membros vindos da API mock.

## REST

Decisao atual: usar resources JAX-RS manuais registrados no `web.xml`, nao controladores automaticos `@SPlcControle`.

Endpoints validados:

```text
GET  /webprojetos/soa/app/ping       -> 200
GET  /webprojetos/soa/app/portfolio  -> 200
GET  /webprojetos/soa/membro         -> 200
GET  /webprojetos/soa/membro/1       -> 200
GET  /webprojetos/soa/membro/999     -> 404
POST /webprojetos/soa/membro         -> 201
```

Mock externo:

```text
GET  http://localhost:8081/membros
GET  http://localhost:8081/membros/1
GET  http://localhost:8081/membros/2
POST http://localhost:8081/membros
```

O Tomcat acessa o mock via rede Docker por:

```text
http://membro-mock:8080
```

## Compatibilidade Legada

O jCompany 5.5.6 espera APIs antigas do Hibernate. Para o REST acessar a fachada do jCompany no Tomcat, o WAR foi alinhado com:

- `hibernate-core:3.3.0.SP1`
- `hibernate-annotations:3.2.0.ga`
- `hibernate-commons-annotations:3.0.0.ga`
- `resteasy-jaxrs:2.3.6.Final`
- `jaxrs-api:2.3.6.Final`

Nao trocar essas versoes sem retestar login, tela JSF e endpoints REST.

## Validacao Rapida

```bash
curl -i http://localhost:8080/webprojetos/soa/app/ping
curl -i http://localhost:8080/webprojetos/soa/app/portfolio
curl -i http://localhost:8080/webprojetos/soa/membro
curl -i http://localhost:8080/webprojetos/soa/membro/1
curl -i http://localhost:8080/webprojetos/soa/membro/999
```

Para validar tela protegida, acesse `http://localhost:8080/webprojetos/` e entre com `admin/admin`.
