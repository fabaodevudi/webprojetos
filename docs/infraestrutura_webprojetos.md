# Infraestrutura — WebProjetos

## 1. Objetivo

Este documento descreve a infraestrutura usada pelo WebProjetos no estado atual do projeto.

A solução foi desenhada para resolver três problemas principais:

- executar uma aplicação legada jCompany sem depender de instalação manual antiga;
- tornar o build reproduzível mesmo com bibliotecas fora de repositórios públicos;
- demonstrar qualidade técnica com testes, empacotamento e CI.

Em uma frase:

> A infraestrutura combina Docker para runtime, Nexus local para dependências legadas, Maven multi-módulo para build e GitHub Actions para validação reproduzível.

## 2. Visão Geral

```text
Desenvolvedor / GitHub Actions
        |
        v
Maven + Java 8
        |
        v
Nexus local
        |
        v
Build dos módulos
        |
        v
webprojetos-1.0.war
        |
        v
Docker Compose
        |
        +-- Tomcat 7 / Java 8
        +-- PostgreSQL 15
        +-- WireMock
```

Componentes principais:

| Componente | Papel |
| --- | --- |
| Maven | Compilar os três módulos e gerar o WAR |
| Nexus local | Publicar e resolver JARs legados do jCompany |
| Docker Compose | Subir banco, Tomcat e mock externo |
| PostgreSQL | Banco da aplicação WebProjetos |
| Tomcat 7 | Runtime da aplicação web jCompany |
| WireMock | Simular API externa de membros |
| GitHub Actions | Validar build, testes, JaCoCo e artifact em ambiente limpo |

## 3. Módulos Maven

O projeto é dividido em três módulos principais:

```text
webprojetos_comuns
        |
        v
webprojetos_modelo
        |
        v
webprojetos
```

Responsabilidades:

| Módulo | Conteúdo |
| --- | --- |
| `webprojetos_comuns` | Entidades, DTOs, enums, gateways e contratos compartilhados |
| `webprojetos_modelo` | Regras de negócio, DAOs, Managers, Facade e testes |
| `webprojetos` | Aplicação web JSF/jCompany, XHTML, recursos estáticos e REST |

A ordem de build é importante porque cada módulo depende do anterior.

## 4. Nexus Local

O jCompany 5.5.6 depende de bibliotecas antigas e proprietárias que não estão garantidas no Maven Central.

Para evitar que o build dependa do `~/.m2` de uma máquina específica, o projeto usa um Nexus local.

Arquivos principais:

```text
infra/nexus/docker-compose.yml
infra/nexus/bootstrap-nexus.sh
third-party/jars/
third-party/jars/manifest.csv
```

Fluxo do bootstrap:

```text
Sobe Nexus em localhost:8082
        |
        v
Cria repositório Maven hosted jcompany-releases
        |
        v
Gera infra/nexus/.generated/settings.xml
        |
        v
Publica os artefatos de third-party/jars
        |
        v
Maven passa a resolver dependências pelo Nexus local
```

O arquivo gerado:

```text
infra/nexus/.generated/settings.xml
```

não deve ser versionado porque contém credenciais temporárias do Nexus local.

## 5. Runtime Docker

O runtime local é definido em:

```text
docker/docker-compose.yml
```

Serviços:

| Serviço Compose | Container | Porta local | Função |
| --- | --- | ---: | --- |
| `db` | `jcompany-db` | `5432` | PostgreSQL 15 |
| `tomcat` | `jcompany-tomcat` | `8080` | Aplicação WebProjetos |
| `tomcat` | `jcompany-tomcat` | `7001` | Debug remoto JPDA |
| `membro-mock` | `jcompany-membro-mock` | `8081` | API externa mockada |

URLs locais:

```text
Aplicação: http://localhost:8080/webprojetos/
WireMock:  http://localhost:8081
Nexus:     http://localhost:8082
Debug:     localhost:7001
```

## 6. Banco de Dados

O ambiente atual usa PostgreSQL.

Configuração do Compose:

```text
Database: webprojetos
Usuário:  postgres
Senha:    samae
Host no Docker: db
Porta local: 5432
```

O Tomcat acessa o banco por JNDI em:

```text
docker/context.xml
```

Recursos configurados:

```text
jdbc/webprojetos
jdbc/jsecurity3
```

Ambos apontam para:

```text
jdbc:postgresql://db:5432/webprojetos
```

O schema inicial é carregado pelo PostgreSQL no primeiro start do volume:

```text
webprojetos_modelo/src/main/database/001_schema_postgresql.sql
```

Observação operacional:

> Se o volume `pgdata_jcompany` já existir, scripts de inicialização do PostgreSQL não rodam novamente. Para recriar banco do zero, é necessário remover o volume com cuidado, sabendo que os dados locais serão perdidos.

## 7. Tomcat e WAR

O Tomcat usado é:

```text
tomcat:7-jre8
```

O WAR gerado pelo Maven é montado no container como:

```text
webprojetos/target/webprojetos-1.0.war
        ->
/usr/local/tomcat/webapps/webprojetos.war
```

Isso significa que:

- o nome final dentro do Tomcat é `webprojetos.war`;
- o contexto publicado é `/webprojetos`;
- alterações só aparecem no runtime depois de novo build e recriação/restart do container.

Regra operacional:

> Nunca editar arquivos diretamente em `target` ou dentro do container como solução definitiva. A correção real deve estar em `src/main/...` e sobreviver a `mvn clean`.

## 8. WireMock e API Externa

O WebProjetos valida membros contra uma API externa simulada.

No ambiente local, essa API é representada pelo WireMock:

```text
docker/wiremock/mappings/
```

Ele fornece cenários para:

- listar membros;
- buscar membro por identificador;
- criar membro;
- simular membro inexistente.

Papel arquitetural:

```text
ProjetoAS
        |
        v
MembroGateway
        |
        v
MembroRestGateway
        |
        v
WireMock / API externa
```

Essa separação permite que a regra de negócio dependa de contrato interno, e não diretamente de HTTP.

## 9. Scripts de Execução

Script principal:

```bash
bash build-with-nexus-and-run.sh
```

Fluxo:

```text
Sobe Nexus
Publica JARs legados
Compila webprojetos_comuns
Compila e testa webprojetos_modelo
Empacota webprojetos
Sobe Docker Compose
```

Script com debug remoto:

```bash
bash subir-debug.sh
```

Ele executa o mesmo build principal e sobe o Tomcat com JPDA na porta `7001`.

Para subir somente runtime quando o WAR já existe:

```bash
cd docker
docker compose up -d --force-recreate
```

## 10. GitHub Actions

O CI está em:

```text
.github/workflows/ci.yml
```

Gatilhos:

```text
push em main
pull_request para main
```

Fluxo:

```text
Checkout
        |
        v
Setup Java 8
        |
        v
Start Nexus and publish legacy artifacts
        |
        v
Build common module
        |
        v
Verify and install model module
        |
        v
Package web module
        |
        v
Upload WAR artifact
```

Comandos equivalentes:

```bash
mvn -s infra/nexus/.generated/settings.xml -f webprojetos_comuns/pom.xml clean install -DskipTests
mvn -s infra/nexus/.generated/settings.xml -f webprojetos_modelo/pom.xml clean install
mvn -s infra/nexus/.generated/settings.xml -f webprojetos/pom.xml clean package -DskipTests
```

O módulo `webprojetos_modelo` executa os testes e o JaCoCo. O módulo web gera o artifact:

```text
webprojetos/target/webprojetos-1.0.war
```

Artifact publicado:

```text
webprojetos-war
```

## 11. Por Que Essa Infra é Defensável

O projeto tem restrições reais de legado:

- jCompany 5.5.6;
- JSF 1.2;
- Trinidad;
- Hibernate 3;
- Tomcat 7;
- Java 8;
- dependências legadas fora de repositórios públicos confiáveis.

A infraestrutura não tenta apagar essas restrições. Ela as encapsula.

Principais decisões:

| Decisão | Justificativa |
| --- | --- |
| Java 8 | Compatibilidade com Tomcat 7 e stack legada |
| Docker | Padronizar runtime sem instalar legado na máquina |
| Nexus local | Resolver dependências antigas de forma reproduzível |
| WireMock | Simular API externa de membros no ambiente local |
| GitHub Actions | Provar build e testes fora da máquina do desenvolvedor |
| WAR artifact | Entregar aplicação empacotada por commit |

Frase para entrevista:

> A infraestrutura foi pensada para modernizar o entorno do legado sem reescrever a aplicação. O jCompany continua rodando em Tomcat 7 e Java 8, mas o build passou a ser reproduzível com Nexus local, o runtime ficou containerizado com Docker, a dependência externa foi simulada por WireMock e a qualidade é validada no GitHub Actions.

## 12. Limites Atuais

O estado atual cobre:

- build Maven;
- publicação de dependências legadas em Nexus local;
- testes unitários e de contrato;
- JaCoCo;
- empacotamento WAR;
- runtime local com Docker;
- PostgreSQL local;
- WireMock para membros.

Ainda não cobre, no estado atual:

- deploy automático em nuvem;
- HTTPS;
- secrets externos por ambiente;
- smoke test HTTP no CI;
- testes de interface automatizados;
- imagem Docker própria da aplicação;
- observabilidade de produção;
- rollback automatizado.

Esses pontos são evolução natural, não pré-requisito para demonstrar o desafio técnico.

## 13. Caminho de Evolução

Evolução recomendada:

```text
CI atual
        |
        v
Smoke test com Docker Compose
        |
        v
Workflow manual de deploy
        |
        v
VPS Lightsail ou EC2
        |
        v
Nginx + HTTPS
        |
        v
Backup, rollback e observabilidade
```

Para demo pública, o plano mais simples é:

```text
GitHub Actions compila e testa
        |
        v
Artifact WAR é enviado por SSH
        |
        v
VPS roda Tomcat + PostgreSQL via Docker
```

## 14. Checklist Operacional

Antes de validar localmente:

- Docker instalado;
- Docker Compose plugin disponível;
- Maven instalado;
- Java compatível com o build;
- porta `8080` livre para Tomcat;
- porta `8081` livre para WireMock;
- porta `8082` livre para Nexus;
- porta `5432` livre para PostgreSQL, se quiser acesso local ao banco;
- porta `7001` livre se usar debug remoto.

Comandos principais:

```bash
bash build-with-nexus-and-run.sh
```

```bash
bash subir-debug.sh
```

```bash
cd docker
docker compose ps
```

```bash
cd docker
docker compose logs -f tomcat
```

## 15. Resumo Final

```text
Dependências legadas -> Nexus local
Build multi-módulo   -> Maven
Runtime              -> Docker Compose
Aplicação            -> Tomcat 7 / Java 8
Banco                -> PostgreSQL
API externa          -> WireMock
Qualidade            -> Testes + JaCoCo
Evidência pública    -> GitHub Actions + WAR artifact
```

O resultado é uma infraestrutura simples, demonstrável e coerente com um legado corporativo: preserva compatibilidade onde é necessário e adiciona reprodutibilidade, automação e isolamento onde isso reduz risco.
