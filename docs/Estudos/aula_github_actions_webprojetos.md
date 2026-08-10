# Aula - GitHub Actions No WebProjetos

## 1. Objetivo Da Esteira

O GitHub Actions foi criado para transformar a validacao do projeto em uma evidencia publica e reproduzivel.

Antes, a validacao dependia do ambiente local:

```text
maquina local
  |
  +-- Maven instalado
  +-- settings.xml local
  +-- dependencias no ~/.m2
  +-- Nexus ja configurado
```

Isso funciona para desenvolvimento, mas e fraco para uma apresentacao tecnica, porque o avaliador pode perguntar:

> Como eu sei que isso compila fora da sua maquina?

Com o GitHub Actions, a resposta fica objetiva:

```text
GitHub Actions
  |
  +-- baixa o codigo do zero
  +-- configura Java
  +-- sobe Nexus
  +-- publica bibliotecas legadas
  +-- compila
  +-- testa
  +-- valida cobertura
  +-- gera WAR
  +-- publica artifact
```

## 2. Problema Principal Do Projeto

O WebProjetos usa jCompany 5.5.6.

Isso traz uma dificuldade real:

```text
jCompany morreu
  |
  +-- bibliotecas antigas
  +-- dependencias fora do Maven Central
  +-- coordenadas Maven historicas
  +-- stack Java 8 / Tomcat 7 / Hibernate 3
```

Se o workflow apenas rodasse:

```bash
mvn clean install
```

ele provavelmente falharia, porque o runner do GitHub nao conhece as bibliotecas proprietarias/legadas do jCompany.

Por isso a esteira precisava resolver primeiro a reproducibilidade das dependencias.

## 3. Decisao Arquitetural

A solucao adotada foi:

```text
Versionar JARs legados indispensaveis
  |
  v
third-party/jars
  |
  v
Subir Nexus local dentro do GitHub Actions
  |
  v
Publicar os JARs no Nexus
  |
  v
Rodar Maven apontando para esse Nexus
```

Essa abordagem equilibra pragmatismo e padrao corporativo.

## 4. Por Que Usar Nexus No Workflow?

Havia tres opcoes.

## Opcao 1 - Depender Do Maven Central

Nao serve bem aqui.

Motivos:

- jCompany nao e uma biblioteca publica moderna;
- algumas dependencias antigas podem ter sumido;
- o build ficaria instavel;
- o avaliador poderia nao conseguir reproduzir.

## Opcao 2 - Instalar JARs Direto No `~/.m2`

Funcionaria, mas seria menos profissional.

Exemplo:

```bash
mvn install:install-file -Dfile=...
```

Problema:

```text
Maven local do runner vira o repositorio
mas nao simula bem um ambiente corporativo
```

## Opcao 3 - Subir Nexus No Runner

Foi a escolhida.

Vantagens:

- reproduz o padrao comum em empresas;
- separa codigo de repositorio de artefatos;
- usa `settings.xml`;
- permite explicar arquitetura de supply chain;
- nao depende de infraestrutura externa;
- funciona em runner limpo.

Defesa:

> Como o projeto usa um framework legado fora do ecossistema publico moderno, eu automatizei a criacao de um repositorio Maven temporario dentro do proprio CI. Assim, o build nao depende da minha maquina e ainda segue um modelo proximo ao que empresas usam com Nexus/Artifactory.

## 5. Arquivos Envolvidos

## `.github/workflows/ci.yml`

Arquivo principal do GitHub Actions.

Ele define:

- quando a pipeline roda;
- qual sistema operacional usa;
- qual Java instala;
- quais comandos Maven executa;
- qual artifact publica.

## `infra/nexus/bootstrap-nexus.sh`

Script que prepara o Nexus.

Responsabilidades:

- subir container Nexus;
- aguardar inicializacao;
- aceitar EULA;
- criar repositorio Maven hosted;
- gerar `settings.xml`;
- publicar os JARs legados;
- deixar o Maven pronto para resolver dependencias.

## `third-party/jars`

Pasta com os artefatos legados necessarios para o build.

Exemplos:

```text
jcompany_comuns-5.5.6.jar
jcompany_modelo-5.5.6.jar
jcompany_controle_jsf-5.5.6.jar
jcompany_jsecurity_jar-5.1.0.jar
jboss-seam-2.2.2.Final.jar
jasperreports-3.6.1.jar
```

## `third-party/jars/manifest.csv`

Manifesto que descreve como publicar cada JAR no Nexus.

Formato:

```text
groupId,artifactId,version,packaging,file
```

Exemplo:

```text
powerlogic.jcompany,jcompany_modelo,5.5.6,jar,jcompany_modelo-5.5.6.jar
```

## `infra/nexus/.generated/settings.xml`

Arquivo gerado automaticamente.

Ele nao e versionado porque contem senha temporaria do Nexus.

O Maven usa esse arquivo para procurar dependencias no Nexus local:

```bash
mvn -s infra/nexus/.generated/settings.xml ...
```

## 6. Workflow Implementado

Arquivo:

```text
.github/workflows/ci.yml
```

Conteudo essencial:

```yaml
name: CI

on:
  push:
    branches:
      - main
  pull_request:
    branches:
      - main
```

Isso significa:

```text
push na main       -> roda CI
pull request main  -> roda CI
```

## 7. Job Principal

```yaml
jobs:
  build:
    runs-on: ubuntu-latest
    timeout-minutes: 30
```

Explicacao:

- `build`: nome do job;
- `ubuntu-latest`: runner Linux limpo do GitHub;
- `timeout-minutes: 30`: evita build travado indefinidamente.

## 8. Checkout

```yaml
- name: Checkout
  uses: actions/checkout@v4
```

Essa etapa baixa o codigo do repositorio para dentro do runner.

Sem isso, o GitHub Actions nao teria os arquivos do projeto para compilar.

## 9. Setup Do Java

```yaml
- name: Setup Java 8
  uses: actions/setup-java@v4
  with:
    distribution: temurin
    java-version: 8
    cache: maven
```

Por que Java 8?

```text
jCompany 5.5.6
Tomcat 7
Hibernate 3
JSF 1.2
```

Essa stack e antiga. Java 8 e uma escolha conservadora e coerente.

O `cache: maven` acelera execucoes futuras, reaproveitando dependencias baixadas.

## 10. Bootstrap Do Nexus

```yaml
- name: Start Nexus and publish legacy artifacts
  run: bash infra/nexus/bootstrap-nexus.sh
```

Essa e a etapa mais importante da esteira.

Fluxo interno:

```text
docker compose up -d Nexus
  |
  v
aguarda Nexus responder
  |
  v
le senha inicial do admin
  |
  v
aceita EULA
  |
  v
cria repositorio jcompany-releases
  |
  v
gera settings.xml
  |
  v
publica JARs do manifest.csv
```

Depois disso, o Maven consegue resolver dependencias como:

```text
powerlogic.jcompany:jcompany_comuns:5.5.6
powerlogic.jcompany:jcompany_modelo:5.5.6
powerlogic.jcompany:jcompany_controle_jsf:5.5.6
```

## 11. Build Do Modulo Comum

```yaml
- name: Build common module
  run: mvn -s infra/nexus/.generated/settings.xml -f webprojetos_comuns/pom.xml clean install -DskipTests
```

O modulo `webprojetos_comuns` contem:

- entidades;
- DTOs;
- enums;
- gateways;
- classes compartilhadas.

Ele precisa ser instalado primeiro porque os outros modulos dependem dele.

Por isso usamos:

```bash
clean install
```

E nao apenas:

```bash
clean package
```

`install` coloca o JAR no Maven local do runner.

## 12. Build E Testes Do Modulo Modelo

```yaml
- name: Verify and install model module
  run: mvn -s infra/nexus/.generated/settings.xml -f webprojetos_modelo/pom.xml clean install
```

O modulo `webprojetos_modelo` contem a regra de negocio.

Exemplos:

- `ProjetoAS`;
- `CalculadoraRiscoProjeto`;
- `ProjetoDAO`;
- `ProjetoManager`;
- facade;
- servicos de aplicacao.

Essa etapa executa:

```text
compilacao
  |
  v
testes JUnit
  |
  v
JaCoCo check
  |
  v
empacotamento EJB/JAR
  |
  v
install no Maven local
```

O `install` e necessario porque o modulo `webprojetos` depende de:

```text
powerlogic.app:webprojetos_modelo:1.0
```

## 13. Testes Executados

No modulo `webprojetos_modelo`, a esteira executa 50 testes.

Grupos principais:

```text
ProjetoASTest
  |
  +-- regras de projeto
  +-- gerente separado da equipe
  +-- equipe somente funcionario
  +-- limites de membros
  +-- duplicidade
  +-- falhas de API
  +-- calculo de risco
  +-- resumo de portifolio

CalculadoraRiscoProjetoTest
  |
  +-- risco baixo
  +-- risco medio
  +-- risco alto
  +-- validacoes de entrada

MembroMapperTest
  |
  +-- normalizacao de atribuicao
  +-- defaults seguros

ProjetoDAOTest
  |
  +-- contrato da HQL de alocacoes
  +-- count distinct
  +-- exclusao de encerrado/cancelado
  +-- exclusao do projeto atual
```

## 14. JaCoCo

O JaCoCo roda no modulo `webprojetos_modelo`.

Ele valida principalmente:

```text
ProjetoAS
CalculadoraRiscoProjeto
```

O ponto importante e que `ProjetoAS` nao esta mais excluido do gate.

Antes havia um risco:

```text
o check dizia validar ProjetoAS
mas ProjetoAS estava em excludes
```

Isso foi corrigido.

Resultado local comprovado:

```text
ProjetoAS: 131 linhas cobertas de 142
Cobertura aproximada: 92,25%
```

Defesa:

> Eu nao usei JaCoCo apenas como numero cosmetico. Corrigi a configuracao para garantir que a classe principal de regras, `ProjetoAS`, fosse realmente avaliada pelo gate.

## 15. Package Do Modulo Web

```yaml
- name: Package web module
  run: mvn -s infra/nexus/.generated/settings.xml -f webprojetos/pom.xml clean package -DskipTests
```

O modulo `webprojetos` gera o WAR.

Ele depende dos modulos anteriores:

```text
webprojetos_comuns
webprojetos_modelo
```

Por isso eles precisam ser instalados antes.

O resultado esperado:

```text
webprojetos/target/webprojetos-1.0.war
```

## 16. Upload Do WAR

```yaml
- name: Upload WAR
  uses: actions/upload-artifact@v4
  with:
    name: webprojetos-war
    path: webprojetos/target/webprojetos-1.0.war
```

Essa etapa publica o WAR como artifact do workflow.

Na pratica, isso significa:

```text
GitHub Actions
  |
  +-- build passou
  +-- WAR ficou disponivel para download
```

No run validado, o artifact gerado foi:

```text
webprojetos-war
aproximadamente 32 MB
```

## 17. Resultado Obtido

O workflow foi executado no GitHub com sucesso.

Run:

```text
31347256430
```

Commit:

```text
064c8e4 ajusta instalacao do modulo modelo no ci
```

Resultado:

```text
CI: success
50 testes no modelo
JaCoCo aprovado
WAR publicado como artifact
```

## 18. Primeiro Erro Encontrado E Correcao

Na primeira versao, o workflow fazia:

```bash
mvn -f webprojetos_modelo/pom.xml clean verify
```

O problema:

```text
clean verify roda testes e JaCoCo
mas nao instala webprojetos_modelo no Maven local
```

Depois, o modulo web falhava:

```text
Could not find artifact powerlogic.app:webprojetos_modelo:jar:1.0
```

Correcao:

```bash
mvn -f webprojetos_modelo/pom.xml clean install
```

Assim:

```text
testes continuam rodando
JaCoCo continua rodando
artefato fica instalado para o modulo web
```

## 19. Por Que Isso Ajuda Na Apresentacao?

Porque deixa de ser apenas discurso.

Antes:

```text
"Na minha maquina passou"
```

Depois:

```text
"O GitHub executa a esteira em ambiente limpo, sobe Nexus, publica dependencias legadas, compila os tres modulos, roda 50 testes, valida JaCoCo e gera o WAR."
```

Isso e muito mais forte.

## 20. Argumento De Arquitetura

Frase para entrevista:

> Como o projeto depende de um framework legado sem repositorio publico confiavel, eu nao deixei o build preso ao meu ambiente local. Versionei os artefatos indispensaveis, automatizei a publicacao em um Nexus temporario dentro do GitHub Actions e fiz o Maven consumir esse repositorio via settings gerado. Assim, a esteira reproduz um fluxo corporativo de supply chain, mas sem exigir infraestrutura externa para avaliacao.

## 21. Argumento De Qualidade

> A pipeline nao apenas compila. Ela executa a suite de testes do modulo de regras, valida o gate do JaCoCo e empacota o WAR. Isso reduz risco de regressao funcional e tambem prova que o projeto e entregavel.

## 22. Argumento De Legado

> Em sistemas legados, modernizar nao significa trocar tudo. Aqui eu preservei Java 8, jCompany e Tomcat 7 para respeitar a compatibilidade, mas trouxe praticas modernas de engenharia: CI, build reproduzivel, artifact versionado, testes automatizados e gate de cobertura.

## 23. Limites Da Implementacao Atual

O CI atual valida:

- build Maven;
- testes unitarios/contrato;
- JaCoCo;
- empacotamento WAR;
- artifact.

Ele ainda nao faz:

- deploy automatico;
- teste funcional Selenium/Playwright;
- smoke test HTTP com Tomcat;
- publicacao de imagem Docker.

Esses pontos podem ser uma Fase 2.

## 24. Evolucao Natural

Proxima fase recomendada:

```text
CI atual
  |
  v
docker compose up
  |
  v
curl http://localhost:8080/webprojetos/
  |
  v
HTTP 200
```

Depois:

```text
build Docker image
  |
  v
push GitHub Container Registry
  |
  v
deploy em ambiente homologacao
```

## 25. Resumo Visual

```text
push main / pull request
        |
        v
GitHub Actions
        |
        v
Checkout
        |
        v
Java 8
        |
        v
Nexus local no runner
        |
        v
Publica JARs legados
        |
        v
Build webprojetos_comuns
        |
        v
Testa + instala webprojetos_modelo
        |
        v
JaCoCo
        |
        v
Package webprojetos
        |
        v
Upload webprojetos-war
        |
        v
CI success
```

## 26. Conclusao

O GitHub Actions implementado resolve a principal fragilidade de apresentacao do projeto:

```text
dependencia do ambiente local
```

Agora existe uma validacao automatica, publica e reproduzivel:

```text
codigo
  |
  +-- compila
  +-- testa
  +-- valida cobertura
  +-- empacota
  +-- gera artifact
```

Para um projeto legado em jCompany, isso e uma melhoria arquitetural importante, porque traz confiabilidade moderna sem exigir reescrita da aplicacao.

