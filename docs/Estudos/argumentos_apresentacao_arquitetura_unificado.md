# Narrativa Unificada De Apresentacao Tecnica

## WebProjetos / jCompany

Este documento organiza a apresentacao do WebProjetos em uma ordem logica para entrevista tecnica. A ideia e voce conseguir navegar entre tela, codigo, testes e arquitetura sem se perder.

O roteiro foi atualizado conforme o estado atual do projeto:

- `ProjetosManAction` foi removida;
- `package-info.java` aponta diretamente para `ProjetosAction`;
- gerente e equipe foram separados na regra de negocio;
- `ProjetoAS` e avaliado pelo JaCoCo;
- GitHub Actions esta configurado e gera o WAR;
- a arquitetura usa Docker, Nexus local, PostgreSQL, Tomcat e WireMock.

## Indice Por Tema

1. Abertura da apresentacao
2. O que mostrar primeiro na tela
3. Visao geral da arquitetura
4. Camada de visao e jCompany/JSF
5. Vinculado fora do padrao
6. Ciclo `Action.grava()`
7. Modo conversacao e VO
8. Camada Manager
9. Camada AS e regras de negocio
10. Conflito gerente/equipe e correcao
11. Calculadora de risco
12. Camada DAO e persistencia
13. Integracao externa de membros
14. Testes automatizados e JaCoCo
15. GitHub Actions, Nexus e build reproduzivel
16. Docker e deploy
17. Decisoes de modernizacao do legado
18. SOLID e design patterns
19. Ordem pratica para apresentar codigo
20. Perguntas provaveis e respostas fortes
21. Fechamento

## 1. Abertura Da Apresentacao

Comece com uma frase curta, sem entrar direto em detalhes:

> O WebProjetos foi construido sobre jCompany, respeitando o ciclo do framework, mas organizando as regras de negocio, integracoes, testes e build de forma mais moderna e reproduzivel. A solucao nao tenta reescrever o legado; ela moderniza por camadas, com baixo risco.

Mensagem principal:

```text
Framework legado respeitado
        +
Separacao por camadas
        +
Regras testaveis
        +
Build reproduzivel
        =
Modernizacao pragmatica
```

## 2. O Que Mostrar Primeiro Na Tela

Abra a aplicacao e mostre primeiro a tela de projetos.

Ordem sugerida:

1. Login.
2. Menu de projetos.
3. Cadastro de projeto.
4. Campo gerente responsavel.
5. Painel de membros do projeto.
6. Vinculado de gerente.
7. Vinculado de membros.
8. Campo risco readonly.
9. Botao gravar.
10. Abrir registro salvo.

Fala sugerida:

> A tela foi mantida dentro do padrao visual do jCompany, mas recebeu ajustes para ficar apresentavel em navegador moderno. O ponto mais importante aqui e que a tela nao contem a regra principal de negocio. Ela coleta dados, adapta componentes legados e entrega o VO para o ciclo do framework.

Ao mostrar a tela:

- gerente aparece no mestre;
- membros aparecem no detalhe;
- risco e calculado pelo backend;
- gerente e membros usam selecao assistida;
- o detalhe permite adicionar/remover linhas;
- a tela reabre preservando os nomes selecionados.

## 3. Visao Geral Da Arquitetura

Mostre este desenho mental:

```text
Tela JSF / XHTML
        |
        v
ProjetosAction
        |
        v
PlcBaseJsfAction / Facade jCompany
        |
        v
ProjetoManager
        |
        v
ProjetoAS
        |
        +------------------+
        |                  |
        v                  v
ProjetoDAO          MembroGateway
Hibernate           API REST / WireMock
        |
        v
PostgreSQL
```

Fala sugerida:

> A Action cuida do estado da tela e dos hooks JSF. O Manager integra o fluxo do jCompany. O AS concentra regras de negocio. O DAO concentra consultas HQL. A integracao externa fica atras de um Gateway. Isso evita que regra de negocio fique espalhada entre tela, JavaScript e persistencia.

## 4. Camada De Visao E jCompany/JSF

Arquivos para mostrar:

```text
webprojetos/src/main/webapp/WEB-INF/fcls/projetos/
webprojetos/src/main/java/br/com/prova/webprojetos/controle/jsf/projetos/ProjetosAction.java
webprojetos/src/main/java/com/powerlogic/jcompany/config/app/projetosmdt/package-info.java
```

Ponto atual importante:

```java
@PlcConfigGrupoControle(
    action = br.com.prova.webprojetos.controle.jsf.projetos.ProjetosAction.class,
    ...
)
```

Fala sugerida:

> Antes havia uma `ProjetosManAction` que apenas herdava de `ProjetosAction`, sem comportamento. Removi essa classe intermediaria porque ela nao agregava nada. Agora o jCompany aponta direto para `ProjetosAction`, reduzindo indirecao e melhorando leitura.

Defesa:

- a simplificacao nao altera regra;
- nao quebra convencao do jCompany;
- remove classe vazia;
- deixa a configuracao mais explicita.

## 5. Vinculado Fora Do Padrao

Contexto:

O componente nativo de vinculado do jCompany nao encaixou bem no detalhe tabular e no fluxo da selecao de membros. A solucao usou campos auxiliares e popups controlados.

Campos auxiliares:

```text
gerenteResponsavelId
gerenteResponsavelNome
membroNome
```

Esses campos ajudam a tela, mas nao viram regra de negocio.

Fala sugerida:

> O vinculado fora do padrao foi uma adaptacao de interface. O relacionamento real continua sendo `MembroEntity`. Os campos auxiliares existem para o JSF renderizar e recuperar o texto selecionado, principalmente no detalhe tabular.

Pegadinhas resolvidas:

- texto do membro sumia ao abrir registro salvo;
- `transient` Java apagava valores no ciclo JSF;
- era necessario usar `@Transient` da JPA para nao persistir, mas preservar em memoria;
- preencher nomes nos hooks corretos;
- layout do input e botao do vinculado precisou respeitar a estrutura do jCompany.

Arquivos para mostrar:

```text
Projeto.java
ProjetoMembro.java
ProjetosAction.java
ProjetoManager.java
projetosDet.xhtml
projetosMdt.xhtml
```

## 6. Ciclo `Action.grava()`

Mostre `ProjetosAction.java`.

Fluxo atual:

```text
Usuario clica F12 / Gravar
        |
        v
ProjetosAction.grava()
        |
        v
preparaProjetoParaGravacao()
        |
        v
super.grava()
        |
        v
PlcBaseJsfAction.grava()
        |
        v
gravaValidarAntes()
        |
        v
gravaSimplesAntes()
        |
        v
Facade / Manager
        |
        v
ProjetoManager.antesPersistencia()
        |
        v
ProjetoAS valida e calcula
        |
        v
Hibernate persiste
        |
        v
ProjetosAction.gravaApos()
        |
        v
preencheTransientesMembros()
```

Metodos da Action:

```java
protected boolean gravaValidarAntes()
public String grava()
protected boolean gravaSimplesAntes()
protected String editaApos()
protected String gravaApos()
private void preencheTransientesMembros()
private void preparaProjetoParaGravacao()
public String adicionaMembro()
```

Fala sugerida:

> Eu nao gravei direto pela Action. Eu usei a Action apenas para preparar o estado da tela e respeitei o `super.grava()` do jCompany. A persistencia continua passando pelo fluxo oficial do framework.

## 7. Modo Conversacao E VO

Conceito:

No jCompany, a tela trabalha com um VO/entidade controlado pelo framework. A Action funciona como backing bean especializado.

Fluxo mental:

```text
JSF Components
        |
        v
Action / Managed Bean
        |
        v
entidadePlc
        |
        v
Facade / Manager
        |
        v
DAO / Hibernate
```

O modo conversa controla:

- entidade atual;
- entidade anterior;
- modo inclusao/alteracao/consulta;
- navegacao;
- botoes;
- estado entre requisicoes;
- hooks de gravacao, edicao e exclusao.

Fala sugerida:

> O jCompany nao usa uma separacao moderna pura entre DTO de tela e entidade. Ele trabalha muito com VO trafegando pelo ciclo da tela. Por isso, quando mexemos em detalhe tabular e campos auxiliares, precisamos respeitar o modo conversacao e os hooks do framework.

## 8. Camada Manager

Arquivo:

```text
webprojetos_modelo/src/main/java/br/com/prova/webprojetos/modelo/ProjetoManager.java
```

Responsabilidade:

```text
Manager = adaptador do ciclo jCompany para regras de negocio
```

Metodos principais:

```java
antesPersistencia(...)
excluiAntes(...)
recuperaApos(...)
```

Fluxo atual de gravacao:

```java
getProjetoAS().validarStatusInicial(projeto, inclusao);
getProjetoAS().validarDadosBasicos(projeto);
getProjetoAS().validarTransicaoStatus(anterior.getStatus(), projeto.getStatus());
getProjetoAS().validarMembros(projeto);
getProjetoAS().validarGerenteResponsavel(projeto);
getProjetoAS().calcularEAtualizarRisco(projeto);
```

Fala sugerida:

> O Manager nao implementa a regra. Ele chama a regra no momento correto do ciclo do jCompany. Isso e importante porque o framework ja fornece hooks transacionais e pontos oficiais de extensao.

Design pattern:

- Template Method: o jCompany define o algoritmo geral e chama hooks;
- Hook Method: `antesPersistencia`, `excluiAntes`, `recuperaApos`;
- Facade/BO: o framework centraliza entrada do modelo e delega para o Manager.

## 9. Camada AS E Regras De Negocio

Arquivo:

```text
webprojetos_modelo/src/main/java/br/com/prova/webprojetos/servico/projeto/ProjetoAS.java
```

Responsabilidade:

```text
ProjetoAS = Application Service de regras de projeto
```

Regras:

- status inicial;
- transicao de status;
- exclusao bloqueada por status;
- datas;
- orcamento;
- membros obrigatorios;
- limite de 1 a 10 membros;
- membro precisa ser `FUNCIONARIO`;
- membro precisa estar ativo;
- membro nao pode duplicar;
- membro nao pode estar em mais de 3 projetos ativos;
- gerente obrigatorio;
- gerente precisa existir na API;
- gerente precisa ser `GERENTE`;
- gerente precisa estar ativo;
- calculo de risco;
- resumo de portfolio.

Fala sugerida:

> O AS e onde esta o contrato de negocio. A Action nao sabe se um membro pode participar de tres projetos, nem se gerente precisa ser GERENTE. Isso fica aqui, onde consigo testar sem abrir tela.

## 10. Conflito Gerente/Equipe E Correcao

Problema encontrado:

```text
Equipe aceita somente FUNCIONARIO
Gerente precisa ser GERENTE
Regra antiga exigia gerente dentro da equipe
```

Contradicao:

```text
gerente precisa ser FUNCIONARIO para entrar na equipe
gerente precisa ser GERENTE para ser gerente

FUNCIONARIO != GERENTE
```

Correcao aplicada:

```text
Projeto
  |
  +-- gerenteResponsavel -> membro com atribuicao GERENTE
  |
  +-- membros[] -> equipe de 1 a 10 FUNCIONARIOS
```

Estado atual no codigo:

```java
getProjetoAS().validarMembros(projeto);
getProjetoAS().validarGerenteResponsavel(projeto);
```

E no AS:

```java
public void validarGerenteResponsavel(ProjetoEntity projeto) throws PlcException
```

Nao existe mais parametro `Set<Long> idsMembroAtivos` para obrigar o gerente a aparecer na equipe.

Fala sugerida:

> A correcao nao enfraqueceu a regra. A equipe continua restrita a funcionarios e o gerente continua restrito a gerente. O que foi removido foi a exigencia contraditoria de duplicar o gerente dentro da equipe.

Mostre na tela:

1. gerente selecionado no mestre;
2. funcionarios selecionados no detalhe;
3. gravacao;
4. reabertura preservando nomes.

Mostre no codigo:

```text
ProjetoManager.antesPersistencia
ProjetoAS.validarMembros
ProjetoAS.validarGerenteResponsavel
ProjetoASTest.deveValidarProjetoCompletoComGerenteEEquipe
```

## 11. Calculadora De Risco

Arquivos:

```text
ProjetoAS.java
CalculadoraRiscoProjeto.java
DadosRiscoProjeto.java
CalculadoraRiscoProjetoTest.java
```

Decisao:

O calculo puro ficou em `CalculadoraRiscoProjeto`, mas o ponto oficial da regra continua no AS:

```java
getProjetoAS().calcularEAtualizarRisco(projeto);
```

Defesa:

> O padrao jCompany pede regra no AS/Facade/Manager, e isso foi respeitado. A calculadora nao substitui o AS; ela apenas encapsula uma regra pura, deterministica e facil de testar.

Ganho:

- classe pequena;
- teste simples;
- sem JSF;
- sem Hibernate;
- sem API externa;
- sem container;
- baixo acoplamento.

## 12. Camada DAO E Persistencia

Arquivo:

```text
webprojetos_modelo/src/main/java/br/com/prova/persistencia/hibernate/projeto/ProjetoDAO.java
```

Responsabilidades:

- HQL;
- contagens;
- agregacoes;
- consultas de portfolio;
- isolamento do banco.

Ponto principal:

```text
ProjetoAS decide regra
ProjetoDAO busca dado
```

Exemplo:

```text
AS: membro pode estar em no maximo 3 projetos ativos
DAO: conta quantos projetos ativos esse membro ja possui
```

Fala sugerida:

> Eu nao coloquei HQL dentro do AS. O AS pergunta ao DAO, e decide com base no resultado. Isso mantem persistencia isolada.

## 13. Integracao Externa De Membros

Arquivos:

```text
MembroGateway.java
MembroRestGateway.java
MembroRespostaDTO.java
MembrosSelAction.java
```

Papel:

```text
MembroGateway = porta de integracao
MembroRestGateway = adaptador HTTP real
FakeMembroGateway = teste sem rede
```

Fala sugerida:

> A regra nao depende diretamente de HTTP. Ela depende de uma abstracao. Isso permite testar gerente e membros com fake, e trocar a implementacao REST sem mexer na regra.

Padrao:

- Gateway;
- Adapter;
- Dependency Inversion.

## 14. Testes Automatizados E JaCoCo

Arquivos:

```text
webprojetos_modelo/src/test/java/br/com/prova/webprojetos/servico/projeto/ProjetoASTest.java
webprojetos_modelo/src/test/java/br/com/prova/persistencia/hibernate/projeto/ProjetoDAOTest.java
webprojetos_modelo/pom.xml
```

Estado atual:

- `ProjetoASTest` cobre regras principais de projeto;
- ha teste combinado para gerente separado da equipe;
- ha teste de contrato para `ProjetoDAO.contaProjetosAtivosPorMembro`;
- JaCoCo avalia `ProjetoAS`;
- o projeto possui gate de cobertura configurado.

Teste mais importante para explicar:

```text
deveValidarProjetoCompletoComGerenteEEquipe
```

Fala sugerida:

> O bug nao era falta de teste isolado; era falta de teste combinando duas regras. Por isso eu adicionei teste representando o fluxo real: gerente GERENTE no mestre e funcionarios na equipe.

Sobre JaCoCo:

> Antes o gate podia passar sem medir corretamente a classe central de negocio. Agora `ProjetoAS` entra na regra de cobertura.

## 15. GitHub Actions, Nexus E Build Reproduzivel

Arquivo:

```text
.github/workflows/ci.yml
infra/nexus/bootstrap-nexus.sh
infra/nexus/manifest.csv
third-party/jars/
README.md
```

Fluxo:

```text
push / pull request
        |
        v
Checkout
        |
        v
Setup Java 8
        |
        v
Sobe Nexus local
        |
        v
Publica JARs legados
        |
        v
Build webprojetos_comuns
        |
        v
Build/test webprojetos_modelo
        |
        v
Package webprojetos
        |
        v
Upload WAR
```

Fala sugerida:

> Como jCompany e legado e possui bibliotecas fora de repositorios publicos, eu resolvi a reprodutibilidade criando um Nexus local no pipeline. O runner publica os JARs legados e usa um `settings.xml` gerado. Assim o build nao depende da minha maquina.

Ponto forte:

```text
Nao e apenas "funciona local".
O GitHub Actions compila, testa e gera artifact.
```

## 16. Docker E Deploy

Arquivos:

```text
docker/docker-compose.yml
docker/context.xml
README.md
plano_lightsail_webprojetos.md
```

Ambiente:

- Tomcat;
- PostgreSQL;
- WireMock;
- Nexus local.

Fala sugerida:

> Docker foi usado para padronizar o ambiente e reduzir dependencia de instalacao manual. Para demo, o proximo passo natural e publicar em Lightsail: GitHub Actions faz build e a VPS roda Tomcat/PostgreSQL.

## 17. Decisoes De Modernizacao Do Legado

Defesa principal:

> Em sistemas legados, modernizacao responsavel nem sempre e reescrita. Muitas vezes e separar camadas, criar testes, automatizar build, isolar integracoes e containerizar execucao.

O que foi modernizado:

- build;
- testes;
- cobertura;
- integracao externa isolada;
- Docker;
- CI;
- organizacao de regra;
- documentacao;
- limpeza de classes redundantes.

O que foi preservado:

- jCompany;
- hooks;
- JSF;
- Facade/Manager/DAO;
- VO;
- Maven multi-modulo;
- Tomcat.

## 18. SOLID E Design Patterns

SRP:

- `ProjetosAction`: tela e ciclo JSF;
- `ProjetoManager`: hooks do jCompany;
- `ProjetoAS`: regras;
- `ProjetoDAO`: persistencia;
- `MembroRestGateway`: HTTP;
- `CalculadoraRiscoProjeto`: calculo puro.

OCP:

- regras podem ser estendidas no AS;
- integracao pode trocar implementacao de Gateway;
- calculadora pode evoluir sem mexer na Action.

DIP:

- AS depende de `MembroGateway`, nao da implementacao concreta HTTP.

Patterns:

```text
Template Method -> ciclo do jCompany chama hooks
Hook Method     -> antesPersistencia, excluiAntes, recuperaApos
DAO             -> ProjetoDAO
Gateway         -> MembroGateway
Adapter         -> MembroRestGateway
Application Service -> ProjetoAS
Facade          -> camada jCompany entre Action e modelo
```

Fala sugerida:

> Eu nao forcei patterns artificiais. A propria arquitetura do jCompany ja traz Template Method, hooks, Facade e DAO. A solucao se encaixou nesses pontos e acrescentou Gateway e servicos testaveis onde havia dependencia externa ou regra pura.

## 19. Ordem Pratica Para Apresentar Codigo

Use esta ordem para nao se perder:

### 1. Tela

Mostre:

```text
Cadastro de Projeto
Gerente
Membros
Risco
Gravar
Abrir registro salvo
```

Fala:

> A tela coleta dados e respeita o estilo do jCompany. A regra nao esta no JavaScript.

### 2. Configuracao Da Action

Arquivo:

```text
package-info.java
```

Mostre que aponta para:

```text
ProjetosAction.class
```

Fala:

> Removi Action intermediaria vazia e deixei a configuracao direta.

### 3. Action

Arquivo:

```text
ProjetosAction.java
```

Mostre:

```text
gravaValidarAntes
grava
gravaSimplesAntes
editaApos
gravaApos
preencheTransientesMembros
adicionaMembro
```

Fala:

> Aqui fica adaptacao de tela, nao regra central.

### 4. Manager

Arquivo:

```text
ProjetoManager.java
```

Mostre:

```text
antesPersistencia
excluiAntes
recuperaApos
```

Fala:

> O Manager e o gancho oficial do jCompany para chamar regras antes de persistir.

### 5. AS

Arquivo:

```text
ProjetoAS.java
```

Mostre:

```text
validarMembros
validarGerenteResponsavel
calcularEAtualizarRisco
validarTransicaoStatus
validarExclusao
```

Fala:

> Esta e a camada mais importante de negocio.

### 6. DAO

Arquivo:

```text
ProjetoDAO.java
```

Mostre:

```text
contaProjetosAtivosPorMembro
quantidadePorStatus
totalOrcadoPorStatus
```

Fala:

> Persistencia fica isolada da regra.

### 7. Testes

Arquivos:

```text
ProjetoASTest.java
ProjetoDAOTest.java
CalculadoraRiscoProjetoTest.java
```

Fala:

> A regra pode ser validada sem tela e sem API real.

### 8. CI

Arquivo:

```text
.github/workflows/ci.yml
```

Fala:

> O build e reproduzivel no GitHub Actions, inclusive com bibliotecas legadas via Nexus local.

## 20. Perguntas Provaveis E Respostas Fortes

## 20.1 Arquitetura Geral

### Qual foi a principal decisao arquitetural do projeto?

> A principal decisao foi respeitar o ciclo do jCompany e modernizar ao redor dele. Em vez de reescrever ou bypassar o framework, separei responsabilidades: tela na Action/XHTML, regra no AS, persistencia no DAO, integracao externa via Gateway, testes automatizados e build reproduzivel com Docker/Nexus/GitHub Actions.

### O que voce quer demonstrar com essa arquitetura?

> Quero demonstrar capacidade de trabalhar com legado real. A solucao mostra que eu consigo entender o framework existente, identificar pontos oficiais de extensao, corrigir regra de negocio, melhorar testabilidade e preparar o ambiente para CI/CD sem criar uma ruptura desnecessaria.

### Por que nao criar uma arquitetura paralela fora do jCompany?

> Porque isso criaria dois frameworks disputando o mesmo ciclo de vida. O jCompany ja controla Action, VO, navegacao, conversacao, Facade, Manager e DAO. Criar um fluxo paralelo aumentaria risco de bugs, especialmente em tela mestre-detalhe e estado JSF.

### Essa solucao e mais conservadora ou mais moderna?

> Ela e conservadora na integracao com o legado e moderna nos pontos de apoio: testes, Gateway, calculadora isolada, Docker, Nexus local e GitHub Actions. Esse equilibrio e importante em sistemas corporativos, onde estabilidade tambem e requisito.

### Onde esta o maior valor tecnico da solucao?

> No fato de a regra critica estar testavel fora da tela. A interface ficou funcional, mas a qualidade real vem de conseguir validar regras de status, gerente, equipe, risco e alocacao com testes automatizados e CI.

### Como voce explicaria a arquitetura em uma frase?

> E uma modernizacao incremental de uma aplicacao jCompany: preserva o fluxo legado, separa regras por camada, isola integracoes e torna o build reproduzivel.

## 20.2 jCompany E Legado

### Voce conhecia jCompany antes?

> Sim, ja trabalhei com jCompany em sistemas de gestao publica. Mas neste projeto eu tratei o framework como qualquer legado serio: investiguei o ciclo, validei hooks, busquei padroes no legado e implementei respeitando o comportamento real, nao apenas teoria.

### O que foi mais dificil no jCompany?

> O maior desafio foi o ciclo de vida da tela JSF/jCompany: detalhe tabular, campos transientes, popups de selecao e hooks de gravacao/edicao. Esses pontos dependem de convencoes internas e podem ser quebrados facilmente se a Action tentar fazer mais do que deveria.

### O que voce aprendeu sobre o ciclo do jCompany?

> Que o framework usa Template Method intensamente. A classe base controla o fluxo e chama hooks como `gravaValidarAntes`, `gravaSimplesAntes`, `gravaApos`, `editaApos`, `antesPersistencia`, `excluiAntes` e `recuperaApos`. A extensao correta e usar esses pontos, nao substituir o fluxo inteiro.

### Por que usar hooks em vez de chamar DAO direto?

> Porque os hooks rodam no momento certo do ciclo do framework. Chamar DAO direto da Action quebraria a separacao de responsabilidades e poderia fugir de validacoes, conversacao, mensagens e transacao gerenciadas pelo jCompany.

### O jCompany atrapalha ou ajuda?

> Ajuda quando voce respeita as convencoes dele, porque ele entrega muita estrutura pronta. Atrapalha quando se tenta resolver tudo por fora, principalmente tela tabular, estado JSF e persistencia. A solucao foi trabalhar a favor do framework.

### O que significa modernizar um legado sem reescrever?

> Significa criar pontos de qualidade ao redor do sistema existente: build reproduzivel, testes, CI, containerizacao, isolamento de integracoes, limpeza de acoplamento e documentacao das decisoes. Isso reduz risco antes de qualquer migracao maior.

## 20.3 Camada De Visao

### Por que a tela nao concentra regras?

> Porque regra em tela e dificil de testar e facil de burlar. A tela deve guiar o usuario, mas a validacao real precisa estar no backend, especialmente em regras como limite de membros, gerente obrigatorio e transicao de status.

### O que a `ProjetosAction` faz?

> Ela adapta o ciclo JSF/jCompany para a tela: prepara dados antes de gravar, captura campos auxiliares do vinculado, adiciona linha no detalhe e preenche transientes depois de editar ou gravar.

### O que a `ProjetosAction` nao deve fazer?

> Ela nao deve decidir regra de negocio central. Ela nao deve validar se um membro pode estar em tres projetos, se gerente e GERENTE ou se o projeto pode mudar de status. Isso pertence ao AS.

### Por que remover `ProjetosManAction`?

> Porque era uma classe vazia que apenas herdava de `ProjetosAction`. Ela adicionava indirecao sem comportamento. A configuracao agora aponta direto para `ProjetosAction`, que e a classe real da tela.

### A remocao da Action intermediaria muda o comportamento?

> Nao. Como a classe removida nao sobrescrevia metodo nenhum, o comportamento efetivo ja era o de `ProjetosAction`. A mudanca so reduz indirecao.

### Por que o vinculado precisou ser fora do padrao?

> Porque o componente nativo nao se comportou bem no detalhe tabular e na necessidade de integrar selecao de membros com API externa. A solucao manteve o relacionamento real no backend e usou campos auxiliares apenas para a experiencia da tela.

### Esses campos auxiliares nao sujam a entidade?

> Eles sao um compromisso do modelo jCompany/JSF. Como o framework trabalha com VO/entidade no ciclo da tela, alguns campos auxiliares sao necessarios. A mitigacao foi marca-los como `@Transient` e nao deixar regra de negocio depender deles.

### Por que trocar `transient` Java por `@Transient` JPA?

> Porque `transient` Java tambem afeta serializacao/estado em memoria, podendo apagar valores no ciclo JSF. `@Transient` JPA diz apenas para a persistencia ignorar o campo, preservando seu uso pela tela.

### Por que preencher nomes nos hooks?

> Porque ao recuperar ou gravar, o jCompany pode reconstruir o objeto que volta para a tela. Preencher os nomes nos hooks garante que os campos auxiliares estejam prontos para renderizacao.

### Isso e gambiarra?

> E uma adaptacao controlada ao framework legado. A diferenca e que a regra real continua no backend, o relacionamento real continua tipado, e o campo auxiliar fica limitado ao papel de apresentacao.

## 20.4 Manager, Hooks E Template Method

### Qual e o papel do `ProjetoManager`?

> Ele e o ponto de integracao entre o ciclo do jCompany e as regras de negocio. Recebe a entidade no momento correto e delega ao `ProjetoAS`.

### O Manager e um Service?

> No jCompany ele funciona como Business Object do framework, mas neste projeto eu o tratei como orquestrador de ciclo. A regra de negocio detalhada ficou no `ProjetoAS`, que e mais facil de testar.

### Por que `antesPersistencia`?

> Porque esse hook executa antes do Hibernate persistir. E o ponto certo para validar regra de negocio e calcular campos derivados, como risco.

### Por que `excluiAntes`?

> Porque exclusao tem regra propria. Projetos em status iniciado, em andamento ou encerrado nao devem ser excluidos, e essa validacao precisa ocorrer antes da remocao.

### Por que `recuperaApos`?

> Porque apos recuperar a entidade, ainda e possivel preparar dados auxiliares para a tela, como nomes de gerente e membros. Isso resolve o problema de renderizacao dos campos de vinculado.

### Que design pattern aparece no Manager?

> Template Method e Hook Method. O jCompany define o fluxo geral; nossas classes sobrescrevem pontos especificos para encaixar comportamento.

## 20.5 AS E Regras De Negocio

### Por que chamar `ProjetoAS` de Application Service?

> Porque ele orquestra casos de uso e regras da aplicacao: valida projeto, consulta Gateway, chama DAO quando precisa e atualiza campos derivados. Ele nao e apenas uma classe utilitaria.

### O AS deveria conhecer o DAO?

> Sim, dentro dessa arquitetura. O AS decide regra e consulta o DAO para obter dados necessarios, como quantidade de projetos ativos. O importante e o DAO encapsular HQL e o AS nao montar consulta diretamente.

### O AS deveria chamar API externa?

> Ele nao chama HTTP diretamente. Ele depende do contrato `MembroGateway`. Isso preserva a regra e permite substituir a integracao real por fake nos testes.

### Por que validar no backend se a tela ja filtra?

> Porque filtro de tela melhora experiencia, mas nao e garantia de integridade. A regra precisa estar no backend para proteger gravacao, importacao, chamada direta ou qualquer outro fluxo futuro.

### Por que status virou enum?

> Porque transicao de status e comportamento do proprio conceito de status. O enum permite concentrar as transicoes validas e evita espalhar strings ou condicionais pela aplicacao.

### Por que a regra de exclusao fica no AS?

> Porque exclusao e regra de negocio, nao detalhe de banco. O DAO sabe excluir; o AS sabe se pode excluir.

## 20.6 Gerente E Equipe

### Qual era o bug do gerente e equipe?

> A equipe aceitava somente membros com atribuicao `FUNCIONARIO`, mas o gerente precisava ter atribuicao `GERENTE` e, ao mesmo tempo, era obrigado a estar dentro da equipe. Isso criava uma contradicao.

### Como voce provou a contradicao?

> Pelo proprio contrato dos metodos: `validarMembros` retornava ids de funcionarios; `validarGerenteResponsavel` exigia que um gerente estivesse nesse conjunto. Para passar, o mesmo cadastro teria que ser FUNCIONARIO e GERENTE simultaneamente.

### Qual foi a correcao?

> Separar os relacionamentos: gerente responsavel e um vinculo singular com membro GERENTE; equipe e uma colecao de 1 a 10 membros FUNCIONARIO.

### Isso muda o banco?

> Nao. O modelo ja tinha `gerenteResponsavel` e `membros`. A correcao foi de regra e assinatura de metodo, nao de schema.

### Por que nao permitir GERENTE na equipe?

> Porque enfraqueceria o requisito de que somente funcionarios podem ser associados como equipe. Separar gerente e equipe preserva os dois contratos.

### Como garantir que o bug nao volte?

> Com teste combinado de regressao: gerente GERENTE no mestre e equipe com FUNCIONARIOS no detalhe. Esse teste representa o fluxo real.

### O gerente conta no limite de 1 a 10 membros?

> Nao. O limite vale para a equipe operacional em `membros[]`. O gerente esta em relacionamento proprio.

## 20.7 Calculadora De Risco

### Por que criar `CalculadoraRiscoProjeto`?

> Porque calculo de risco e uma regra pura. Ao isolar, fica mais simples testar combinacoes de orcamento e prazo sem carregar jCompany, JSF ou Hibernate.

### Isso fere o padrao do jCompany?

> Nao. O AS continua sendo o ponto oficial que aplica a regra no ciclo do framework. A calculadora so encapsula o algoritmo.

### Onde o risco e atualizado?

> No `ProjetoManager.antesPersistencia`, que chama `ProjetoAS.calcularEAtualizarRisco(projeto)` antes de persistir.

### Por que o campo risco e readonly na tela?

> Porque e um valor derivado de regra de negocio. O usuario informa dados base; o sistema calcula o risco.

### Se a regra de risco mudar, onde mexe?

> Principalmente na `CalculadoraRiscoProjeto` e nos testes dela. O fluxo do jCompany e a tela tendem a permanecer iguais.

## 20.8 DAO E Banco

### Por que usar DAO?

> Porque consultas HQL e detalhes de persistencia devem ficar isolados. O AS nao precisa saber como contar projetos ativos; ele precisa apenas do resultado para aplicar a regra.

### O que o `ProjetoDAO` faz?

> Ele concentra consultas como contagem de projetos ativos por membro, agrupamentos por status, totais orcados e membros unicos do portfolio.

### Por que testar DAO se ja testa AS?

> Porque o teste do AS valida decisao de negocio, mas nao garante que a consulta HQL foi montada corretamente. O teste de DAO cobre o contrato da consulta.

### O teste de DAO e integracao real?

> Ele e um teste de contrato da consulta, usando proxies para validar HQL e parametros sem subir infraestrutura pesada. Um proximo passo seria um teste com PostgreSQL real via Docker/Testcontainers.

### Por que nao usar constraint no banco para tudo?

> Constraint e importante, mas nem toda regra e puramente relacional. Regra como atribuicao externa, status e limite de projetos ativos depende de contexto e integracao. O backend precisa validar.

## 20.9 Integracao Externa

### Por que integrar membros por API?

> Porque membro e tratado como referencia externa. O projeto precisa validar se o membro existe, esta ativo e tem atribuicao correta.

### Por que `MembroGateway`?

> Para isolar a regra da tecnologia HTTP. O AS usa o contrato; a implementacao real usa REST.

### Como testar falha da API?

> Com fake no teste unitario, simulando retorno nulo ou excecao. Isso permite verificar se a regra traduz falha externa em erro de negocio/tecnico adequado.

### O que acontece se a API estiver fora?

> A gravacao deve ser bloqueada com mensagem contextual, porque nao e seguro persistir um projeto sem validar gerente e membros.

### WireMock substitui teste unitario?

> Nao. WireMock ajuda no ambiente de integracao e desenvolvimento. Teste unitario do AS usa fake para ser rapido e independente de rede.

## 20.10 Testes E Qualidade

### Quantos testes existem na camada de modelo?

> A suite do `webprojetos_modelo` executa 50 testes no estado atual.

### Qual teste mais importante?

> O teste combinado de gerente e equipe, porque ele cobre exatamente a regressao que os testes isolados nao pegavam.

### Por que os testes antigos nao pegavam o bug?

> Porque testavam gerente e equipe separadamente e fabricavam manualmente um conjunto de ids que o fluxo real nao produzia.

### Por que JaCoCo importa?

> Porque cria um gate objetivo de cobertura para classes de negocio. Nao prova qualidade sozinho, mas impede que regra critica fique sem teste.

### O JaCoCo garante 70% das regras?

> Nao exatamente. Ele garante cobertura de codigo no escopo configurado. Por isso eu complemento com testes de cenarios relevantes, principalmente regra combinada.

### O que voce faria se tivesse mais tempo?

> Adicionaria testes de integracao com PostgreSQL real, smoke test da aplicacao em container no CI e deploy automatizado em ambiente de demo.

### Por que nao testar tela automatizada?

> Seria um bom proximo passo, mas primeiro priorizei regra de negocio e build reproduzivel. Teste de tela em JSF legado tende a ser mais caro e instavel; faria com Playwright/Selenium depois de estabilizar o backend.

## 20.11 GitHub Actions, Nexus E Build

### Por que GitHub Actions?

> Para provar que o projeto compila fora da minha maquina. O pipeline instala Java, sobe Nexus local, publica libs legadas, compila modulos, roda testes, valida JaCoCo e gera WAR.

### Por que precisa de Nexus?

> Porque jCompany e suas dependencias legadas nao estao todas disponiveis em repositorios publicos modernos. O Nexus local torna o Maven capaz de resolver dependencias de forma reproduzivel.

### Por que nao commitar `.m2`?

> Porque `.m2` e cache local de desenvolvedor, nao artefato de projeto. O Nexus local com manifest e scripts e uma solucao mais limpa e reprodutivel.

### Por que nao publicar esses JARs em repositorio publico?

> Para uma demo, versionar os JARs e publicar em Nexus local do pipeline e suficiente. Publicar em repositorio publico poderia trazer questoes de licenca e governanca.

### O CI faz deploy?

> Hoje o CI compila, testa e gera WAR. O deploy pode ser adicionado com workflow manual para Lightsail ou EC2 via SSH.

### Qual foi a principal correcao no CI?

> O modulo modelo precisava ser instalado, nao apenas verificado, porque o modulo web depende do artefato local. Por isso o workflow usa `clean install` no `webprojetos_modelo`.

### Qual artifact o CI gera?

> O WAR `webprojetos-1.0.war`, publicado como artifact do GitHub Actions.

## 20.12 Docker, Deploy E AWS

### Por que Docker no projeto?

> Para padronizar Tomcat, PostgreSQL, WireMock e Nexus. Isso reduz variacao de ambiente e facilita avaliacao.

### Por que Lightsail para demo?

> Porque e uma VPS simples, barata e suficiente para demonstrar o sistema publicado. Para entrevista, mostra pragmatismo e controle de custo.

### Por que EC2 daria mais XP?

> Porque EC2 permite discutir VPC, subnet, Security Group, IAM, EBS, SSH, hardening e evolucao para RDS/ECR/ECS. Mas tambem exige mais operacao.

### Qual escolheria para apresentar rapidamente?

> Lightsail para demo rapida e barata. EC2 se o objetivo for demonstrar mais profundidade AWS.

### Como seria o deploy ideal simples?

> GitHub Actions compila e testa; depois, em um workflow manual, copia o WAR para a VPS e reinicia o Tomcat via SSH.

### O que evitar para nao gerar custo?

> Evitar RDS, Load Balancer, NAT Gateway, snapshots recorrentes e recursos parados sem uso. Para demo, uma instancia pequena com Docker basta.

## 20.13 Seguranca

### Onde ficam secrets?

> Em GitHub Secrets ou variaveis de ambiente da infraestrutura. Nunca em codigo versionado.

### O token do GitHub deve ficar no repositorio?

> Nao. Token e credencial pessoal. Deve ser usado via secret, credential helper ou chave SSH, e rotacionado se for exposto.

### Como proteger a VPS?

> SSH por chave, usuario sem senha, firewall restrito, portas minimas, atualizacoes do sistema, secrets fora do Git e logs monitorados.

### Como proteger a API externa?

> Com timeout, tratamento de erro, validacao de retorno, logs adequados e, em producao, autenticacao/autorizacao entre servicos.

### O que faltaria para producao real?

> HTTPS, gestao formal de secrets, observabilidade, backup, restore testado, monitoramento, pipeline de deploy com rollback, hardening de container e separacao de banco gerenciado.

## 20.14 SOLID E Patterns

### Onde aparece SRP?

> Cada classe tem foco: Action para tela, Manager para hook do framework, AS para regra, DAO para persistencia, Gateway para integracao e calculadora para risco.

### Onde aparece DIP?

> O AS depende de `MembroGateway`, uma abstracao, em vez de depender diretamente de `MembroRestGateway`.

### Onde aparece Template Method?

> No proprio jCompany. A classe base define o fluxo de gravacao/edicao/exclusao e chama metodos sobrescritos pela aplicacao.

### Onde aparece DAO?

> Em `ProjetoDAO`, que encapsula HQL e operacoes especificas de banco.

### Onde aparece Adapter?

> Em `MembroRestGateway`, que adapta HTTP/REST ao contrato interno `MembroGateway`.

### Onde aparece Application Service?

> Em `ProjetoAS`, que coordena regras de negocio e integra DAO/Gateway/calculadora.

### Voce aplicou patterns de forma artificial?

> Nao. A maior parte veio naturalmente da arquitetura do jCompany. Eu apenas deixei os papeis mais explicitos e testaveis.

## 20.15 Criticas E Tradeoffs

### O que voce faria diferente em um projeto novo?

> Em um projeto novo, provavelmente usaria Spring Boot, camadas com DTOs separados, API REST, frontend moderno e migrations. Aqui, como o desafio era jCompany, a decisao correta foi respeitar o legado.

### O que ficou como divida tecnica?

> Testes de interface, teste de integracao com banco real, deploy automatizado completo, melhor tratamento centralizado de mensagens e possivel evolucao dos campos auxiliares para DTOs de tela se o framework permitisse.

### A solucao esta pronta para producao?

> Esta adequada para desafio tecnico e demonstracao. Para producao, eu adicionaria hardening, observabilidade, HTTPS, backup, gestao de secrets e esteira de deploy com rollback.

### Por que nao remover todo JavaScript customizado?

> Porque a tela jCompany/JSF exigiu adaptacoes visuais e de vinculado. O importante foi manter JavaScript fora da regra critica de negocio.

### Por que manter Java 8?

> Porque o stack legado jCompany/Seam/Tomcat usado aqui e compatível com Java 8. Uma migracao para Java 17/21 seria possivel como projeto separado, exigindo matriz de compatibilidade e testes de regressao.

### E defensavel atualizar Java de um legado para 21?

> Sim, desde que feito por etapas: primeiro build reproduzivel e testes, depois upgrade de runtime, bibliotecas e container. Sem testes e CI, upgrade de Java em legado vira risco alto.

### Como voce priorizou o trabalho?

> Primeiro fiz a tela funcionar no fluxo real. Depois organizei regra no backend, corrigi bugs de negocio, adicionei testes, corrigi cobertura, automatizei build e documentei a arquitetura.

### Como voce lidou com incerteza do framework?

> Investigando o legado, usando `javap` nos JARs quando necessario, validando assinaturas por compilacao e preferindo hooks oficiais em vez de suposicoes.

### Por que isso te qualifica para uma vaga de arquitetura?

> Porque arquitetura nao e apenas escolher tecnologia nova. E entender restricoes, reduzir risco, separar responsabilidades, criar caminho evolutivo, automatizar qualidade e justificar tradeoffs.

### Por que nao reescrever em Spring Boot?

> Porque o objetivo era entregar valor dentro de um framework legado existente. Reescrever aumentaria risco, prazo e superficie de erro. A abordagem adotada moderniza por camadas: regra testavel, CI, Docker, Gateway e build reproduzivel.

### Por que regra nao ficou na Action?

> Porque Action e parte da camada web. Ela deve coordenar eventos de tela. Regra como limite de membros, status e gerente precisa ficar em camada de negocio para ser testada e reaproveitada.

### Por que usar Gateway?

> Para a regra depender de abstracao e nao de HTTP. Isso permite teste com fake, evolucao da API e isolamento de falhas externas.

### Por que a calculadora nao ficou inteira no AS?

> O AS continua sendo o ponto de aplicacao da regra. A calculadora apenas encapsula o calculo puro, reduzindo acoplamento e melhorando teste.

### Por que o gerente nao fica dentro da equipe?

> Porque a equipe tem contrato de funcionarios e o gerente tem contrato de gerente. Duplicar o gerente na lista criava contradicao. O modelo ja possui relacionamento singular para gerente.

### Por que Docker?

> Para reproduzir ambiente legado sem depender de configuracao manual de maquina. Isso reduz risco para avaliador e para deploy.

### Por que Nexus local?

> Porque as bibliotecas do jCompany sao legadas/proprietarias e nao estao em repositorios publicos. O Nexus local torna o build reproduzivel sem depender do `.m2` da minha maquina.

### Por que GitHub Actions ajuda na entrevista?

> Porque mostra que o projeto nao e apenas codigo local. Ele compila em ambiente limpo, roda testes, aplica cobertura e gera artifact.

### E defensavel modernizar legado sem migrar tudo?

> Sim. Em sistemas criticos, modernizar arquitetura, build, observabilidade, testes e runtime pode ser mais seguro do que reescrever. Migracao completa so se justifica com retorno claro e estrategia de risco.

## 21. Fechamento

Use este fechamento:

> Minha principal decisao foi respeitar o jCompany onde ele e forte e isolar o que precisava evoluir. Mantive o ciclo de Action, Facade, Manager e DAO, mas concentrei regra no AS, isolei integracoes por Gateway, extraí calculos puros para classes testaveis, corrigi regras contraditorias com testes de regressao e preparei o build com Docker, Nexus e GitHub Actions. Isso mostra uma modernizacao incremental, segura e defensavel para ambiente corporativo legado.

Resumo final:

```text
Tela funcionando
        |
        v
Arquitetura respeitando jCompany
        |
        v
Regra no AS
        |
        v
DAO isolado
        |
        v
Gateway para API externa
        |
        v
Testes e JaCoCo
        |
        v
GitHub Actions e Docker
        |
        v
Modernizacao pragmatica do legado
```
