# Apostila de Programação no jCompany/Jaguar
## Guia de Referência Avançado — Capítulos 16, 17 e 18

Esta apostila foi elaborada a partir da leitura integral e detalhada dos Capítulos 16, 17 e 18 do manual de desenvolvimento do framework jCompany/Jaguar (versão 5.5.x). Ela serve como guia prático e teórico para desenvolvedores que atuam na manutenção, evolução ou integração de sistemas construídos sob esta arquitetura.

---

## Sumário
1. [Arquitetura MVC2-P e Anatomia de Requisições](#1-arquitetura-mvc2-p-e-anatomia-de-requisições)
2. [Filtros e Ciclo de Vida Web (Fase de Empilhamento)](#2-filtros-e-ciclo-de-vida-web-fase-de-empilhamento)
3. [JBoss Seam: Injeção, Escopo e Criação Dinâmica (Factories)](#3-jboss-seam-injeção-escopo-e-criação-dinâmica-factories)
4. [O Padrão Context Object e o Uso de ThreadLocal](#4-o-padrão-context-object-e-o-uso-de-threadlocal)
5. [AOP (Aspect Oriented Programming) via CGLib para Transações](#5-aop-aspect-oriented-programming-via-cglib-para-transações)
6. [Programações da Camada Visão (Cliente e Servidor)](#6-programações-da-camada-visão-cliente-e-servidor)
7. [Programações da Camada Controle](#7-programações-da-camada-controle)
8. [IoC e Localização de Serviços (Service Locator)](#8-ioc-e-localização-de-serviços-service-locator)
9. [Programações da Camada Modelo — Fachada](#9-programações-da-camada-modelo--fachada)
10. [Programações da Camada Modelo — Business Object (Manager) e Application Service (AS)](#10-programações-da-camada-modelo--business-object-manager-e-application-service-as)
11. [Regras de Persistência Avançada: OQL/JPA-QL e NamedQueries](#11-regras-de-persistência-avançada-oqljpa-ql-e-namedqueries)
12. [Gerenciamento Manual de Transações e Processamento Batch](#12-gerenciamento-manual-de-transações-e-processamento-batch)
13. [Agendamento Temporal (TimerTask e Timer)](#13-agendamento-temporal-timertask-e-timer)
14. [Exceções Customizadas e Tratamento de Erros](#14-exceções-customizadas-e-tratamento-de-erros)
15. [Camada Controle — Colaborações Customizadas (plcControle)](#15-camada-controle--colaborações-customizadas-plccontrole)
16. [Configuração do Pool de Conexões e Auto-detect Dialect (Persistência)](#16-configuração-do-pool-de-conexões-e-auto-detect-dialect-persistência)
17. [Boas Práticas de Engenharia e Compatibilidade Java 5](#17-boas-práticas-de-engenharia-e-compatibilidade-java-5)

---

## 1. Arquitetura MVC2-P e Anatomia de Requisições

O jCompany propõe uma arquitetura **MVC2-P (Model-View-Controller 2 com Camada de Persistência)**. O processamento de dados é distribuído e isolado rigidamente entre as seguintes camadas:

| Camada | Responsabilidade | Classes Centrais |
|---|---|---|
| **Visão do Cliente** | HTML/CSS/JavaScript, Ajax, comportamentos não obstrutivos | `PlcGeral.js`, `AppGeral.js` |
| **Visão do Servidor** | Renderização XHTML/Facelets, componentes Apache Trinidad/JSF | JSPs de leiaute Tiles, Tag-files |
| **Controle** | Recepção HTTP, gestão de conversações, validações superficiais | `FacesServlet`, `PlcPhaseListener`, `PlcBaseJsfAction`/`AppAction` |
| **Modelo – Fachada** | Limites transacionais, isolamento para distribuição SOA | `IAppFacade`, `AppFacadeImpl` (Proxy CGLib) |
| **Modelo – Serviços** | Orquestração de negócio; Manager/BO e AS | `PlcBaseBO` (Manager), `PlcBaseAS` (Application Service) |
| **Domínio (ortogonal)** | POJOs JPA com regras de negócio atômicas | `AppBaseEntity`, entidades abstratas e concretas |
| **Persistência** | Acesso a banco via Hibernate/JPA (DP DAO) | `IPlcDAO`, `PlcBaseJpaDAO`, `PlcBaseHibernateDAO` |

### Diagrama Macro de Sequência

```
[Cliente (Browser / Ajax)]
        │ HTTP GET/POST
        ▼
[PlcMasterFilter] → [PlcTrinidadFilter] → [FacesServlet]
        │
        ▼ beforePhase(RENDER_RESPONSE)
[AppPhaseListener]
        │ inicializaManagedBeans()
        ▼ @Factory JBoss Seam
[AppAction / PlcBaseJsfAction]
        │ getServiceFacade()
        ▼
[AppFacadeImpl ← Proxy CGLib (PlcAopModeloCallbackService)]
        │  @PlcTransacaoGravacao / @PlcTransacaoLeitura / @PlcTransacaoNaoAplica
        ├──► [FuncionarioManager extends PlcBaseBO]  ← ciclo de vida CRUD
        └──► [CalculoFolhaAS extends PlcBaseAS]      ← orquestração batch/multi-entidade
                │ getObjetoPersistencia()
                ▼
       [FuncionarioDAO extends PlcBaseJpaDAO] ──► [SGBD-R via Hibernate/JPA]
```

### Convenções de Nomenclatura
O manual chama de **"Colaboração"** o agrupamento de eventos em torno de uma URL (ex.: `/funcionarioman`). Cada evento (botão) dispara uma **"Sequência de Transação"** — empilhamento (requisição) e desempilhamento (resposta).

---

## 2. Filtros e Ciclo de Vida Web (Fase de Empilhamento)

Qualquer requisição à aplicação passa pela seguinte cadeia antes de atingir o JSF.

### A. Filtros Servlet (`Filter`)

1. **`PlcMasterFilter`** — Executa **três responsabilidades**:
   - Força `request.setCharacterEncoding("UTF-8")` em cada requisição, garantindo codificação independente do Application Server.
   - Realiza verificações de segurança quando `@PlcConfigJSecurity(usa=true)` está ativo no escopo da aplicação.
   - Inicia o "one-click profiling" (logging indentado de tempo de execução por camada).

2. **`PlcTrinidadFilter`** — Invólucro (`Wrapper`) sobre o `TrinidadFilter` do Apache Trinidad:
   - Herda o tratamento de uploads de arquivos multipartes do ancestral.
   - Mantém ponto arquitetural para especializações futuras no framework.

### B. Front Controller — `FacesServlet`
Após os filtros, o `FacesServlet` padrão do JSF inicia o ciclo de vida de 6 fases dos componentes:
- **Fase 1 — Restore View**: Reconstrói a árvore de componentes JSF no servidor.
- **Fase 6 — Render Response**: A fase de maior trabalho do jCompany.

### C. JSF Phase Listener — `PlcPhaseListener` / `AppPhaseListener`
O `PlcPhaseListener` intercepta as fases JSF via `beforePhase()` e `afterPhase()`.

- **`beforePhase(RESTORE_VIEW)`**: Tratamentos mínimos de reconstituição do estado.
- **`beforePhase(RENDER_RESPONSE)`**: **Ponto central de processamento do jCompany**. Chama o método `inicializaManagedBeans()`:
  1. Tenta obter o bean de metadados `plcConfigUrlColaboracao` — JBoss Seam intercepta e aciona `@Factory criaConfigUrlColaboracao()` se não existir em cache.
  2. Tenta obter o bean de dados da conversação (`plcLogicaItens` para padrões de coleção, ou `plcEntidade` para padrões de registro único) — Seam aciona `@Factory @Begin(join=true) criaLogicaItens()` que dispara `pesquisa()`.

> **Importante**: A classe `AppPhaseListener` é pré-configurada via template INI no `faces-config.xml` como descendente de `PlcPhaseListener`, para facilitar especializações genéricas da aplicação.

---

## 3. JBoss Seam: Injeção, Escopo e Criação Dinâmica (Factories)

No jCompany 5.5, o **JBoss Seam** gerencia os escopos da camada de Controle (no jCompany 6.x, o CDI/Weld assume esse papel).

### A. Escopos Disponíveis
- **`ScopeType.APPLICATION`**: Objetos Singleton imutáveis, criados uma única vez (ex.: metadados de colaborações em cache).
- **`ScopeType.CONVERSATION`**: Dados mantidos em memória durante múltiplos passos do usuário, encerrando-se ao sinalizar explicitamente ou por timeout. Permite que classes de `Action` sejam **stateful** no JSF.
- **`ScopeType.EVENT`**: Escopo de uma única requisição (equivalente a request).

### B. Injeção com `@In` / `@Out`
O Seam injeta e ejecta variáveis de instância em `PlcBaseJsfAction`:
```java
// Injeção automática do Seam antes da execução
@In(value = PlcJsfConstantes.PLC_CONFIG_URL_COLABORACAO, required = false, scope = ScopeType.EVENT)
@Out(value = PlcJsfConstantes.PLC_CONFIG_URL_COLABORACAO, required = false, scope = ScopeType.EVENT)
protected PlcConfigUrlColaboracao configUrlColaboracaoPlc;

// Coleção de entidades da tela (padrões plcTabular, plcSelecao, plcConsulta)
@In(value = PlcJsfConstantes.PLC_LOGICA_ITENS, required = false, scope = ScopeType.CONVERSATION)
@Out(value = PlcJsfConstantes.PLC_LOGICA_ITENS, required = false, scope = ScopeType.CONVERSATION)
protected PlcBaseLogicaItens logicaItensPlc;
```

### C. Criação Dinâmica com `@Factory`
Quando o Seam tenta resolver uma variável não existente em escopo, aciona o método de fábrica correspondente:

```java
// Acionado UMA VEZ por Colaboração, lê anotações e cria cache de metadados
@Factory(PlcJsfConstantes.PLC_CONFIG_URL_COLABORACAO)
public void criaConfigUrlColaboracao() throws PlcException { ... }

// Acionado a cada nova conversação; inicia a conversação e carrega dados
@Factory(PlcJsfConstantes.PLC_LOGICA_ITENS)
@Begin(join = true)  // inicia (ou adere a) uma conversação JBoss Seam
public void criaLogicaItens() throws PlcException { ... }
```

> **Nota**: Classes de `Action` no JSF/Seam são **stateful** — diferente do Struts onde eram **stateless**. Isso permite variáveis de instância como `plcLogicaItens` e `plcEntidade` para persistir dados entre requisições da mesma conversação.

### D. `PlcControleConversacao` — Estado da Conversação
O POJO `PlcControleConversacao` encapsula estados visuais de controle dentro de uma conversação, como aba selecionada de Tab-Folder, estado de detalhe por demanda, etc. É distinto do objeto de metadados e do objeto de domínio.

---

## 4. O Padrão Context Object e o Uso de ThreadLocal

Para trafegar dados de contexto da camada Controle para toda a camada de Modelo sem poluir assinaturas e sem acoplar o Modelo a `HttpServletRequest`, o jCompany adota o padrão **J2EE Context Object**.

### Ciclo de Vida Completo do Contexto

```
[PlcBaseJsfAction]
    │ 1. PlcContextMontaHelper.getInstance().monta()
    │    → Cria AppBaseContextVO (login, perfil, metadados da colaboração)
    │    → Armazena em request.setAttribute() (escopo de requisição)
    ▼
[Fachada (AppFacadeImpl)]
    │ 2. O contrato IPlcFacade recebe contexto EXPLICITAMENTE (ex: gravaObjeto(ctx, entidade))
    │    (necessário pois pode ser chamada REMOTA via EJB3/JNDI)
    │ 3. setContext(contexto):
    ▼
[PlcContextManager]
    │ 4. Armazena em ThreadLocal estática (isolamento por Thread/requisição)
    ▼
[Manager / AS / DAO / HibernateListener]
    │ 5. this.getContext() → busca da ThreadLocal, transparentemente
    ▼
[Contexto disponível sem parâmetro em qualquer método da camada Modelo]
```

### Detalhes Técnicos
- **`PlcContextMontaHelper`**: Singleton responsável por montar o `AppBaseContextVO` com login do usuário, perfil, metadados do padrão corrente, informações de arquivos anexados, etc. Somente informações que o framework necessita são montadas por default — novas informações de negócio devem ir em cláusulas explícitas do contrato de fachada, **não** no objeto de contexto.
- **`PlcContextManager`**: Gerencia a `ThreadLocal` estática. A ThreadLocal garante que cada Thread de requisição HTTP possua sua **própria instância isolada** de contexto.
- **`getContext()`**: Método herdado de ancestrais `PlcBaseBO`, `PlcBaseAS`, `PlcBaseDAO` que busca o contexto da ThreadLocal de forma transparente, mantendo a camada Modelo totalmente stateless.
- **Na camada de Persistência**: O HibernateListener usa o contexto para gravar `usuarioUltAlteracao` e `dataUltAlteracao` na auditoria "pauta mínima" e para pegar o nome da fábrica de banco de dados correta quando há múltiplos SGBDs.

---

## 5. AOP (Aspect Oriented Programming) via CGLib para Transações

A demarcação de transações locais (POJO/JDBC) no jCompany é realizada de forma **declarativa** via Programação Orientada a Aspectos usando a biblioteca **CGLib**.

### A. Geração de Proxies Dinâmicos
Quando a camada Controle obtém referência à fachada via `getServiceFacade()`:
1. A classe `PlcFacadeLocator` delega para `PlcControleFactoryIoCService` (extensível via DP Service Locator).
2. O `PlcAopManager` cria em tempo de execução uma **subclasse dinâmica (Proxy)** de `AppFacadeImpl` com sufixo `$$EnhancerByCGLib$$`.
3. O Proxy registra `PlcAopModeloCallbackService` como interceptador de todos os métodos.

### B. Interceptação pelo `PlcAopModeloCallbackService`
O callback implementa o ciclo via **DP Template Method**:
1. **`interceptaAntes()`**: Sem implementação padrão no framework (gancho para extensões).
2. **`proxy.invokeSuper(obj, args)`**: Executa o método de negócio original da fachada.
3. **`interceptaApos()`**: Lê a **anotação do método** interceptado e gerencia a transação:

| Anotação | Comportamento ao Final |
|---|---|
| `@PlcTransacaoGravacao` | Chama `dao.commit()` (padrão para gravações) |
| `@PlcTransacaoLeitura` | Chama `dao.rollback()` (evita overhead para consultas) |
| `@PlcTransacaoNaoAplica` | Não controla transação — deve ser gerenciada manualmente dentro do método |

> **Importante**: Qualquer exceção (`Throwable` ou `PlcException`) durante `invokeSuper` faz o interceptador executar `dao.rollback()` automaticamente antes de propagar o erro para a camada de Controle, independente da anotação.

### C. Ponto Importante sobre Abertura de Transação
A transação com o SGBD **só se inicia** no primeiro `getSession()` / `getEntityManager()` dentro da fachada ou nos serviços abaixo dela. Os pontos de extensão `[metodo]Antes()` dos Template Methods da camada de Modelo que ocorrem **antes** da operação genérica estão portanto **fora de transação**, sem overhead de SGBD.

---

## 6. Programações da Camada Visão (Cliente e Servidor)

### A. Visão do Cliente — JavaScript e Ajax

O jCompany organiza todo seu JavaScript em `/plc/javascript/PlcGeral.js` (no projeto `jcompany_visao`), incluído no HTML pelo leiaute `PlcGeralLayoutIncludeHeader.jsp`. Programações específicas da aplicação ficam em `/plc/javascript/AppGeral.js`.

**Para ativar o arquivo específico da aplicação**, declare nos metadados:
```java
@PlcConfigOtimizacao(javascriptEspecificoUsa = true)
```

#### Variáveis Cross-Browser Providas pelo jCompany
- `NavYes`: `true` se o navegador é Firefox/Mozilla.
- `ExpYes`: `true` se o navegador é Internet Explorer.
- `Opr`: `true` se o navegador é Opera.

#### Registro de Funções no `onload`
Para executar JavaScript após a renderização completa da página:
```javascript
// Em JSP/XHTML de uma página específica:
<script>
  setFuncaoOnLoad('minhaPrimeiraFuncao()'); // Os parênteses são obrigatórios!
</script>
```
A função `setFuncaoOnLoad` (provida em `PlcGeral.js`) registra a função para execução após a renderização. A função genérica `iniciarPagina()` (no `<body onload>` do leiaute) chama todas as funções registradas.

#### Integração com DOJO
O DOJO está empacotado em `/plc/javascript/dojo/` mas **não é carregado automaticamente**. Para usar sob demanda:
```javascript
// 1. Importar o DOJO apenas uma vez, se necessário
if (typeof dojo == 'undefined') {
    document.write('<script src="${pageContext.request.contextPath}/plc/javascript/dojo/dojo.js"><\/script>');
}
// 2. Declarar dependências (em bloco script separado)
dojo.require("dojo.widget.Clock");
// 3. Usar o Widget via atributo dojoType
<div dojoType="Clock" label="Meu Relógio" />
```

#### Ajax Nativo do jCompany
Os botões padrões (`F12-Gravar`, `F9-Pesquisar`, `F7-Novo`) já usam `partialSubmit` do Apache Trinidad quando `ajaxUsa=true` nos metadados ou na personalização do usuário. Isso evita re-renderizar o menu e mantém a URL limpa sem entradas no histórico do navegador.

---

### B. Visão do Servidor — Conditionals e Iteração

O jCompany recomenda minimizar lógica procedimental na camada Visão. Use os recursos declarativos abaixo:

#### Atributo `rendered` do Apache Trinidad
```xml
<!-- Renderização condicional de um componente -->
<plcf:celula>
    <plcf:texto id="cpf" value="#{item.cpf}"
        rendered="#{item.estadoCivil != 'S'}" />
    <plcf:texto id="cpfSigilo" value="[Confidencial]"
        rendered="#{item.estadoCivil == 'S'}" style="color:red;" />
</plcf:celula>
```

#### Componente de Iteração `plcf:iteracao`
Especialização do `UIXIterator` do Trinidad para coleções de beans:
```xml
<!-- Itera sobre plcLogicaItens.itensPlc -->
<plcf:iteracao id="plcLogicaItens" value="#{plcLogicaItens.itensPlc}">
    <plcf:celula>
        <plcf:texto id="nome" value="#{item.nome}" ajudaChave="ajuda.nome" />
    </plcf:celula>
</plcf:iteracao>
```

#### JSTL Core (`c:if`, `c:forEach`)
```xml
<!-- Exibe campo condicional com base no passo de assistente -->
<c:if test="${empty requestScope.passoAssistentePlc or requestScope.passoAssistentePlc == 3}">
    <plcf:linha>
        <plcf:celula>
            <plcf:titulo tituloChave="label.temCursoSuperior"/>
            <plcf:caixaMarcacao id="temCursoSuperior" value="#{plcEntidade.temCursoSuperior}" />
        </plcf:celula>
    </plcf:linha>
</c:if>
```

> **Regra de ouro**: Se as condicionais ou laços ficarem intrincados na Visão, questione se podem ser movidos para a camada Controle.

---

## 7. Programações da Camada Controle

### A. Divisão em Duas Fases
- **Fase de Empilhamento (Requisição)**: Recepção HTTP, validações, transformação em objetos, chamada à fachada.
- **Fase de Desempilhamento (Resposta)**: Tratamento do retorno da fachada, tratamento de exceções, decisão de fluxo, delegação da renderização à camada Visão.

### B. Agregação `PlcBaseJsfAction`
A classe central de Controle organiza responsabilidades em três grupos:

1. **Classes de Serviço (`*Service`)**: Lógicas especializadas delegadas via **DP Delegação** para manter a classe principal coesa. Ex.: `PlcValidacaoJsfService`, `PlcEntidadeService`. A maioria é independente de JSF/Struts (reutilizável).

2. **Classes de Utilitário (`*Helper`)**: Singletons para operações simples. Dois exemplos centrais:
   - `PlcContextHelper`: Acesso a objetos Servlet (`HttpServletRequest`, `HttpSession`).
   - `PlcContextMontaHelper`: Monta o `AppBaseContextVO` para enviar à fachada.

3. **Objetos de Domínio e Estado**: `plcLogicaItens`/`plcEntidade` (dados de conversação) e `plcControleConversacao` (estado de componentes de leiaute).

### C. Especialização de Services via `AppServiceFactory`
Para substituir um serviço padrão do framework em toda a aplicação:
```java
@Name("AppMeuValidationJsfService")
@Scope(ScopeType.APPLICATION)
public class AppMeuValidationJsfService extends PlcValidacaoJsfService {
    // Especializações ao service, ativadas em todo o framework
}

@Name("AppServiceFactory")
@Scope(ScopeType.APPLICATION)
@AutoCreate
public class AppServiceFactory {
    @Factory(value = "serviceValidacaoJsfPlc")
    public PlcEntidadeService geraValidacaoJsfService() {
        return (PlcValidacaoJsfService) Component.getInstance("AppMeuValidationJsfService", true);
    }
}
```

### D. Especialização de `AppPhaseListener`
Para lógicas que se aplicam a **todas as colaborações** de uma aplicação, especialize via Template Methods com sufixo `Antes`, `Apos`, `Api`:
```java
public class AppPhaseListener extends PlcPhaseListener {
    @Override
    protected void renderResponseAntes(PhaseEvent event) throws PlcException {
        // Executado antes da fase RENDER_RESPONSE para todas as colaborações
    }
}
```

---

## 8. IoC e Localização de Serviços (Service Locator)

O jCompany utiliza pares de classes `Plc[Camada]Locator` + `Plc[Camada]IocFactoryService` para localizar e manter em cache as implementações adequadas em cada nível.

### A. Localização da Fachada (`PlcControleLocator`)
```
AppAction.getServiceFacade()
    → PlcControleLocator.getInstance()
        → PlcControleFactoryIoCService (extensível)
            → Se tecnologia = POJO: IoC local via reflexão + Proxy CGLib
            → Se tecnologia = EJB3: PlcEjbHelper → JNDI lookup → Business Delegate
    → Retorna referência a AppFacadeImpl (via Proxy CGLib)
```

### B. Localização de Business Objects/Managers (`PlcModeloLocator`)
Na fachada, o método `getBO(PlcBaseVO)` usa auto-wiring por nomenclatura:
- Para entidade `FuncionarioEntity`, procura classe `FuncionarioManager` nos pacotes.
- Se não encontrar: usa `PlcBaseBO` genérico (ou o Manager padrão da aplicação).
- Resultado armazenado em cache para chamadas subsequentes.

### C. Localização de DAOs (`PlcPersistenciaLocator`)
Em Classes de Manager/AS, a **Injeção de Dependência via Construtor** é o padrão:
```java
public class CalculoFolhaAS extends PlcBaseAS {
    private IFuncionarioDAO funcionarioDAO;

    @Inject
    public CalculoFolhaAS(@QPlcDefault PlcIocModeloUtil iocModeloUtil) throws PlcException {
        // Auto-wiring por nomenclatura: IFuncionarioDAO → FuncionarioDAO no pacote .jpa
        this.funcionarioDAO = (IFuncionarioDAO) iocModeloUtil.getObjetoPersistencia(FuncionarioDAO.class);
    }
}
```
O algoritmo de auto-wiring:
1. Remove o prefixo `I` e o sufixo `DAO` → `Funcionario`.
2. Procura `FuncionarioDAO` no subpacote `.jpa` do pacote onde a interface está.
3. Se não encontrar: lança exceção.

### D. Localização de Fachadas de Negócio Independentes
Quando se cria uma fachada própria (não vinculada ao contrato padrão `IPlcFacade`):
```java
// Interface em projeto 'comuns', implementação em projeto 'modelo', mesmo pacote
public interface ICalculoFolhaFacade { ... }
public class CalculoFolhaFacadeImpl { ... }  // segue convenção I[Nome] / [Nome]Impl

// Na classe de Action, obtém referência via PlcControleLocator ou utilitário:
ICalculoFolhaFacade facade = (ICalculoFolhaFacade)
    plcIocControleFacadeUtil.getFacadeEspecifico(ICalculoFolhaFacade.class);
```

---

## 9. Programações da Camada Modelo — Fachada

### A. Responsabilidades da Subcamada de Fachada
A implementação de fachada **não orquestra negócio**. Ela realiza:
1. **Adaptação de argumentos**: Interpreta `indExcPlc`, estado dos objetos, para decidir incluir/alterar/excluir.
2. **Delineamento de transação**: Via anotações `@PlcTransacao*`.
3. **Delegação para serviços**: Chama `getBO()` para obter Manager/BO ou chama `getDAO()` diretamente (para casos triviais como `recuperaListaSimples` no padrão plcTabular).

### B. Extensão do Contrato de Fachada
**Opção 1: Expandir `IAppFacade`** (serviço exclusivo da aplicação corrente):
```java
// Em _comuns:
public interface IAppFacade extends IPlcFacade {
    public Long calculaFolha(Date anoMesReferencia) throws PlcException, CalculoFolhaException;
}

// Em _modelo (AppFacadeImpl):
@Inject
protected CalculoFolhaAS calculoFolhaAS;

@PlcTransacaoNaoAplica  // gerenciamento manual pois o AS faz commits parciais
public Long calculaFolha(Date anoMesReferencia) throws PlcException, CalculoFolhaException {
    return calculoFolhaAS.calculaFolha(anoMesReferencia);
}
```

**Opção 2: Criar fachada independente** (para reúso corporativo / estratégia SOA):
```java
// Em _comuns:
public interface IFuncionarioService {
    public Integer calculaTotalFuncionarioPorSexo(String sexo) throws PlcException;
}

// Em _modelo:
public class FuncionarioServiceImpl {
    @PlcTransacaoLeitura
    public Integer calculaTotalFuncionariosPorSexo(Sexo sexo) throws PlcException {
        FuncionarioManager funcionarioManager = (FuncionarioManager) getBO(FuncionarioManager.class);
        return (Integer) funcionarioManager.verificaTotal(sexo);
    }
}

// Na Action:
IFuncionarioService funcionarioService = (IFuncionarioService)
    PlcControleLocator.getInstance().getFacadeNegocio(IFuncionarioService.class);
```

> **Regra**: Interface (`I[Nome]`) e implementação (`[Nome]Impl`) devem estar no **mesmo pacote lógico** (ex.: `com.empresa.rhtutorial.facade`), mesmo que em projetos Eclipse distintos (comuns e modelo).

---

## 10. Programações da Camada Modelo — Business Object (Manager) e Application Service (AS)

### A. Business Object / Manager (`extends PlcBaseBO`)
**Quando usar**: Orquestrar serviços de **escopo restrito a uma única agregação** de Entidades. Interceptar Template Methods do ciclo de vida (inclui, altera, exclui).

**Padrão de nomenclatura**: `[NomeEntidadeAbstrata]Manager` (ex.: `FuncionarioManager`). Isso permite que o jCompany localize o serviço por auto-wiring sem necessidade de configuração adicional.

#### Template Methods Disponíveis (Ciclo de Vida)
Métodos com sufixo `Antes`, `Apos`, `Api` são ganchos projetados para extensão. Não há código nos ancestrais para esses métodos — são dedicados a especializações.

```java
public class FuncionarioManager extends AppManager {  // AppManager extends PlcBaseBO
    FuncionarioDAO funcDAO;

    public FuncionarioManager(FuncionarioDAO funcDAO) {
        this.funcDAO = funcDAO;  // Constructor Based Dependency Injection
    }

    // Gancho "antes da inclusão" — executa ANTES do save genérico do jCompany
    @Override
    protected void incluiAntes(PlcBaseVO entidade) throws PlcException {
        Funcionario funcionario = (Funcionario) entidade;  // Cast para ancestral abstrato
        FichaFuncional ff = funcDAO.recuperaFicha(funcionario.getCpf()); // Acessa DAO
        funcionario.validaMaximoSalario(ff);  // Delega regra para a Entidade de Domínio
    }

    // Gancho "após a alteração" — executa DENTRO da transação
    @Override
    protected void alteraApos(PlcBaseVO entidadeAtual, PlcBaseVO entidadeAnterior) throws PlcException {
        // entidadeAnterior disponível quando detalheLembra=true nos metadados
    }
}
```

> **Regra DDD**: O Manager **não implementa regras de negócio** — intercepta eventos, acessa DAOs para dados auxiliares e **delega** as regras para métodos das Entidades de Domínio.

---

### B. Application Service (`extends PlcBaseAS`)
**Quando usar**: Orquestrar lógicas que **acessem múltiplas agregações**, não se encaixem em nenhum Manager específico, ou sejam processamentos batch.

**Três regras práticas para projetar um AS**:
1. O AS **não implementa cálculos**, apenas fluxos de delegações, condicionais e laços (papel de "maestro").
2. Na dúvida entre Fachada e AS → **prefira AS** (fachada não tem DI por construtor e mistura adaptação com negócio).
3. Na dúvida entre Manager e AS → **pense nos imports**: se o Manager precisaria importar classes fora de sua agregação, o serviço pertence ao AS.

```java
public class CalculoFolhaAS extends PlcBaseAS {
    private IFuncionarioDAO funcionarioDAO;

    @Inject
    public CalculoFolhaAS(@QPlcDefault PlcIocModeloUtil iocModeloUtil) throws PlcException {
        this.funcionarioDAO = (IFuncionarioDAO) iocModeloUtil.getObjetoPersistencia(FuncionarioDAO.class);
    }

    // Método orquestrador: APENAS laços, condicionais e delegações
    protected Long calculaFolha(Date anoMesReferencia) throws PlcException, CalculoFolhaException {
        List<Funcionario> lista = funcionarioDAO.recuperaComDTInformado(anoMesReferencia);
        int calculadoOk = 0;
        List<CalculoFolhaFuncionarioException> feLista = new ArrayList<CalculoFolhaFuncionarioException>();

        for (Iterator i = lista.iterator(); i.hasNext();) {
            Funcionario funcionario = (Funcionario) i.next();
            try {
                calculaFolhaUmFuncionario(anoMesReferencia, funcionario);
                calculadoOk++;
            } catch (CalculoFolhaFuncionarioException fe) {
                feLista.add(fe);
            }
            if (calculadoOk % 100 == 0)
                funcionarioDAO.encerraTransacao();  // Commit parcial a cada 100 registros
        }
        funcionarioDAO.encerraTransacao();  // Commit do saldo final

        if (feLista.size() > 0)
            throw new CalculoFolhaException(feLista, calculadoOk);
        else {
            verificaFechamento(anoMesReferencia);
            return (long) calculadoOk;
        }
    }

    // Método delegado: orquestra o cálculo DE UM funcionário
    private void calculaFolhaUmFuncionario(Date anoMesReferencia, Funcionario funcionario)
            throws PlcException, CalculoFolhaFuncionarioException {

        // Busca dados auxiliares via DAO
        BigDecimal saldo = funcionarioDAO.recuperaSaldoGeralPorFuncionario(anoMesReferencia, funcionario);

        // Delega regras para as Entidades de Domínio
        BigDecimal salarioBruto = funcionario.calculaSalarioBruto(saldo);
        BigDecimal ir = funcionario.calculaIR(salarioBruto, TAXA_IR, DESCONTO_DEPENDENTE);
        BigDecimal salarioLiquido = funcionario.calculaSalarioLiquido(salarioBruto, ir);

        // Persiste os resultados
        funcionarioDAO.incluiProventoDesconto(funcionario, anoMesReferencia,
            NaturezaProventoDesconto.IR, ir);
        funcionarioDAO.incluiProventoDesconto(funcionario, anoMesReferencia,
            NaturezaProventoDesconto.SF, salarioLiquido);
    }

    // Constantes externadas (evitar números mágicos)
    public static final int TAXA_IR = 15;
    public static final BigDecimal DESCONTO_DEPENDENTE = BigDecimal.valueOf(200);
}
```

---

## 11. Regras de Persistência Avançada: OQL/JPA-QL e NamedQueries

### A. Anti-Padrão — Retorno em "Result Set" (`List<Object[]>`)
```java
// EVITAR: Retorno COBOL-relacional (sem semântica OO)
List<Object[]> lista = funcDAO.recuperaComDTInformado(data);
for (Iterator i = lista.iterator(); i.hasNext();) {
    Object[] r = (Object[]) i.next();
    Long id = (Long) r[0];
    String cpf = (String) r[1];
    // ... castings posicionais frágeis
    BigDecimal salario = ((BigDecimal) r[5]).subtract(((BigDecimal) r[4]).multiply(new BigDecimal(200)));
    // O código acima é incompreensível e quebra em manutenções!
}
```

### B. Padrão Recomendado — Grafo de Domínio com Construtores Ricos

**Passo 1**: Declare atributos transientes no **ancestral abstrato** (`Funcionario` em `_comuns`):
```java
public abstract class Funcionario extends AppBaseEntity {
    // Transientes: dados calculados/agregados, visíveis em toda a hierarquia
    protected transient BigDecimal diasTrabalhados;
    protected transient Long totalDependentes;
    protected transient BigDecimal salarioAtual;

    // Somente getters (sem setters): preenchimento apenas via construtor rico
    public BigDecimal getDiasTrabalhados() { return diasTrabalhados; }
    public Long getTotalDependentes() { return totalDependentes; }
    public BigDecimal getSalarioAtual() { return salarioAtual; }

    // Constante na entidade (dias totais úteis de referência)
    public static final int TOTAL_DIAS_MES_REFERENCIA = 22;

    // Métodos de negócio da Entidade de Domínio
    public BigDecimal calculaSalarioBruto(BigDecimal saldoGeral)
            throws CalculoFolhaFuncionarioException {
        if (getDiasTrabalhados().compareTo(BigDecimal.valueOf(TOTAL_DIAS_MES_REFERENCIA)) > 0)
            throw new CalculoFolhaFuncionarioException(
                "rhtutorial.erro.calculo.dias.trabalhados", getNome(), getCpf());

        BigDecimal salarioBruto = getSalarioAtual()
            .divide(BigDecimal.valueOf(TOTAL_DIAS_MES_REFERENCIA))
            .multiply(getDiasTrabalhados()).add(saldoGeral);

        if (salarioBruto.compareTo(BigDecimal.valueOf(0)) < 0)
            throw new CalculoFolhaFuncionarioException(
                "#Cálculo de salário negativo para funcionário [" + getNome() + " - " + getCpf() + "]",
                getNome(), getCpf());
        return salarioBruto;
    }

    public BigDecimal calculaIR(BigDecimal salarioBruto, int taxaIR, BigDecimal descontoPorDep) {
        BigDecimal descontos = descontoPorDep.multiply(BigDecimal.valueOf(getTotalDependentes()));
        BigDecimal base = salarioBruto.subtract(descontos);
        if (base.compareTo(BigDecimal.ZERO) < 0) base = BigDecimal.ZERO;
        return base.multiply(BigDecimal.valueOf(taxaIR, 2));
    }

    public BigDecimal calculaSalarioLiquido(BigDecimal salarioBruto, BigDecimal ir) {
        return salarioBruto.subtract(ir);
    }
}
```

**Passo 2**: Crie o **construtor rico** na subclasse `@Entity` em `_comuns`:
```java
@Entity
@NamedQueries({
    @NamedQuery(name = "FuncionarioEntity.querySelLookup",
        query = "select new FuncionarioEntity(obj.id, obj.nome) from FuncionarioEntity obj " +
                "where obj.id = ? order by obj.id asc"),
    @NamedQuery(name = "FuncionarioEntity.naoDeveExistirCPFDuplicado",
        query = "select count(*) from FuncionarioEntity obj where obj.cpf = :cpf"),
    @NamedQuery(name = "FuncionarioEntity.recuperaComDTInformado",
        query = "select new FuncionarioEntity(f.id, f.cpf, f.nome, pd.valor, count(d.id), max(hp.salario))" +
                " from ProventoDescontoEntity pd" +
                " join pd.funcionario f" +
                " left join pd.funcionario.dependente d" +  // left join: funcionários sem dependentes incluídos
                " join pd.funcionario.historicoProfissional hp" +
                " where pd.naturezaProventoDesconto='DT' and pd.anoMesReferencia=:anoMesReferencia" +
                " group by f.id, f.cpf, f.nome, pd.valor"),
    @NamedQuery(name = "FuncionarioEntity.contaFuncionarioSemSalario",
        query = "select count(*) from FuncionarioEntity f where f.sitHistoricoPlc='A' and f.id not in" +
                " (select pd.funcionario.id from ProventoDescontoEntity pd" +
                " where pd.anoMesReferencia = :anoMesReferencia and pd.naturezaProventoDesconto='SL')")
})
@PlcExclusaoLogica
public class FuncionarioEntity extends Funcionario {
    // Construtor rico: preenche atributos transientes herdados + mapeados
    public FuncionarioEntity(Long id, String cpf, String nome,
                             BigDecimal proventoDescontoDiasTrabalhados,
                             Long dependenteTotalDependentes,
                             BigDecimal historicoProfissionalSalarioAtual) {
        setId(id);
        setCpf(cpf);
        setNome(nome);
        this.diasTrabalhados = proventoDescontoDiasTrabalhados;
        this.totalDependentes = dependenteTotalDependentes;
        this.salarioAtual = historicoProfissionalSalarioAtual;
    }
}
```

### C. Convenções de Nomes de NamedQueries
| Padrão de Nome | Uso pelo Framework |
|---|---|
| `[Entidade].querySel[Sufixo]` | Consultas padrão para Colaborações `plcSelecao` (QBE) |
| `[Entidade].queryEdita` | Recuperação completa no momento da edição; default: `from [Entidade] obj` |
| `[Entidade].querySelLookup` | Campos de autocomplete/vinculado; retorna apenas ID e propriedade de lookup |
| `[Entidade].naoDeveExistir[Sufixo]` | Queries de `count` para validação de unicidade (antes do SGBD rejeitar) |
| `[Entidade].[nomeMetodoDAO]` | Queries específicas da aplicação (convenção de nomenclatura) |

> **Vantagem crítica**: Todas as NamedQueries são **compiladas e validadas na inicialização** da `EntityManagerFactory`. Erros de sintaxe ou de mapeamento travam a subida da aplicação — jamais chegam ao usuário final.

### D. DAO Usando Abstração Máxima (`PlcBaseJpaDAO`)
```java
public class FuncionarioDAO extends PlcBaseJpaDAO implements IFuncionarioDAO {

    // Recupera lista usando NamedQuery: máxima abstração, sem try-catch explícito
    public List<Funcionario> recuperaComDTInformado(Date anoMesReferencia) throws PlcException {
        return (List<Funcionario>) recuperaNamedQuery(
            "FuncionarioEntity.recuperaComDTInformado",
            new String[]{"anoMesReferencia"},
            new Object[]{anoMesReferencia}).getResultList();
    }

    // Recupera valor único (getSingleResult)
    public BigDecimal recuperaSaldoGeralPorFuncionario(Date ref, Funcionario f) throws PlcException {
        return (BigDecimal) recuperaNamedQuery(
            "ProventoDescontoEntity.recuperaSaldoGeralPorFuncionario",
            new String[]{"anoMesReferencia", "funcionario"},
            new Object[]{ref, f}).getSingleResult();
    }

    // Contagem com subquery
    public Long contaFuncionarioSemSalario(Date anoMesReferencia) throws PlcException {
        return (Long) recuperaNamedQuery(
            "FuncionarioEntity.contaFuncionarioSemSalario",
            new String[]{"anoMesReferencia"},
            new Object[]{anoMesReferencia}).getSingleResult();
    }

    // Inclusão programática em batch
    public void incluiProventoDesconto(Funcionario funcionario, Date ref,
            NaturezaProventoDesconto natureza, BigDecimal valor) throws PlcException {
        ProventoDescontoEntity pd = new ProventoDescontoEntity();
        pd.setFuncionario(funcionario);
        pd.setAnoMesReferencia(ref);
        pd.setNaturezaProventoDesconto(natureza);
        pd.setValor(valor);
        pd.setUsuarioUltAlteracao("batch");  // obrigatório em programações batch
        pd.setDataUltAlteracao(new java.util.Date());
        inclui(pd);  // registra em cache; SQL emitido somente no commit/flush
    }

    // Controle manual de transação (expõe métodos herdados do ancestral)
    public void enviaComandos() throws PlcException {
        super.enviaCacheComandos();  // flush: emite SQLs pendentes sem commit
    }

    public void encerraTransacao() throws PlcException {
        super.commit();  // commit: confirma e limpa cache
    }
}
```

> **Nota sobre `inclui()`**: O comando `inclui()` (ou `save()` do Hibernate) apenas **registra o objeto em memória** para inclusão. O SQL de INSERT fica em cache até um `flush()` (enviaCacheComandos) ou `commit()`. Isso é especialmente importante em batch: deixe acumular 100 registros em cache e confirme em um único `commit`, reduzindo o tempo de posse da transação.

---

## 12. Gerenciamento Manual de Transações e Processamento Batch

Processamentos batch com grande volume de dados NÃO devem ser executados em uma única transação automática da fachada. Uma "Long Running Transaction" sobre 10.000 registros:
- Estoura o redo log / undo log do SGBD.
- Mantém locks por tempo excessivo, bloqueando outros usuários.
- Perde todo o processamento correto se um erro ocorrer ao final.

**Solução**: Use `@PlcTransacaoNaoAplica` na fachada e faça commits parciais a cada N registros no AS:

```java
// Na Fachada (AppFacadeImpl):
@PlcTransacaoNaoAplica
public Long calculaFolha(Date anoMesReferencia) throws PlcException, CalculoFolhaException {
    return calculoFolhaAS.calculaFolha(anoMesReferencia);
}

// No AS (CalculoFolhaAS.calculaFolha):
int calculadoOk = 0;
for (Iterator i = lista.iterator(); i.hasNext();) {
    Funcionario f = (Funcionario) i.next();
    try {
        calculaFolhaUmFuncionario(ref, f);
        calculadoOk++;
    } catch (CalculoFolhaFuncionarioException fe) {
        feLista.add(fe); // acumula erros; continua o processamento
    }
    if (calculadoOk % 100 == 0)
        funcionarioDAO.encerraTransacao(); // commit a cada 100 OK
}
funcionarioDAO.encerraTransacao(); // commit do saldo restante
```

---

## 13. Agendamento Temporal (TimerTask e Timer)

### A. Estrutura do `PlcBaseModeloTimerTask`
Para agendamentos na camada Modelo, estenda `PlcBaseModeloTimerTask`. O framework gerencia a transação inicial e trata erros genéricos, delegando apenas o algoritmo específico para o método `runApi()`.

```java
public class CalculoFolhaTimerTask extends PlcBaseModeloTimerTask {
    @Inject
    private CalculoFolhaAS calculoFolhaAS;

    @Inject
    private PlcDateUtil plcDateUtil;

    @Override
    public void runApi() throws PlcException {
        // Verificação do dia correto (escalonador roda DIARIAMENTE às 01h)
        java.util.Calendar hoje = java.util.Calendar.getInstance();
        if (hoje.get(java.util.Calendar.DAY_OF_MONTH) != 3) {
            return; // Sai imediatamente se não for dia 3
        }

        log.warn("INFO: Iniciando cálculo batch da folha — " + new java.util.Date());
        // Calcula período: subtrai 28 dias para garantir mês anterior
        java.util.Date periodoCalculo = plcDateUtil.dataNumDias(new java.util.Date(), -28);
        try {
            calculoFolhaAS.calculaFolha(periodoCalculo);
            log.warn("INFO: Cálculo batch encerrado com sucesso.");
        } catch (CalculoFolhaException cf) {
            trataErro(cf);
        }
    }

    private void trataErro(CalculoFolhaException cf) {
        log.error("Erros em cálculo de folha:");
        for (Iterator i = cf.getFeLista().iterator(); i.hasNext();) {
            CalculoFolhaFuncionarioException fe = (CalculoFolhaFuncionarioException) i.next();
            log.error(fe.toString());
        }
    }
}
```

### B. Inicialização do Timer na Fachada
O `java.util.Timer` é declarado **estático** e inicializado no bloco `static {}` de `AppFacadeImpl`. Isso garante que o escalonador seja iniciado no **primeiro acesso** à fachada por qualquer transação da aplicação.

```java
public class AppFacadeImpl extends PlcFacadeImpl implements IAppFacade {

    // Constante: 1 dia em milissegundos
    private static final long MILISEG_1_DIA = 3600000L * 24;

    // Thread de escalonamento (daemon thread: não impede shutdown da JVM)
    private static java.util.Timer timerMensal = new java.util.Timer(true);

    // Bloco estático: executado na primeira carga da classe
    static {
        CalculoFolhaTimerTask task = PlcCDIUtil.getInstance().getInstanceByType(CalculoFolhaTimerTask.class);
        timerMensal.schedule(task, primeiroDia3UmaHora(), MILISEG_1_DIA);
    }

    // Calcula a próxima ocorrência do dia 3 do mês, às 01:00h
    private static java.util.Date primeiroDia3UmaHora() {
        java.util.Calendar hoje = java.util.Calendar.getInstance();
        java.util.Calendar proximo = java.util.Calendar.getInstance();
        proximo.set(java.util.Calendar.HOUR_OF_DAY, 1);
        proximo.set(java.util.Calendar.MINUTE, 0);
        proximo.set(java.util.Calendar.SECOND, 0);

        if (hoje.get(java.util.Calendar.DAY_OF_MONTH) < 3) {
            // Ainda neste mês
            proximo.set(java.util.Calendar.DAY_OF_MONTH, 3);
        } else {
            // Próximo mês (avança 1 mês e zera para dia 3)
            proximo.add(java.util.Calendar.MONTH, 1);
            proximo.set(java.util.Calendar.DAY_OF_MONTH, 3);
        }
        return proximo.getTime();
    }
}
```

**Limitações do `java.util.Timer` vs. agendadores corporativos**:
- Não suporta expressões cron ricas (ex.: "todo dia 3 de cada mês").
- Não está preparado para cluster — precisaria de semáforo em banco de dados.
- A solução de `runApi()` verificar o dia correto é um subterfúgio para suprir a limitação de reescalonamento mensal. Para casos mais robustos, use **Quartz Scheduler**.

---

## 14. Exceções Customizadas e Tratamento de Erros

### A. Hierarquia de Exceções no jCompany
```
PlcException (framework)
    └── AppException (aplicação)
            ├── CalculoFolhaFuncionarioException  (encapsula erro de 1 funcionário)
            └── CalculoFolhaException              (encapsula N erros + total calculado OK)
```

### B. `CalculoFolhaFuncionarioException` — Dados Imutáveis via Construtor
```java
package br.com.empresa.rhtutorial.comuns.excecao;

public class CalculoFolhaFuncionarioException extends AppException {
    private String nomeFuncionario;
    private String cpfFuncionario;

    // Propriedades SOMENTE via construtor — sem setters (imutabilidade)
    public CalculoFolhaFuncionarioException(String mensagemOuChave,
            String nomeFuncionario, String cpfFuncionario) {
        super(mensagemOuChave);
        this.nomeFuncionario = nomeFuncionario;
        this.cpfFuncionario = cpfFuncionario;
    }

    public String getNomeFuncionario() { return nomeFuncionario; }
    public String getCpfFuncionario() { return cpfFuncionario; }

    @Override
    public String toString() {
        return getMessageKey() + " [" + nomeFuncionario + " - " + cpfFuncionario + "]";
    }
}
```

### C. `CalculoFolhaException` — Exceção de Lote Encapsulando N Erros
```java
public class CalculoFolhaException extends AppException {
    private List<CalculoFolhaFuncionarioException> feLista;
    private long calculadoOk;

    public CalculoFolhaException(List<CalculoFolhaFuncionarioException> feLista, long calculadoOk) {
        // Deve ter pelo menos 1 erro (multiplicidade mínima 1)
        this.feLista = feLista;
        this.calculadoOk = calculadoOk;
    }

    public List<CalculoFolhaFuncionarioException> getFeLista() { return feLista; }
    public long getCalculadoOk() { return calculadoOk; }
}
```

### D. Token `#` para Mensagens Diretas em Português
O jCompany suporta dois modos de mensagem em exceções:
```java
// Modo 1: chave I18n do ApplicationResources.properties (internacionalizado)
throw new PlcException("rhtutorial.erro.calculo.dias", new Object[]{nomeFuncionario});

// Modo 2: texto direto em português (prefixo '#' — sem lookup de tradução)
throw new PlcException("#Cálculo de salário negativo para funcionário [" + nome + "]");
```

---

## 15. Camada Controle — Colaborações Customizadas (`plcControle`)

Quando uma funcionalidade não se encaixa em nenhum padrão CRUD do jCompany, usa-se o estereótipo **`plcControle`** para criar uma Colaboração livre mas ainda reutilizando leiautes, componentes JSF e infraestrutura do framework.

### Passo a Passo de Implementação Manual

**1. Página XHTML** em `WEB-INF/fcls/calculofolhaCtl.xhtml`:
```xml
<!-- Convenção de nome: [colaboracao]Ctl.xhtml -->
<!-- Botões criam: id único, acao = nome do método no Backing Bean -->
<plcf:botaoAcao id="botaoCalcular"
    label="calculofolha.evt.calcularfolha"
    acao="#{calculoFolhaAction.calcularfolha}" />
```

**2. Navigation Rule** em `faces-config.xml`:
```xml
<navigation-rule>
    <from-view-id>/WEB-INF/fcls/calculofolha/calculofolhaCtl.xhtml</from-view-id>
    <navigation-case>
        <from-outcome>mesmaPagina</from-outcome>
        <to-view-id>/WEB-INF/fcls/calculofolha/calculofolhaCtl.xhtml</to-view-id>
    </navigation-case>
</navigation-rule>
```

**3. Backing Bean** (`CalculoFolhaAction`):
```java
@Name("calculoFolhaAction")
@Scope(ScopeType.CONVERSATION)  // mantém campo preenchido entre submissões
public class CalculoFolhaAction extends AppAction {

    // Argumento de entrada da tela; getter e setter obrigatórios para binding JSF
    private java.util.Date anoMesReferencia;
    public java.util.Date getAnoMesReferencia() { return anoMesReferencia; }
    public void setAnoMesReferencia(java.util.Date v) { this.anoMesReferencia = v; }

    // Método de ação: sem argumentos, retorna String (chave de navegação), lança PlcException
    public String calcularfolha() throws PlcException {
        log.warn("INFO: Disparo interativo para período " + anoMesReferencia);
        try {
            IAppFacade facade = (IAppFacade) getServiceFacade();
            Long totalOk = facade.calculaFolha(anoMesReferencia);

            // Mensagem de sucesso (azul)
            msgJsfUtil.msg("calculofolha.total.ok",
                new String[]{totalOk + ""},
                PlcMensagem.Cor.msgAzulPlc.toString());

        } catch (CalculoFolhaException cf) {
            trataErro(cf);
        }
        return PlcJsfConstantes.NAVEGACAO.IND_MESMA_PAGINA;
    }

    private void trataErro(CalculoFolhaException cf) throws PlcException {
        // Exibe total calculado com sucesso em azul
        if (cf.getCalculadoOk() > 0)
            msgJsfUtil.msg("calculofolha.total.ok",
                new String[]{cf.getCalculadoOk() + ""},
                PlcMensagem.Cor.msgAzulPlc.toString());

        // Exibe erros individuais em vermelho
        if (cf.getFeLista() != null) {
            msgJsfUtil.msgErro("calculofolha.erros",
                new String[]{cf.getFeLista().size() + ""});

            for (Iterator<CalculoFolhaFuncionarioException> it = cf.getFeLista().iterator(); it.hasNext();) {
                CalculoFolhaFuncionarioException fe = it.next();
                if (fe.toString().startsWith("#"))
                    msgJsfUtil.msgErro(fe.toString());          // Modo português direto
                else
                    msgJsfUtil.msgErro(fe.getMessageKey(),      // Modo I18n
                        new String[]{fe.getNomeFuncionario(), fe.getCpfFuncionario()});
            }
        }
    }
}
```

### Sistema de Mensagens (`msgJsfUtil`)
O utilitário `PlcMsgJsfHelper` é um **Singleton** acessado como `msgJsfUtil` na classe de Action:

| Método | Cor | Uso |
|---|---|---|
| `msgJsfUtil.msg(chave, args, cor)` | Azul (padrão de confirmação) | Mensagem de sucesso |
| `msgJsfUtil.msgErro(chave, args)` | Vermelho | Mensagem de erro |

As mensagens suportam **tokens de substituição** `{0}`, `{1}`, etc.:
```properties
# ApplicationResources.properties
calculofolha.titulo=C\u00e1lculo Interativo da Folha de Pagamento
calculofolha.evt.calcularfolha=Calcular
calculofolha.total.ok={0} funcion\u00e1rio(s) calculado(s) com sucesso
calculofolha.erros={0} erro(s) encontrado(s) no c\u00e1lculo
```

**Convenção de agrupamento de chaves**: Use o nome da Colaboração como prefixo (`calculofolha.*`) para manter chaves agrupadas alfabeticamente no arquivo `.properties`.

---

## 16. Configuração do Pool de Conexões e Auto-detect Dialect (Persistência)

### A. Hierarquia de Configuração Hibernate

```
PlcHibernateManagerLocator (Singleton — mantém referências em cache)
    └── PlcBaseHibernateManager (abstrato)
            ├── PlcHibernateManager @PlcFabrica(nome="default", autoDetectDialect=true)
            │       → lê: hibernate.cfg.xml
            ├── AppPedidoManager @PlcFabrica(nome="pedido", autoDetectDialect=true)
            │       → lê: pedido.cfg.xml
            └── AppCorporativoManager @PlcFabrica(nome="corporativo", autoDetectDialect=false)
                    → lê: corporativo.cfg.xml  (dialeto manual)
```

Para multi-banco simultâneo, basta criar uma nova classe descendente de `PlcBaseHibernateManager` com a anotação `@PlcFabrica` e o arquivo `.cfg.xml` correspondente — sem nenhum código Java adicional.

### B. Parâmetros Especiais do `hibernate.cfg.xml`
```xml
<!-- Pool de conexões via JNDI (gerenciado pelo App Server) -->
<property name="connection.provider_class">
    com.powerlogic.jcompany.persistencia.hibernate.PlcConnectionProvider
</property>

<!-- Otimizações e auditoria do jCompany -->
<property name="plc.manyToOneLazyOtimiza">S</property>
<property name="plc.updateOtimiza">S</property>
<property name="plc.autoDetectDialect">S</property>
<property name="plc.auditoriaRigida">S</property>  <!-- grava imagens de alteração -->
```

### C. Auto-Detect Dialect
A classe `PlcHibernateHelper` analisa a URL JDBC e detecta automaticamente o dialeto:
- `derby` → `DerbyDialect`
- `ibm db2` → `DB2Dialect`
- `oracle` → `Oracle9Dialect`
- `sqlserver` → `SQLServerDialect`
- `mysql` → `MySQLDialect`
- `postgresql` → `PostgreSQLDialect`
- `sybase` → `SybaseDialect`

> Para SGBDs não listados, desative a detecção (`autoDetectDialect=false`) e informe o dialeto manualmente no `.cfg.xml`.

### D. Gerenciamento com EJB3 (Alternativa)
Para migrar para gerenciamento de transações pelo container EJB3, configure apenas os metadados — sem alterar código:
```java
// Em package-info.java da aplicação:
@PlcConfigComportamento(containerGerenciaTransacao = true)
@PlcConfigModeloTecnologia(tecnologia = PlcConfigModeloTecnologia.Tecnologia.EJB3)
@PlcConfigEjbFacadeRef(nomePrefixoJNDIApp = "ejb", nomeFacadeApp = "AppFacadeImpl")
```

---

## 17. Boas Práticas de Engenharia e Compatibilidade Java 5

### A. Evitar Números Mágicos
Externalize todas as constantes de negócio em `public static final`:
```java
// Na Entidade de Domínio (Funcionario):
public static final int TOTAL_DIAS_MES_REFERENCIA = 22;

// No AS (CalculoFolhaAS):
public static final int TAXA_IR = 15;
public static final BigDecimal DESCONTO_DEPENDENTE = BigDecimal.valueOf(200);
```

### B. Convenção de Logging com Log4j
```java
// Classe de log estática e final (sem custo de desempenho quando desativada)
private static final Logger log = Logger.getLogger(MinhaClasse.class);

// Use níveis adequados:
log.debug("Detalhe de depuração — desative em produção");
log.warn("INFO: Evento de negócio relevante — use WARN para garantir gravação");
log.error("Erro grave inesperado", excecao);
```

> **Dica**: O jCompany organiza classes de logging por camada com nomes `com.powerlogic.jcompany.[camada].log`. Ativar `DEBUG` para essas classes exibe a sequência de empilhamento/desempilhamento de cada camada, indentada automaticamente.

### C. Aritmética de Datas em Java 5
Não use `java.time.*` (Java 8+) em projetos legados. Use `java.util.Calendar`:

```java
// Diferença em meses entre duas datas
public static long calcularDiferencaMeses(java.util.Date dataInicio, java.util.Date dataFim) {
    java.util.Calendar calInicio = java.util.Calendar.getInstance();
    calInicio.setTime(dataInicio);
    java.util.Calendar calFim = java.util.Calendar.getInstance();
    calFim.setTime(dataFim);
    int anosDiff = calFim.get(java.util.Calendar.YEAR) - calInicio.get(java.util.Calendar.YEAR);
    int mesesDiff = calFim.get(java.util.Calendar.MONTH) - calInicio.get(java.util.Calendar.MONTH);
    return (long) ((anosDiff * 12) + mesesDiff);
}

// Somar/subtrair dias de uma data
public static java.util.Date adicionarDias(java.util.Date data, int dias) {
    java.util.Calendar cal = java.util.Calendar.getInstance();
    cal.setTime(data);
    cal.add(java.util.Calendar.DAY_OF_MONTH, dias);
    return cal.getTime();
}

// Verificar se uma data está em determinado mês/ano
public static boolean isMesAno(java.util.Date data, int mes, int ano) {
    java.util.Calendar cal = java.util.Calendar.getInstance();
    cal.setTime(data);
    return cal.get(java.util.Calendar.MONTH) + 1 == mes &&
           cal.get(java.util.Calendar.YEAR) == ano;
}
```

### D. Depuração e Logging na IDE
Recursos para entender o fluxo real de execução:
1. **Log por camada** (`logSpyPlc=1,2,3` na URL): Ativa classes de log especiais do jCompany com indentação automática por camada.
2. **Log dinâmico** (`Área de TI → Logs – Gerenciamento`): Altera níveis de log em produção sem reiniciar o servidor.
3. **Breakpoints no Eclipse**: Marque pontos de parada nas classes do jCompany (disponíveis com código-fonte) para inspecionar e alterar variáveis em tempo de execução.

---

*Fim do guia de referência de programação jCompany/Jaguar — Capítulos 16, 17 e 18.*
