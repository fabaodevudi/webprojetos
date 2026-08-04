# Relatório Técnico e Plano de Implementação: Integração REST via "Fake Transients"

Este documento consolida as descobertas arquiteturais nos sistemas legados jCompany e detalha o plano de execução para adaptar o caso de uso de "Membros" estritamente às regras de integração via API REST, sem ferir a arquitetura mestre-detalhe (JPA) do framework.

---

## Parte 1: Evidências Arquiteturais (A "Jurisprudência" do jCompany)

A análise do código-fonte dos projetos legados provou que o uso de propriedades puramente transientes (ignoradas pelo JPA) para construir interfaces JSF e abas de detalhes é um **Padrão Oficial (Pattern)** da plataforma.

### 1. O Caso de Uso "Cadastro Papéis Contratos" (webcontratos)
No mapeamento do caso de uso de Manutenção de Contratos (`ManutencoesContratosEmpEntity`), o framework configura abas mestre-detalhe através de anotações no `package-info.java` (`@PlcConfigDetalhe`). A evidência mais contundente foi encontrada na definição da aba de Anexos:
```java
@Transient
@OneToMany (targetEntity = AnexosContratosEntity.class, fetch = FetchType.LAZY, mappedBy="manutencoesContratosEmp")
private List<AnexosContratos> anexosContratos;
```
**O Veredito:** A declaração simultânea de `@Transient` e `@OneToMany` prova que a equipe raiz configurava detalhes inteiros (com renderização de tabelas e grids) que não eram persistidos em cascata pelo Hibernate, mas apenas existiam em memória e eram manipulados nos controladores (Actions).

### 2. O Caso das Listas Híbridas de DTO (webesocial e webcontabilidade)
Encontramos também injeções diretas de DTOs nas entidades mestre para renderizar coleções visuais dinâmicas:
```java
// Entidade: EstruturaAdministrativaEntity
private transient List<EstruturaAdministrativaDTO> listaEstruturaAdministrativaDTO = new ArrayList<EstruturaAdministrativaDTO>();
// Entidade: ItemRetencaoDoctoFiscalEntity
private transient List<AliquotaSimplesNacional> listaAliqSimplesNacional = new ArrayList<AliquotaSimplesNacional>();
```
**O Veredito:** Componentes de listagem JSF (`plcf:linhaDetalhe` ou `plcf:iteracao`) foram projetados para aceitar DTOs carregados de fontes externas sem causar quebras no framework.

---

## Parte 2: Plano de Implementação da Nova Solução (REST-Driven)

Com a arquitetura legitimada, o plano a seguir corrige o caminho de cadastro e consulta de membros para passar pela API REST, sem remover a tabela `MEMBRO` nem os relacionamentos locais necessários ao jCompany/Hibernate.

Leitura validada no `Agents.md`:

- `Gerente responsável` é relacionamento com membro no CRUD de projetos.
- `Membros` devem ter cadastro realizado por API REST externa mockada.
- A API deve permitir criar e consultar membros.
- Apenas membros com atribuição `funcionário` podem ser associados à equipe do projeto.

Portanto, o requisito regula a fonte operacional de cadastro/consulta de membros. Ele não elimina a necessidade de `MembroEntity`, da tabela `MEMBRO`, nem das FKs locais usadas para vincular projeto, gerente e equipe.

### Etapa A: Manutenção do Vínculo (Mestre-Detalhe)
A restrição de que o banco de dados precisa saber "quem é da equipe" continua.

- A entidade `MembroEntity` continua existindo.
- A tabela `MEMBRO` continua existindo.
- `Projeto.gerenteResponsavel -> MembroEntity` continua existindo.
- `ProjetoMembro.membro -> MembroEntity` continua existindo.
- `PROJETO.OID_GERENTE` e `PROJETO_MEMBRO.OID_MEMBRO` continuam sendo as referências locais de vínculo.

O ponto de correção é outro: o banco local não deve ser tratado como a fonte principal do catálogo de membros na experiência de cadastro/consulta. A API externa é a fonte operacional. Após consultar ou criar pela API, o sistema sincroniza/resolve o `MembroEntity` local para preservar o vínculo.

### Etapa B: Tela de Cadastro via API REST (O CRUD "Fake")
Para atender ao requisito de cadastrar novos membros pela API, sem usar o CRUD padrão do jCompany gravando direto pelo DAO:

1. **Página (`membrosMdt.xhtml`):** Recriar a tela com inputs simples (Nome, Email).
2. **Action (`MembrosMdtAction.java`):** 
   - Sobrescrever o método `grava()` (ou `gravaAntes()`).
   - Bloquear a chamada ao `super.grava()` para impedir cadastro direto via Hibernate/DAO.
   - Montar o JSON do membro e disparar o POST para a API externa mockada.
   - Receber o membro oficial da API.
   - Sincronizar/atualizar a tabela local `MEMBRO` com o retorno da API.
   - Adicionar a mensagem de sucesso usando o injetor nativo:
     ```java
     helperMsgJsfPlc.msg("Registro gravado com sucesso na API", PlcConstantes.MSG.IND_COR_MENSAGEM_VALORES.IND_AZUL);
     ```
   - Retornar o ponteiro de manutenção: `return NAVEGACAO.IND_MESMA_PAGINA;`.

### Etapa C: Tela de Seleção (Lupa de Consulta Vinculados)
Para a tela `MembrosSel` (Lupa/Popup de pesquisa) que atende tanto o gerente quanto a equipe, aplicaremos uma **filtragem de restrição de atribuição**:

1. **Campos vinculados em Projeto:** Substituir `plcf:vinculado` por popup manual no padrão legado:
   - hidden para o identificador do membro;
   - texto readonly para o nome;
   - botão/span chamando `selecaoModal`;
   - retorno do popup preenchendo hidden + texto.
2. **Página (`membrosSel.xhtml`):** Mantém a casca visual de seleção, mas a chamada do popup no campo gerente enviará o parâmetro `?atribuicao=GERENTE`, enquanto a chamada na aba de detalhes enviará `?atribuicao=FUNCIONARIO`.
3. **Action (`MembrosSelAction.java`):**
   - Sobrescrever o método de listagem (ex: `pesquisa()` ou `pesquisaAntes()`).
   - Evitar que a consulta principal seja puramente DAO/JPA.
   - Ler o parâmetro `atribuicao` da requisição para blindar a regra de negócio (bloqueando funcionários na busca de gerentes e vice-versa).
   - Executar um HTTP GET para a API externa mockada (ex: `/membros?atribuicao=GERENTE`).
   - Converter o JSON retornado para uma lista de DTOs ou entidades locais sincronizadas.
   - Sincronizar os membros retornados com `MEMBRO` quando necessário.
   - Injetar a lista preenchida na coleção que o JSF espera desenhar.

Regra obrigatória:

- seleção de gerente lista apenas `GERENTE`;
- seleção de equipe lista apenas `FUNCIONARIO`.
- qualquer tentativa de gravar gerente/equipe com atribuição divergente deve ser bloqueada novamente na Action de projeto antes do `super.grava()`.

### Etapa D: Enriquecimento e Validação no Projeto

Na Action de projetos:

- ao editar, preencher nomes/transientes dos membros já vinculados quando a tela precisar exibir dados vindos da API;
- antes de gravar, resolver os selecionados para `MembroEntity`;
- validar gerente como `GERENTE`;
- validar membros de equipe como `FUNCIONARIO`;
- manter as regras de 1 a 10 membros e máximo de 3 projetos simultâneos.

## Conclusão
Ao unirmos o padrão "Transient" chancelado pelo legado e o bloqueio de propagação de `Actions` (retornando `IND_MESMA_PAGINA`), entregamos uma solução que satisfaz simultaneamente o requisito REST e o desenho relacional do jCompany/Jaguar.

A tabela `MEMBRO` não é removida. Ela permanece como suporte local de vínculo, integridade e compatibilidade Hibernate. O que muda é a fonte operacional: cadastro e consulta de membros passam pela API externa mockada, e o banco local é sincronizado a partir dessa fonte.
