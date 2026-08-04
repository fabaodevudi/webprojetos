# Plano de Vinculados: Membros e Gerente via REST

## Objetivo

Resolver apenas o problema dos campos vinculados de `Membro` no WebProjetos:

- `Projeto.gerenteResponsavel`
- `ProjetoMembro.membro`

O foco deste plano nao e o CRUD completo de membros nem a regra mestre-detalhe inteira. A decisao aqui e se os vinculados devem continuar com a tag oficial `plcf:vinculado` ou se devem seguir a gambiarra oficial observada no legado.

## Diagnostico do Estado Atual

Hoje os dois campos usam `plcf:vinculado`:

- `projetosMdt.xhtml`: `gerenteResponsavel`, com `actionSel="membrossel"`.
- `projetosDet.xhtml`: `membro`, tambem com `actionSel="membrossel"`.

O problema e que `plcf:vinculado` e um componente desenhado para selecao JPA/jCompany. Ele trabalha naturalmente com:

- entidade persistida;
- action de selecao padrao;
- argumentos configurados em `@PlcConfigSelecao`;
- resultado vindo de DAO/Hibernate;
- `autoRecuperacaoClasse` apontando para uma `Entity`.

Isso conflita com o requisito de que cadastro/consulta de membros pertencem a uma API REST externa mockada.

## Evidencia Legada Principal

No caso de uso legado `cadastropapeiscontratosmad`, a solucao nao e puramente oficial nem puramente manual. Ela e hibrida.

### Detalhe Persistido Normal

`papeisManutencoesContratos` e um detalhe persistido:

```java
@OneToMany(
    targetEntity = PapeisManutencoesContratosEntity.class,
    fetch = FetchType.LAZY,
    cascade = CascadeType.ALL,
    mappedBy = "manutencoesContratosEmp"
)
private List<PapeisManutencoesContratos> papeisManutencoesContratos;
```

Dentro do detalhe, o responsavel nao e uma entidade vinculada completa. O banco guarda o identificador:

```java
@Column(name = "OID_HISTORICOS_SERVIDORES", nullable = false, length = 9)
private Long oidHistoricosServidores;
```

E a tela guarda o nome somente para apresentacao:

```java
private transient String nmPessoa;
```

### Popup Manual Oficial

Na tela `cadastropapeiscontratosDet.xhtml`, o responsavel e selecionado com:

- campo hidden para o identificador;
- campo texto somente leitura para o nome;
- `span` com `onclick="selecaoModal(...)"`;
- retorno do popup mapeando propriedades de volta para os inputs da linha.

Esse e o padrao mais aderente ao nosso caso: detalhe persistido, mas selecao externa/customizada.

## Decisao Recomendada

Usar a gambiarra oficial do vinculado, nao a tag oficial `plcf:vinculado`, para `gerenteResponsavel` e `membro`.

Motivo: a tag oficial e adequada quando a fonte da selecao e DAO/JPA. Para REST, o legado mostra que o caminho mais aderente e:

- persistir o identificador necessario no detalhe/mestre;
- exibir o nome em campo transiente;
- abrir selecao manual com `selecaoModal`;
- preencher hidden + texto pelo retorno da selecao;
- validar/enriquecer na Action antes de gravar.

## Alternativas Avaliadas

### Alternativa A: Manter `plcf:vinculado`

Como funcionaria:

- manter `MembroEntity` local;
- sincronizar API REST para o banco;
- `membrossel` continua pesquisando no banco.

Vantagens:

- menor alteracao visual;
- menor risco de quebrar o ciclo do jCompany;
- `autoRecuperacaoClasse` continua funcionando.

Problemas:

- a selecao continua sendo DB-driven;
- a tela de consulta de membros nao representa claramente o requisito REST;
- filtrar gerente/funcionario dependeria do banco estar sincronizado;
- mascara a fronteira entre catalogo externo de membros e associacao local do projeto.

Veredito: aceitavel como solucao conservadora, mas fraca contra o requisito.

### Alternativa B: Gambiarra Oficial do Vinculado

Como funcionaria:

- trocar `plcf:vinculado` por hidden + texto readonly + botao/popup manual;
- criar selecoes especificas via REST;
- passar escopo da selecao por parametro:
  - gerente: `atribuicao=GERENTE`;
  - membro da equipe: `atribuicao=FUNCIONARIO`;
- gravar no banco o relacionamento com `MembroEntity`, resolvido a partir do membro retornado pela API.

Vantagens:

- segue o padrao real encontrado no legado;
- deixa explicito que a selecao vem de fonte externa;
- permite restringir gerente e funcionario na origem;
- evita abusar de `plcf:vinculado` contra o desenho do componente.

Problemas:

- exige mais codigo manual de tela e Action;
- exige cuidado com nomes de IDs dentro de iteracao;
- exige preencher os campos transientes em `editaApos`;
- exige validacao forte em `gravaSimplesAntes` ou `gravaValidarAntes`.

Veredito: recomendada.

## Modelo de Implementacao

### Fase 1: Campo de Gerente

Substituir:

```xml
<plcf:vinculado id="gerenteResponsavel" ... actionSel="membrossel" ... />
```

Por:

- hidden para o id selecionado;
- texto readonly para nome do gerente;
- botao visual igual ao legado chamando `selecaoModal`;
- URL de selecao com `atribuicao=GERENTE`.

Exemplo conceitual:

```xml
<plcf:escondido id="gerenteResponsavelId" value="#{plcEntidade.gerenteResponsavelId}" />
<plcf:texto id="gerenteResponsavelNome" value="#{plcEntidade.gerenteResponsavelNome}" somenteLeitura="S" />
<span onclick="selecaoModal('#{request.contextPath}/f/n/membrossel?atribuicao=GERENTE&amp;modoJanelaPlc=modal&amp;delimPropsPlc=', '...mapeamento...', '', '900', '500', '10', '10', 'membrossel', ','); return false;">...</span>
```

### Fase 2: Campo de Membro no Detalhe

Substituir o `plcf:vinculado id="membro"` da linha de detalhe por:

- hidden para id do membro;
- texto readonly para nome;
- botao/popup manual;
- URL de selecao com `atribuicao=FUNCIONARIO`;
- mapeamento usando `#{plcItensStatus.index}` para retornar valores para a linha correta.

Essa e a adaptacao direta do padrao `cadastropapeiscontratosDet.xhtml`.

### Fase 3: Entidade, Vinculo e Transientes

A entidade `MembroEntity` e a tabela `MEMBRO` continuam existindo. Isso nao e o problema.

O vinculo local tambem continua existindo:

- `Projeto.gerenteResponsavel -> MembroEntity`;
- `ProjetoMembro.membro -> MembroEntity`;
- `PROJETO.OID_GERENTE`;
- `PROJETO_MEMBRO.OID_MEMBRO`.

Essa estrutura e necessaria para o jCompany/Hibernate trabalhar corretamente com a associacao mestre-detalhe, regras de contagem, unicidade e integridade local.

O problema esta no caminho de cadastro e consulta do catalogo de membros:

- nao deve haver CRUD JSF padrao gravando membro direto pelo DAO;
- nao deve haver selecao de membros puramente DB-driven como se o banco local fosse a fonte principal;
- a tela deve consultar/gravar membros via API;
- apos resposta da API, o sistema sincroniza ou resolve o `MembroEntity` local para manter o vinculo persistente.

O padrao final fica:

1. Cadastro de membro:
   - tela simples JSF;
   - Action chama POST da API;
   - API retorna membro oficial;
   - sistema sincroniza `MEMBRO`;
   - Action retorna `NAVEGACAO.IND_MESMA_PAGINA` e exibe mensagem de sucesso;
   - nao chama `super.grava()`.

2. Consulta/selecao de membro:
   - popup manual chama fluxo REST;
   - resultado vem da API;
   - resultado pode sincronizar `MEMBRO`;
   - popup devolve o identificador local/externo e nome para a tela;
   - antes de gravar projeto, a Action garante que existe um `MembroEntity` local correspondente e seta o relacionamento.

3. Edicao de projeto:
   - projeto continua carregando `MembroEntity` pelo banco;
   - Action pode enriquecer/validar contra a API quando necessario;
   - nomes de exibicao podem ser campos transientes, mas o relacionamento persistido permanece.

Recomendacao pratica: manter o modelo atual com `MembroEntity` e FKs. A mudanca deve ficar nos pontos de entrada da tela: cadastro e selecao passam pela API, e o banco local funciona como suporte de vinculo/sincronizacao, nao como fonte primaria do cadastro.

### Fase 4: Action de Selecao REST

Adaptar `MembrosSelAction` para atuar como selecao customizada:

- ler `atribuicao` da request;
- obrigar valores permitidos:
  - `GERENTE` para gerente;
  - `FUNCIONARIO` para equipe;
- chamar GET da API externa;
- aplicar filtros de nome/email/id se existirem;
- montar itens com os campos que o popup precisa devolver:
  - id;
  - nome;
  - email;
  - atribuicao.

Regra obrigatoria: se a selecao foi aberta para gerente, funcionario nao pode aparecer. Se foi aberta para equipe, gerente/terceirizado/analista/desenvolvedor nao podem aparecer.

### Fase 5: Enriquecimento ao Editar

Em `ProjetosAction` ou `ProjetosManAction`, no ponto equivalente a `editaApos`:

- carregar nomes dos IDs ja persistidos;
- preencher campos transientes;
- evitar que a tela abra com apenas o codigo sem descricao.

Esse e o mesmo papel executado no legado quando `CadastroPapeisContratoAction.editaApos` percorre os detalhes e preenche `item.setNmPessoa(...)`.

### Fase 6: Validacao Antes de Gravar

Antes de chamar `super.grava()`:

- gerente deve existir e ter `atribuicao=GERENTE`;
- membro da equipe deve existir e ter `atribuicao=FUNCIONARIO`;
- cada linha deve ter membro e papel;
- nao permitir membro repetido;
- manter as regras ja existentes de 1 a 10 membros e limite de projetos ativos.

## Decisao Final

Para os vinculados de membros, o plano deve seguir a gambiarra oficial do legado, nao a tag oficial `plcf:vinculado`.

A tag oficial fica reservada para vinculados cujo catalogo e JPA/local. Como membros e gerente devem ser consultados por REST, o padrao correto e o do `cadastropapeiscontratosmad`: campo persistido para o identificador, campo transiente para exibicao, popup manual e Action fazendo enriquecimento/validacao.
