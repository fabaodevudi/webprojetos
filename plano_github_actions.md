# Plano De Implementacao Do GitHub Actions

## Objetivo

Criar uma esteira simples de CI para validar o WebProjetos no GitHub a cada `push` e `pull_request`.

O foco inicial nao e fazer deploy automatico. O foco e garantir que qualquer avaliador consiga ver, no proprio GitHub, que o projeto:

- compila;
- resolve as dependencias legadas;
- executa os testes;
- aplica o gate do JaCoCo;
- gera o WAR final.

## Situacao Atual

O projeto ja possui:

- tres modulos Maven principais:
  - `webprojetos_comuns`;
  - `webprojetos_modelo`;
  - `webprojetos`;
- testes unitarios relevantes no modulo `webprojetos_modelo`;
- JaCoCo configurado no `webprojetos_modelo`;
- Docker Compose local para runtime;
- infraestrutura local de Nexus em `infra/nexus`;
- `settings.xml` gerado em `infra/nexus/.generated/settings.xml`.
- workflow de CI em `.github/workflows/ci.yml`;
- JARs legados versionados em `third-party/jars`;
- bootstrap automatizado do Nexus para publicar esses JARs no runner.

Status da implementacao:

```text
Implementado
  |
  +-- GitHub Actions com Java 8
  +-- Nexus local dentro do runner
  +-- publicacao automatica dos JARs legados
  +-- build dos tres modulos Maven
  +-- JaCoCo no webprojetos_modelo
  +-- upload do WAR como artifact
```

O maior ponto de atencao e o jCompany.

Como as bibliotecas sao antigas/proprietarias e nao estao garantidas em repositorios publicos modernos, o GitHub Actions precisa de uma estrategia para disponibiliza-las durante o build.

## Estrategia Recomendada

Implementar em duas fases.

```text
Fase 1
  |
  +-- CI simples de build/test/package
  +-- sem deploy
  +-- sem subir aplicacao
  +-- objetivo: provar qualidade e reproducibilidade do build

Fase 2
  |
  +-- build de imagem Docker
  +-- smoke test com docker compose
  +-- artefato WAR/imagem publicado
  +-- opcionalmente deploy em ambiente externo
```

## Fase 1 - CI Maven

### Arquivo

Criar:

```text
.github/workflows/ci.yml
```

### Gatilhos

```yaml
on:
  push:
    branches: [ main ]
  pull_request:
    branches: [ main ]
```

### Ambiente

Usar Java 8, porque o runtime atual e Tomcat 7/JRE 8 e o legado jCompany foi montado nessa base.

```yaml
- uses: actions/setup-java@v4
  with:
    distribution: temurin
    java-version: 8
    cache: maven
```

### Sequencia De Build

A ordem precisa respeitar as dependencias entre modulos:

```text
webprojetos_comuns
  |
  v
webprojetos_modelo
  |
  v
webprojetos
```

Comandos:

```bash
mvn -s infra/nexus/.generated/settings.xml -f webprojetos_comuns/pom.xml clean install -DskipTests
mvn -s infra/nexus/.generated/settings.xml -f webprojetos_modelo/pom.xml clean install
mvn -s infra/nexus/.generated/settings.xml -f webprojetos/pom.xml clean package -DskipTests
```

### Por Que `clean install` No Modelo?

Porque o modulo `webprojetos_modelo` concentra as regras de negocio mais importantes:

- `ProjetoAS`;
- `CalculadoraRiscoProjeto`;
- validacao de equipe;
- validacao de gerente;
- calculo de risco;
- resumo de portifolio.

E nele o JaCoCo esta configurado para falhar o build se a cobertura cair abaixo do minimo. O `install` e necessario porque o modulo web consome `webprojetos_modelo:1.0` na etapa seguinte.

## Dependencias Legadas

Existem tres opcoes.

## Opcao A - Repositorio Maven Local Versionado

Mais simples para entrevista e avaliacao tecnica.

Criar no repositorio uma pasta com os JARs legados necessarios, por exemplo:

```text
infra/maven-repo/
```

E configurar o Maven para resolver essa pasta como repositorio local/file-based.

Vantagens:

- simples;
- nao depende de servidor externo;
- funciona no GitHub Actions;
- funciona para qualquer avaliador clonando o projeto;
- reduz risco de indisponibilidade.

Desvantagens:

- aumenta o tamanho do repositorio;
- menos elegante que um Nexus real;
- precisa tomar cuidado para versionar apenas os JARs necessarios.

Defesa:

> Para um framework morto e sem repositorio publico confiavel, versionar um repositorio Maven minimo dentro do projeto e uma solucao pragmatica. Garante reproducibilidade sem depender de infraestrutura externa.

## Opcao B - Nexus Durante O Workflow

Mais profissional, mas mais complexo.

Fluxo:

```text
GitHub Actions
  |
  +-- sobe container Nexus
  |
  +-- publica/importa JARs legados
  |
  +-- gera settings.xml apontando para Nexus
  |
  +-- executa Maven
```

Vantagens:

- simula ambiente corporativo real;
- separa binarios do codigo;
- aproxima o build de uma esteira empresarial.

Desvantagens:

- workflow mais lento;
- mais pontos de falha;
- precisa automatizar carga inicial dos artefatos;
- para uma vaga/teste pode ser excesso de engenharia.

Defesa:

> Nexus e mais proximo de uma arquitetura corporativa, mas para CI publico de projeto demonstrativo a complexidade pode nao se pagar. Ele faz mais sentido quando ha varios projetos consumindo os mesmos artefatos legados.

## Opcao C - Maven Central / Repositorios Publicos

Nao recomendada como estrategia unica.

Motivo:

- jCompany 5.5.6 e dependencias antigas podem nao estar disponiveis publicamente;
- alguns artefatos antigos podem ter coordenadas inconsistentes;
- o build ficaria fragil e dependente de repositorios abandonados.

## Recomendacao Pratica

Para este projeto foi implementada a Fase 1 usando a Opcao B, com Nexus durante o workflow.

A escolha ficou melhor que um repositorio Maven `file://` porque o projeto ja tinha:

- `infra/nexus/bootstrap-nexus.sh`;
- `third-party/jars/manifest.csv`;
- JARs e POMs legados versionados;
- script local de build usando o mesmo mecanismo.

Assim, o GitHub Actions executa o mesmo fluxo defendido para um ambiente corporativo pequeno: sobe um Nexus, publica os artefatos legados e usa um `settings.xml` gerado automaticamente.

```text
GitHub Actions
  |
  +-- checkout
  +-- setup-java 8
  +-- cache Maven
  +-- subir Nexus local
  +-- publicar third-party/jars
  +-- build comuns
  +-- install modelo com testes e JaCoCo
  +-- package web
  +-- upload do WAR como artifact
```

Isso atende melhor ao objetivo imediato:

- simples;
- previsivel;
- demonstravel;
- facil de explicar;
- sem depender de acao manual do avaliador.

## Workflow Proposto

```yaml
name: CI

on:
  push:
    branches: [ main ]
  pull_request:
    branches: [ main ]

jobs:
  build:
    runs-on: ubuntu-latest

    steps:
      - name: Checkout
        uses: actions/checkout@v4

      - name: Setup Java 8
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: 8
          cache: maven

      - name: Build comuns
        run: mvn -s infra/nexus/.generated/settings.xml -f webprojetos_comuns/pom.xml clean install -DskipTests

      - name: Test and install modelo
        run: mvn -s infra/nexus/.generated/settings.xml -f webprojetos_modelo/pom.xml clean install

      - name: Package web
        run: mvn -s infra/nexus/.generated/settings.xml -f webprojetos/pom.xml clean package -DskipTests

      - name: Upload WAR
        uses: actions/upload-artifact@v4
        with:
          name: webprojetos-war
          path: webprojetos/target/webprojetos-1.0.war
```

## Ajuste Necessario Antes De Ativar

O workflow implementado gera automaticamente:

```text
infra/nexus/.generated/settings.xml
```

Esse arquivo nao e versionado, porque contem senha temporaria do Nexus criado no runner.

O arquivo versionado que controla o processo e:

```text
infra/nexus/bootstrap-nexus.sh
```

Ele usa:

```text
third-party/jars/manifest.csv
```

Portanto o CI nao depende do ambiente local do desenvolvedor nem do `~/.m2`.

## Plano De Implementacao

## Passo 1 - Inventariar JARs Necessarios

Rodar localmente:

```bash
mvn -s infra/nexus/.generated/settings.xml -f webprojetos/pom.xml dependency:tree
```

Identificar os artefatos que nao existem em Maven Central ou repositorios publicos confiaveis.

## Passo 2 - Publicar Artefatos Legados No Nexus Do Runner

Implementado via:

```text
infra/nexus/bootstrap-nexus.sh
```

O script sobe Nexus, cria o repositorio Maven hosted e publica os artefatos listados no manifesto.

## Passo 3 - Criar Settings Do CI

Implementado pelo proprio bootstrap em:

```text
infra/nexus/.generated/settings.xml
```

Esse arquivo e gerado no runner e usado pelos comandos Maven seguintes.

## Passo 4 - Criar Workflow

Criar:

```text
.github/workflows/ci.yml
```

O workflow chama primeiro o bootstrap, entao usa o `.generated/settings.xml` criado dentro da propria execucao.

## Passo 5 - Validar No GitHub

Fazer push e observar:

```text
Actions
  |
  +-- build comuns
  +-- test/install modelo
  +-- package web
```

O resultado esperado:

```text
50 testes no modelo
JaCoCo aprovado
WAR publicado como artifact
```

## Passo 6 - Evolucao Opcional Com Docker

Depois que o CI Maven estiver estavel, adicionar outro job:

```text
docker-smoke-test
```

Fluxo:

```text
build Maven
  |
  v
docker compose up -d
  |
  v
curl http://localhost:8080/webprojetos/
  |
  v
HTTP 200
```

Esse job validaria que o WAR nao apenas compila, mas tambem sobe no Tomcat.

## Criterios De Aceite

- [x] workflow aparece em `.github/workflows/ci.yml`;
- [ ] push na `main` dispara CI;
- [ ] pull request dispara CI;
- [x] Java 8 configurado;
- [x] dependencias legadas resolvidas sem acao manual pelo bootstrap;
- [x] `webprojetos_comuns` compila localmente;
- [x] `webprojetos_modelo` executa testes localmente;
- [x] JaCoCo falha se cobertura cair;
- [x] `webprojetos` gera WAR localmente;
- [x] WAR configurado como artifact;
- [x] README documenta como interpretar a esteira.

## Argumento Para Entrevista

> Eu implementei primeiro um CI simples e confiavel. Em legado, o maior risco nao e ter pouca automacao; e ter uma automacao fragil que ninguem consegue reproduzir. Por isso a primeira fase valida compilacao, testes, JaCoCo e empacotamento. Como o projeto depende de jCompany, eu versionei os artefatos legados necessarios e automatizei a publicacao deles em um Nexus local dentro do proprio runner. Isso deixa a esteira mais proxima de um ambiente corporativo sem exigir infraestrutura externa.
