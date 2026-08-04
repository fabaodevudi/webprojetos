# Apostila: Padrões de Projeto jCompany Developer Suite
### Baseada nos Capítulos 6, 7, 8, 11, 12 e 13 do Manual Oficial

---

> **Diretriz Arquitetural**
> O jCompany não elimina a programação Java — ele elimina o código repetitivo (*boiler-plate*) via OO,
> programação declarativa e Design Patterns, deixando as classes específicas enxutas, padronizadas e
> fáceis de testar.

---

## Índice

1. [Visão Geral dos Padrões de Caso de Uso](#1-visão-geral-dos-padrões-de-caso-de-uso)
2. [Padrão: Manter Classe (Cap. 6)](#2-padrão-manter-classe-cap-6)
3. [Padrão: Manter Agregação Simples (Cap. 7)](#3-padrão-manter-agregação-simples-cap-7)
4. [Padrão: Manter Agregação Mestre/Detalhe (Cap. 8)](#4-padrão-manter-agregação-mestredetalhe-cap-8)
5. [Padrão: Consulta Apenas / Reúso de Formulário (Cap. 11)](#5-padrão-consulta-apenas--reúso-de-formulário-cap-11)
6. [Padrão: Consulta Mestre / Mantém Detalhe (Cap. 12)](#6-padrão-consulta-mestre--mantém-detalhe-cap-12)
7. [Padrão: Manter Coleção (Cap. 13)](#7-padrão-manter-coleção-cap-13)
8. [Padrões Transversais: Validação, Segurança e Layout](#8-padrões-transversais-validação-segurança-e-layout)
9. [Guia Rápido de Nomenclaturas e Convenções](#9-guia-rápido-de-nomenclaturas-e-convenções)

---

## 1. Visão Geral dos Padrões de Caso de Uso

O jCompany Patterns & Methods classifica os Casos de Uso em três grupos:

| Grupo | Descrição | Exemplos |
|---|---|---|
| **Primários** | Mantêm objetos de Entidades Raízes completas | Manter Classe, Manter Agregação Simples, Mestre/Detalhe |
| **Secundários** | Mantêm subconjuntos de uma Agregação | Consulta Mestre/Mantém Detalhe, Manter Coleção |
| **Da Aplicação** | Casos específicos não enquadrados nos padrões standard | Cálculo de folha, aprovações, etc. |

### Por que padronizar?

- **Reúso** de generalizações da arquitetura (jCompany FS Framework)
- **Geração** de artefatos iniciais com qualidade (jCompany IDE / Artifact Generator)
- **Convenção sobre Configuração**: a simples nomeação correta de arquivos XHTML monta o layout automaticamente
- **Especificação por Exceção**: só se programa o que difere do padrão

---

## 2. Padrão: Manter Classe (Cap. 6)

### Quando usar

A classe mantida é **"tabular"** — pequeno número de objetos estáveis, normalmente armazenados em cache na camada Controle. Exemplos: UF, Categoria, Status, Cargo.

### Estrutura de Classes

```
Uf (abstrata, do Projetista)
  └── UfEntity (concreta, do Desenvolvedor — gerada)
       └── herda AppBaseEntity
              └── PlcBaseMapEntity  (versao, dataUltAlteracao, usuarioUltAlteracao)
                    └── PlcBaseVO   (id, equals, hashCode)
```

**Prática recomendada:** herdar `AppBaseEntity` para reutilizar os campos de auditoria e controle de versão otimista (JPA `@Version`).

### Mapeamento Objeto-Relacional

Anotações geradas pelo Plugin "01 – Mapeamento Objeto-Relacional":

```java
@PlcTabular           // Indica classe "lookup", ativa caching automático
@PlcValidacaoUnificada // Herda validações da Entidade nos componentes JSF
@Entity
@Table(name = "UF")
public abstract class Uf extends AppBaseEntity {

    @Column(name = "NOME", nullable = false, length = 40)
    private String nome;

    @Column(name = "SIGLA", nullable = false, length = 2)
    @PlcValExactSize(size = 2)
    @PlcValSimpleFormat(pattern = "[A-Z]{2}")
    private String sigla;
}
```

#### Estereótipo `tabular`

Deve-se selecionar este estereótipo no assistente para que o jCompany:
1. Evite recuperações automáticas desnecessárias (via Hibernate Listener)
2. Mantenha a classe em cache na camada Controle
3. Gere a `NamedQuery` padrão `Uf.querySelLookup`

### NamedQuery Padrão

```java
@NamedQuery(
  name  = "UfEntity.querySelLookup",
  query = "SELECT new Uf(o.id, o.nome, o.sigla) FROM UfEntity o ORDER BY o.nome"
)
```

Utilizada automaticamente pelo jCompany para preencher combos, radios e vinculados.

### @PlcValidacaoUnificada

A anotação `@PlcValidacaoUnificada` na Entidade faz o framework:
- Herdar `@NotNull`, `@Size`, `@Length` nos componentes JSF correspondentes
- Disparar todos os métodos `boolean validaXXXX()` da Entidade como validações adicionais
- Apresentar **todas** as mensagens de erro em uma única passagem ao usuário

### Artefatos Gerados (Cheat-Sheet)

| Artefato | Descrição |
|---|---|
| `ufTab.xhtml` | Formulário tabular de manutenção |
| `geralMenu.xhtml` | Entrada de menu incluída automaticamente |
| `ApplicationResources_pt_BR.properties` | Rótulos e mensagens |
| `UfMB.java` | ManagedBean de Controle (anotações comentadas para customização) |
| `package-info.java` (domínio) | Metadados do grafo de classes para a URL `/f/n/uftab` |

### Comportamento de Formulário

- **Múltiplas linhas** em uma única transmissão HTTP e transação de SGBD
- Linhas com nome não preenchido são **ignoradas** (não exigem exclusão prévia)
- Incluir, alterar e excluir objetos **simultaneamente** em uma única submissão
- Botão **"Vis. Documento"** — modo de visualização para impressão (sem colunas de controle)

### Concorrência Otimista (@Version)

A propriedade `versao` (herdada de `AppBaseEntity`) incrementa automaticamente a cada `UPDATE`/`DELETE`. Se dois usuários editam o mesmo registro simultaneamente, o segundo recebe uma exceção antes de sobrescrever o dado do primeiro (**evita o anti-padrão "last commit wins"**).

### DDL Automática

O menu **"Área de TI → Esquema DDL – Geração"** (requer role `AreaTecnica`) gera e executa o DDL via Hibernate/JPA:
- **Criação**: cria tudo do zero
- **Atualização**: compara mapeamento com esquema atual e gera somente diferenças
- **Exclusão**: gera scripts de `DROP`

---

## 3. Padrão: Manter Agregação Simples (Cap. 7)

### Quando usar

A Agregação contém uma Entidade Raiz com **Componente(s)** embutido(s) (relação `@Embeddable`) e, possivelmente, referências lookup a outras Entidades. Exemplo: `UnidadeOrganizacional` com componente `Endereco` e referência recursiva a si mesma.

### Estrutura da Agregação

```
UnidadeOrganizacional (raiz, abstrata)
  └── UnidadeOrganizacionalEntity
       ├── Endereco (@Embedded — persistido na mesma tabela)
       │     └── Uf (@ManyToOne — chave estrangeira FK_ENDERECO_UF)
       └── unidadePai (@ManyToOne, recursivo, nullable=true)
```

### Mapeamento de Componente (@Embeddable)

```java
@Embeddable
public class Endereco {

    @Column(name = "LOGRADOURO", length = 80)
    private String logradouro;

    @Column(name = "CEP", length = 8)
    @PlcValExactSize(size = 8)
    @PlcValSimpleFormat(pattern = "\\d{8}")
    private String cep;  // Opcional: sem nullable = false

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ID_UF", foreignKey = @ForeignKey(name = "FK_ENDERECO_UF"))
    private Uf uf;
}
```

> **Importante:** Componentes **não** herdam `AppBaseEntity` — não têm `id`, `versao` ou auditoria próprios. São persistidos na tabela da classe raiz.

### Mapeamento com Recursividade

```java
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "ID_UNIDADE_PAI", nullable = true)
private UnidadeOrganizacional unidadePai;
```

A recursividade exige `nullable=true` para que o primeiro nível possa ser criado sem pai.

### NamedQuery para Validação de Duplicidade

```java
@NamedQuery(
  name  = "UnidadeOrganizacionalEntity.naoDeveExistirNome",
  query = "SELECT COUNT(*) FROM UnidadeOrganizacionalEntity o " +
          "WHERE o.nome = :nome AND o.id <> :id"
)
```

Convenção: `[Entity].naoDeveExistir[SufixoLivre]`

- O jCompany executa automaticamente todas as Named Queries com este prefixo antes de `INSERT`/`UPDATE`
- Exige resultado `0` para prosseguir
- A chave da mensagem de erro segue a mesma convenção no `ApplicationResources.properties`

### Vantagens das NamedQueries

- **Validação sintática em startup**: queries verificadas ao inicializar a fábrica de persistência
- **Reúso**: queries anotadas nas Entidades, visíveis por toda a aplicação
- **Abordagem declarativa**: elimina erros de programação procedimental
- **Separação de responsabilidades**: somente a camada de Persistência executa NamedQueries JPA

### Explorador de Dados (TreeView)

Ativado via anotação na Entidade:

```java
@PlcEntityTreeView(
    recursividadeSomente = true,
    recursividadeNomeProp = "unidadePai",
    urlManutencao = "/f/n/unidadeorganizacionalman"
)
```

O componente de TreeView é gerido pelo layout universal — não requer programação em formulários específicos.

### Colaborações no Padrão Simples

| Colaboração | URL | Artefatos |
|---|---|---|
| Seleção | `/f/n/unidadeorganizacionalsel` | `*Arg.xhtml`, `*Sel.xhtml` |
| Manutenção | `/f/n/unidadeorganizacionalman` | `*Man.xhtml`, `*Man2.xhtml` |

A Colaboração de Seleção pode ser **reutilizada por diálogos popup** de outros formulários.

### Componente `vinculado`

```xml
<plcf:vinculado
    id="unidadePai"
    value="#{unidadeOrganizacional.unidadePai}"
    idExibe="N"
    autoRecuperacaoClasse="UnidadeOrganizacionalEntity"
    actionSel="unidadeorganizacionalsel"
    onkeydown="selecionaPorTecla(event, this)"
/>
```

Renderiza: campo de código + campo de descrição + botão popup (reutiliza a Colaboração de Seleção existente).

### Hot Deploy

- **Liberação Rápida (sem reinício)**: para XHTMLs, CSS, Javascript e mídias
- **Liberação Rápida com Reinício**: para alterações em arquivos de escopo de Aplicação
- **jCompany Hot Deploy**: propagação instantânea de recursos web sem tarefa Maven

---

## 4. Padrão: Manter Agregação Mestre/Detalhe (Cap. 8)

### Quando usar

A Agregação contém uma Entidade Raiz (Mestre) com uma ou mais coleções de Detalhes (Composição `@OneToMany` bidirecional). Exemplo: `Funcionario` com `Dependente` e `HistoricoProfissional`.

### Estrutura da Agregação

```
Funcionario (raiz, abstrata)
  └── FuncionarioEntity
       ├── Endereco (@Embedded)
       ├── UnidadeOrganizacional (@ManyToOne)
       ├── List<Dependente> (@OneToMany, CascadeType.ALL)
       ├── List<HistoricoProfissional> (@OneToMany, CascadeType.ALL)
       └── Foto (@ManyToOne — classe especial para arquivos)
```

### Mapeamento do Mestre

```java
@OneToMany(
    mappedBy   = "funcionario",
    cascade    = CascadeType.ALL,
    fetch      = FetchType.LAZY,
    targetEntity = DependenteEntity.class
)
private List<Dependente> dependentes;
```

> **Atenção crítica:** Omitir `mappedBy` causa SQLs em excesso no Hibernate (busca tabela de junção). É um dos erros mais frequentes e o jCompany automaticamente inclui esta cláusula.

### Mapeamento do Detalhe

```java
// Em DependenteEntity:
@ManyToOne(fetch = FetchType.LAZY, targetEntity = FuncionarioEntity.class)
@JoinColumn(name = "ID_FUNCIONARIO",
    foreignKey = @ForeignKey(name = "FK_DEPENDENTE_FUNCIONARIO"))
private Funcionario funcionario;
```

### Enumerações I18n — Classes de Domínio Discreto

Geradas pelo Plugin "02 – Classe de Domínio Discreto":

```java
public enum Sexo {
    M, /* sexo.M=Masculino */
    F  /* sexo.F=Feminino  */
    ;
    public String getLabel() { return name(); }
}
```

No `ApplicationResources_pt_BR.properties`:
```properties
sexo.M=Masculino
sexo.F=Feminino
```

Uso em XHTML:
```xml
<plcf:comboEstatico id="sexo"
    value="#{funcionario.sexo}"
    dominio="com.empresa.rhtutorial.entidade.Sexo"
    exibeBranco="true"/>
```

### Tab-Folder e Navegação por Abas

```xml
<plcf:tabela aoSair="comutaAba(this)">
    <!-- A função comutaAba ativa a próxima aba automaticamente
         ao tabular para fora da tabela atual — suporte à
         entrada massiva de dados sem uso do mouse -->
</plcf:tabela>
```

### Anatomia dos XHTMLs Gerados

| Arquivo | Conteúdo |
|---|---|
| `funcionarioArg.xhtml` | Argumentos de pesquisa |
| `funcionarioSel.xhtml` | Grid de seleção |
| `funcionarioMdt.xhtml` | Formulário do Mestre (Tab-Folder) |
| `funcionarioMdt2.xhtml` | Componentes complementares (ex.: Endereço) |
| `funcionarioDet.xhtml` | Formulário do Detalhe 1 (Dependente) |
| `funcionarioDet2.xhtml` | Formulário do Detalhe 2 (HistóricoProfissional) |

O sufixo `Mdt` (ao invés de `Man`) é a convenção para padrões Mestre/Detalhe.

### Validações Invariáveis no Mestre

```java
// Em Funcionario:
@Past                         // dataNascimento deve ser no passado
@Temporal(TemporalType.DATE)  // elimina parte de tempo
private Date dataNascimento;

@PlcValCpf   // Validação de CPF (módulo 11)
private String cpf;

// NamedQuery de duplicidade de CPF:
// @NamedQuery(
//   name  = "FuncionarioEntity.naoDeveExistirCpf",
//   query = "SELECT COUNT(*) FROM FuncionarioEntity o WHERE o.cpf = :cpf AND o.id <> :id"
// )
```

### Template Method na Camada Controle

O primeiro Design Pattern explícito do jCompany para desenvolvedores:

```java
public String metodoControle() throws PlcException {
    metodoControleBefore(argumentos);       // [Before] — extensão PRÉ
    // ... algoritmo genérico ...
    metodoControleApi(argumentos);          // [Api]    — extensão INTERMEDIÁRIA
    // ... algoritmo genérico ...
    return metodoControleAfter(argumentos); // [After]  — extensão PÓS
}

// Métodos vazios, destinados a especialização em descendentes:
protected void metodoControleBefore(Object... args) throws PlcException { }
protected void metodoControleApi(Object... args)    throws PlcException { }
protected String metodoControleAfter(Object... args) throws PlcException {
    return IND_MESMA_PAGINA; // "mesmaPagina"
}
```

**Convenção de sufixos:**
- `Before`: executado **antes** do algoritmo genérico
- `Api`: executado **no meio** do algoritmo genérico (ponto de extensão opcional)
- `After`: executado **depois** do algoritmo genérico — **retorna** o desvio de fluxo JSF

### Manipulação de Argumentos de Pesquisa

Para busca por intervalo de idades (conversão no Setter da entidade):

```java
// Campos transientes para argumento de formulário:
@Transient private int idadeMin;
@Transient private int idadeMax;

// Campos transientes para uso na NamedQuery:
@Transient private Date dataNascimentoMin;
@Transient private Date dataNascimentoMax;

public void setIdadeMin(int idadeMin) {
    this.idadeMin = idadeMin;
    if (idadeMin > 0)
        this.dataNascimentoMin = dateUtil.dateAccodingToYears(new Date(), idadeMin, true);
}
```

No DAO:
```java
@PlcQueryParameter(
    name       = "dataNascimento",
    expression = "dataNascimento >= :dataNascimento"
) Date dataNascimentoMin,

@PlcQueryParameter(
    name       = "dataNascimento",
    expression = "dataNascimento <= :dataNascimento"
) Date dataNascimentoMax,
```

### Customizando a Classe de Controle de Pesquisa

```java
// 1. Criar descendente de PlcBaseSearchMB:
public class FuncionarioSearchMB extends PlcBaseSearchMB { }

// 2. Declarar no FuncionarioMB (copiando do ancestral PlcBaseMB):
protected PlcBaseSearchMB baseSearchAction = new FuncionarioSearchMB();
```

No Eclipse: **Source → Override/Implement Methods...** lista todos os Template Methods disponíveis
(losangos amarelos = métodos de extensão, bolinhas verdes = métodos principais).

---

## 5. Padrão: Consulta Apenas / Reúso de Formulário (Cap. 11)

### Motivação

Evitar redundância de artefatos: reutilizar o formulário de **manutenção** para atender também a um
Caso de Uso de **consulta e impressão**, com ajustes visuais e de segurança.

### Modo de Visualização de Documento

Ativado pelo botão **"Vis. Documento"** ou por parâmetros de URL:

| Parâmetro URL | Efeito |
|---|---|
| `mfPlc=v` | Abre em Modo de Visualização (formulário vira documento) |
| `mcPlc=t` | Componentes renderizados como textos simples |

Combinados: `?mfPlc=v&mcPlc=t` — formulário aberto diretamente como consulta.

**Ajustes automáticos no Modo Visualização:**
- Tab-Folder substituído por `<fieldset>` / `<table>` HTML
- Botão de calendário oculto
- Botão de seleção popup oculto
- Componente de anexo oculto (exibe apenas nome do arquivo)
- Checkboxes de exclusão de Detalhes ocultados

### Customizando em Modo Visualização (Java)

```java
// Em FuncionarioAction, extensão do Template Method:
@Override
protected String editaVisualizaDocumentoApos() throws PlcException {
    adicionaUltimoSalario(); // Método específico separado
    return IND_MESMA_PAGINA;
}

private void adicionaUltimoSalario() throws PlcException {
    // TODO: implementar após Cálculo de Folha
    log.debug("Buscando último salário do funcionário...");
}
```

### Testando Modo Visualização em XHTML

```xml
<!-- Esconde campo apenas no Modo Visualização: -->
<tr rendered="#{empty visualizaDocumentoPlc}">
    <plcf:celula>
        <plcf:titulo titulo="Observação"/>
        <plcf:area id="observacao" value="#{funcionario.observacao}"/>
    </plcf:celula>
</tr>
```

### Modo Visualização para Impressão

Mecanismo cliente (sem nova requisição ao servidor):
1. A página `/fcls/geralImpressao.xhtml` recebe via JavaScript o conteúdo entre `<!-- INI -->` e `<!-- FIM -->`
2. Funções JavaScript do jCompany convertem campos de entrada em textos simples
3. Customizações via CSS: `body.plc-impressao span.af_outputLabel {}`

Para customizar o cabeçalho de impressão: especializar `/src/main/webapp/fcls/geralImpressao.xhtml`.

### Novo Item de Menu para Consulta

```xml
<!-- geralMenu.xhtml — item de consulta reutilizando a manutenção: -->
<li style="#{plct:execOneArg(request,'isUserInRole','FolhaPagamento')?'':'display:none;'}">
    <a href="/f/n/funcionariomdt?mfPlc=v&amp;mcPlc=t"
       title="#{msgs['menu.funcionario.con.titulo']}">
        #{msgs['menu.funcionario.con.titulo']}
    </a>
</li>
```

### Segurança Real versus Conforto Visual

| Abordagem | Onde | Proteção |
|---|---|---|
| **Conforto Visual** | XHTML/Facelets | Esconde elementos — **não é segurança** |
| **Segurança Real** | `web.xml` | Restringe por protocolo HTTP e role — **obrigatório** |

```xml
<!-- web.xml — somente GET para role FolhaPagamento: -->
<security-constraint>
    <web-resource-collection>
        <url-pattern>/f/n/funcionariomdt</url-pattern>
        <http-method>GET</http-method>
    </web-resource-collection>
    <auth-constraint>
        <role-name>FolhaPagamento</role-name>
    </auth-constraint>
</security-constraint>

<!-- Somente POST para role RH (manutenção completa): -->
<security-constraint>
    <web-resource-collection>
        <url-pattern>/f/n/funcionariomdt</url-pattern>
        <!-- sem http-method = restringe GET e POST -->
    </web-resource-collection>
    <auth-constraint>
        <role-name>RH</role-name>
    </auth-constraint>
</security-constraint>
```

> **Regra de ouro:** Nunca considere ajustes visuais como segurança. Implemente **sempre** a restrição no servidor.

### jCompany Security (jSecurity)

Produto adicional que torna desnecessárias as programações manuais de `web.xml` e de conforto visual:
- Administração dinâmica de políticas por usuários de negócio
- Restrições chegam ao nível de **campo de formulário**
- Uma única regra cadastrada resulta em segurança real **e** ajuste de GUI simultaneamente
- Suporte a certificados digitais

---

## 6. Padrão: Consulta Mestre / Mantém Detalhe (Cap. 12)

### Quando usar

Caso de Uso **Secundário**: a Entidade Raiz (Mestre) é consultada apenas (somente leitura), enquanto somente os Detalhes são mantidos. Usado quando:
- A população do Mestre é pequena e estável (cache) e o padrão anterior já o mantém
- Convém separar as transações do Mestre e dos Detalhes
- Necessidade de entrada tabular de Detalhes sem reimplementar o Mestre

### Exemplo: UC001.3 Manter Municípios de UF

- **Mestre (somente consulta):** `Uf`
- **Detalhe (mantido):** `Municipio`
- **Combinação:** padrão "Manter Classe" para `Uf` + "Consulta Mestre/Mantém Detalhe" para `Municipio`

### Por que dois padrões combinados?

> "Combinação de padrões, em qualquer nível, é um desafio de projeto que distingue os iniciantes dos
> experientes. Um desenvolvedor experiente conseguirá combinar vários padrões de modo a preservar o
> reúso de soluções em 30% ou 40% de casos a mais!"

Critérios para combinar padrões:
- **Não aumentar** o esforço do usuário para atingir o objetivo
- Preservar o reúso das generalizações existentes
- Evitar redundância de manutenção em sistemas em produção

### Mapeamento de Municipio

```java
@Entity
@Table(name = "MUNICIPIO")
public abstract class Municipio extends PlcBaseMapEntity {

    @Column(name = "NOME", nullable = false, length = 80)
    private String nome;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ID_UF",
        foreignKey = @ForeignKey(name = "FK_MUNICIPIO_UF"))
    private Uf uf;
}
```

Modificação no Componente `Endereco`:
```java
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "ID_MUNICIPIO",
    foreignKey = @ForeignKey(name = "FK_ENDERECO_MUNICIPIO"))
private Municipio municipio;
```

### Integração via Hiperlink (linkInteligente)

```xml
<!-- Em ufTab.xhtml — coluna com hiperlink para municípios: -->
<plcf:celula>
    <plcf:linkInteligente
        id="municipiosLink"
        titulo="Municípios"
        ajuda="Manter municípios desta UF"
        link="/f/n/municipiomdt?chPlc=#{item.id}"
        exibeSe="#{not empty item.id}"/>
</plcf:celula>
```

### Combos Aninhados via Ajax

Selecionar UF atualiza automaticamente a lista de Municípios sem recarregar a página.

**XHTML:**
```xml
<!-- Campo origem (UF): -->
<plcf:comboDinamico id="uf"
    value="#{unidadeOrganizacional.endereco.uf}"
    navegacaoParaCampos="endereco.municipio"/>

<!-- Campo destino (Município): -->
<plcf:comboDinamico id="municipio"
    value="#{unidadeOrganizacional.endereco.municipio}"
    comboAninhado="S"/>
```

**Metadados de Controle:**
```java
// Em package-info.java da Colaboração:
@PlcConfigComboAninhado(
    propriedadeOrigem  = "endereco.uf",
    propriedadeDestino = "endereco.municipio"
)
```

Para Detalhes, acrescentar o terceiro parâmetro com o nome da coleção do Detalhe:
```java
@PlcConfigComboAninhado(
    propriedadeOrigem  = "endereco.uf",
    propriedadeDestino = "endereco.municipio",
    propriedadeDetalhe = "dependentes"
)
```

### Manutenções Evolutivas, Corretivas e Adaptativas

| Tipo | Descrição |
|---|---|
| **Evolutiva** | Melhorias para novas demandas de negócio |
| **Corretiva** | Acertos em funcionalidades existentes |
| **Adaptativa** | Refatorações para melhorar sustentação sem alterar funcionalidade |

Boas práticas que minimizam o impacto de mudanças:
- Arquitetura MVC
- Reúso máximo via padrões
- Alta coesão + baixo acoplamento
- Uso de OO e Design Patterns

### DDL com Colunas NOT NULL em Tabelas Povoadas

Quando se acrescenta uma coluna `NOT NULL` em tabela com dados existentes:
1. Em desenvolvimento: usar `nullable = true` provisoriamente para não bloquear o `ALTER TABLE`
2. O JPA/Hibernate valida `nullable = false` na camada da aplicação (captura erros mesmo com diferença no SGBD)
3. Em produção: gerar DDL limpo (corretamente com `NOT NULL`)

---

## 7. Padrão: Manter Coleção (Cap. 13)

### Quando usar

Caso de Uso **Secundário** para classes com **grande população** de objetos que compõem uma Agregação
mas **não são persistidas na mesma transação** que o Mestre. Características:
- A navegação é **unidirecional**: do Detalhe para o Mestre (sem `@OneToMany` no Mestre)
- Entrada de dados tipicamente em lote (digitação massiva)
- Atores distintos mantêm o Mestre e a Coleção em momentos distintos

### Diferença Fundamental: plcDetalhe vs plcColecao

| | `plcDetalhe` | `plcColecao` |
|---|---|---|
| **Estereótipo JPA** | Composição `@OneToMany` bidirecional | `Raiz/Normal` (sem `@OneToMany` no Mestre) |
| **Mapeamento** | Persistido com o Mestre | Persistido independentemente |
| **Risco de Performance** | — | Evita recuperação crescente junto com o Mestre |
| **Padrão de CU** | Mestre/Detalhe | Manter Coleção |

### Por que evitar @OneToMany para Coleção?

Se `Funcionario` tivesse `@OneToMany` para `ProventoDesconto`, cada recuperação de `Funcionario` poderia
trazer centenas de registros de proventos (acumulados ao longo do tempo) — **anti-padrão de performance**.

### Mapeamento de ProventoDesconto

```java
@Entity
@Table(name = "PROVENTO_DESCONTO")
public abstract class ProventoDesconto extends PlcBaseMapEntity {

    @Column(name = "ANO_MES_REFERENCIA", nullable = false, length = 8)
    @Past
    @Temporal(TemporalType.DATE)
    private Date anoMesReferencia;

    @Column(name = "NATUREZA", nullable = false, length = 2)
    @Enumerated(EnumType.STRING)
    private NaturezaProventoDesconto naturezaProventoDesconto;

    @Column(name = "VALOR", precision = 11, scale = 2)
    private BigDecimal valor;

    @ManyToOne(fetch = FetchType.LAZY,
               targetEntity = FuncionarioEntity.class)
    @JoinColumn(name = "ID_FUNCIONARIO")
    private Funcionario funcionario; // Navegação unidirecional
}
```

### Validação com Flag Transiente

Regra de negócio: o usuário não pode informar proventos para as naturezas `IR` e `SF` — mas o **sistema
pode** (cálculo automático).

```java
// Propriedade transiente que indica se é um cálculo de sistema:
@Transient
private boolean calculoFolha = false; // Default: false (entrada do usuário)

// Somente setter — o cálculo o seta como true:
public void setCalculoFolha(boolean calculoFolha) {
    this.calculoFolha = calculoFolha;
}

// Assertiva de validação:
public boolean validaNaturezaCalculada() {
    if (!calculoFolha && (natureza == NaturezaProventoDesconto.IR
                       || natureza == NaturezaProventoDesconto.SF)) {
        return false; // Inválido quando usuário tenta inserir
    }
    return true;
}
```

> **Padrão:** Manter o encapsulamento das políticas no Domínio, informando ao objeto o contexto de
> execução via propriedade transiente.

### Colaboração plcCrudTabular

```java
// package-info.java — trocar de TABULAR para CRUDTABULAR:
// @PlcConfigCollaboration(pattern = PlcPattern.CRUDTABULAR)
```

Comportamento do `plcCrudTabular`:
- Possui **seção de cabeçalho** (argumentos: CPF + anoMesReferência)
- Recupera o **Mestre** pelo CPF sem sair do formulário
- Copia a referência ao Mestre automaticamente para todos os Itens
- Outros argumentos do cabeçalho são **replicados** para os itens automaticamente
- Suporte à **entrada em lote** (`entradaEmLote=true`)

### Argumentos Dinâmicos via @PlcConfigCollaboration

```java
@PlcConfigCollaboration(
    argumentos = {
        @PlcArg(nome = "funcionario",       tipo = Funcionario.class),
        @PlcArg(nome = "anoMesReferencia",  tipo = Date.class)
    },
    refPropNome = "naturezaProventoDesconto",
    novosNumero = 10,
    entradaEmLote = true,
    urlRestfulDesabilitada = true
)
```

Referência nos XHTML:
```
value="#{plcLogicaItens.argumentos.funcionario.valor}"
value="#{plcLogicaItens.argumentos.anoMesReferencia.valor}"
```

### Componente vinculado para Recuperação por CPF

```xml
<plcf:vinculado
    id="cpf"
    value="#{plcLogicaItens.argumentos.funcionario.valor}"
    idTamanho="14"
    autoRecuperacaoClasse="FuncionarioEntity"
    autoRecuperacaoPropriedade="cpf"
    actionSel="funcionariosel"
    required="true"/>
```

### Manipulação Dinâmica de Formulário com JavaScript

Funções utilitárias do jCompany para XHTML dinâmico:

```javascript
// Obter valor de campo em iteração:
var natureza = getValorJsf('naturezaProventoDesconto', linha);

// Obter referência ao elemento HTML:
var campoValor = getObjetoJsf('valor', linha);
campoValor.style.display = 'none'; // Oculta

// Definir valor de campo:
setValorJsf('descricao', linha, 'Calculado automaticamente');
```

A chamada é feita no evento do campo (usando `plcItensStatus.index` para índice da linha):
```xml
<plcf:comboEstatico id="naturezaProventoDesconto"
    value="#{item.naturezaProventoDesconto}"
    dominio="NaturezaProventoDesconto"
    onchange="verificaNatureza(plcItensStatus.index)"/>
```

### Máscara de Data Parcial (MM/AAAA)

```xml
<plcf:texto id="anoMesReferencia"
    value="#{plcLogicaItens.argumentos.anoMesReferencia.valor}"
    riaUsa="MM/yyyy"
    converter="plcDateConverter"
    required="true"/>
```

---

## 8. Padrões Transversais: Validação, Segurança e Layout

### 8.1 Hierarquia de Validação

O jCompany executa validações em três camadas em sequência, exibindo **todas** as mensagens de uma vez:

```
1. Validações de Domínio (Invariáveis)
   - Anotações Bean Validation: @NotNull, @Size, @Past, @PlcValCpf, ...
   - NamedQueries "naoDeveExistir[*]" — unicidade no banco
   - Métodos boolean valida[*]() — regras programadas na Entidade

2. Validações de Controle (Variáveis, por Caso de Uso)
   - Implementadas via Template Methods: metodoControleBefore()

3. Validações de Visão (opcional, JavaScript)
   - Feedback imediato antes de submissão HTTP
```

### 8.2 Gerenciamento de Layout com Facelets

O jCompany usa Facelets para gerência de layouts. A **nomenclatura dos arquivos** é suficiente para
montagem automática:

| Sufixo | Significado |
|---|---|
| `Tab` | Formulário tabular (Manter Classe) |
| `Man`, `Man2` | Manutenção simples (Manter Agregação Simples) |
| `Mdt`, `Mdt2` | Mestre do Mestre/Detalhe |
| `Det`, `Det2` | Detalhe(s) do Mestre/Detalhe |
| `Arg` | Argumentos de pesquisa |
| `Sel` | Grid de seleção |
| `CrudTab` | Formulário de Manter Coleção |
| `CrudTabArg` | Argumentos da Colaboração Coleção |

### 8.3 Segurança com Facelets (plcf:execOneArg)

Conforto visual baseado em roles:

```xml
<!-- Importar biblioteca: -->
xmlns:plct="http://jcompany.powerlogic.com.br/taglib/functions"

<!-- Exibir bloco somente para role "Administrador": -->
<li style="#{plct:execOneArg(request,'isUserInRole','Administrador')?'':'display:none;'}">
    <!-- Conteúdo do menu -->
</li>
```

Equivalente Java: `request.isUserInRole("Administrador")`

### 8.4 Personalização de Formulários (sem código)

Via opção **"Prefs/Language → Personalizar Formulário"**:
- Barra de botões: ícones + texto / somente ícones / somente texto
- Salvo em **cookie** — sem sobrecarga de sessão

Via opção **"Prefs/Language → Personalizar Pele"**:
- Seleção de pele visual (CSS themes do jQuery UI)
- jQuery UI Theme Roller para experimentação (transiente)

### 8.5 Geração de DDL e Mapeamento OR

**Ordem recomendada de mapeamento** (da menor para a maior dependência):
1. Enumerações e classes `tabular` (ex.: `Uf`, `Status`)
2. Componentes `@Embeddable` (ex.: `Endereco`)
3. Classes de Detalhe
4. Classe Raiz/Mestre

**Problema de FK duplicada ao reutilizar Componentes:**
Quando o componente `Endereco` é reusado por `UnidadeOrganizacional` e `Funcionario`, as FKs para o mesmo
campo (`UF`) recebem o mesmo nome. Solução: editar o nome no diálogo de DDL antes de executar
(ex.: `FK_FUNCIONARIO_UF`).

### 8.6 Logging e Depuração

O jCompany usa Log4j pré-configurado:

```properties
# log4j.properties
log4j.rootLogger=INFO, console
log4j.logger.org.hibernate.type=DEBUG     # Exibe parâmetros de Prepared Statements
log4j.logger.com.powerlogic.jcompany=INFO # Framework: INFO
log4j.logger.com.empresa=DEBUG            # Código específico: DEBUG
```

**Hot Deploy de classes Java:** O plugin Tomcat Sysdeo realiza hot deploy de `.class` sem restart completo
(recarrega o ClassLoader). Funciona para **alterações**, não para adição de novas classes públicas.

---

## 9. Guia Rápido de Nomenclaturas e Convenções

### URLs RESTful

```
/f/n/[idCasoDeUso][sufixo]

Exemplos:
  /f/n/uftab                          - Manter UF (tabular)
  /f/n/unidadeorganizacionalman       - Manutenção de UnidOrg
  /f/n/funcionariomdt                 - Manutenção Mestre/Detalhe de Funcionário
  /f/n/funcionariomdt?mfPlc=v&mcPlc=t - Consulta de Funcionário
  /f/n/municipiomdt?chPlc=[id]        - Edita município de UF específica
```

### Sufixos de Classes

| Sufixo | Papel |
|---|---|
| *(sem sufixo)* | Entidade abstrata — camada do Projetista |
| `Entity` | Entidade concreta — gerada pelo plugin OR |
| `MB` | ManagedBean de Controle (JSF) |
| `Action` | Classe de ação com Template Methods customizados |
| `SearchMB` | Especialização de pesquisa |
| `DAO` | Data Access Object — operações de persistência |
| `AS` | Application Service — orquestra fluxos complexos |
| `Manager` | Intercepta eventos do ciclo de vida |

### NamedQueries Padrão

| Convenção | Propósito |
|---|---|
| `[Entity].querySelLookup` | Recupera objetos para combos, radios, vinculados |
| `[Entity].naoDeveExistir[Sufixo]` | Verifica unicidade — executada em INSERT/UPDATE |
| `[Entity].querySelAll` | Recupera todos os objetos (sem filtro) |

### Anotações Mais Usadas

| Anotação | Propósito |
|---|---|
| `@PlcTabular` | Marca classe como lookup — ativa caching |
| `@PlcValidacaoUnificada` | Herda validações da Entidade nos componentes JSF |
| `@PlcEntityTreeView` | Define TreeView hierárquica no layout |
| `@PlcValCpf` | Valida CPF (módulo 11) |
| `@PlcValExactSize` | Valida tamanho exato |
| `@PlcValSimpleFormat` | Valida formato via regex |
| `@PlcConfigCollaboration` | Configura comportamentos da Colaboração |
| `@PlcConfigComboAninhado` | Configura combos aninhados via Ajax |
| `@PlcQueryParameter` | Parâmetro de query no DAO |
| `@PlcArg` | Argumento dinâmico em Colaborações de Coleção |
| `@Transient` | Propriedade não persistida (auxiliar ou de argumento) |

### Plugins do jCompany IDE (Ctrl+N)

| Número | Plugin |
|---|---|
| `01` | Mapeamento Objeto-Relacional |
| `02` | Classe de Domínio Discreto (Enumeração I18n) |
| `03`+ | Geradores de Artefatos para cada Padrão de Caso de Uso |

### Checklist de Implementação por Padrão

#### Manter Classe
- [ ] Entidade com `@PlcTabular` e `@PlcValidacaoUnificada`
- [ ] NamedQuery `querySelLookup`
- [ ] XHTML `*Tab.xhtml` gerado via Cheat-Sheet
- [ ] Mensagens no `ApplicationResources_pt_BR.properties`
- [ ] DDL gerada e executada

#### Manter Agregação Simples
- [ ] Componente com `@Embeddable` mapeado primeiro
- [ ] Entidade Raiz com referências lookup e recursividade
- [ ] NamedQuery `naoDeveExistir` para unicidade
- [ ] TreeView configurada com `@PlcEntityTreeView`
- [ ] XHTMLs `*Man.xhtml` + `*Man2.xhtml` + `*Arg.xhtml` + `*Sel.xhtml`
- [ ] Fluxo de navegação entre Seleção e Manutenção

#### Manter Agregação Mestre/Detalhe
- [ ] Mapeamento na ordem: Enumerações -> Componentes -> Detalhes -> Mestre
- [ ] `@OneToMany` com `CascadeType.ALL` e `mappedBy` obrigatórios
- [ ] `@OneToMany` usa `List<T>` com `targetEntity` apontando para concreta
- [ ] Enumerações I18n com comentários de convenção
- [ ] XHTMLs: `*Mdt.xhtml` + `*Mdt2.xhtml` + `*Det.xhtml` + `*Det2.xhtml`
- [ ] `Tab-Folder` com `aoSair="comutaAba(this)"` para entrada massiva

#### Consulta Apenas (Reúso)
- [ ] Item de menu com `?mfPlc=v&mcPlc=t`
- [ ] Restrição Java EE no `web.xml` por protocolo HTTP e role
- [ ] Conforto visual via `plct:execOneArg` no menu

#### Consulta Mestre / Mantém Detalhe
- [ ] Combos aninhados: `navegacaoParaCampos` no origem + `comboAninhado="S"` no destino
- [ ] `@PlcConfigComboAninhado` nos metadados de Controle
- [ ] Hiperlink via `<plcf:linkInteligente>` na grid do Mestre
- [ ] Fluxo `F8-Abrir` configurado para retornar ao Mestre

#### Manter Coleção
- [ ] Entidade como `Raiz/Normal` (sem `@OneToMany` no Mestre)
- [ ] Padrão `plcCrudTabular` no `package-info.java`
- [ ] Argumentos dinâmicos declarados em `@PlcConfigCollaboration`
- [ ] Flag transiente para distinguir entrada do usuário de cálculo de sistema
- [ ] JavaScript para manipulação dinâmica de campos

---

*Apostila compilada a partir dos Capítulos 6, 7, 8, 11, 12 e 13 do Manual Oficial do jCompany Developer Suite 5.5.x / Powerlogic.*
