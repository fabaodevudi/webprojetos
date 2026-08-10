# Argumentos de Apresentacao Tecnica

## Visao Arquitetural

A solucao foi organizada respeitando a arquitetura classica do jCompany, sem tentar transformar um framework legado em uma aplicacao moderna a forca.

A decisao principal foi trabalhar a favor do framework:

- JSF/jCompany na camada web;
- regras de negocio no modelo/AS;
- persistencia em DAO;
- integracoes externas em servicos e gateways;
- ambiente reproduzivel com Docker e Nexus local.

Essa abordagem reduz risco porque o jCompany possui ciclo de vida proprio, hooks especificos, validacoes internas e forte dependencia de convencoes.

Em vez de espalhar regra em XHTML, Action ou JavaScript, a solucao preserva responsabilidades por camada e usa a Action apenas para adaptacao do ciclo JSF e necessidades especificas da interface.

## Separacao Por Camadas

### Camada Web

A camada web ficou responsavel por tela, fluxo JSF, hidratacao visual e adaptacao dos componentes legados.

Exemplos:

- `ProjetosAction`;
- `MembrosSelAction`;
- XHTMLs do jCompany;
- CSS de compatibilidade visual.

A Action nao concentra regra de negocio. Ela prepara dados para o ciclo do jCompany e resolve problemas especificos de interface, como campos transientes, detalhe tabular e retorno do vinculado manual.

### Camada Modelo / Negocio

O `ProjetoManager` atua como ponto de integracao com o ciclo do jCompany.

O `ProjetoAS` concentra as regras de negocio:

- status inicial;
- transicoes de status;
- validacoes de datas;
- validacao de orcamento;
- regras de exclusao;
- validacao de membros;
- limite de membros por projeto;
- limite de projetos ativos por membro;
- validacao do gerente responsavel;
- calculo automatico de risco.

Essa separacao permite testar regra de negocio sem depender diretamente de JSF, banco, tela ou container web.

### Justificativa da Calculadora de Risco

A regra de risco ficou orquestrada pelo `ProjetoAS`, mantendo o padrao esperado do jCompany para regras de negocio.

Porem, o calculo em si foi extraido para a classe `CalculadoraRiscoProjeto`.

Essa decisao foi tomada porque o calculo de risco e uma regra pura, baseada em dados de entrada:

- orcamento total;
- data de inicio;
- previsao de termino.

Ao separar a calculadora do AS, a solucao ganha:

- maior testabilidade;
- menor acoplamento com jCompany;
- menor dependencia de JPA, JSF ou container;
- regra mais facil de ler;
- regra mais facil de alterar sem afetar o ciclo do framework.

O `ProjetoAS` continua sendo o ponto oficial de aplicacao da regra no fluxo do jCompany, por meio do metodo `calcularEAtualizarRisco`.

Assim, a arquitetura preserva o padrao legado do framework, mas aplica uma melhoria moderna de design: deixar a regra deterministica em uma classe pequena, coesa e testavel.

Defesa resumida:

> A calculadora nao substitui o AS. Ela apenas encapsula a regra pura de calculo. O AS continua orquestrando a regra dentro do fluxo transacional do jCompany.

### Camada de Persistencia

O `ProjetoDAO` concentra consultas especificas de banco.

Exemplos:

- contagem de projetos ativos por membro;
- total de membros unicos;
- quantidade de projetos por status;
- total orcado por status;
- recuperacao de projetos encerrados.

O AS nao monta HQL diretamente, preservando isolamento da persistencia.

### Camada de Integracao

A integracao com membros foi isolada por meio de `MembroGateway`.

Implementacoes e usos:

- `MembroGateway`: contrato da integracao;
- `MembroRestGateway`: implementacao HTTP real;
- fake em teste: substitui a API externa sem afetar a regra.

Isso evita acoplamento direto entre regra de negocio e HTTP, alem de permitir testes unitarios sem depender de WireMock, rede ou servico externo.

## Defesa Das Tecnologias

### jCompany / JSF

O projeto foi desenvolvido dentro do stack legado proposto.

A escolha tecnica foi respeitar o framework existente, em vez de reescrever a solucao fora do ecossistema do desafio.

Isso demonstra capacidade de atuar em ambiente corporativo legado, onde migracao total nem sempre e viavel ou economicamente justificavel.

### PostgreSQL

O PostgreSQL foi usado como banco relacional da aplicacao.

Ele e adequado para o dominio porque projetos, membros, status e vinculos possuem relacionamento forte e precisam de consistencia transacional.

Tambem permite constraints importantes, como impedir duplicidade de membro dentro do mesmo projeto.

### Docker

O Docker padroniza o ambiente de execucao.

Ele evita dependencia de configuracoes locais antigas e permite subir:

- Tomcat;
- PostgreSQL;
- WireMock;
- Nexus local.

Isso facilita avaliacao tecnica por terceiros e reduz o risco de "funciona apenas na minha maquina".

### WireMock

O WireMock simula a API externa de membros.

Ele permite desenvolver e testar a integracao mesmo sem o servico real disponivel.

### Nexus Local

O Nexus local resolve o problema das bibliotecas legadas/proprietarias do jCompany.

Em vez de depender de um `.m2` previamente configurado, o projeto publica os JARs legados em um repositorio Maven local e gera um `settings.xml` proprio.

Essa abordagem e mais profissional e mais reproduzivel do que depender de instalacao manual de dependencias.

## Boas Praticas Aplicadas

### Separacao de Responsabilidades

As regras criticas nao ficaram no XHTML nem em JavaScript.

O JavaScript e o CSS ficaram restritos a comportamento visual e compatibilidade da tela.

As validacoes importantes estao no backend, em classes de regra.

### Testabilidade

A `CalculadoraRiscoProjeto` foi isolada para testar risco sem jCompany.

O `MembroGateway` permite testar regras de membro e gerente sem chamar HTTP real.

O `ProjetoAS` recebeu testes para regras centrais de negocio.

### Baixo Acoplamento

A regra depende da interface `MembroGateway`, nao diretamente de `MembroRestGateway`.

A contagem de projetos ativos foi isolada em metodo protegido, permitindo teste da regra sem instanciar o DAO legado pesado.

### Legibilidade

Foram removidos nomes de classe totalmente qualificados do corpo do codigo quando poderiam ser imports.

Isso melhorou a leitura de classes como:

- `ProjetoAS`;
- `ProjetosAction`;
- `ProjetoManager`;
- `MembroService`;
- `MembrosSelAction`;
- entidades de projeto.

Os nomes totalmente qualificados restantes estao em anotacoes do jCompany, como `@PlcIoC(nomeClasseDAO = "...")`, porque ali a API espera uma string.

### Reprodutibilidade

O projeto foi preparado para build e deploy com:

- Docker;
- Nexus local;
- JARs legados versionados;
- scripts de automacao;
- PostgreSQL configurado no Compose.

Isso permite que outra pessoa suba o sistema sem depender do ambiente corporativo antigo.

## SOLID

### Single Responsibility Principle

Cada classe tem uma responsabilidade clara:

- `CalculadoraRiscoProjeto`: calcula risco;
- `ProjetoAS`: aplica regras de projeto;
- `ProjetoDAO`: acessa dados;
- `MembroRestGateway`: integra com API externa;
- `ProjetosAction`: adapta o ciclo da tela JSF;
- `ProjetoManager`: integra o AS com os hooks do jCompany.

### Open/Closed Principle

A integracao de membros pode trocar de WireMock para API real sem alterar a regra principal.

Basta fornecer outra implementacao de `MembroGateway`.

### Liskov Substitution Principle

Nos testes, uma implementacao fake de `MembroGateway` substitui a implementacao real.

Isso mostra que o contrato esta adequado e que a regra nao depende de detalhes internos do HTTP.

### Interface Segregation Principle

O gateway expoe operacoes especificas de membros.

Ele nao mistura detalhes de banco, JSF, HTTP ou regra de projeto.

### Dependency Inversion Principle

O `ProjetoAS` passa a depender da abstracao `MembroGateway`, nao diretamente de `MembroRestGateway`.

Esse ponto fortalece a testabilidade e reduz acoplamento com infraestrutura.

## Padroes de Projeto

### Facade

O jCompany trabalha naturalmente com Facade.

A solucao respeita esse padrao para expor operacoes da aplicacao sem acoplar tela diretamente a persistencia.

### DAO

O DAO encapsula acesso ao banco e consultas HQL.

Isso evita persistencia espalhada na camada de regra.

### Gateway

O Gateway isola integracao externa.

`MembroGateway` protege a regra de negocio contra detalhes de HTTP, URL, status code e serializacao.

### Service / Application Service

O `ProjetoAS` funciona como servico de aplicacao.

Ele centraliza validacoes e orquestra regras antes da persistencia.

### Template Method / Hooks

O jCompany usa hooks como:

- `antesPersistencia`;
- `excluiAntes`;
- `recuperaApos`;
- `gravaValidarAntes`;
- `editaApos`;
- `gravaApos`.

A solucao usa esses pontos de extensao sem quebrar o fluxo esperado do framework.

Conceitualmente, esse modelo e uma aplicacao clara do padrao **Template Method**.

No Template Method, uma classe base define o algoritmo principal e delega pontos especificos para metodos sobrescritos pelas subclasses.

No caso do jCompany, o framework controla o fluxo completo da operacao:

1. receber a requisicao da tela;
2. montar a entidade ou o VO;
3. aplicar validacoes;
4. chamar a camada de negocio;
5. executar persistencia;
6. atualizar mensagens;
7. devolver o resultado para o JSF.

O desenvolvedor nao reimplementa esse fluxo inteiro. Ele apenas especializa pontos de extensao.

Essa e uma decisao arquitetural importante porque reduz repeticao e padroniza o comportamento das telas corporativas.

Em vez de cada CRUD implementar manualmente gravacao, exclusao, recuperacao, mensagens, navegacao e tratamento de erro, o framework oferece um fluxo padrao e permite intervencoes controladas.

Do ponto de vista teorico, o jCompany combina varios conceitos:

- **Template Method**: fluxo principal definido na classe base, com hooks sobrescritos;
- **Inversion of Control**: o framework chama o codigo da aplicacao, nao o contrario;
- **Convention over Configuration**: nomes de pacotes, aliases, entidades e telas seguem convencoes;
- **Layered Architecture**: separacao entre controle, modelo, persistencia e dominio;
- **Front Controller / MVC**: centralizacao do fluxo web e delegacao para Actions;
- **Service Facade**: fachada para expor operacoes da aplicacao;
- **DAO**: isolamento do acesso a dados;
- **Metadata-driven development**: anotacoes e configuracoes definem comportamento padrao.

A ideia por tras desse desenho nao parece acidental.

O jCompany foi criado para acelerar sistemas administrativos corporativos, especialmente CRUDs com muitas telas, regras parecidas, navegacao padronizada e forte integracao com banco de dados.

Nesse contexto, faz sentido o framework oferecer um ciclo de vida fechado e previsivel.

A arquitetura privilegia:

- produtividade;
- padronizacao;
- manutencao por convencao;
- reaproveitamento de telas e componentes;
- reducao de codigo repetitivo;
- previsibilidade no comportamento dos formularios;
- alinhamento com sistemas corporativos transacionais.

Por isso, a solucao adotada respeita os hooks do framework em vez de contornar o jCompany por fora.

Quando foi necessario preparar dados antes de gravar, usamos `gravaValidarAntes`.

Quando foi necessario hidratar campos auxiliares apos recuperar um registro, usamos `recuperaApos`, `editaApos` e `gravaApos`.

Quando foi necessario aplicar regra antes da persistencia, usamos `antesPersistencia`.

Quando foi necessario bloquear exclusao, usamos `excluiAntes`.

Essa abordagem e arquiteturalmente defensavel porque preserva o contrato do framework.

Em sistemas legados com framework opinativo, tentar ignorar o ciclo de vida costuma gerar efeitos colaterais: perda de estado JSF, validacoes duplicadas, refresh indevido, inconsistencias entre tela e entidade e regras espalhadas.

A decisao correta foi inserir a customizacao nos pontos previstos pela arquitetura original.

Defesa resumida:

> O jCompany nao e apenas um conjunto de tags JSF. Ele define um ciclo de vida corporativo baseado em Template Method, inversao de controle, convencoes e camadas. A solucao respeitou esse modelo e posicionou cada customizacao no hook adequado, evitando quebrar o fluxo padrao do framework.

### DTO

DTOs isolam contrato externo da entidade local.

Exemplos:

- `MembroRespostaDTO`;
- `MembroCriacaoDTO`;
- `PortfolioResumoDTO`.

## Java Legado

O projeto demonstra capacidade de trabalhar com legado real, nao apenas com stack moderna.

Foram tratados pontos como:

- Java 8;
- JSF 1.2;
- Trinidad;
- Hibernate 3;
- Tomcat 7;
- Maven antigo;
- jCompany 5.5.6;
- configuracoes por convencao;
- ciclo de vida JSF;
- lazy loading;
- campos transientes;
- mestre-detalhe;
- hooks de Action e Manager;
- dependencias proprietarias antigas.

Isso e relevante porque muitos sistemas corporativos criticos ainda rodam em stacks semelhantes.

A solucao mostra capacidade de evoluir um legado de forma incremental, sem reescrever tudo e sem quebrar o funcionamento esperado do framework.

## Argumento Forte Sobre Legado

A abordagem nao tentou modernizar por vaidade.

Em legado, a melhor arquitetura nem sempre e a mais nova. A melhor arquitetura e a que reduz risco, respeita contratos existentes e permite evolucao incremental.

Por isso:

- mantivemos o jCompany onde ele e necessario;
- isolamos regras em classes testaveis;
- encapsulamos integracao externa;
- tornamos o build reproduzivel;
- adicionamos testes onde havia maior risco;
- evitamos reescrever o sistema inteiro.

Essa e uma postura madura para sistemas reais.

## Resumo Para Apresentacao

> A solucao foi construida respeitando a arquitetura do jCompany, mas aplicando boas praticas modernas onde fazia sentido. A tela e o ciclo JSF ficaram na camada web, as regras foram concentradas no AS, a persistencia ficou nos DAOs e a integracao externa foi isolada por Gateway. Isso permitiu criar testes automatizados para regras criticas sem depender da tela, do banco ou da API real. O projeto tambem foi preparado com Docker e Nexus local para garantir build e deploy reproduziveis, mesmo usando bibliotecas legadas. A principal decisao arquitetural foi evoluir o legado de forma incremental, segura e testavel, sem romper o funcionamento esperado do framework.

## Leitura Dos Codigos Por Camada

Esta secao serve como roteiro para explicar o codigo durante a apresentacao.

A ideia e mostrar que cada classe tem um papel claro dentro da arquitetura e que o fluxo respeita o ciclo natural do jCompany.

## Fluxo Geral Da Aplicacao

```text
Usuario
  |
  v
Tela JSF / XHTML
  |
  v
Action JSF
  |
  v
Hooks do jCompany
  |
  v
Manager / BO
  |
  v
Application Service / AS
  |
  +------------------+
  |                  |
  v                  v
DAO / Hibernate      Gateway REST
  |                  |
  v                  v
PostgreSQL           API externa / WireMock
```

O fluxo acima mostra uma decisao importante: a tela nao fala diretamente com banco, e a regra de negocio nao depende diretamente de JSF.

Cada camada delega para a proxima.

Isso preserva a arquitetura em camadas e facilita manutencao, teste e evolucao.

## Fluxo De Gravacao De Projeto

```text
F12 - Gravar
  |
  v
ProjetosAction.gravaValidarAntes()
  |
  v
ProjetosAction.preparaProjetoParaGravacao()
  |
  v
jCompany segue fluxo de gravacao
  |
  v
ProjetoManager.antesPersistencia()
  |
  v
ProjetoAS.validarStatusInicial()
ProjetoAS.validarDadosBasicos()
ProjetoAS.validarTransicaoStatus()
ProjetoAS.validarMembros()
ProjetoAS.validarGerenteResponsavel()
ProjetoAS.calcularEAtualizarRisco()
  |
  v
DAO / Hibernate persiste
  |
  v
ProjetosAction.gravaApos()
  |
  v
hidrata transientes para a tela
```

### `ProjetosAction.gravaValidarAntes`

Esse metodo fica na camada web.

Ele atua antes da validacao/gravação do jCompany.

Responsabilidades:

- capturar parametros da requisicao JSF;
- recuperar o id do gerente selecionado no vinculado manual;
- manter o campo auxiliar `gerenteResponsavelId`;
- manter o texto auxiliar `gerenteResponsavelNome`;
- chamar `preparaProjetoParaGravacao`;
- devolver o fluxo para o jCompany por meio de `super.gravaValidarAntes()`.

Defesa arquitetural:

> Este metodo nao aplica regra de negocio. Ele corrige e prepara o estado da entidade para o ciclo JSF/jCompany.

### `ProjetosAction.grava`

Esse metodo reforca a preparacao antes de chamar a gravacao padrao.

Responsabilidades:

- garantir que o projeto esteja preparado;
- chamar `super.grava()`;
- manter compatibilidade com o ciclo esperado do framework.

Defesa arquitetural:

> A sobrescrita existe para trabalhar dentro do fluxo do jCompany, nao para substituir a infraestrutura do framework.

### `ProjetosAction.gravaSimplesAntes`

Esse hook cobre o caminho de gravacao simples do jCompany.

Responsabilidades:

- aplicar a mesma preparacao do projeto;
- evitar diferenca de comportamento entre caminhos de gravacao.

Defesa arquitetural:

> Em framework legado, o mesmo botao pode acionar caminhos internos diferentes. Cobrir o hook correto evita comportamento inconsistente.

### `ProjetosAction.preparaProjetoParaGravacao`

Esse metodo garante o estado minimo esperado pela camada de negocio.

Responsabilidade principal:

- se o status estiver nulo, definir `StatusProjeto.EM_ANALISE`.

Defesa arquitetural:

> A Action prepara default de tela/estado inicial. A regra formal de status inicial continua no AS.

### `ProjetoManager.antesPersistencia`

Este e o ponto central do ciclo de gravacao na camada de modelo do jCompany.

Ele roda antes da persistencia efetiva.

Responsabilidades:

- converter o `PlcBaseVO` recebido pelo framework para `ProjetoEntity`;
- identificar se a operacao e inclusao ou alteracao;
- delegar todas as regras para o `ProjetoAS`;
- calcular risco antes da entidade ser persistida.

Sequencia aplicada:

```text
validarStatusInicial
validarDadosBasicos
validarTransicaoStatus
validarMembros
validarGerenteResponsavel
calcularEAtualizarRisco
```

Defesa arquitetural:

> O Manager nao implementa regra. Ele e o adaptador entre o ciclo de vida do jCompany e o Application Service.

## Ciclo Interno Do `Action.grava()`

A hierarquia real da tela de projetos e:

```text
ProjetosManAction
  |
  v
ProjetosAction
  |
  v
AppAction
  |
  v
PlcBaseJsfAction
```

O metodo `grava()` que escrevemos em `ProjetosAction` nao substitui o mecanismo de persistencia do jCompany.

Ele apenas participa do fluxo.

```text
ProjetosAction.grava()
  |
  |-- preparaProjetoParaGravacao()
  |
  v
super.grava()
  |
  v
PlcBaseJsfAction.grava()
```

### Sequencia Principal Do `PlcBaseJsfAction.grava()`

Em alto nivel, o `grava()` da classe base executa este fluxo:

```text
PlcBaseJsfAction.grava()
  |
  |-- registra evento de gravacao
  |-- limpa alertas de alteracao/exclusao
  |-- coloca entidade atual em atributos de request
  |-- monta PlcBaseContextVO
  |-- associa entidadeAnteriorPlc ao contexto
  |-- identifica a logica da tela
  |     exemplos:
  |       MESTRE_DETALHE
  |       MANTEM_DETALHE
  |       TABULAR
  |       CRUDTABULAR
  |
  |-- chama gravaValidarAntes()
  |
  |-- verifica exclusao de detalhes/arquivos
  |-- valida formulario
  |
  |-- se logica for TABULAR ou CRUDTABULAR:
  |       chama gravaTabular()
  |
  |-- senao:
  |       chama gravaSimples()
  |
  |-- emite mensagens de sucesso
  |-- atualiza modo da conversacao
  |-- clona entidade atual para entidadeAnteriorPlc
  |-- trata caixas de exclusao
  |-- retorna navegacao
```

O ponto importante e que os metodos chamados pela classe base sao polimorficos.

Quando `PlcBaseJsfAction.grava()` chama `gravaValidarAntes()`, quem executa e o override da nossa Action:

```text
PlcBaseJsfAction.grava()
  |
  v
ProjetosAction.gravaValidarAntes()
```

O mesmo vale para:

```text
PlcBaseJsfAction.gravaSimples()
  |
  v
ProjetosAction.gravaSimplesAntes()

PlcBaseJsfAction.grava()
  |
  v
ProjetosAction.gravaApos()
```

Isso e o padrao Template Method aplicado no fluxo real do framework.

### Sequencia Do `gravaSimples()`

Para a tela de projetos, que segue o modelo mestre-detalhe, o caminho relevante e o `gravaSimples()`.

```text
PlcBaseJsfAction.gravaSimples()
  |
  |-- monta contexto
  |-- executa validacaoProgramatica()
  |-- executa validacaoCardinalidade()
  |-- limpa detalhes conforme configuracao da tela
  |-- executa validacaoDuplicados()
  |-- executa validacao unificada/invariante
  |
  |-- chama gravaSimplesAntes()
  |     |
  |     v
  |   ProjetosAction.gravaSimplesAntes()
  |
  |-- chama gravaSimplesComplementaVOAntes()
  |-- compara detalhes quando houver configuracao de detalhe
  |
  |-- chama Facade.gravaObjeto(
  |       contexto,
  |       entidadePlc,
  |       entidadeAnteriorPlc
  |   )
  |
  |-- atualiza entidadePlc com o retorno da facade
  |-- guarda entidade na sessao
  |-- emite advertencias
  |-- chama gravaSimplesApos()
  |
  v
retorna true para PlcBaseJsfAction.grava()
```

Depois disso, o `grava()` principal segue para `gravaApos()`.

No nosso projeto:

```text
ProjetosAction.gravaApos()
  |
  |-- super.gravaApos()
  |-- hidrataTransientesMembros()
  |
  v
retorna navegacao
```

### Saida Para Camada De Modelo

Quando o jCompany chama `Facade.gravaObjeto(...)`, o fluxo sai da Action e entra no modelo:

```text
PlcBaseJsfAction.gravaSimples()
  |
  v
IPlcFacade.gravaObjeto(contexto, entidadeAtual, entidadeAnterior)
  |
  v
AppFacadeImpl / Facade jCompany
  |
  v
ProjetoManager
  |
  v
ProjetoManager.antesPersistencia()
  |
  v
ProjetoAS
  |
  v
DAO / Hibernate
```

Defesa:

> A Action nao grava diretamente. Ela prepara o estado da tela e participa dos hooks. A persistencia passa pela Facade, pelo Manager, pelo AS e pelo DAO. Isso preserva o desenho original do jCompany.

## Modo De Conversacao Do jCompany

O jCompany trabalha com um conceito de conversacao para manter o estado funcional da tela entre requisicoes JSF.

Em uma aplicacao JSF tradicional, cada submit/postback precisa reconstruir componentes, valores e estado.

O jCompany adiciona uma camada de controle para saber em que situacao a tela esta:

- inclusao;
- alteracao;
- consulta;
- mestre-detalhe;
- tabular;
- detalhe marcado para exclusao;
- entidade atual;
- entidade anterior;
- alertas de alteracao;
- estado de botoes.

Esse estado fica associado ao objeto de controle de conversacao, exposto em tela como `plcControleConversacao`.

Exemplos de uso nos XHTMLs:

```text
plcControleConversacao.modoPlc == 'alteracaoPlc'
plcControleConversacao.modoPlc == 'inclusaoPlc'
```

Ou seja, o modo de conversacao influencia a renderizacao da tela e a disponibilidade de comandos.

### Principais Estados

```text
inclusaoPlc
  |
  +-- tela esta criando um novo registro

alteracaoPlc
  |
  +-- tela esta editando um registro existente

consulta / pesquisa
  |
  +-- tela esta listando ou filtrando dados
```

No fluxo de gravacao, apos uma gravacao bem-sucedida, o jCompany coloca a conversacao em modo de alteracao:

```text
controleConversacaoPlc.setModoPlc("alteracaoPlc")
```

Isso faz sentido porque, depois de gravar um registro novo, ele deixa de ser uma inclusao pura e passa a ser um registro existente em manutencao.

### Entidade Atual E Entidade Anterior

Dois objetos sao importantes nesse ciclo:

```text
entidadePlc
  |
  +-- entidade atual da tela
  +-- contem valores preenchidos pelo usuario
  +-- e enviada para gravacao

entidadeAnteriorPlc
  |
  +-- snapshot anterior da entidade
  +-- usado para comparar alteracoes
  +-- usado para identificar inclusao vs alteracao
  +-- usado pelo Manager/AS em regras de transicao
```

Na gravacao, o jCompany monta o contexto:

```text
PlcBaseContextVO context = montaContextParam(entidadePlc, controleConversacaoPlc)
context.setVoAnterior(entidadeAnteriorPlc)
```

Depois de gravar com sucesso, ele clona a entidade atual e atualiza `entidadeAnteriorPlc`.

```text
entidadeAnteriorPlc = clone(entidadePlc)
```

Isso evita que, no proximo postback, o framework perca a referencia do estado anterior.

### Por Que Isso Importa Para Regras De Status

No `ProjetoManager.antesPersistencia`, a regra usa a diferenca entre entidade atual e anterior:

```text
ProjetoEntity projetoAtual = entidadeAtual
ProjetoEntity projetoAnterior = entidadeAnterior
```

Se `entidadeAnterior` for nula, o fluxo e tratado como inclusao.

Se existir, o fluxo e tratado como alteracao.

```text
boolean inclusao = (entidadeAnterior == null)
```

Para alteracao, conseguimos validar transicao de status:

```text
status anterior -> status novo
```

Isso depende diretamente do modo de conversacao e do snapshot mantido pelo jCompany.

### Conversacao E Mestre-Detalhe

Em telas mestre-detalhe, o modo de conversacao tambem ajuda o framework a controlar:

- colecao de detalhes;
- linhas novas;
- linhas alteradas;
- linhas marcadas para exclusao;
- validacao de duplicidade;
- cardinalidade;
- refresh apos gravar;
- caixas de exclusao.

Por isso, ao mexer em detalhe tabular ou vinculado manual, e importante respeitar o ciclo do framework.

Se o desenvolvedor tenta contornar o modo de conversacao, podem aparecer problemas como:

- detalhe sumindo apos postback;
- entidade anterior desatualizada;
- botao errado aparecendo;
- registro novo tratado como alteracao;
- alteracao tratada como inclusao;
- exclusao de detalhe afetando mestre;
- perda de texto em campos transientes;
- validacao de duplicidade incorreta.

### Conversacao E Hidratação Dos Transientes

No nosso caso, os campos auxiliares:

- `gerenteResponsavelId`;
- `gerenteResponsavelNome`;
- `membroId`;
- `membroNome`;

nao sao persistidos diretamente como colunas.

Eles existem para ajudar o JSF e o vinculado manual.

Como o jCompany reconstrói parte do estado da tela durante postbacks, foi necessario hidratar esses campos em hooks adequados:

```text
ProjetoManager.recuperaApos()
ProjetosAction.editaApos()
ProjetosAction.gravaApos()
```

Defesa:

> A hidratacao foi colocada nos hooks de recuperacao e pos-gravacao porque o estado conversacional do jCompany pode reconstruir a entidade exibida. O objetivo e garantir que a tela receba os textos auxiliares depois que o framework conclui sua parte do ciclo.

### Conversacao Como Unidade Funcional

Uma forma simples de explicar:

```text
Request HTTP
  |
  v
JSF restaura arvore de componentes
  |
  v
jCompany restaura controle de conversacao
  |
  v
Action manipula entidadePlc
  |
  v
Manager/AS valida e persiste
  |
  v
jCompany atualiza modoPlc e entidadeAnteriorPlc
  |
  v
JSF renderiza resposta
```

Ou seja, a conversacao funciona como uma memoria funcional da tela.

Ela nao e apenas sessao HTTP bruta.

Ela representa o estado da colaboracao jCompany: qual tela, qual entidade, qual modo, qual comportamento e quais comandos fazem sentido naquele momento.

### Defesa Para Apresentacao

> O modo de conversacao do jCompany e um mecanismo de estado da colaboracao. Ele permite que o framework controle se a tela esta em inclusao, alteracao ou consulta, mantenha a entidade atual, preserve uma copia anterior para comparacao e ajuste botoes, validacoes e navegacao. Na solucao, respeitamos esse mecanismo em vez de bypassar o framework. Por isso usamos os hooks corretos para preparar dados antes da gravacao, validar no Manager/AS e reidratar campos auxiliares depois de recuperar ou gravar.

## Padrao VO E Relacao Com Beans Do JSF

O jCompany usa fortemente o conceito de VO, principalmente por meio da classe base `PlcBaseVO`.

Na arquitetura original do framework, o VO representa o objeto trafegado entre camadas e manipulado pelo ciclo de tela.

Em muitos sistemas jCompany, esse VO pode tambem ser a propria entidade persistente.

No nosso projeto, as entidades de dominio herdam de uma base comum que, por sua vez, esta alinhada com `PlcBaseVO`.

Exemplos:

```text
PlcBaseVO
  |
  v
AppBaseEntity
  |
  +-- Projeto
  |     |
  |     v
  |   ProjetoEntity
  |
  +-- ProjetoMembro
  |     |
  |     v
  |   ProjetoMembroEntity
  |
  +-- Membro
        |
        v
      MembroEntity
```

Isso mostra uma caracteristica comum em frameworks corporativos legados: o mesmo objeto pode cumprir dois papeis.

Ele e:

- entidade persistente para Hibernate/JPA;
- objeto de tela para JSF/jCompany;
- VO trafegado entre Action, Facade, Manager e DAO.

### Por Que O jCompany Usa VO

O uso de VO facilita o framework a padronizar operacoes como:

- criar novo registro;
- recuperar registro;
- alterar registro;
- excluir registro;
- comparar entidade atual com anterior;
- validar duplicidade;
- controlar detalhes;
- clonar estado da tela;
- trafegar dados pela Facade;
- montar contexto de gravacao.

O framework consegue tratar objetos de forma generica porque todos seguem uma base comum.

### VO No Fluxo Da Tela

No JSF/jCompany, a tela nao manipula diretamente um objeto solto criado manualmente.

Ela trabalha com objetos expostos pelo controle da Action.

No caso da entidade principal, o objeto central e:

```text
entidadePlc
```

Esse objeto representa o VO/entidade atual da tela.

Fluxo simplificado:

```text
JSF input
  |
  v
binding / Expression Language
  |
  v
plcEntidade
  |
  v
Action.entidadePlc
  |
  v
ProjetoEntity
```

Na tela, expressoes como:

```text
#{plcEntidade.nome}
#{plcEntidade.status}
#{plcEntidade.membros}
```

apontam para propriedades da entidade atual mantida pelo jCompany.

Assim, quando o usuario preenche a tela, o JSF popula o objeto que o jCompany guarda como `entidadePlc`.

Depois, esse objeto segue para a gravacao.

### Bean JSF E Action

No JSF, uma Action funciona como managed bean/backing bean da tela.

Ela e o objeto que recebe eventos da interface:

- clique em gravar;
- abrir;
- novo;
- pesquisar;
- adicionar detalhe;
- selecionar registro;
- excluir.

No jCompany, essa Action herda de `PlcBaseJsfAction`.

```text
Tela JSF
  |
  v
Managed Bean / Action
  |
  v
PlcBaseJsfAction
```

No nosso projeto:

```text
ProjetosManAction
  |
  v
ProjetosAction
  |
  v
AppAction
  |
  v
PlcBaseJsfAction
```

A Action possui acesso ao estado controlado pelo framework:

```text
entidadePlc
entidadeAnteriorPlc
controleConversacaoPlc
contextHelperPlc
logicaItensPlc
```

Esses campos formam a ponte entre JSF e jCompany.

### Relacao Entre JSF, Bean E VO

```text
Usuario digita no formulario
  |
  v
JSF processa postback
  |
  v
Atualiza propriedades do VO
  |
  v
VO fica em entidadePlc
  |
  v
Action executa hook
  |
  v
Facade / Manager / AS recebem o VO
```

Ou seja:

- o JSF atualiza os valores;
- a Action coordena eventos;
- o jCompany guarda o objeto em `entidadePlc`;
- a Facade trafega esse VO;
- o Manager e o AS aplicam regra;
- o DAO persiste a entidade.

### `entidadeAnteriorPlc` Como Snapshot

Outro ponto importante e o `entidadeAnteriorPlc`.

Ele funciona como uma copia anterior do VO.

Uso:

- comparar alteracoes;
- identificar se e inclusao ou alteracao;
- validar transicao de status;
- manter consistencia entre postbacks;
- permitir que o framework detecte mudancas.

Fluxo:

```text
ao abrir registro:
  entidadePlc = ProjetoEntity recuperado
  entidadeAnteriorPlc = clone de ProjetoEntity

ao alterar campos:
  entidadePlc muda
  entidadeAnteriorPlc preserva estado anterior

ao gravar:
  Manager recebe os dois
  AS valida atual vs anterior

apos gravar:
  entidadeAnteriorPlc = clone da entidade atual
```

No nosso caso, isso e importante para:

```text
validarTransicaoStatus(anterior.getStatus(), projeto.getStatus())
```

### VO E Mestre-Detalhe

No mestre-detalhe, o VO principal carrega uma colecao de detalhes.

```text
ProjetoEntity
  |
  v
List<ProjetoMembro>
```

Na tela, o JSF manipula essa colecao.

Quando o usuario adiciona uma linha no detalhe:

```text
ProjetosAction.adicionaMembro()
  |
  v
ProjetoEntity.getMembros().add(new ProjetoMembroEntity())
```

A nova linha passa a fazer parte do VO principal.

Depois, no postback de gravacao, o jCompany envia o grafo inteiro:

```text
ProjetoEntity
  |
  +-- dados do projeto
  +-- gerente responsavel
  +-- lista de membros
```

Isso explica por que tivemos que cuidar bem de:

- campos transientes;
- duplicidade de detalhes;
- `equals()` e `hashCode()`;
- `@PlcBusinessKey`;
- `propReferenciaDesprezar`;
- hidratacao apos recuperar/gravar.

### Campos Transientes Como Apoio De Tela

Campos como:

```text
gerenteResponsavelId
gerenteResponsavelNome
membroId
membroNome
```

nao sao a regra principal de persistencia.

Eles existem para apoiar o JSF e o componente visual de vinculado.

O relacionamento real continua sendo:

```text
ProjetoEntity.gerenteResponsavel -> MembroEntity
ProjetoMembroEntity.membro       -> MembroEntity
```

Mas a tela precisa exibir id/nome e transportar esses valores entre postbacks.

Por isso os campos auxiliares foram marcados com `@Transient` da JPA, e nao com a keyword Java `transient`.

Defesa:

> `@Transient` informa ao Hibernate para nao persistir o campo, mas permite que o JSF mantenha o valor no ciclo de tela. A keyword `transient` do Java poderia apagar o valor durante serializacao/view state.

### Relacao Com Managed Beans Modernos

Em JSF moderno, seria comum criar um backing bean explicito:

```text
ProjetoBean
  |
  +-- ProjetoDTO projeto
  +-- salvar()
  +-- abrir()
  +-- adicionarMembro()
```

No jCompany, parte desse papel ja vem pronto em `PlcBaseJsfAction`.

O framework oferece:

- bean base;
- entidade atual;
- contexto;
- navegacao;
- validacoes;
- hooks;
- integracao com Facade;
- controle de conversacao.

Entao, em vez de criar um bean do zero, a solucao especializa a Action:

```text
ProjetosAction extends AppAction extends PlcBaseJsfAction
```

Defesa:

> No jCompany, a Action e o backing bean especializado da tela, e o VO/entidade e o modelo manipulado por esse bean. A solucao respeitou esse desenho em vez de criar um segundo modelo paralelo.

### Vantagens E Riscos Do Padrao VO No Legado

Vantagens:

- reduz codigo repetitivo;
- facilita CRUD generico;
- simplifica trafego entre camadas;
- permite convencoes fortes;
- facilita componentes jCompany;
- integra tela, facade e persistencia com menos codigo manual.

Riscos:

- maior acoplamento entre tela e entidade;
- campos auxiliares podem poluir entidade;
- ciclo JSF pode interferir no estado do objeto;
- detalhes exigem cuidado com equals/hashCode;
- lazy loading pode afetar renderizacao;
- alteracoes de tela podem impactar persistencia.

A solucao adotada mitigou esses riscos com:

- regras no AS;
- gateway para integracao;
- calculadora separada;
- hidratacao em hooks corretos;
- testes unitarios;
- imports e codigo mais legiveis;
- uso de `@Transient` para campos de apoio visual.

### Defesa Para Apresentacao

> O jCompany usa um modelo baseado em VO, em que a entidade trafegada pelo framework tambem e o objeto manipulado pela tela JSF. A Action funciona como backing bean especializado, mantendo `entidadePlc`, `entidadeAnteriorPlc` e o controle de conversacao. A solucao respeitou esse modelo: a tela manipula o VO, a Action adapta o estado visual, o Manager recebe o VO no ciclo de persistencia e o AS aplica as regras. Onde havia risco de acoplamento, isolamos regra, integracao e calculo em classes testaveis.

## Fluxo De Regras No `ProjetoAS`

O `ProjetoAS` e o principal ponto de regra de negocio de projeto.

Ele concentra validacoes de consistencia, mas delega calculos puros e acesso externo para componentes especializados.

### `validarStatusInicial`

Garante que um projeto novo comece em `EM_ANALISE`.

Regra:

```text
se inclusao == true
e status != EM_ANALISE
entao erro
```

Defesa:

> O status inicial e regra de negocio, nao regra de tela. Por isso fica no AS.

### `validarTransicaoStatus`

Valida mudanca de status usando o enum `StatusProjeto`.

Fluxo:

```text
status atual + novo status
  |
  v
StatusProjeto.podeMudarPara(novo)
  |
  +-- true  -> permite
  +-- false -> bloqueia
```

Defesa:

> A regra de transicao foi colocada no enum porque pertence ao proprio conceito de status. O AS apenas orquestra a validacao.

### `validarExclusao`

Bloqueia exclusao de projetos que ja entraram em fases operacionais relevantes.

Status bloqueados:

- `INICIADO`;
- `EM_ANDAMENTO`;
- `ENCERRADO`.

Defesa:

> A exclusao nao e apenas operacao CRUD. Ela tem impacto de negocio e precisa passar pela camada de regra.

### `validarDadosBasicos`

Valida consistencia basica do projeto.

Regras:

- orcamento, quando informado, deve ser positivo;
- previsao de termino nao pode ser anterior ao inicio;
- projeto encerrado precisa de data real de termino;
- data real de termino nao pode ser anterior ao inicio.

Defesa:

> Essas validacoes protegem integridade sem depender de validacao visual ou JavaScript.

### `validarMembros`

Este metodo concentra as regras da equipe do projeto.

Fluxo simplificado:

```text
lista de membros
  |
  +-- vazia? -> erro
  |
  v
para cada membro nao marcado para exclusao:
  |
  +-- membro nulo? -> erro
  +-- membro sem id? -> erro
  +-- busca membro na API pelo Gateway
  +-- papel nulo? -> erro
  +-- atribuicao diferente de FUNCIONARIO? -> erro
  +-- membro inativo? -> erro
  +-- membro repetido? -> erro
  +-- membro ja esta em 3 projetos ativos? -> erro
  |
  v
conta membros ativos
  |
  +-- menor que 1 ou maior que 10? -> erro
  |
  v
retorna ids ativos da equipe
```

Regras aplicadas:

- projeto precisa ter pelo menos 1 membro ativo;
- projeto pode ter no maximo 10 membros ativos;
- membro deve existir;
- membro deve estar previamente cadastrado;
- membro precisa ser validado pela API externa;
- membro da equipe precisa ter atribuicao `FUNCIONARIO`;
- membro precisa estar ativo;
- nao pode repetir membro no mesmo projeto;
- membro nao pode participar de 3 ou mais projetos ativos.

Defesa:

> O metodo protege a consistencia da equipe antes de persistir. A tela pode ajudar o usuario, mas a regra definitiva fica no backend.

### `contaProjetosAtivosPorMembro`

Esse metodo delega ao DAO a contagem de projetos ativos de um membro.

Ele foi isolado como metodo protegido para permitir teste unitario sem instanciar o DAO legado.

Defesa:

> A regra continua no AS, a consulta continua no DAO, e o teste consegue substituir o ponto de persistencia sem carregar infraestrutura do jCompany.

### `validarGerenteResponsavel`

Valida a consistencia do gerente.

Fluxo:

```text
gerente responsavel
  |
  +-- nulo? -> erro
  |
  v
buscar gerente na API via MembroGateway
  |
  +-- nao encontrado? -> erro
  +-- atribuicao != GERENTE? -> erro
  +-- gerente inativo? -> erro
  |
  v
permite gravacao
```

Regras:

- gerente e obrigatorio;
- gerente precisa existir na API externa;
- gerente precisa ter atribuicao `GERENTE`;
- gerente precisa estar ativo;
- gerente nao precisa fazer parte da colecao de funcionarios do projeto.

Defesa:

> A regra impede um gerente meramente textual ou inconsistente. Ele precisa existir, ter atribuicao correta e estar vinculado ao projeto pelo relacionamento proprio `gerenteResponsavel`, sem duplicar esse vinculo dentro da equipe operacional.

### Correcao Da Contradicao Gerente X Equipe

Foi identificado um conflito entre duas regras aparentemente corretas quando avaliadas isoladamente:

```text
Equipe
  |
  +-- aceita somente membros com atribuicao FUNCIONARIO

Gerente responsavel
  |
  +-- exige membro com atribuicao GERENTE
  +-- antes tambem exigia estar dentro da equipe
```

O resultado era uma contradicao:

```text
para estar na equipe  -> precisa ser FUNCIONARIO
para ser gerente      -> precisa ser GERENTE
```

Como a API externa fornece uma unica atribuicao por membro, o mesmo cadastro nao consegue ser simultaneamente `FUNCIONARIO` e `GERENTE`.

A solucao adotada foi tratar os dois relacionamentos como conceitos diferentes:

```text
Projeto
  |
  +-- gerenteResponsavel : membro com atribuicao GERENTE
  |
  +-- membros[]          : equipe 1..10 com atribuicao FUNCIONARIO
```

Consequencias da decisao:

- a equipe continua restrita a funcionarios;
- o gerente continua restrito a gerente;
- o gerente nao entra no limite de 1 a 10 membros;
- o gerente nao precisa ser duplicado no detalhe;
- nao houve alteracao de banco ou entidade;
- a assinatura de `validarGerenteResponsavel` ficou menor e menos acoplada.

Defesa:

> A correcao nao enfraqueceu regra de negocio. Ela removeu uma dependencia indevida entre dois relacionamentos diferentes. O teste de regressao agora valida o fluxo completo: gerente `GERENTE` separado e equipe `FUNCIONARIO`.

### `calcularEAtualizarRisco`

Esse metodo orquestra o calculo de risco.

Fluxo:

```text
ProjetoEntity
  |
  v
DadosRiscoProjeto
  |
  v
CalculadoraRiscoProjeto.calcular()
  |
  v
projeto.setRisco(...)
```

Defesa:

> O AS continua sendo o ponto oficial da regra no jCompany. A calculadora apenas encapsula a regra pura para melhorar testabilidade.

### `recuperarPortfolio`

Monta um resumo gerencial do portifolio.

Delegacoes ao DAO:

- `quantidadePorStatus`;
- `totalOrcadoPorStatus`;
- `recuperarEncerrados`;
- `totalMembrosUnicos`.

Depois calcula a media de dias dos projetos encerrados.

Defesa:

> O AS orquestra os dados do portifolio; o DAO busca agregacoes; o calculo derivado fica na regra de aplicacao.

## Design Patterns No Manager

O `ProjetoManager` no jCompany nao representa apenas uma classe utilitaria.

Ele participa diretamente do desenho arquitetural do framework.

Na pratica, ele combina alguns padroes.

### Application Service / Business Service

O Manager funciona como uma camada de servico de negocio integrada ao jCompany.

Ele recebe eventos do ciclo do framework e coordena o que precisa acontecer antes ou depois da persistencia.

No nosso projeto, o `ProjetoManager` nao concentra as regras em si.

Ele delega para o `ProjetoAS`.

```text
ProjetoManager
  |
  v
ProjetoAS
```

Defesa:

> O Manager atua como ponto de entrada da camada de negocio no ciclo do jCompany, mas a regra especifica fica no AS para manter coesao e testabilidade.

### Template Method

O Manager participa do Template Method definido em `PlcBaseBO`.

A classe base controla o algoritmo de inclusao, alteracao, exclusao e recuperacao.

O Manager sobrescreve hooks especificos.

Exemplos:

```text
PlcBaseBO
  |
  +-- antesPersistencia(...)
  +-- excluiAntes(...)
  +-- recuperaApos(...)
```

No nosso projeto:

```text
ProjetoManager.antesPersistencia()
ProjetoManager.excluiAntes()
ProjetoManager.recuperaApos()
```

Fluxo:

```text
PlcBaseBO.altera/inclui/exclui/recupera
  |
  v
hook sobrescrito no ProjetoManager
  |
  v
ProjetoAS / hidratacao / validacao
```

Defesa:

> O framework define o fluxo principal e o Manager especializa pontos de extensao. Isso e Template Method aplicado na camada de modelo.

### Adapter

O Manager tambem pode ser defendido como Adapter.

Ele recebe uma API generica do jCompany:

```text
PlcBaseVO entidadeAtual
PlcBaseVO entidadeAnterior
String modoGravacao
```

E adapta isso para chamadas especificas de negocio:

```text
validarStatusInicial
validarDadosBasicos
validarTransicaoStatus
validarMembros
validarGerenteResponsavel
calcularEAtualizarRisco
```

Defesa:

> O Manager adapta o contrato generico do framework para a linguagem especifica do dominio de projetos.

### Coordinator / Mediator

O Manager tambem atua como coordenador entre infraestrutura e regra.

```text
Facade jCompany
  |
  v
ProjetoManager
  |
  v
ProjetoAS
  |
  +-- CalculadoraRiscoProjeto
  +-- MembroGateway
  +-- ProjetoDAO
```

Ele nao deve fazer trabalho de tela e tambem nao deve conter consultas complexas.

Seu papel e coordenar a chamada correta no momento correto do ciclo.

Defesa:

> O Manager reduz o acoplamento entre o framework e as regras especificas, funcionando como coordenador da operacao de negocio.

### Resumo Para Apresentacao

> O Manager no jCompany participa do Template Method da classe base `PlcBaseBO`, atuando como um Business/Application Service integrado ao framework. No nosso desenho, ele tambem funciona como Adapter e Coordinator: recebe o fluxo generico do jCompany baseado em `PlcBaseVO` e delega para o `ProjetoAS`, que contem as regras especificas da aplicacao. Isso evita colocar regra na Action e mantem a persistencia alinhada ao ciclo oficial do framework.

## Camada De Visao

A camada de visao foi um dos pontos mais sensiveis do projeto porque o jCompany usa JSF antigo, Trinidad, componentes proprios e CSS legado.

A solucao precisou equilibrar dois objetivos:

- respeitar o ciclo e os componentes do jCompany;
- modernizar a experiencia visual sem quebrar o framework.

### Estrutura Da Visao

Na pratica, a tela e formada por:

```text
XHTML jCompany / JSF
  |
  +-- tags plcf
  +-- templates do framework
  +-- includes por convencao
  +-- Action como backing bean
  +-- entidade exposta como plcEntidade
  +-- CSS moderno sobrescrevendo legado
  +-- JavaScript pontual para vinculados/popups
```

O JSF renderiza a tela a partir dos componentes e o jCompany injeta comportamento padrao de CRUD, botoes, mensagens, navegacao e estado de conversacao.

### Por Que A Visao Foi Complexa

O jCompany 5.5.6 foi desenhado para navegadores e padroes visuais antigos.

Ele traz:

- tabelas HTML;
- classes CSS antigas;
- componentes JSF com markup gerado;
- estilos herdados de jQuery UI;
- comportamento proprio para modais;
- tags `plcf`;
- dependencia forte de ids gerados pelo JSF.

Ao aplicar visual moderno, nao bastava incluir Bootstrap e esperar que tudo funcionasse.

Era necessario entender como o framework renderizava cada componente.

### Uso De Bootstrap

O Bootstrap foi usado como camada visual de apoio.

Ele ajudou em:

- grid responsivo;
- espacamento;
- formularios;
- botoes;
- containers;
- alinhamento;
- visual mais moderno.

Mas a aplicacao nao virou uma aplicacao Bootstrap pura.

A estrutura continua sendo JSF/jCompany.

Defesa:

> O Bootstrap foi usado como camada de apresentacao, nao como substituto do framework. O fluxo, os componentes e o ciclo de tela continuam sendo do jCompany.

### Estrategia Para Conviver Bootstrap E jCompany

A estrategia foi criar CSS especifico da aplicacao:

```text
jcompany-modern.css
```

Esse CSS atua como uma camada de compatibilidade entre o markup antigo e o visual novo.

Ele faz:

- normalizacao de containers;
- ajuste de formularios;
- padronizacao de botoes;
- correcao de tabs;
- alinhamento de campos;
- ajuste de modais;
- correcao de classes antigas do jQuery UI;
- responsividade.

O cuidado principal foi evitar alterar o comportamento do componente.

Mudamos apresentacao, nao o ciclo funcional.

### O Vinculado Fora Do Padrao

O componente nativo de vinculado do jCompany era rigido e dependia de convencoes internas.

Na tela de projetos, havia uma necessidade especifica:

- selecionar gerente;
- selecionar membros no detalhe;
- transportar id e nome;
- exibir o nome na tela;
- manter o valor apos postback;
- funcionar em mestre-detalhe;
- nao quebrar o layout moderno.

Por isso foi adotado um vinculado manual.

Estrutura conceitual:

```text
campo hidden com ID
  +
input texto com nome
  +
botao de popup
  |
  v
tela de selecao
  |
  v
retorna id/nome para a tela pai
```

No mestre:

```text
gerenteResponsavelId
gerenteResponsavelNome
```

No detalhe:

```text
membroId
membroNome
```

### Por Que Usar Campos Auxiliares

O relacionamento real de dominio e:

```text
ProjetoEntity.gerenteResponsavel -> MembroEntity
ProjetoMembroEntity.membro       -> MembroEntity
```

Mas a tela precisa manipular valores simples:

```text
id
nome
```

Isso e especialmente importante em JSF legado, onde o postback e o estado da arvore de componentes podem reconstruir parcialmente os objetos.

Por isso foram criados campos auxiliares transientes.

Eles nao substituem o relacionamento real.

Eles ajudam a camada de visao.

Defesa:

> Os campos auxiliares existem para adaptar o componente visual e o ciclo JSF. A persistencia continua baseada no relacionamento com `MembroEntity`.

### Por Que Usar `@Transient`

Foi usado `@Transient` da JPA para indicar que os campos auxiliares nao devem virar coluna no banco.

Mas eles continuam existindo no objeto durante o ciclo do JSF.

Isso e diferente da keyword Java `transient`.

```text
@Transient
  |
  +-- Hibernate ignora
  +-- JSF ainda consegue usar

transient
  |
  +-- Java pode descartar em serializacao
  +-- risco de perder valor no view state/postback
```

Defesa:

> `@Transient` preserva o valor para a tela e evita persistencia indevida. A keyword `transient` poderia causar perda de estado em postback.

### Funcionamento Do Popup De Selecao

Fluxo:

```text
Usuario clica no botao do vinculado
  |
  v
abre popup de selecao de membros
  |
  v
MembrosSelAction.pesquisaAntes()
  |
  v
sincroniza membros externos
  |
  v
carrega membros locais filtrados
  |
  v
usuario seleciona registro
  |
  v
JavaScript retorna id/nome para a tela pai
  |
  v
campos auxiliares sao preenchidos
```

O popup foi mantido dentro do padrao de tela do jCompany, mas com ajustes de CSS para corrigir problemas visuais.

### Vinculado No Mestre

No mestre, o gerente responsavel usa:

```text
gerenteResponsavelId
gerenteResponsavelNome
```

No momento da gravacao, `ProjetosAction.gravaValidarAntes()` recupera os parametros da request e atualiza o objeto.

```text
request
  |
  v
gravaValidarAntes()
  |
  v
ProjetoEntity.setGerenteResponsavelId(...)
ProjetoEntity.setGerenteResponsavelNome(...)
```

Isso garante que o dado selecionado visualmente chegue corretamente na entidade antes do jCompany chamar a persistencia.

### Vinculado No Detalhe

No detalhe, cada linha possui seu proprio membro.

```text
ProjetoEntity
  |
  v
List<ProjetoMembro>
  |
  +-- membroId
  +-- membroNome
  +-- papel
```

O desafio maior foi que o detalhe e uma colecao dentro de uma tela JSF.

Isso exigiu cuidado com:

- ids gerados;
- postback;
- validacao de duplicidade;
- campos transientes;
- layout do input e botao;
- preservacao do texto apos gravar/abrir.

### Layout Do Vinculado

O jCompany renderiza alguns inputs dentro de wrappers e spans proprios.

Por isso, para alinhar o input e o botao do vinculado, foi necessario criar uma classe especifica:

```text
webprojetos-vinculado-field
```

Ela controla:

- largura do input;
- largura do botao;
- alinhamento em grid;
- bordas;
- espacamento;
- comportamento no mestre;
- comportamento no detalhe.

Defesa:

> O CSS foi aplicado no wrapper do componente customizado, evitando mudanca global que pudesse quebrar outros campos do jCompany.

### Correcao Visual Dos Modais

Um dos problemas encontrados foi o fundo preto ou comportamento visual incorreto nos popups/modais.

Isso ocorreu por conflito entre estilos antigos do jCompany/jQuery UI e navegadores modernos.

A solucao foi sobrescrever classes especificas no CSS moderno, mantendo o modal funcional.

Defesa:

> Em legado, modernizar visual exige identificar exatamente quais classes antigas afetam o componente e sobrescrever de forma localizada.

### O Que Nao Foi Feito Na Visao

Nao foi feita uma reescrita completa da tela em frontend moderno.

Nao foi introduzido Angular, React ou Vue.

Nao foi removido o ciclo JSF.

Isso foi proposital.

Defesa:

> O objetivo era modernizar a experiencia e corrigir usabilidade sem romper o contrato do jCompany. Uma reescrita completa da visao aumentaria muito o risco e fugiria do escopo do legado.

### Defesa Para Apresentacao

> A camada de visao foi modernizada com cuidado. O Bootstrap e o CSS customizado foram usados como camada visual, mas o ciclo JSF/jCompany foi preservado. O vinculado nativo foi substituido por uma abordagem manual porque a tela precisava transportar id e nome em mestre-detalhe sem quebrar postback e sem perder estado. Para isso, usamos campos auxiliares com `@Transient`, hooks de hidratacao e CSS localizado. A decisao preserva o legado, melhora a experiencia e reduz risco de regressao.

## Fluxo Da Calculadora De Risco

Classes envolvidas:

- `ProjetoAS`;
- `DadosRiscoProjeto`;
- `CalculadoraRiscoProjeto`;
- `RiscoProjeto`.

Fluxo:

```text
orcamento + dataInicio + previsaoTermino
  |
  v
DadosRiscoProjeto
  |
  v
CalculadoraRiscoProjeto.validar()
  |
  +-- dados invalidos -> IllegalArgumentException
  |
  v
ehAltoRisco?
  |
  +-- sim -> ALTO
  |
  v
ehMedioRisco?
  |
  +-- sim -> MEDIO
  |
  v
BAIXO
```

Regras:

- `ALTO`: orcamento maior que 500 mil ou prazo maior que 6 meses;
- `MEDIO`: orcamento maior que 100 mil ou prazo maior que 3 meses;
- `BAIXO`: demais casos.

Defesa:

> A calculadora e uma classe pequena, deterministica e testavel. Ela nao conhece jCompany, DAO, JSF ou banco.

## Fluxo De Abertura / Recuperacao

```text
F8 - Abrir / selecao de registro
  |
  v
jCompany recupera entidade
  |
  v
ProjetoManager.recuperaApos()
  |
  v
hidrata nomes transientes no escopo transacional
  |
  v
ProjetosAction.editaApos()
  |
  v
reforca hidratacao para renderizacao JSF
```

### `ProjetoManager.recuperaApos`

Este hook roda depois que o jCompany recupera a entidade no modelo.

Responsabilidades:

- copiar nome do gerente real para `gerenteResponsavelNome`;
- percorrer membros do detalhe;
- copiar nome do membro real para `membroNome`;
- fazer isso ainda no escopo transacional, reduzindo risco de problema com lazy loading.

Defesa:

> Como a tela usa campos auxiliares para exibir vinculados, a hidratacao precisa ocorrer depois da recuperacao e antes da renderizacao.

### `ProjetosAction.editaApos`

Este hook roda na Action depois da edicao/abertura.

Responsabilidades:

- chamar o fluxo padrao do jCompany;
- reforcar a hidratacao dos transientes;
- garantir que o JSF tenha os nomes visiveis para renderizar.

Defesa:

> A hidratacao em Action cobre a ultima etapa do ciclo JSF, onde o framework pode reconstruir estado de tela.

### `ProjetosAction.gravaApos`

Este hook roda apos gravar.

Responsabilidades:

- chamar `super.gravaApos()`;
- reidratar nomes transientes;
- evitar que a tela perca o texto dos vinculados depois do postback.

Defesa:

> A gravacao no jCompany pode reconstruir a entidade exibida. O hook garante consistencia visual apos persistir.

## Fluxo De Inclusao De Membro No Detalhe

```text
Usuario clica para adicionar membro
  |
  v
ProjetosAction.adicionaMembro()
  |
  +-- se lista de membros nula, cria ArrayList
  |
  v
cria ProjetoMembroEntity
  |
  v
seta projeto mestre no detalhe
  |
  v
adiciona detalhe na lista
  |
  v
retorna mesma pagina
```

Defesa:

> A Action cria apenas a linha vazia do detalhe. A validade da linha sera decidida pela regra no AS antes da persistencia.

## Fluxo De Exclusao

```text
Usuario solicita exclusao
  |
  v
jCompany dispara hook de exclusao
  |
  v
ProjetoManager.excluiAntes()
  |
  v
ProjetoAS.validarExclusao()
  |
  +-- status bloqueado -> erro
  +-- status permitido -> segue exclusao
```

Defesa:

> A exclusao passa por regra de negocio no backend, impedindo que um projeto em fase sensivel seja removido apenas por acao de tela.

## Fluxo De Selecao De Membros

```text
Tela de selecao de membros
  |
  v
MembrosSelAction.pesquisaAntes()
  |
  v
atualiza filtro de atribuicao
  |
  v
IAppFacade.listarMembrosSincronizados()
  |
  v
MembroService.listarTodosESincronizar()
  |
  v
MembroGateway.listarTodos()
  |
  v
sincroniza espelho local
  |
  v
MembrosSelAction.pesquisarMembrosLocais()
  |
  v
exibe lista filtrada no popup
```

### `MembrosSelAction.pesquisaAntes`

Este hook intercepta a pesquisa da tela de selecao.

Responsabilidades:

- atualizar a atribuicao solicitada pela tela;
- chamar a facade para sincronizar membros externos;
- carregar membros locais do banco;
- preencher manualmente os itens da selecao;
- retornar `false` para controlar a pesquisa customizada.

Defesa:

> A tela de selecao usa fonte externa sincronizada com espelho local. Por isso, a pesquisa padrao do jCompany foi substituida por um fluxo controlado.

### `MembroService.listarTodosESincronizar`

Responsabilidades:

- chamar `MembroGateway.listarTodos()`;
- percorrer DTOs retornados;
- sincronizar cada membro com a tabela local.

Defesa:

> O servico separa a fonte oficial externa do espelho local usado pelo jCompany/Hibernate.

### `MembroMapper`

Responsabilidade:

- converter dados do DTO externo para `MembroEntity`.

Defesa:

> O mapper evita espalhar conversao de campos em Action, Facade ou DAO.

## Fluxo De Persistencia

### `ProjetoDAO.contaProjetosAtivosPorMembro`

Consulta quantos projetos ativos um membro possui, ignorando o projeto atual quando for alteracao.

Regras da consulta:

- conta projetos distintos;
- filtra pelo membro;
- ignora `ENCERRADO`;
- ignora `CANCELADO`;
- ignora o projeto atual quando houver id.

Defesa:

> A regra de limite fica no AS, mas a consulta especializada pertence ao DAO.

### `ProjetoDAO.quantidadePorStatus`

Agrupa projetos por status.

Usado no resumo de portifolio.

### `ProjetoDAO.totalOrcadoPorStatus`

Soma orcamentos agrupados por status.

Usado no resumo financeiro do portifolio.

### `ProjetoDAO.recuperarEncerrados`

Recupera projetos encerrados para calculo de media de duracao.

### `ProjetoDAO.totalMembrosUnicos`

Conta membros distintos vinculados a projetos.

Defesa geral do DAO:

> O DAO contem consultas e agregacoes. Ele nao decide regra de negocio; apenas fornece dados para a camada de aplicacao.

## Fluxo Dos Testes

```text
JUnit
  |
  +-- ProjetoASTest
  +-- ProjetoDAOTest
  |
  +-- FakeMembroGateway
  +-- FakeProjetoAS
  |
  v
testa regras sem JSF, Tomcat, banco ou HTTP real
```

### `ProjetoASTest`

Cobre regras de:

- status inicial;
- transicao de status;
- exclusao;
- orcamento;
- datas;
- equipe vazia;
- limite maximo de membros;
- membro duplicado;
- membro nao funcionario;
- membro inativo;
- membro em 3 projetos ativos;
- gerente obrigatorio;
- gerente sem ID;
- gerente inativo;
- gerente sem atribuicao correta;
- gerente valido;
- gerente separado da equipe de funcionarios;
- projeto completo com gerente e equipe;
- falha da API de membros;
- resumo de portifolio;
- atualizacao do risco calculado.

Defesa:

> Os testes exercitam a regra diretamente no AS, que e o ponto correto de validacao de negocio. O `ProjetoAS` tambem voltou a fazer parte do gate do JaCoCo, evitando uma cobertura artificialmente otimista.

### `FakeMembroGateway`

Substitui a API externa nos testes.

Defesa:

> Isso comprova que o AS depende de abstracao e nao de infraestrutura HTTP.

### `FakeProjetoAS`

Sobrescreve pontos protegidos de persistencia, como contagem de projetos ativos e consultas de resumo do portifolio.

Defesa:

> Isso evita carregar DAO/Hibernate/jCompany durante teste unitario e mantem o teste focado na regra.

### `ProjetoDAOTest`

Valida o contrato da consulta `contaProjetosAtivosPorMembro`.

O teste executa o metodo real do DAO e intercepta `Session`/`Query` do Hibernate para conferir:

- uso de `count(distinct pm.projeto.id)`;
- filtro por `idMembro`;
- exclusao de status `ENCERRADO`;
- exclusao de status `CANCELADO`;
- exclusao do projeto atual durante edicao;
- ausencia do filtro de projeto atual quando o ID nao e informado.

Defesa:

> Em um legado jCompany, subir Hibernate real em teste unitario aumenta muito o custo e o acoplamento. Por isso foi criado um teste de contrato do DAO: ele nao substitui um teste de integracao com banco, mas cobre a montagem da consulta critica sem exigir container transacional do framework.

### JaCoCo E Cobertura Real

O gate de cobertura foi ajustado para nao excluir `ProjetoAS`.

Antes havia uma configuracao contraditoria no `pom.xml`:

```text
check queria validar ProjetoAS
mas excludes removiam ProjetoAS.class da analise
```

Isso fazia o quality gate parecer mais forte do que realmente era.

Depois da correcao:

```text
ProjetoAS entrou no JaCoCo
ProjetoASTest foi ampliado
clean verify passou
Suite do modulo modelo: 50 testes
ProjetoAS: 131 linhas cobertas de 142
Cobertura aproximada de linhas: 92,25%
```

Defesa:

> A cobertura deixou de ser apenas um numero de build e passou a cobrir os ramos relevantes da regra: gerente separado da equipe, equipe limitada a funcionarios, duplicidade, membros invalidos, falhas de API, calculo de risco e resumo de portifolio.

## Mapa De Responsabilidades

```text
+----------------------+----------------------------------------------+
| Classe               | Responsabilidade                             |
+----------------------+----------------------------------------------+
| ProjetosAction       | Adaptar ciclo JSF e estado visual            |
| MembrosSelAction     | Controlar selecao/sincronizacao de membros   |
| ProjetoManager       | Ligar hooks do jCompany ao AS                |
| ProjetoAS            | Orquestrar regras de negocio de projeto      |
| CalculadoraRisco     | Calcular risco de forma pura e testavel      |
| DadosRiscoProjeto    | Transportar dados de entrada do calculo      |
| ProjetoDAO           | Consultas HQL e agregacoes de projeto        |
| MembroService        | Sincronizar API externa com espelho local    |
| MembroGateway        | Contrato da integracao externa               |
| MembroRestGateway    | Implementacao HTTP da integracao             |
| MembroMapper         | Converter DTO externo para entidade local    |
+----------------------+----------------------------------------------+
```

## Narrativa Para Defender O Codigo

> O codigo foi organizado para respeitar o ciclo do jCompany e, ao mesmo tempo, reduzir acoplamento. A Action cuida do estado da tela e dos detalhes do JSF. O Manager usa os hooks oficiais do framework para chamar regras antes da persistencia e da exclusao. O AS concentra as regras de negocio e delega calculos puros para classes especializadas. O DAO concentra consultas. A integracao externa fica atras de um Gateway. Essa divisao permite testar regra de negocio sem subir tela, banco ou API real, preservando o legado e criando pontos claros de evolucao.
