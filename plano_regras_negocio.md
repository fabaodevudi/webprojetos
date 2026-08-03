# Plano de Implementação das Regras de Negócio — WebProjetos

> **Versão 8.0** — Revisão cirúrgica e validações finais (correções de BD, REST, Gateway e exceções).
> Descobertas: `indExcPlc` é campo transiente do framework (sem coluna no banco), colunas reais
> diferem do plano anterior, `Membro` usa `AtribuicaoMembro`/`TP_ATRIBUICAO` (não `TipoVinculoMembro`).
> **Não reescrever — corrigir cirurgicamente os pontos identificados.**

---

## Índice

1. [Confirmações Empíricas das Entidades Reais](#0-confirmações-empíricas-das-entidades-reais)
2. [Arquitetura de Camadas](#1-arquitetura-de-camadas)
3. [Domínio — Entidades e Enums](#2-domínio--entidades-e-enums)
4. [Regras de Negócio Detalhadas](#3-regras-de-negócio-detalhadas)
5. [Integração com o Ciclo de Vida jCompany (Manager)](#4-integração-com-o-ciclo-de-vida-jcompany-manager)
6. [Camada de Serviço (ProjetoAS)](#5-camada-de-serviço-projetoas)
7. [Persistência — DAOs](#6-persistência--daos)
8. [Integração Externa — Gateway e MembroService](#7-integração-externa--gateway-e-membroservice)
9. [APIs REST — Endpoints](#8-apis-rest--endpoints)
10. [Visão — XHTMLs](#9-visão--xhtmls)
11. [Segurança](#10-segurança)
12. [Testes Unitários e Cobertura](#11-testes-unitários-e-cobertura)
13. [Banco de Dados — PostgreSQL](#12-banco-de-dados--postgresql)
14. [Cronograma de Implementação](#13-cronograma-de-implementação)
15. [Decisões Registradas e Pontos de Atenção](#14-decisões-registradas-e-pontos-de-atenção)

---

## 0. Confirmações Empíricas das Entidades Reais

> Estas informações foram extraídas diretamente do código-fonte do projeto e dos JARs.
> **O plano e o DDL devem se basear nestes valores, não em suposições.**

### 0.1 `AppBaseEntity` — Campos herdados por TODAS as entidades

| Campo Java | Coluna real | Tipo | Observação |
|---|---|---|---|
| `versao` | **`VS_VERSAO`** | `INTEGER NOT NULL` | `@Version` — NÃO redeclarar nas filhas |
| `dataUltAlteracao` | **`DT_ULT_ALTER`** | `TIMESTAMP NOT NULL` | Preenchido pelo framework |
| `usuarioUltAlteracao` | **`DS_USU_ALTER`** | `VARCHAR(150) NOT NULL` | Preenchido pelo framework |

### 0.2 `indExcPlc` — Campo TRANSIENTE do framework

> **Crítico:** `indExcPlc` está em `PlcBaseVO` como campo Java protegido **sem `@Column`**.
> Ele **não existe como coluna no banco**. O framework o gerencia em memória como um marcador
> transiente usado para indicar, durante a requisição, que um item de detalhe foi marcado para
> exclusão na tela. Portanto:
>
> - **NÃO usar `obj.indExcPlc` em NamedQueries** — o campo não é persistido e o Hibernate não o conhece.
> - **NÃO criar coluna `IND_EXC` no banco** esperando que o JPQL a filtre.
> - O comportamento final da persistência de um detalhe excluído logicamente em tela (exclusão física, orphan removal ou outro mecanismo) deve ser confirmado por teste de integração.
> - As NamedQueries de portfólio e de contagem **não devem filtrar `indExcPlc`**.

### 0.3 `Projeto.java` — Colunas reais

| Campo Java | Coluna real | Tipo |
|---|---|---|
| `id` | **`OID_PROJETO`** | `BIGINT` — Sequence `SE_PROJETO` |
| `nome` | **`NM_PROJETO`** | `VARCHAR(120) NOT NULL` |
| `descricao` | **`DS_PROJETO`** | `VARCHAR(4000)` |
| `dataInicio` | **`DT_INICIO`** | `TIMESTAMP` (nullable no legado — validar via Bean Validation) |
| `previsaoTermino` | **`DT_PREVISAO_TERMINO`** | `TIMESTAMP` |
| `dataRealTermino` | **`DT_REAL_TERMINO`** | `TIMESTAMP` |
| `orcamentoTotal` | **`VR_ORCAMENTO_TOTAL`** | `NUMERIC(15,2)` |
| `status` | **`TP_STATUS`** | `VARCHAR(30) NOT NULL` — default `EM_ANALISE` na entidade |
| `risco` | **`TP_RISCO`** | `VARCHAR(30) NOT NULL` — default `NAO_AVALIADO` na entidade |
| `gerenteResponsavel` | **`OID_GERENTE`** | FK → `OID_MEMBRO` |

> **Bug existente:** `@OneToMany` usa `mappedBy = "projeto"` E `@JoinColumn(name = "OID_PROJETO")`
> simultaneamente — inconsistência a corrigir. Remover `@JoinColumn` do lado `@OneToMany`.
>
> **Bug existente:** `risco` tem default `NAO_AVALIADO` que o plano havia removido do Enum.
> A entidade base precisa ser ajustada para usar o valor correto após remover `NAO_AVALIADO`.

### 0.4 `Membro.java` — Colunas reais

| Campo Java | Coluna real | Tipo |
|---|---|---|
| `id` | **`OID_MEMBRO`** | `BIGINT` — Sequence `SE_MEMBRO` |
| `nome` | **`NM_MEMBRO`** | `VARCHAR(120) NOT NULL` |
| `email` | **`DS_EMAIL`** | `VARCHAR(160)` |
| `atribuicao` | **`TP_ATRIBUICAO`** | `VARCHAR(30) NOT NULL` — Enum `AtribuicaoMembro` |
| `ativo` | **`ID_ATIVO`** | `VARCHAR(1)` — `PlcSimNao` (S/N) |

> **Decisão imposta pelo legado:** `Membro` usa `AtribuicaoMembro` (não `TipoVinculoMembro`).
> O plano propunha separar em dois enums, mas a entidade base já existe com `AtribuicaoMembro`.
> A estratégia é **estender** o enum existente para incluir `FUNCIONARIO`/`TERCEIRIZADO` como
> vínculos, mantendo os papéis de projeto em `PapelMembroProjeto` (novo).
> A coluna `TP_ATRIBUICAO` continuará existindo com os valores `FUNCIONARIO`/`TERCEIRIZADO`.

### 0.5 Sequências reais do PostgreSQL

```sql
CREATE SEQUENCE SE_PROJETO START 1 INCREMENT 1;
CREATE SEQUENCE SE_MEMBRO  START 1 INCREMENT 1;
-- SE_PROJETO_MEMBRO: verificar nome real na ProjetoMembroEntity
```

---

## 1. Arquitetura de Camadas

```
[Browser / Ajax]
    │ HTTP POST/GET
    ▼
[PlcMasterFilter → FacesServlet]
    ▼
[AppFacadeImpl — @PlcTransacaoGravacao / @PlcTransacaoLeitura]
    │ getBO(ProjetoEntity.class) → auto-wiring por nome
    ▼
[ProjetoManager extends PlcBaseBO]     ← Template Method: intercepta ciclo de vida
    │ delega para ProjetoAS
    ▼
[ProjetoAS extends PlcBaseAS]          ← Orquestra regras de negócio
    ├── CalculadoraRiscoProjeto         ← Testável sem contêiner
    ├── ProjetoDAO                      ← Apenas consultas e agregações
    └── MembroService                   ← Sincroniza espelho local com API externa
          └── MembroGateway             ← HTTP para servidor mock externo
    ▼
[ProjetoDAO / MembroDAO]
    ▼
[PostgreSQL via Hibernate]

[REST: /soa/service/*]
    ├── MembroControle
    │     ↓
    │   MembroService
    │     ├── MembroGateway → HTTP → Servidor Mock Externo
    │     └── MembroDAO → Espelho local
    └── PortfolioControle → AppFacadeImpl → ProjetoAS
```

> **Atenção:** A assinatura exata dos hooks `antesPersistencia` e `antesExclusao`,
> o mecanismo de injeção do `ProjetoAS` no Manager e se há transação ativa nesses hooks
> **devem ser confirmados empiricamente na Prova de Ambiente** (Passo 1 do cronograma).
>
> **Decisão após prova de ambiente (a preencher):**
> ```
> ProjetoAS:   localizado por _______________
> ProjetoDAO:  obtido por ___________________
> MembroGateway: criado por _________________
> ```

### Pacotes e Módulos

| Classe | Pacote | Módulo Maven |
|---|---|---|
| `ProjetoEntity`, `MembroEntity`, Enums | `br.com.prova.webprojetos.entidade.*` | `webprojetos_comuns` |
| DTOs, Exceções de integração | `br.com.prova.webprojetos.dto.*`, `gateway.*` | `webprojetos_comuns` |
| `IAppFacade` | `br.com.prova.webprojetos.facade` | `webprojetos_comuns` |
| `AppFacadeImpl` | `br.com.prova.webprojetos.facade` | `webprojetos_modelo` |
| `ProjetoManager`, `ProjetoAS`, `MembroService` | `br.com.prova.webprojetos.*` | `webprojetos_modelo` |
| `CalculadoraRiscoProjeto`, `DadosRiscoProjeto` | `br.com.prova.webprojetos.servico.projeto` | `webprojetos_modelo` |
| `ProjetoDAO`, `MembroDAO` | `br.com.prova.persistencia.hibernate.*` | `webprojetos_modelo` |
| `MembroGateway`, `MembroRestGateway`, Exceções | `br.com.prova.webprojetos.gateway` | `webprojetos_modelo` |
| `MembroControle`, `PortfolioControle` | `br.com.prova.webprojetos.controle.rest` | `webprojetos` |

---

## 2. Domínio — Entidades e Enums

### 2.1 `StatusProjeto.java` — Máquina de estados explícita

```java
package br.com.prova.webprojetos.entidade.projeto;

/**
 * Ciclo de vida de um Projeto.
 * Estados terminais: ENCERRADO e CANCELADO.
 * Transições declaradas explicitamente — sem dependência de ordinal().
 *
 * Decisão de domínio registrada: ENCERRADO é terminal para evitar que
 * a restrição de exclusão seja contornada via cancelamento posterior.
 */
public enum StatusProjeto {

    EM_ANALISE,         /* statusProjeto.EM_ANALISE=Em análise           */
    ANALISE_REALIZADA,  /* statusProjeto.ANALISE_REALIZADA=Análise realizada */
    ANALISE_APROVADA,   /* statusProjeto.ANALISE_APROVADA=Análise aprovada   */
    INICIADO,           /* statusProjeto.INICIADO=Iniciado                */
    PLANEJADO,          /* statusProjeto.PLANEJADO=Planejado              */
    EM_ANDAMENTO,       /* statusProjeto.EM_ANDAMENTO=Em andamento        */
    ENCERRADO,          /* statusProjeto.ENCERRADO=Encerrado              */
    CANCELADO;          /* statusProjeto.CANCELADO=Cancelado              */

    public boolean permiteTransicaoPara(StatusProjeto destino) {
        if (destino == null)                          return false;
        if (this == destino)                          return true;
        if (this == ENCERRADO || this == CANCELADO)   return false; // terminais
        if (destino == CANCELADO)                     return true;  // cancela de qualquer não-terminal

        switch (this) {
            case EM_ANALISE:        return destino == ANALISE_REALIZADA;
            case ANALISE_REALIZADA: return destino == ANALISE_APROVADA;
            case ANALISE_APROVADA:  return destino == INICIADO;
            case INICIADO:          return destino == PLANEJADO;
            case PLANEJADO:         return destino == EM_ANDAMENTO;
            case EM_ANDAMENTO:      return destino == ENCERRADO;
            default:                return false;
        }
    }

    // getLabel() removido para forçar tradução via ApplicationResources.properties
}
```

### 2.2 `RiscoProjeto.java`

```java
package br.com.prova.webprojetos.entidade.projeto;

public enum RiscoProjeto {
    BAIXO,  /* riscoProjeto.BAIXO=Baixo */
    MEDIO,  /* riscoProjeto.MEDIO=Médio */
    ALTO;   /* riscoProjeto.ALTO=Alto   */
    // getLabel() removido para forçar tradução via ApplicationResources.properties
}
```

### 2.3 `AtribuicaoMembro.java` — Enum existente a estender (NÃO criar `TipoVinculoMembro`)

> **Correção v7.0:** `Membro.java` já existe com `AtribuicaoMembro` na coluna `TP_ATRIBUICAO`.
> Criar `TipoVinculoMembro` exigiria alterar a entidade base e a coluna. Em vez disso,
> **estender** o `AtribuicaoMembro` com os valores de vínculo (`FUNCIONARIO`, `TERCEIRIZADO`),
> mantendo os papéis de projeto em `PapelMembroProjeto` (novo enum).

```java
// AtribuicaoMembro.java — ESTENDER o enum existente
public enum AtribuicaoMembro {
    FUNCIONARIO,   /* atribuicaoMembro.FUNCIONARIO=Funcionário   */
    TERCEIRIZADO,  /* atribuicaoMembro.TERCEIRIZADO=Terceirizado */

    // Legados: remover somente após eliminar todas as referências no banco e código
    ANALISTA,
    DESENVOLVEDOR,
    GERENTE;

    // getLabel() removido para forçar tradução via ApplicationResources.properties
}

// PapelMembroProjeto.java — NOVO enum, campo em ProjetoMembroEntity
public enum PapelMembroProjeto {
    GERENTE, ANALISTA, DESENVOLVEDOR, TESTER, STAKEHOLDER;
    // getLabel() removido para forçar tradução via ApplicationResources.properties
}
```

> **Impacto nas validações:** usar `membro.getAtribuicao() != AtribuicaoMembro.FUNCIONARIO`
> (não `membro.getTipoVinculo()` — campo inexistente na entidade real).

### 2.4 `MembroEntity.java` — Adicionar `idExterno` (colunas reais confirmadas)

> **Decisão arquitetural:** A API externa é a fonte oficial; o banco local é espelho/cache.
> `idExterno` mantém a correspondência com o ID do servidor mock.

```java
// MembroEntity já herda de Membro, que herda de AppBaseEntity.
// Adicionar em Membro.java (que é @MappedSuperclass):

// Novo campo: ID externo para rastreamento da API mock
@Column(name = "ID_EXTERNO", nullable = true, unique = true)  // nullable para compatibilidade na migração
private Long idExterno;

// Mudar "atribuicao" para aceitar FUNCIONARIO e TERCEIRIZADO
// Alterar default: era AtribuicaoMembro.ANALISTA — ajustar para que o formulário defina
// private AtribuicaoMembro atribuicao = AtribuicaoMembro.FUNCIONARIO;

// Campo "ativo" já existe (PlcSimNao): usar na query de lookup de funcionários
```

> **Colunas reais confirmadas:**
> - PK: `OID_MEMBRO` (sequence `SE_MEMBRO`)
> - Nome: `NM_MEMBRO VARCHAR(120) NOT NULL`
> - Email: `DS_EMAIL VARCHAR(160)`
> - Atribuição: `TP_ATRIBUICAO VARCHAR(30) NOT NULL`
> - Ativo: `ID_ATIVO VARCHAR(1)` — `PlcSimNao.S` = ativo
> - Auditoria herdada: `VS_VERSAO`, `DT_ULT_ALTER`, `DS_USU_ALTER`

**NamedQueries (Lookup e Ativos):**
```java
@NamedQueries({
    @NamedQuery(
        name = "MembroEntity.querySelLookup",
        query = "select new MembroEntity(obj.id, obj.nome) " +
                "from MembroEntity obj " +
                "where obj.id = ?"
    ),
    @NamedQuery(
        name = "MembroEntity.recuperaFuncionariosAtivos",
        query = "from MembroEntity obj " +
                "where obj.atribuicao = :atribuicao " +
                "and obj.ativo = :ativo " +
                "order by obj.nome"
    )
})
```

### 2.5 `Projeto.java` — Correções no `@MappedSuperclass` existente

> **Importante:** `Projeto.java` é o `@MappedSuperclass` que contém os campos.
> `ProjetoEntity.java` é apenas o `@Entity` com construtores de projeção.
> As correções devem ser feitas em `Projeto.java`, não em `ProjetoEntity.java`.

**Colunas reais confirmadas (usar estas em todas as referências do plano):**

```java
// PK (já correto em Projeto.java)
@Id
@GeneratedValue(strategy = GenerationType.AUTO, generator = "SE_PROJETO")
@Column(name = "OID_PROJETO", nullable = false)
private Long id;

// Nome (corrigir coluna de NOME para NM_PROJETO)
@NotNull @Size(min = 1, max = 120)
@Column(name = "NM_PROJETO", nullable = false, length = 120)
private String nome;

// Descrição (coluna real: DS_PROJETO)
@NotNull @Size(min = 1, max = 4000)
@Column(name = "DS_PROJETO", nullable = false, length = 4000)
private String descricao;

// Orçamento (coluna real: VR_ORCAMENTO_TOTAL, precision 15)
@NotNull
@Column(name = "VR_ORCAMENTO_TOTAL", nullable = true, precision = 15, scale = 2)
private BigDecimal orcamentoTotal;

// Datas (adicionar @NotNull nas anotações que faltaram, mesmo mantendo nullable=true no BD temporariamente)
@NotNull
@Temporal(TemporalType.DATE)
@Column(name = "DT_INICIO", nullable = true)
private Date dataInicio;

@NotNull
@Temporal(TemporalType.DATE)
@Column(name = "DT_PREVISAO_TERMINO", nullable = true)
private Date previsaoTermino;

// Status — já correto com default EM_ANALISE e coluna TP_STATUS
@Enumerated(EnumType.STRING)
@Column(name = "TP_STATUS", nullable = false, length = 30)
private StatusProjeto status = StatusProjeto.EM_ANALISE;

// Risco — coluna real TP_RISCO; default NAO_AVALIADO deve ser ALTERADO para null
// após remover NAO_AVALIADO do enum:
@Enumerated(EnumType.STRING)
@Column(name = "TP_RISCO", nullable = false, length = 30)
private RiscoProjeto risco;  // sem default — NOT NULL expõe falha de cálculo não executado

// Gerente (coluna real: OID_GERENTE referencia OID_MEMBRO)
@NotNull
@ManyToOne(targetEntity = MembroEntity.class, fetch = FetchType.LAZY)
@JoinColumn(name = "OID_GERENTE", referencedColumnName = "OID_MEMBRO", nullable = true)
// Manter nullable = true no legado; validação de obrigatoriedade via Bean Validation/@NotNull
private MembroEntity gerenteResponsavel;

// BUG A CORRIGIR: remover @JoinColumn do lado @OneToMany (já tem mappedBy)
@OneToMany(targetEntity = ProjetoMembroEntity.class, fetch = FetchType.LAZY,
           cascade = CascadeType.ALL, mappedBy = "projeto")
private List<ProjetoMembro> membros;

    // @Version NÃO redeclarado aqui — herdado de AppBaseEntity como VS_VERSAO
}
```

### 2.6 NamedQueries de `ProjetoEntity`

> **Correção v7.0:** `indExcPlc` é campo transiente — **não usar em JPQL**.
> Como não há coluna persistida de "ativo", a unicidade do nome do projeto usará a
> constraint física normal (`CONSTRAINT UK_PROJETO_NOME UNIQUE (NM_PROJETO)`).
> A exclusão lógica é feita apenas em memória/UI pelo framework, mas o projeto (master)
> usará exclusão física se for apagado, logo o nome voltará a ficar disponível.

```java
@NamedQueries({
    @NamedQuery(name = "ProjetoEntity.queryMan",
        query = "from ProjetoEntity obj order by obj.nome"),
    @NamedQuery(name = "ProjetoEntity.querySel",
        // Construtores confirmados na ProjetoEntity.java (id, nome, dataInicio, status, risco)
        query = "select new ProjetoEntity(obj.id, obj.nome, obj.dataInicio, obj.status, obj.risco) " +
                "from ProjetoEntity obj order by obj.nome asc"),
    @NamedQuery(name = "ProjetoEntity.querySelLookup",
        // Construtor (id, nome) confirmado na ProjetoEntity.java
        query = "select new ProjetoEntity(obj.id, obj.nome) from ProjetoEntity obj " +
                "where obj.id = ? order by obj.nome asc"),
    // Unicidade
    @NamedQuery(name = "ProjetoEntity.naoDeveExistirNomeInclusao",
        query = "select count(*) from ProjetoEntity obj " +
                "where obj.nome = :nome"),
    @NamedQuery(name = "ProjetoEntity.naoDeveExistirNomeAlteracao",
        query = "select count(*) from ProjetoEntity obj " +
                "where obj.nome = :nome and obj.id <> :id"),
    // Portfólio — sem filtro indExcPlc (campo não persistido)
    @NamedQuery(name = "ProjetoEntity.contaPorStatus",
        query = "select obj.status, count(obj) from ProjetoEntity obj group by obj.status"),
    @NamedQuery(name = "ProjetoEntity.somatorioOrcamentoPorStatus",
        query = "select obj.status, sum(obj.orcamentoTotal) from ProjetoEntity obj " +
                "group by obj.status"),
    @NamedQuery(name = "ProjetoEntity.recuperaEncerrados",
        query = "from ProjetoEntity obj " +
                "where obj.status = :status " +
                "  and obj.dataInicio is not null " +
                "  and obj.dataRealTermino is not null")
})
```

> **Política de unicidade de nome:** O projeto não possui indicador persistido de exclusão.
> A exclusão do master será física.
> A unicidade será garantida por `CONSTRAINT UK_PROJETO_NOME UNIQUE (NM_PROJETO)`.
> Após a exclusão física, o nome volta a ficar disponível.

### 2.7 NamedQueries de `ProjetoMembroEntity`

> **Correção v7.0:** Removido `indExcPlc` (campo transiente). A contagem de projetos
> do membro deve verificar o nome real da sequence na ProjetoMembroEntity (Prova de Ambiente).

```java
@NamedQueries({
    @NamedQuery(name = "ProjetoMembroEntity.queryMan",
        query = "from ProjetoMembroEntity obj"),
    @NamedQuery(name = "ProjetoMembroEntity.contaProjetosAtivosPorMembro",
        // indExcPlc removido — campo transiente, não persistido
        query = "select count(distinct pm.projeto.id) from ProjetoMembroEntity pm " +
                "where pm.membro.id = :membroId " +
                "  and pm.projeto.id <> :projetoId " +
                "  and pm.projeto.status not in (:statusEncerrado, :statusCancelado)"),
    @NamedQuery(name = "ProjetoMembroEntity.contaMembrosUnicos",
        // indExcPlc removido — sem coluna correspondente no banco
        query = "select count(distinct pm.membro.id) from ProjetoMembroEntity pm")
})
```

### 2.8 `ApplicationResources.properties`

```properties
statusProjeto.EM_ANALISE=Em an\u00e1lise
statusProjeto.ANALISE_REALIZADA=An\u00e1lise realizada
statusProjeto.ANALISE_APROVADA=An\u00e1lise aprovada
statusProjeto.INICIADO=Iniciado
statusProjeto.PLANEJADO=Planejado
statusProjeto.EM_ANDAMENTO=Em andamento
statusProjeto.ENCERRADO=Encerrado
statusProjeto.CANCELADO=Cancelado

riscoProjeto.BAIXO=Baixo
riscoProjeto.MEDIO=M\u00e9dio
riscoProjeto.ALTO=Alto

atribuicaoMembro.FUNCIONARIO=Funcion\u00e1rio
atribuicaoMembro.TERCEIRIZADO=Terceirizado

papelMembroProjeto.GERENTE=Gerente
papelMembroProjeto.ANALISTA=Analista
papelMembroProjeto.DESENVOLVEDOR=Desenvolvedor
papelMembroProjeto.TESTER=Tester
papelMembroProjeto.STAKEHOLDER=Stakeholder

webprojetos.projeto.status.transicao.invalida=Transi\u00e7\u00e3o inv\u00e1lida\: {0} n\u00e3o pode ir para {1}.
webprojetos.projeto.status.inicial=Todo projeto deve iniciar com o status Em an\u00e1lise.
webprojetos.projeto.exclusao.bloqueada=Projetos com status {0} n\u00e3o podem ser exclu\u00eddos.
webprojetos.projeto.gerente.obrigatorio=O gerente respons\u00e1vel \u00e9 obrigat\u00f3rio.
webprojetos.projeto.gerente.somente.funcionario=O gerente deve ter v\u00ednculo Funcion\u00e1rio.
webprojetos.projeto.gerente.fora.equipe=O gerente deve ser membro ativo da equipe do projeto.
webprojetos.projeto.membro.obrigatorio=Cada linha deve ter um membro selecionado.
webprojetos.projeto.membro.papel.obrigatorio=O papel do membro no projeto \u00e9 obrigat\u00f3rio.
webprojetos.projeto.membro.somente.funcionario=Somente membros com v\u00ednculo Funcion\u00e1rio podem ser associados.
webprojetos.projeto.membro.limite.projeto=Um projeto deve ter entre 1 e 10 membros ativos. Atual\: {0}.
webprojetos.projeto.membro.limite.membro=O membro {0} j\u00e1 est\u00e1 em {1} outros projeto(s) ativo(s).
webprojetos.projeto.membro.duplicado=O membro {0} j\u00e1 est\u00e1 associado a este projeto.
webprojetos.projeto.data.previsao.invalida=A previs\u00e3o de t\u00e9rmino n\u00e3o pode ser anterior \u00e0 data de in\u00edcio.
webprojetos.projeto.data.real.invalida=A data real de t\u00e9rmino n\u00e3o pode ser anterior \u00e0 data de in\u00edcio.
webprojetos.projeto.data.real.obrigatoria=A data real de t\u00e9rmino \u00e9 obrigat\u00f3ria ao encerrar o projeto.
webprojetos.projeto.orcamento.invalido=O or\u00e7amento total deve ser positivo.
webprojetos.projeto.nome.duplicado=J\u00e1 existe um projeto com o nome {0}.
```

---

## 3. Regras de Negócio Detalhadas

### 3.1 `DadosRiscoProjeto.java` — Realmente imutável com cópias defensivas

```java
package br.com.prova.webprojetos.servico.projeto;

import java.math.BigDecimal;
import java.util.Calendar;
import java.util.Date;

/**
 * Objeto de valor imutável para cálculo de risco.
 * Date é mutável: cópias defensivas no construtor e nos getters garantem imutabilidade real.
 */
public final class DadosRiscoProjeto {

    private final BigDecimal orcamentoTotal;
    private final Date dataInicio;
    private final Date previsaoTermino;

    public DadosRiscoProjeto(BigDecimal orcamentoTotal, Date dataInicio, Date previsaoTermino) {
        this.orcamentoTotal  = orcamentoTotal;
        this.dataInicio      = copiar(dataInicio);
        this.previsaoTermino = copiar(previsaoTermino);
    }

    public BigDecimal getOrcamentoTotal()  { return orcamentoTotal; }
    public Date       getDataInicio()      { return copiar(dataInicio); }
    public Date       getPrevisaoTermino() { return copiar(previsaoTermino); }

    /**
     * Retorna true se a previsão de término ultrapassa a data de início
     * acrescida de limiteMeses meses.
     *
     * Implementação: Calendar.add(MONTH, limiteMeses) + after().
     * Garante exatidão nos limites: 31/01 + 3 meses = 30/04 (não 01/05).
     *
     * Exemplo: início=31/01, fim=01/05, limite=3 → 31/01+3m=30/04 → 01/05.after(30/04)=true → ultrapassou.
     * Exemplo: início=31/01, fim=01/04, limite=3 → 31/01+3m=30/04 → 01/04.after(30/04)=false → não ultrapassou.
     */
    public boolean prazoUltrapassaMeses(int limiteMeses) {
        Calendar dataInicioCal = Calendar.getInstance();
        dataInicioCal.setTime(dataInicio);
        normalizar(dataInicioCal);

        Calendar dataLimite = Calendar.getInstance();
        dataLimite.setTime(dataInicio);
        normalizar(dataLimite);
        dataLimite.add(Calendar.MONTH, limiteMeses);

        Calendar previsaoTerminoCal = Calendar.getInstance();
        previsaoTerminoCal.setTime(previsaoTermino);
        normalizar(previsaoTerminoCal);

        return previsaoTerminoCal.after(dataLimite);
    }

    private static void normalizar(Calendar calendar) {
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
    }

    private static Date copiar(Date data) {
        return data == null ? null : new Date(data.getTime());
    }
}
```

### 3.2 `CalculadoraRiscoProjeto.java`

```java
package br.com.prova.webprojetos.servico.projeto;

import java.math.BigDecimal;
import br.com.prova.webprojetos.entidade.projeto.RiscoProjeto;

/**
 * Calcula o risco de um projeto com base em orçamento e prazo.
 * Sem dependência de JPA, JSF ou jCompany — instanciável diretamente nos testes.
 *
 * Regras:
 *   ALTO:  orcamento > 500k OU prazo > 6 meses (avaliado primeiro)
 *   MEDIO: orcamento > 100k OU prazo > 3 meses
 *   BAIXO: demais casos
 */
public final class CalculadoraRiscoProjeto {

    private static final BigDecimal LIMITE_ORCAMENTO_BAIXO = new BigDecimal("100000");
    private static final BigDecimal LIMITE_ORCAMENTO_MEDIO = new BigDecimal("500000");
    private static final int        LIMITE_MESES_BAIXO     = 3;
    private static final int        LIMITE_MESES_MEDIO     = 6;

    public RiscoProjeto calcular(DadosRiscoProjeto dados) {
        validar(dados);
        if (ehAltoRisco(dados))  return RiscoProjeto.ALTO;
        if (ehMedioRisco(dados)) return RiscoProjeto.MEDIO;
        return RiscoProjeto.BAIXO;
    }

    private boolean ehAltoRisco(DadosRiscoProjeto dados) {
        return dados.getOrcamentoTotal().compareTo(LIMITE_ORCAMENTO_MEDIO) > 0
            || dados.prazoUltrapassaMeses(LIMITE_MESES_MEDIO);
    }

    private boolean ehMedioRisco(DadosRiscoProjeto dados) {
        return dados.getOrcamentoTotal().compareTo(LIMITE_ORCAMENTO_BAIXO) > 0
            || dados.prazoUltrapassaMeses(LIMITE_MESES_BAIXO);
    }

    private void validar(DadosRiscoProjeto dados) {
        if (dados == null || dados.getOrcamentoTotal() == null
                || dados.getDataInicio() == null || dados.getPrevisaoTermino() == null) {
            throw new IllegalArgumentException(
                "Orçamento, data de início e previsão de término são obrigatórios.");
        }
        if (dados.getOrcamentoTotal().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("O orçamento total deve ser positivo.");
        }
        if (dados.getPrevisaoTermino().before(dados.getDataInicio())) {
            throw new IllegalArgumentException(
                "A previsão de término não pode ser anterior à data de início.");
        }
    }
}
```

### 3.3 Validação de Status

```java
// ProjetoAS
public void validarStatusInicial(ProjetoEntity projeto, boolean inclusao) throws PlcException {
    // status pode ser null se o campo não foi inicializado — tratar antes de comparar
    if (inclusao && projeto.getStatus() != StatusProjeto.EM_ANALISE) {
        throw new AppException("webprojetos.projeto.status.inicial");
    }
}

public void validarTransicaoStatus(StatusProjeto atual, StatusProjeto novo) throws PlcException {
    if (atual == null || novo == null) {
        throw new AppException("#Status atual e novo são obrigatórios.");
    }
    if (!atual.permiteTransicaoPara(novo)) {
        throw new AppException("webprojetos.projeto.status.transicao.invalida",
            new Object[]{ atual.getLabel(), novo.getLabel() });
    }
}
```

### 3.4 Validação de Exclusão

```java
public void validarExclusao(ProjetoEntity projeto) throws PlcException {
    StatusProjeto s = projeto.getStatus();
    if (s == StatusProjeto.INICIADO
     || s == StatusProjeto.EM_ANDAMENTO
     || s == StatusProjeto.ENCERRADO) {
        throw new AppException("webprojetos.projeto.exclusao.bloqueada",
            new Object[]{ s.getLabel() });
    }
}
```

Status que permitem exclusão: `EM_ANALISE`, `ANALISE_REALIZADA`, `ANALISE_APROVADA`, `PLANEJADO`, `CANCELADO`.

### 3.5 Validação de Dados Básicos

```java
public void validarDadosBasicos(ProjetoEntity projeto) throws PlcException {
    if (projeto.getOrcamentoTotal() != null
            && projeto.getOrcamentoTotal().compareTo(BigDecimal.ZERO) <= 0) {
        throw new AppException("webprojetos.projeto.orcamento.invalido");
    }
    // before() permite datas iguais (projeto de 1 dia é válido)
    if (projeto.getDataInicio() != null && projeto.getPrevisaoTermino() != null
            && projeto.getPrevisaoTermino().before(projeto.getDataInicio())) {
        throw new AppException("webprojetos.projeto.data.previsao.invalida");
    }
    if (projeto.getStatus() == StatusProjeto.ENCERRADO
            && projeto.getDataRealTermino() == null) {
        throw new AppException("webprojetos.projeto.data.real.obrigatoria");
    }
    if (projeto.getDataRealTermino() != null && projeto.getDataInicio() != null
            && projeto.getDataRealTermino().before(projeto.getDataInicio())) {
        throw new AppException("webprojetos.projeto.data.real.invalida");
    }
}
```

### 3.6 Validação de Membros

```java
/**
 * Valida membros e retorna o Set de IDs ativos para reutilização na validação do gerente.
 * Correções aplicadas: HashSet para O(1), nulo lança exceção, papel nulo lança exceção,
 * ID nulo validado, contagem exclui projeto atual.
 */
public Set<Long> validarMembros(ProjetoEntity projeto) throws PlcException {
    List<ProjetoMembro> membros = projeto.getMembros();
    if (membros == null || membros.isEmpty()) {
        throw new AppException("webprojetos.projeto.membro.limite.projeto",
            new Object[]{ Integer.valueOf(0) });
    }

    int       membrosAtivos = 0;
    Set<Long> idsVistos     = new HashSet<Long>(); // Java 5 tem Generics e HashSet

    for (int i = 0; i < membros.size(); i++) {
        ProjetoMembro pm = (ProjetoMembro) membros.get(i);
        if ("S".equals(pm.getIndExcPlc())) continue;

        MembroEntity membro = pm.getMembro();
        if (membro == null) {
            throw new AppException("webprojetos.projeto.membro.obrigatorio");
        }
        if (membro.getId() == null) {
            throw new AppException("#O membro deve estar previamente cadastrado.");
        }
        if (pm.getPapel() == null) {
            throw new AppException("webprojetos.projeto.membro.papel.obrigatorio");
        }
        if (membro.getAtribuicao() != AtribuicaoMembro.FUNCIONARIO) {
            throw new AppException("webprojetos.projeto.membro.somente.funcionario");
        }
        if (membro.getAtivo() != PlcSimNao.S) {
            throw new AppException("#Somente membros ativos podem ser associados.");
        }
        // add retorna false se já continha: duplicata detectada em O(1)
        if (!idsVistos.add(membro.getId())) {
            throw new AppException("webprojetos.projeto.membro.duplicado",
                new Object[]{ membro.getNome() });
        }

        Long projetoId = projeto.getId() != null ? projeto.getId() : Long.valueOf(-1L);
        long projetosDoMembro = projetoDAO.contaProjetosAtivosPorMembro(
            membro.getId(), projetoId);
        if (projetosDoMembro >= 3) {
            throw new AppException("webprojetos.projeto.membro.limite.membro",
                new Object[]{ membro.getNome(), Long.valueOf(projetosDoMembro) });
        }
        membrosAtivos++;
    }

    if (membrosAtivos < 1 || membrosAtivos > 10) {
        throw new AppException("webprojetos.projeto.membro.limite.projeto",
            new Object[]{ Integer.valueOf(membrosAtivos) });
    }
    return idsVistos;
}
```

### 3.7 Validação do Gerente Responsável

```java
public void validarGerenteResponsavel(ProjetoEntity projeto,
                                       Set<Long> idsMembroAtivos) throws PlcException {
    MembroEntity gerente = projeto.getGerenteResponsavel();
    if (gerente == null) {
        throw new AppException("webprojetos.projeto.gerente.obrigatorio");
    }
    if (gerente.getAtribuicao() != AtribuicaoMembro.FUNCIONARIO) {
        throw new AppException("webprojetos.projeto.gerente.somente.funcionario");
    }
    if (gerente.getAtivo() != PlcSimNao.S) {
        throw new AppException("#O gerente responsável deve estar ativo.");
    }
    if (gerente.getId() == null || !idsMembroAtivos.contains(gerente.getId())) {
        throw new AppException("webprojetos.projeto.gerente.fora.equipe");
    }
}
```

---

## 4. Integração com o Ciclo de Vida jCompany (Manager)

> **Suposições a confirmar na Prova de Ambiente:**
> - Assinatura exata de `antesPersistencia` e `antesExclusao`.
> - Mecanismo de injeção do `ProjetoAS`.
> - Se há transação ativa em `antesPersistencia`.
>
> **A decisão concreta de injeção deve ser registrada e o TODOs eliminados antes da entrega.**

```java
package br.com.prova.webprojetos.modelo;

import java.util.Set;
import com.powerlogic.jcompany.comuns.PlcBaseVO;
import com.powerlogic.jcompany.comuns.PlcException;
import com.powerlogic.jcompany.modelo.PlcBaseBO;
import br.com.prova.webprojetos.entidade.projeto.ProjetoEntity;
import br.com.prova.webprojetos.servico.projeto.ProjetoAS;

/**
 * Business Object para ProjetoEntity.
 * Auto-wiring: ProjetoEntity → ProjetoManager (sem configuração XML).
 * Não contém regras — delega inteiramente para ProjetoAS.
 */
public class ProjetoManager extends AppManager {

    // Mecanismo de injeção definido após Prova de Ambiente.
    // Setter com guarda-nulo garante fail-fast na composição.
    private ProjetoAS projetoAS;

    public void setProjetoAS(ProjetoAS projetoAS) {
        if (projetoAS == null) {
            throw new IllegalArgumentException("ProjetoAS é obrigatório.");
        }
        this.projetoAS = projetoAS;
    }

    @Override
    protected void antesPersistencia(PlcBaseVO entidadeAtual,
                                      PlcBaseVO entidadeAnterior,
                                      String modoGravacao) throws PlcException {
        ProjetoEntity projeto  = (ProjetoEntity) entidadeAtual;
        boolean       inclusao = (entidadeAnterior == null);

        projetoAS.validarStatusInicial(projeto, inclusao);
        projetoAS.validarDadosBasicos(projeto);

        if (!inclusao) {
            ProjetoEntity anterior = (ProjetoEntity) entidadeAnterior;
            projetoAS.validarTransicaoStatus(anterior.getStatus(), projeto.getStatus());
        }

        Set<Long> idsAtivos = projetoAS.validarMembros(projeto);
        projetoAS.validarGerenteResponsavel(projeto, idsAtivos);
        projetoAS.calcularEAtualizarRisco(projeto);
    }

    @Override
    protected void antesExclusao(PlcBaseVO entidade) throws PlcException {
        ProjetoEntity projeto = (ProjetoEntity) entidade;
        projetoAS.validarExclusao(projeto);
    }
}
```

---

## 5. Camada de Serviço (ProjetoAS)

> **Descrição correta:** Serviço de aplicação testável sem contêiner JSF/JEE.
> Herda de `PlcBaseAS` e usa `PlcException` — não é "Java puro", mas é isolável para testes.

```java
package br.com.prova.webprojetos.servico.projeto;

import java.math.BigDecimal;
import java.util.Calendar;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.powerlogic.jcompany.comuns.PlcException;
import com.powerlogic.jcompany.modelo.PlcBaseAS;
import br.com.prova.persistencia.hibernate.projeto.ProjetoDAO;
import br.com.prova.webprojetos.comuns.AppException;
import br.com.prova.webprojetos.dto.PortfolioResumoDTO;
import br.com.prova.webprojetos.entidade.membro.AtribuicaoMembro;
import br.com.prova.webprojetos.entidade.membro.MembroEntity;
import br.com.prova.webprojetos.entidade.projeto.*;
import com.powerlogic.jcompany.dominio.tipo.PlcSimNao;

public class ProjetoAS extends PlcBaseAS {

    private ProjetoDAO projetoDAO;
    private final CalculadoraRiscoProjeto calculadoraRisco;

    /** 
     * Construtor de produção (mecanismo real de injeção documentado pelo jCompany).
     * Nota: A assinatura exata confirmada é @Inject public ProjetoAS(@QPlcDefault PlcIocModeloUtil ioc)
     */
    @Inject
    public ProjetoAS(@QPlcDefault PlcIocModeloUtil ioc) {
        this.projetoDAO = (ProjetoDAO) ioc.getObjetoPersistencia(ProjetoDAO.class);
        this.calculadoraRisco = new CalculadoraRiscoProjeto();
    }

    /** Construtor para testes unitários */
    public ProjetoAS(ProjetoDAO projetoDAO, CalculadoraRiscoProjeto calculadoraRisco) {
        this.projetoDAO       = projetoDAO;
        this.calculadoraRisco = calculadoraRisco;
    }

    public void calcularEAtualizarRisco(ProjetoEntity projeto) {
        DadosRiscoProjeto dados = new DadosRiscoProjeto(
            projeto.getOrcamentoTotal(), projeto.getDataInicio(), projeto.getPrevisaoTermino());
        projeto.setRisco(calculadoraRisco.calcular(dados));
    }

    // validarStatusInicial, validarTransicaoStatus, validarExclusao,
    // validarDadosBasicos, validarMembros, validarGerenteResponsavel
    // → implementações completas nas Seções 3.3 a 3.7

    /**
     * Monta PortfolioResumoDTO. DAO retorna dados brutos; lógica de média aqui.
     * Unidade: DIAS (explicitada no DTO, README e OpenAPI).
     * Denominador: apenas projetos com datas válidas.
     */
    public PortfolioResumoDTO recuperarPortfolio() throws PlcException {
        Map<String, Long>       quant     = projetoDAO.quantidadePorStatus();
        Map<String, BigDecimal> orc       = projetoDAO.totalOrcadoPorStatus();
        List<ProjetoEntity>     encerrados = projetoDAO.recuperarEncerrados();
        BigDecimal              media     = calcularMediaEmDias(encerrados);
        long                    membros   = projetoDAO.totalMembrosUnicos();
        return new PortfolioResumoDTO(quant, orc, media, membros);
    }

    /**
     * Média de duração em dias civis.
     * Calendários normalizados (hora 00:00:00.000) evitam artefatos de fuso horário.
     * Projeto iniciado e encerrado no mesmo dia = 0 dias (duração transcorrida).
     * Denominador = projetos com datas válidas (não o total de encerrados).
     */
    private BigDecimal calcularMediaEmDias(List<ProjetoEntity> encerrados) {
        if (encerrados == null || encerrados.isEmpty()) return BigDecimal.ZERO;

        long totalDias      = 0L;
        int  projetosValidos = 0;

        Iterator<ProjetoEntity> it = encerrados.iterator();
        while (it.hasNext()) {
            ProjetoEntity p = it.next();
            if (p.getDataInicio() != null && p.getDataRealTermino() != null
                    && !p.getDataRealTermino().before(p.getDataInicio())) {
                totalDias += calcularDiasEntre(p.getDataInicio(), p.getDataRealTermino());
                projetosValidos++;
            }
        }

        if (projetosValidos == 0) return BigDecimal.ZERO;
        return BigDecimal.valueOf(totalDias)
               .divide(BigDecimal.valueOf(projetosValidos), 2, BigDecimal.ROUND_HALF_UP);
    }

    /**
     * Conta dias civis entre duas datas usando Calendar normalizado.
     * Normalização elimina diferenças de hora/minuto/segundo/ms,
     * tornando o cálculo imune a mudanças de horário de verão.
     */
    private long calcularDiasEntre(java.util.Date inicio, java.util.Date fim) {
        Calendar cursor = Calendar.getInstance();
        cursor.setTime(inicio);
        normalizar(cursor);

        Calendar limite = Calendar.getInstance();
        limite.setTime(fim);
        normalizar(limite);

        long dias = 0L;
        while (cursor.before(limite)) {
            cursor.add(Calendar.DAY_OF_MONTH, 1);
            dias++;
        }
        return dias;
    }

    private void normalizar(Calendar cal) {
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
    }
}
```

### 5.1 `PortfolioResumoDTO.java` — Realmente imutável

```java
package br.com.prova.webprojetos.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * DTO imutável do relatório de portfólio.
 * mediaDuracaoEncerradosEmDias: unidade DIAS (documentada no README e OpenAPI).
 * Mapas protegidos por Collections.unmodifiableMap.
 */
public final class PortfolioResumoDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Map<String, Long>       quantidadePorStatus;
    private final Map<String, BigDecimal> totalOrcadoPorStatus;
    private final BigDecimal              mediaDuracaoEncerradosEmDias;
    private final long                    totalMembrosUnicosAlocados;

    public PortfolioResumoDTO(Map<String, Long> quantidadePorStatus,
                               Map<String, BigDecimal> totalOrcadoPorStatus,
                               BigDecimal mediaDuracaoEncerradosEmDias,
                               long totalMembrosUnicosAlocados) {
        this.quantidadePorStatus          = Collections.unmodifiableMap(
            new HashMap<String, Long>(quantidadePorStatus));
        this.totalOrcadoPorStatus         = Collections.unmodifiableMap(
            new HashMap<String, BigDecimal>(totalOrcadoPorStatus));
        this.mediaDuracaoEncerradosEmDias = mediaDuracaoEncerradosEmDias;
        this.totalMembrosUnicosAlocados   = totalMembrosUnicosAlocados;
    }

    public Map<String, Long>       getQuantidadePorStatus()          { return quantidadePorStatus; }
    public Map<String, BigDecimal> getTotalOrcadoPorStatus()         { return totalOrcadoPorStatus; }
    public BigDecimal              getMediaDuracaoEncerradosEmDias() { return mediaDuracaoEncerradosEmDias; }
    public long                    getTotalMembrosUnicosAlocados()   { return totalMembrosUnicosAlocados; }
}
```

---

## 6. Persistência — DAOs

> O DAO retorna apenas dados brutos. Toda lógica reside no AS.

```java
public class ProjetoDAO extends AppBaseDAO {
    private static final long serialVersionUID = 1L;

    public long contaProjetosAtivosPorMembro(Long membroId, Long projetoIdAtual) throws PlcException {
        Long count = (Long) recuperaNamedQuery(
            "ProjetoMembroEntity.contaProjetosAtivosPorMembro",
            new String[]{ "membroId", "projetoId", "statusEncerrado", "statusCancelado" },
            new Object[]{ membroId, projetoIdAtual, StatusProjeto.ENCERRADO, StatusProjeto.CANCELADO }
        ).getSingleResult();
        return count != null ? count.longValue() : 0L;
    }

    public Map<String, Long> quantidadePorStatus() throws PlcException { /* ... */ }
    public Map<String, BigDecimal> totalOrcadoPorStatus() throws PlcException { /* ... */ }

    public List<ProjetoEntity> recuperarEncerrados() throws PlcException {
        return recuperaNamedQuery(
            "ProjetoEntity.recuperaEncerrados",
            new String[]{ "status" },
            new Object[]{ StatusProjeto.ENCERRADO }
        ).getResultList();
    }

    public long totalMembrosUnicos() throws PlcException { /* ... */ }
}
```

---

## 7. Integração Externa — Gateway e MembroService

### 7.1 Arquitetura de Sincronização

```
API Externa Mock (servidor separado)
        ↓ HTTP
MembroRestGateway              ← implementação concreta de MembroGateway
        ↓
MembroService                  ← PONTO DE ENTRADA PARA O CONTROLLER
    ├── MembroGateway             (cria, busca na API)
    ├── MembroDAO                 (cria/atualiza espelho local)
    └── MembroMapper              (DTO → Entity)
        ↓
MembroEntity (banco local)     ← espelho com idExterno
        ↓
ProjetoMembroEntity            ← referencia o registro local
```

> **Correção v7.0:** O controller (`MembroControle`) **não chama `MembroGateway` diretamente**.
> Toda interação passa pelo `MembroService`, que decide quando consultar a API e quando usar o espelho.

### 7.1.1 Política de Sincronização Explícita

> **Problema resolvido:** "sincronizar antes de cada uso" torna a gravação de projeto
> dependente da disponibilidade da API mock. Um projeto ativo pode ter sua descrição
> alterada mesmo com a API fora do ar.

| Operação | Chama API? | Comportamento |
|---|---|---|
| Criar membro | Sim | `gateway.criar()` → `sincronizarEspelho()` |
| Buscar membro por ID externo | Sim | `gateway.buscarPorIdExterno()` → `sincronizarEspelho()` |
| Listar membros | Sim | `gateway.listarTodos()` → sincroniza cada item |
| Gravar projeto (incluir/alterar) | **Não** | Usa espelho local; não chama API |
| Encerrar projeto | **Não** | Usa espelho local |
| Sincronização manual | Opcional | Endpoint admin ou cron job |

> **Consequência:** Alterações de nome ou vínculo na API não são refletidas automaticamente.
> Isso é aceitável para o desafio — documentar no README.

### 7.2 `MembroService.java` — Implementação completa

```java
package br.com.prova.webprojetos.servico.membro;

import br.com.prova.persistencia.hibernate.membro.MembroDAO;
import br.com.prova.webprojetos.dto.MembroCriacaoDTO;
import br.com.prova.webprojetos.dto.MembroRespostaDTO;
import br.com.prova.webprojetos.entidade.membro.AtribuicaoMembro;
import br.com.prova.webprojetos.entidade.membro.MembroEntity;
import br.com.prova.webprojetos.gateway.MembroGateway;
import br.com.prova.webprojetos.gateway.MembroIntegracaoException;
import br.com.prova.webprojetos.gateway.MembroNaoEncontradoException;
import br.com.prova.webprojetos.gateway.ServicoMembroIndisponivelException;
import com.powerlogic.jcompany.comuns.PlcException;
import com.powerlogic.jcompany.dominio.tipo.PlcSimNao;

/**
 * Ponto de entrada para operações de membro.
 * Coordena a API externa (fonte oficial) com o espelho local.
 * Política: gravação de projeto usa SEMPRE o espelho local, sem chamar a API.
 * 
 * ATENÇÃO - TRANSAÇÃO: A parte local (sincronizarEspelho) requer transação (@PlcTransacaoGravacao
 * ou similar). Como não há transação distribuída HTTP+BD, a estratégia é idempotente:
 * tenta criar na API, tenta sincronizar; se o BD falhar, nova busca re-sincronizará.
 */
public class MembroService {

    @Inject
    private MembroGateway gateway;
    
    @Inject
    @QPlcDefault
    private PlcIocModeloUtil ioc;

    private MembroDAO getMembroDAO() {
        return (MembroDAO) ioc.getObjetoPersistencia(MembroDAO.class);
    }
    
    @Inject
    private MembroMapper mapper;

    /**
     * Cria membro na API externa e sincroniza o espelho local.
     * Lança MembroIntegracaoException se a API estiver indisponível.
     */
    @PlcTransacaoGravacao
    public MembroRespostaDTO criarESincronizar(MembroCriacaoDTO dto)
            throws MembroIntegracaoException, PlcException {
        MembroRespostaDTO resposta = gateway.criar(dto);
        sincronizarEspelho(resposta);
        return resposta;
    }

    /**
     * Busca membro na API externa pelo ID externo e sincroniza o espelho local.
     */
    @PlcTransacaoGravacao
    public MembroRespostaDTO buscarESincronizarPorIdExterno(Long idExterno)
            throws MembroNaoEncontradoException, ServicoMembroIndisponivelException, PlcException {
        MembroRespostaDTO resposta = gateway.buscarPorIdExterno(idExterno);
        sincronizarEspelho(resposta);
        return resposta;
    }

    /**
     * Sincroniza o espelho local com os dados da API.
     * Regras:
     *   - Localizar por idExterno.
     *   - Se não existir: criar.
     *   - Se existir mas estiver excluído (ativo=N): reativar e atualizar.
     *   - Se existir: atualizar nome e atribuição.
     *   - Não criar duplicatas.
     */
    @PlcTransacaoGravacao
    private MembroEntity sincronizarEspelho(MembroRespostaDTO dto) throws PlcException {
        MembroEntity local = getMembroDAO().buscarPorIdExterno(dto.getId());

        if (local == null) {
            local = new MembroEntity();
            local.setIdExterno(dto.getId());
        }

        mapper.atualizarEntidade(dto, local);

        getMembroDAO().salvarOuAtualizar(local);
        return local;
    }

    /**
     * Lista todos os membros da API externa, sincronizando cada um no espelho local.
     */
    public java.util.List<MembroRespostaDTO> listarTodosESincronizar()
            throws ServicoMembroIndisponivelException, PlcException {
        java.util.List<MembroRespostaDTO> lista = gateway.listarTodos();
        for (int i = 0; i < lista.size(); i++) {
            sincronizarEspelho((MembroRespostaDTO) lista.get(i));
        }
        return lista;
    }
}
```

### 7.2 Hierarquia de Exceções do Gateway

```java
// Exceção base
public class MembroIntegracaoException extends Exception {
    private static final long serialVersionUID = 1L;
    public MembroIntegracaoException(String mensagem)                   { super(mensagem); }
    public MembroIntegracaoException(String mensagem, Throwable causa)  { super(mensagem, causa); }
}

// Membro não encontrado na API externa — semanticamente é 404, não falha de integração
public class MembroNaoEncontradoException extends MembroIntegracaoException {
    private static final long serialVersionUID = 1L;
    public MembroNaoEncontradoException(Long id) {
        super("Membro com ID externo " + id + " não encontrado.");
    }
}

// Serviço externo indisponível — 502/503
public class ServicoMembroIndisponivelException extends MembroIntegracaoException {
    private static final long serialVersionUID = 1L;
    public ServicoMembroIndisponivelException(String detalhe, Throwable causa) {
        super("Serviço de membros indisponível: " + detalhe, causa);
    }
}
```

### 7.3 `MembroGateway.java`

```java
public interface MembroGateway {
    MembroRespostaDTO buscarPorIdExterno(Long idExterno)
        throws MembroNaoEncontradoException, ServicoMembroIndisponivelException;
    MembroRespostaDTO criar(MembroCriacaoDTO dto)
        throws MembroIntegracaoException;
    java.util.List<MembroRespostaDTO> listarTodos()
        throws ServicoMembroIndisponivelException;
}
```

### 7.4 `MembroRestGateway.java` — Implementação-alvo do Gateway HTTP

> **Nota:** A implementação completa depende da prova de ambiente. Na prova de ambiente, registrar explicitamente:
> - Biblioteca JSON: 
> - Versão: 
> - JAR: 
> - Classe usada: 
> - Compatibilidade com o JDK:
> Só então remover os TODOs (deserializar/serializar). A serialização JSON evitará concatenação manual.

```java
package br.com.prova.webprojetos.gateway;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import br.com.prova.webprojetos.dto.MembroCriacaoDTO;
import br.com.prova.webprojetos.dto.MembroRespostaDTO;

/**
 * Gateway HTTP para API externa de membros.
 * Usa HttpURLConnection nativo (Java 5/6 compatível).
 * Timeouts configurados. Conexão sempre fechada no finally.
 * Serialização JSON: usar biblioteca disponível no classpath (verificar na Prova de Ambiente).
 */
public class MembroRestGateway implements MembroGateway {

    private static final int TIMEOUT_CONEXAO_MS = 5000;
    private static final int TIMEOUT_LEITURA_MS = 10000;

    private final String urlBase;

    /** urlBase configurada externamente (ex: context-param no web.xml) — não hardcoded. */
    public MembroRestGateway(String urlBase) {
        if (urlBase == null || urlBase.trim().length() == 0) {
            throw new IllegalArgumentException("urlBase do serviço de membros é obrigatória.");
        }
        this.urlBase = urlBase;
    }

    public MembroRespostaDTO buscarPorIdExterno(Long idExterno)
            throws MembroNaoEncontradoException, ServicoMembroIndisponivelException {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlBase + "/membros/" + idExterno);
            conn = abrirConexao(url, "GET");

            int status = conn.getResponseCode();
            if (status == 404) throw new MembroNaoEncontradoException(idExterno);
            if (status != 200) throw new ServicoMembroIndisponivelException(
                "HTTP " + status, null);

            return deserializar(conn.getInputStream());
        } catch (MembroNaoEncontradoException e) {
            throw e;
        } catch (ServicoMembroIndisponivelException e) {
            throw e;
        } catch (IOException e) {
            throw new ServicoMembroIndisponivelException("Falha de comunicação.", e);
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    public MembroRespostaDTO criar(MembroCriacaoDTO dto) throws MembroIntegracaoException {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlBase + "/membros");
            conn = abrirConexao(url, "POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

            byte[] corpo = serializar(dto);
            OutputStream os = conn.getOutputStream();
            os.write(corpo);
            os.flush();
            os.close();

            int status = conn.getResponseCode();
            if (status != 200 && status != 201) {
                throw new ServicoMembroIndisponivelException("HTTP " + status + " ao criar membro.", null);
            }
            return deserializar(conn.getInputStream());
        } catch (MembroIntegracaoException e) {
            throw e;
        } catch (IOException e) {
            throw new ServicoMembroIndisponivelException("Falha de comunicação ao criar membro.", e);
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    public java.util.List<MembroRespostaDTO> listarTodos() throws ServicoMembroIndisponivelException {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlBase + "/membros");
            conn = abrirConexao(url, "GET");
            int status = conn.getResponseCode();
            if (status != 200) throw new ServicoMembroIndisponivelException("HTTP " + status, null);
            return deserializarLista(conn.getInputStream());
        } catch (ServicoMembroIndisponivelException e) {
            throw e;
        } catch (IOException e) {
            throw new ServicoMembroIndisponivelException("Falha de comunicação.", e);
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private HttpURLConnection abrirConexao(URL url, String metodo) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod(metodo);
        conn.setRequestProperty("Accept", "application/json");
        conn.setConnectTimeout(TIMEOUT_CONEXAO_MS);
        conn.setReadTimeout(TIMEOUT_LEITURA_MS);
        return conn;
    }

    /**
     * Deserializar usando biblioteca JSON disponível no classpath.
     * Confirmar na Prova de Ambiente (RESTEasy inclui Jackson ou Gson).
     * NÃO implementar parser manual.
     */
    private MembroRespostaDTO deserializar(InputStream is) throws IOException {
        // TODO: substituir por biblioteca JSON confirmada na prova de ambiente
        throw new UnsupportedOperationException(
            "Implementar com biblioteca JSON confirmada na Prova de Ambiente.");
    }

    private java.util.List<MembroRespostaDTO> deserializarLista(InputStream is) throws IOException {
        // TODO: idem
        throw new UnsupportedOperationException(
            "Implementar com biblioteca JSON confirmada na Prova de Ambiente.");
    }

    /**
     * Serializar DTO para JSON usando biblioteca — NÃO concatenar String.
     * Caracteres especiais no nome (aspas, barra, quebra de linha) produzem JSON inválido.
     */
    private byte[] serializar(MembroCriacaoDTO dto) throws IOException {
        // TODO: substituir por biblioteca JSON confirmada
        throw new UnsupportedOperationException(
            "Implementar com biblioteca JSON confirmada na Prova de Ambiente.");
    }
}
```

---

## 8. APIs REST — Endpoints

### 8.1 `MembroControle.java` — Injeção via setter, sem `new` no campo

```java
@SPlcControle
@QPlcControleNome("membro")
public class MembroControle extends PlcBaseControle {

    // Injetado via setter
    private MembroService membroService;

    public void setMembroService(MembroService membroService) {
        if (membroService == null) {
            throw new IllegalArgumentException("MembroService é obrigatório.");
        }
        this.membroService = membroService;
    }

    @Override
    public Object recuperaColecao() throws ServicoMembroIndisponivelException {
        return membroService.listarTodosESincronizar();
    }

    @Override
    public Object recupera() throws MembroNaoEncontradoException, ServicoMembroIndisponivelException {
        Long idExterno = Long.valueOf(getParametroId());
        return membroService.buscarESincronizarPorIdExterno(idExterno);
    }

    @Override
    public Object insere() throws MembroIntegracaoException {
        MembroCriacaoDTO dto = (MembroCriacaoDTO) getEntidadeRequisicao(MembroCriacaoDTO.class);
        return membroService.criarESincronizar(dto);
    }
}
```

### 8.2 Mapeamento de Códigos HTTP (ExceptionMappers)

| Exceção | HTTP esperado | Observação |
|---|---|---|
| `MembroNaoEncontradoException` | **404** | Recurso ausente na API externa |
| `AppException` de validação | **400** | Entrada inválida |
| `AppException` de conflito (status, membros) | **409** | Regra de negócio |
| `ServicoMembroIndisponivelException` | **503** | API externa fora do ar |
| Erro inesperado | **500** | Exceção não mapeada |

> Para que a tabela acima seja real, adotamos a **Estratégia de exceções específicas**: o controller deixa `MembroNaoEncontradoException` e outras exceções subirem, sendo interceptadas pelos `ExceptionMappers` JAX-RS antes de chegarem ao jCompany, retornando o HTTP correto.

Exemplo de mapeador (se suportado pelo RESTEasy do ambiente):
Exemplo de mapeador usando DTO para serialização correta:
```java
@Provider
public class MembroNaoEncontradoMapper implements ExceptionMapper<MembroNaoEncontradoException> {
    public Response toResponse(MembroNaoEncontradoException excecao) {
        return Response.status(404)
            .entity(new ErroRespostaDTO("MEMBRO_NAO_ENCONTRADO", excecao.getMessage()))
            .type(MediaType.APPLICATION_JSON)
            .build();
    }
}

public class ErroRespostaDTO {
    private String codigo;
    private String mensagem;
    public ErroRespostaDTO(String codigo, String mensagem) {
        this.codigo = codigo;
        this.mensagem = mensagem;
    }
    public String getCodigo() { return codigo; }
    public String getMensagem() { return mensagem; }
}
```
*(Se o ambiente não suportar, registrar como limitação no README).*

### 8.3 `ProjetoControle.java` — API REST de Projetos

O desafio também menciona a existência de endpoints REST para projetos, não apenas telas JSF.
**Regra Arquitetural:** Estes endpoints devem chamar a fachada (`IAppFacade` → `AppFacadeImpl`), 
que por sua vez aciona o `ProjetoManager` e `ProjetoAS`. **NÃO chamar o AS ou DAO diretamente** 
do Controller para garantir os hooks do jCompany (`antesPersistencia`, auditoria, etc).

| Método | Endpoint | DTO |
|---|---|---|
| GET | `/soa/service/projetos` | Retorna lista de projetos |
| GET | `/soa/service/projetos/{id}`| `ProjetoDetalheDTO` |
| POST | `/soa/service/projetos` | `ProjetoCriacaoDTO` |
| PUT | `/soa/service/projetos/{id}`| `ProjetoAtualizacaoDTO` |
| DELETE | `/soa/service/projetos/{id}`| Vazio |

---

## 9. Visão — XHTMLs

### 9.1 `projetosMdt.xhtml` — Correções

- `risco` → `plcf:exibe` (somente leitura — calculado automaticamente)
- `gerenteResponsavel` → `plcf:vinculado` com lookup de `MembroEntity`
- `dataRealTermino` → `h:inputText` + `f:convertDateTime`
- `status` → combo editável; transições **sempre** validadas no servidor;
  acesso controlado por roles `GESTOR` e `ADMIN` via `web.xml`

### 9.2 `projetosDet.xhtml` — Membros

> Não usar `plcf:tabela`/`plcf:linha`/`plcf:celula` — `ClassCastException` documentado.
> Usar `plcf:iteracao` + `div` Bootstrap. Campo `papel` usa enum `PapelMembroProjeto`.

### 9.3 `projetosArg.xhtml` e `projetosSel.xhtml`

Necessários para paginação e filtros nativos do jCompany.

---

## 10. Segurança

### 10.1 Roles e Permissões

| Role | Permissões |
|---|---|
| `USUARIO` | Visualizar projetos, consultar portfólio (GET) |
| `GESTOR` | Criar e alterar projetos, membros, status |
| `ADMIN` | Tudo do GESTOR + excluir projetos (respeitando regras de negócio) |

> Nomes de roles em maiúsculas constantes — sensíveis a maiúsculas/minúsculas no `web.xml`.

### 10.2 Proteção no `web.xml`

```xml
<!-- Declaração de roles -->
<security-role><role-name>USUARIO</role-name></security-role>
<security-role><role-name>GESTOR</role-name></security-role>
<security-role><role-name>ADMIN</role-name></security-role>

<!-- Endpoints REST — Leitura (GET precisa de autenticação) -->
<security-constraint>
    <display-name>API REST — Leitura</display-name>
    <web-resource-collection>
        <web-resource-name>API REST — Consulta</web-resource-name>
        <url-pattern>/soa/*</url-pattern>
        <http-method>GET</http-method>
    </web-resource-collection>
    <auth-constraint>
        <role-name>USUARIO</role-name>
        <role-name>GESTOR</role-name>
        <role-name>ADMIN</role-name>
    </auth-constraint>
</security-constraint>

<!-- Endpoints REST de escrita -->
<security-constraint>
    <display-name>API REST — Escrita</display-name>
    <web-resource-collection>
        <web-resource-name>Membros — Escrita</web-resource-name>
        <url-pattern>/soa/*</url-pattern>
        <http-method>POST</http-method>
        <http-method>PUT</http-method>
        <http-method>DELETE</http-method>
    </web-resource-collection>
    <auth-constraint>
        <role-name>GESTOR</role-name>
        <role-name>ADMIN</role-name>
    </auth-constraint>
</security-constraint>

<!-- Telas JSF de manutenção de projeto -->
<!-- Confirmar o padrão real da URL na Prova de Ambiente: pode precisar de /* -->
<security-constraint>
    <display-name>Projetos — Manutenção</display-name>
    <web-resource-collection>
        <web-resource-name>Projetos</web-resource-name>
        <url-pattern>/f/n/projetosmdt/*</url-pattern>
    </web-resource-collection>
    <auth-constraint>
        <role-name>GESTOR</role-name>
        <role-name>ADMIN</role-name>
    </auth-constraint>
</security-constraint>

<!-- Configuração de autenticação -->
<login-config>
    <auth-method>FORM</auth-method>
    <realm-name>WebProjetos</realm-name>
    <form-login-config>
        <form-login-page>/f/fcls/public/loginPlc.xhtml</form-login-page>
        <form-error-page>/f/fcls/public/loginErroPlc.xhtml</form-error-page>
    </form-login-config>
</login-config>
```

> **Atenção:** Sem um `<security-constraint>` explícito para GET, esses endpoints podem
> permanecer públicos, dependendo da configuração global da aplicação.

### 10.3 Testes de Segurança

| Cenário | HTTP esperado |
|---|---|
| Sem autenticação → POST /soa/service/membro | **401** Unauthorized |
| Autenticado com role `USUARIO` → POST /soa/service/membro | **403** Forbidden |
| Autenticado com role `GESTOR` → POST /soa/service/membro | **200/201** |
| Sem autenticação → GET /soa/service/portfolio | **401** Unauthorized |
| Autenticado com role `USUARIO` → GET /soa/service/portfolio | **200** |

### 10.4 Externalização de Credenciais

- Credenciais de banco: variáveis de ambiente ou `context.xml` do Tomcat (fora do WAR).
- URL da API mock: `context-param` no `web.xml` ou variável de ambiente.
- Nenhuma senha em texto puro em arquivos versionados.

---

## 11. Testes Unitários e Cobertura

### 11.1 Configuração JaCoCo por Módulo

> `StatusProjeto` está em `webprojetos_comuns`, não em `webprojetos_modelo`.
> JaCoCo é configurado no módulo onde cada classe reside.

**Em `webprojetos_comuns/pom.xml`:**
```xml
<plugin>
    <groupId>org.jacoco</groupId>
    <artifactId>jacoco-maven-plugin</artifactId>
    <version>0.7.9</version>
    <!-- Verificar compatibilidade com JDK real na Prova de Ambiente -->
    <executions>
        <execution><goals><goal>prepare-agent</goal></goals></execution>
        <execution>
            <id>check-comuns</id>
            <phase>verify</phase>
            <goals><goal>check</goal></goals>
            <configuration>
                <rules>
                    <rule>
                        <element>CLASS</element>
                        <includes>
                            <include>br.com.prova.webprojetos.entidade.projeto.StatusProjeto</include>
                        </includes>
                        <limits>
                            <limit>
                                <counter>LINE</counter>
                                <value>COVEREDRATIO</value>
                                <minimum>0.70</minimum>
                            </limit>
                        </limits>
                    </rule>
                </rules>
            </configuration>
        </execution>
    </executions>
</plugin>
```

**Em `webprojetos_modelo/pom.xml`:**
```xml
<dependency>
    <groupId>junit</groupId>
    <artifactId>junit</artifactId>
    <version>4.12</version>
    <scope>test</scope>
</dependency>

<plugin>
    <groupId>org.jacoco</groupId>
    <artifactId>jacoco-maven-plugin</artifactId>
    <version>0.7.9</version>
    <executions>
        <execution><goals><goal>prepare-agent</goal></goals></execution>
        <execution>
            <id>check-modelo</id>
            <phase>verify</phase>
            <goals><goal>check</goal></goals>
            <configuration>
                <rules>
                    <rule>
                        <element>CLASS</element>
                        <includes>
                            <include>br.com.prova.webprojetos.servico.projeto.ProjetoAS</include>
                            <include>br.com.prova.webprojetos.servico.projeto.CalculadoraRiscoProjeto</include>
                        </includes>
                        <limits>
                            <limit>
                                <counter>LINE</counter>
                                <value>COVEREDRATIO</value>
                                <minimum>0.70</minimum>
                            </limit>
                        </limits>
                    </rule>
                </rules>
            </configuration>
        </execution>
    </executions>
</plugin>
```

### 11.2 `CalculadoraRiscoProjetoTest.java`

| Cenário | Orçamento | Prazo (início → fim) | prazoUltrapassaMeses | Esperado |
|---|---|---|---|---|
| Baixo: dentro dos limites | R$100.000 | 31/jan → 30/abr (3m exatos) | `false` para 3m | `BAIXO` |
| Médio: prazo ultrapassa 3m | R$50.000 | 31/jan → **01/mai** | `true` para 3m | `MEDIO` |
| Médio: orçamento acima de 100k | R$100.001 | 1 mês | `false` | `MEDIO` |
| Alto: orçamento acima de 500k | R$500.001 | 1 mês | `false` | `ALTO` |
| Alto: prazo ultrapassa 6m | R$50.000 | 31/jan → **01/ago** | `true` para 6m | `ALTO` |
| Fronteira exata de 6m | R$50.000 | 31/jan → **31/jul** (6m exatos) | `false` | `BAIXO` |
| Dados nulos | null | N/A | — | `IllegalArgumentException` |
| Orçamento zero | R$0 | 2 meses | — | `IllegalArgumentException` |
| Previsão anterior ao início | R$50.000 | invertida | — | `IllegalArgumentException` |

### 11.3 `StatusProjetoTest.java`

| Status atual | Destino | Esperado |
|---|---|---|
| `EM_ANALISE` | `ANALISE_REALIZADA` | `true` |
| `EM_ANALISE` | `ANALISE_APROVADA` | `false` (pula etapa) |
| `EM_ANALISE` | `CANCELADO` | `true` |
| `EM_ANDAMENTO` | `ENCERRADO` | `true` |
| `ENCERRADO` | `CANCELADO` | `false` (terminal) |
| `CANCELADO` | `EM_ANALISE` | `false` (terminal) |
| `PLANEJADO` | `PLANEJADO` | `true` (mesmo status) |
| qualquer | `null` | `false` |

### 11.4 `ProjetoASStatusTest.java`

| Cenário | Esperado |
|---|---|
| Inclusão com status `PLANEJADO` | `AppException` |
| Inclusão com status `null` | `AppException` |
| Inclusão com status `EM_ANALISE` | OK |
| Encerrar sem `dataRealTermino` | `AppException` |
| Transições válidas (todos os pares da máquina) | OK |
| Transições inválidas (pular etapa, regredir) | `AppException` |

### 11.5 `ProjetoASExclusaoTest.java` — Todos os 8 status

| Status | Esperado |
|---|---|
| `EM_ANALISE`, `ANALISE_REALIZADA`, `ANALISE_APROVADA`, `PLANEJADO`, `CANCELADO` | OK |
| `INICIADO`, `EM_ANDAMENTO`, `ENCERRADO` | `AppException` |

### 11.6 `ProjetoASMembrosTest.java`

| Cenário | Esperado |
|---|---|
| Lista nula, lista vazia, zero ativos | `AppException` |
| 1 a 10 funcionários ativos | OK |
| 11 funcionários | `AppException` |
| `pm.getMembro() == null` | `AppException` |
| `membro.getId() == null` | `AppException` |
| `pm.getPapel() == null` | `AppException` |
| `tipoVinculo == TERCEIRIZADO` | `AppException` |
| Membro duplicado no projeto | `AppException` |
| Membro em 3 outros projetos | `AppException` |
| Membro em 2 outros + novo projeto | OK |
| Membro em 3 projetos incluindo o atual (edição) | OK |
| Linha com `indExcPlc='S'` não conta | OK |
| Gerente nulo | `AppException` |
| Gerente `TERCEIRIZADO` | `AppException` |
| Gerente não está na equipe | `AppException` |

---

## 12. Banco de Dados — PostgreSQL

> PostgreSQL é a configuração **padrão obrigatória**. Oracle XE é perfil legado opcional.

### 12.1 `hibernate.cfg.xml`

```xml
<property name="dialect">org.hibernate.dialect.PostgreSQLDialect</property>
<property name="connection.driver_class">org.postgresql.Driver</property>
<property name="connection.url">jdbc:postgresql://localhost:5432/webprojetos</property>
```

### 12.2 DDL PostgreSQL (`001_schema_postgresql.sql`)

> Executar conectado ao banco `webprojetos`.

```sql

-- Sequences
CREATE SEQUENCE SE_MEMBRO         START 1 INCREMENT 1;
CREATE SEQUENCE SE_PROJETO        START 1 INCREMENT 1;
CREATE SEQUENCE SE_PROJETO_MEMBRO START 1 INCREMENT 1;

-- ============================================================
-- MEMBRO (espelho local da API externa)
-- ============================================================
CREATE TABLE MEMBRO (
    OID_MEMBRO    BIGINT       PRIMARY KEY DEFAULT nextval('SE_MEMBRO'),
    NM_MEMBRO     VARCHAR(120) NOT NULL,
    DS_EMAIL      VARCHAR(160),
    TP_ATRIBUICAO VARCHAR(30)  NOT NULL,
    ID_ATIVO      VARCHAR(1)   NOT NULL DEFAULT 'S',
    ID_EXTERNO    BIGINT,
    -- Controle otimista — nome e tipo correspondem ao AppBaseEntity (@Column name="VS_VERSAO", int)
    VS_VERSAO     INTEGER      NOT NULL DEFAULT 0,
    -- Auditoria jCompany (DT_ULT_ALTER, DS_USU_ALTER)
    DT_ULT_ALTER  TIMESTAMP    NOT NULL DEFAULT NOW(),
    DS_USU_ALTER  VARCHAR(150) NOT NULL DEFAULT '',
    CONSTRAINT ck_membro_tipo_vinculo
        CHECK (TP_ATRIBUICAO IN ('FUNCIONARIO', 'TERCEIRIZADO', 'ANALISTA', 'DESENVOLVEDOR', 'GERENTE'))
);

CREATE UNIQUE INDEX uk_membro_id_externo ON MEMBRO (ID_EXTERNO) WHERE ID_EXTERNO IS NOT NULL;

-- ============================================================
-- PROJETO
-- ============================================================

CREATE TABLE PROJETO (
    OID_PROJETO          BIGINT        PRIMARY KEY DEFAULT nextval('SE_PROJETO'),
    NM_PROJETO           VARCHAR(120)  NOT NULL,
    DS_PROJETO           VARCHAR(4000) NOT NULL,
    TP_STATUS            VARCHAR(30)   NOT NULL DEFAULT 'EM_ANALISE',
    -- RISCO sem DEFAULT: se o hook de cálculo falhar, NOT NULL expõe o erro
    TP_RISCO             VARCHAR(30)   NOT NULL,
    DT_INICIO            TIMESTAMP     NOT NULL,
    DT_PREVISAO_TERMINO  TIMESTAMP     NOT NULL,
    DT_REAL_TERMINO      TIMESTAMP,
    VR_ORCAMENTO_TOTAL   NUMERIC(15,2) NOT NULL,
    OID_GERENTE          BIGINT        NOT NULL REFERENCES MEMBRO(OID_MEMBRO),
    VS_VERSAO            INTEGER       NOT NULL DEFAULT 0,
    DT_ULT_ALTER         TIMESTAMP     NOT NULL DEFAULT NOW(),
    DS_USU_ALTER         VARCHAR(150)  NOT NULL DEFAULT '',
    CONSTRAINT UK_PROJETO_NOME UNIQUE (NM_PROJETO),
    CONSTRAINT ck_projeto_orcamento_positivo
        CHECK (VR_ORCAMENTO_TOTAL > 0),
    CONSTRAINT ck_projeto_datas
        CHECK (DT_PREVISAO_TERMINO >= DT_INICIO),
    CONSTRAINT ck_projeto_status
        CHECK (TP_STATUS IN ('EM_ANALISE','ANALISE_REALIZADA','ANALISE_APROVADA',
                          'INICIADO','PLANEJADO','EM_ANDAMENTO','ENCERRADO','CANCELADO')),
    CONSTRAINT ck_projeto_risco
        CHECK (TP_RISCO IN ('BAIXO','MEDIO','ALTO'))
);

CREATE INDEX ix_projeto_gerente ON PROJETO (OID_GERENTE);

-- ============================================================
-- PROJETO_MEMBRO (DDL Provisório)
-- ============================================================
-- ATENÇÃO: Nomes exatos de OID_PROJETO_MEMBRO, TP_PAPEL, sequence e comportamento 
-- de exclusão devem ser validados empiricamente na Prova de Ambiente.
-- Não execute este trecho como final até lá.
CREATE TABLE PROJETO_MEMBRO (
    OID_PROJETO_MEMBRO BIGINT      PRIMARY KEY DEFAULT nextval('SE_PROJETO_MEMBRO'),
    OID_PROJETO        BIGINT      NOT NULL REFERENCES PROJETO(OID_PROJETO),
    OID_MEMBRO         BIGINT      NOT NULL REFERENCES MEMBRO(OID_MEMBRO),
    TP_PAPEL           VARCHAR(20) NOT NULL,
    DT_ENTRADA         TIMESTAMP,
    VS_VERSAO          INTEGER     NOT NULL DEFAULT 0,
    CONSTRAINT ck_pm_papel
        CHECK (TP_PAPEL IN ('GERENTE','ANALISTA','DESENVOLVEDOR','TESTER','STAKEHOLDER')),
    CONSTRAINT uk_projeto_membro UNIQUE (OID_PROJETO, OID_MEMBRO)
);

CREATE INDEX ix_projeto_membro_projeto ON PROJETO_MEMBRO (OID_PROJETO);
CREATE INDEX ix_projeto_membro_membro  ON PROJETO_MEMBRO (OID_MEMBRO);
```

### 12.3 Migrações Legadas (`002_migracao_risco_legado.sql`)

> No ambiente novo `NAO_AVALIADO` nunca existirá.
> No ambiente migrado (legado), rodar para limpar dados de testes e lixo técnico.

```sql
-- MUDANÇA: Registros legados com RISCO NAO_AVALIADO
-- Deleta registros puramente técnicos
DELETE FROM PROJETO WHERE TP_RISCO = 'NAO_AVALIADO';
```

---

## 13. Cronograma de Implementação

| Passo | Atividade | Prioridade |
|---|---|---|
| **1** | **Prova de Ambiente**: compilar, subir, confirmar assinaturas dos hooks, mecanismo de injeção, biblioteca JSON disponível, compatibilidade JaCoCo/JDK; registrar decisões concretamente | 🔴 Crítico |
| **2** | Criar `StatusProjeto` (máquina de estados), `RiscoProjeto`, estender `AtribuicaoMembro`, `PapelMembroProjeto` + registrar em `classesDominioDiscreto` | 🔴 Crítico |
| **3** | Corrigir `ProjetoEntity`: `@OneToMany` sem `@JoinColumn`, Bean Validation, `@UniqueConstraint`, `status` com default na entidade, `risco` sem default, NamedQueries sem filtro de exclusão lógica; **NÃO redeclarar `@Version`** | 🔴 Crítico |
| **4** | Ajustar `MembroEntity` → `AtribuicaoMembro` + campo `idExterno`; `ProjetoMembroEntity` → `PapelMembroProjeto` + NamedQueries | 🔴 Crítico |
| **5** | Criar `DadosRiscoProjeto` (cópias defensivas, `prazoUltrapassaMeses` com `Calendar.add`) e `CalculadoraRiscoProjeto` | 🟡 Importante |
| **6** | Criar `ProjetoAS` completo (todas as validações das Seções 3.3 a 3.7) | 🟡 Importante |
| **7** | Criar `ProjetoManager` (mecanismo de injeção real, setter com guarda-nulo) | 🟡 Importante |
| **8** | Criar `ProjetoDAO` (agregações sem regras) | 🟡 Importante |
| **9** | Criar hierarquia de exceções do Gateway + `MembroGateway` + `MembroRestGateway` com serialização JSON real | 🟡 Importante |
| **10** | Criar `MembroService` (sincronização espelho local) + DTOs (`MembroCriacaoDTO`, `MembroRespostaDTO`) | 🟡 Importante |
| **11** | Criar `MembroControle` (injeção via setter) e `PortfolioControle` | 🟡 Importante |
| **12** | Escrever testes unitários com todos os cenários de fronteira | 🟡 Importante |
| **13** | Executar DDL no PostgreSQL; validar persistência end-to-end | 🟡 Importante |
| **14** | Configurar segurança no `web.xml` (roles, constraints, login-config) | 🟡 Importante |
| **15** | Completar `projetosDet.xhtml` e corrigir `projetosMdt.xhtml` | 🟡 Importante |
| **16** | Criar `ProjetoControle` (endpoints REST para Projetos) | 🟡 Importante |
| **17** | Ampliar `IAppFacade` + `AppFacadeImpl` com `recuperarPortfolio()` | 🟡 Importante |
| **18** | Criar `projetosArg.xhtml` + `projetosSel.xhtml` (paginação e filtros) | 🟡 Importante |
| **19** | Criar `README.md` (versões, decisões, limitações) e `docs/openapi.yaml` | 🔴 Crítico |

---

## 14. Decisões Registradas e Pontos de Atenção

### ✅ Confirmações empíricas já feitas

| Item | Resultado confirmado |
|---|---|
| `AppBaseEntity.@Version` | `@Column(name = "VS_VERSAO") int versao` — **NÃO redeclarar nas filhas** |
| Colunas de auditoria da base | `DT_ULT_ALTER TIMESTAMP`, `DS_USU_ALTER VARCHAR(150)` — usar exatamente esses nomes no DDL |

### ⚠️ Regras invioláveis do jCompany

1. **NÃO** usar `plcf:tabela`/`plcf:linha`/`plcf:celula` → `ClassCastException`
2. **NÃO** redeclarar `@Version` em entidades que herdam de `AppBaseEntity`
3. **NÃO** usar `.ordinal()` em lógica de negócio
4. **NÃO** usar `java.time.*` (Java 8+) — apenas `java.util.Calendar`
5. **NÃO** usar lambdas/streams — Java 5 estrito
6. **NÃO** usar `Objects.nonNull()` — usar `!= null`
7. Enums em `classesDominioDiscreto` no `package-info.java`
8. `@PlcIoC` nas entidades `*Entity` que não seguem convenção `*VO`

### 🔍 Decisões de Design

| Decisão | Justificativa |
|---|---|
| `ENCERRADO` e `CANCELADO` são terminais | Impede contornar restrição de exclusão via cancelamento |
| `prazoUltrapassaMeses` usa `Calendar.add` + `after()` | Exatidão em limites: 31/jan+3m=30/abr, não 01/mai |
| Média em DIAS (não meses) | Unidade sem ambiguidade de "mês completo"; denominador = projetos válidos |
| `risco` sem DEFAULT no banco | Ausência de cálculo gera falha visível, não silenciosa |
| `status = EM_ANALISE` na entidade (não só no banco) | Validação ocorre antes do INSERT; banco é defesa adicional |
| Exclusão lógica filtrada nas NamedQueries de unicidade | Permite reutilização de nome de projeto excluído |
| `idExterno` em `MembroEntity` | Correspondência rastreável entre espelho local e API externa |
| `MembroGateway` injetado (não instanciado no controller) | DIP real; substituível sem alterar controller |
| JaCoCo configurado por módulo | `StatusProjeto` está em `comuns`, fora do escopo do módulo `modelo` |
| Projeto de 1 dia (datas iguais) é válido | `.before()` — requisito não exige duração mínima |
| Concorrência no limite de 3 projetos | Limitação conhecida e documentada; solução robusta requer `SELECT FOR UPDATE` |

### ⚠️ Limitação de Concorrência Documentada

A validação do limite de 3 projetos por membro pode ser ultrapassada por duas transações simultâneas (ambas consultam antes de persistir). Para um desafio técnico, a limitação é aceitável se documentada. A solução robusta exigiria:
```sql
SELECT * FROM MEMBRO WHERE ID = ? FOR UPDATE
-- contar projetos ativos
-- persistir associação
-- commit
```
Isso depende de confirmar se o hook do Manager está no contexto transacional adequado.

### 🔎 Suposições a confirmar na Prova de Ambiente (Passo 1 — obrigatório)

| Suposição | Como confirmar |
|---|---|
| Assinatura exata de `antesPersistencia` e `antesExclusao` | Localizar Manager existente no projeto legado |
| Mecanismo de injeção do `ProjetoAS` no Manager | Verificar `@Inject`, Service Locator, ou campo direto |
| Há transação ativa em `antesPersistencia`? | Testar acesso ao banco neste hook |
| Biblioteca JSON disponível no classpath | `jar tf jcompany_service-5.5.6.jar \| grep -i json` |
| `getParametroId()` e `getEntidadeRequisicao()` existem | Verificar `jcompany_service-5.5.6.jar` |
| JaCoCo 0.7.9 compatível com JDK real | `mvn verify` com a configuração proposta |
| Enums como STRING funcionam no PostgreSQL igual ao Oracle | Persistir e recuperar entidade com enum |
