# Plano de Resolução Arquitetural: Membros (REST vs Database)

## 1. O Ponto de Ambiguidade (O Conflito de Requisitos)

O edital do desafio técnico impõe duas restrições que, do ponto de vista de arquitetura de software, "colidem" entre si ao serem implementadas juntas:

1. **Restrição Moderna (Microsserviços/REST):** 
   * *"Cadastro realizado por API REST externa (mockada)."*
   * A entidade `Membro` não pertence ao domínio local do nosso sistema; ela pertence a um sistema de RH externo.
2. **Restrição Legada (Monolito/ORM):** 
   * *"Uso correto do jCompany/Jaguar"* e *"Persistência com JPA + Hibernate"*.
   * O jCompany é desenhado para construir componentes visuais (`plcf:vinculado`, tabelas de mestre-detalhe) que **exigem** o mapeamento direto com entidades `@Entity` gerenciadas pelo Hibernate.

**A Contradição:** O Hibernate não consegue criar uma chave estrangeira (`@ManyToOne`) apontando para um serviço REST na internet. Ele exige uma tabela no banco. Se você usar uma tabela, fere a pureza do requisito 1. Se não usar, quebra o framework e fere o requisito 2.

---

## 2. Abordagens e Soluções

Abaixo estão os 3 caminhos possíveis para resolver a ambiguidade, do mais "conservador" ao mais "moderno".

### Solução A: A Estratégia de "Espelhamento / Cache" (Implementação Atual)
A API externa atua como Fonte de Verdade (Master Data). O nosso sistema consome a API e salva uma cópia "cacheada" na tabela `MEMBRO` local, gravando o ID original na coluna `ID_EXTERNO`.

* **Prós:** 
  * 100% de compatibilidade com o framework jCompany.
  * Componentes visuais de "Lupa" (LOV) funcionam nativamente com paginação rápida.
  * O Hibernate gerencia o Cascade e Integridade Referencial perfeitamente.
* **Contras (Ressalvas):** 
  * Duplicação de dados.
  * Risco de dessincronização (ex: o RH demite um membro na API externa, mas o banco local não fica sabendo até que a sincronização rode novamente).

### Solução B: Referência Fraca com Transientes (Padrão Microsserviços)
Removemos completamente a tabela `MEMBRO` do banco de dados local. A tabela `PROJETO` passa a gravar apenas um `Long idGerente`, e a tabela `PROJETO_MEMBRO` grava apenas um `Long idMembroEquipe`. Adicionamos um atributo `@Transient MembroDto` na classe para exibir os nomes.

* **Prós:** 
  * 100% de fidelidade ao requisito de não ter persistência local para a entidade externa.
  * Zero duplicação de dados.
* **Contras (Ressalvas):** 
  * **Problema N+1 Rest:** Ao abrir uma lista de 50 Projetos (cada um com 10 membros), o sistema faria 500 requisições HTTP para a API externa apenas para desenhar os nomes na tela.
  * **Quebra do Framework:** Teremos que abandonar a "Lupa" nativa do jCompany, construindo um Javascript Ajax na mão para consultar o WireMock, burlando o fluxo MVC2 do Jaguar.

### Solução C: Híbrida (Custom UserType / Interceptors)
Mantemos o `Long idMembro` no banco de dados (sem FK), mas sobrescrevemos métodos do Ciclo de Vida do Hibernate (`@PostLoad`) e da Fachada do jCompany para buscar os dados no REST sob demanda, usando cache de aplicação (Guava/EhCache) para mitigar a lentidão das requisições.

* **Prós:** Mantém a ausência de tabelas espelho e melhora o problema de performance.
* **Contras (Ressalvas):** Alta complexidade acidental. Requer conhecimentos avançadíssimos das entranhas do jCompany, o que pode fugir do tempo hábil de entrega do desafio (5 dias).

---

## 3. O Veredito Recomendado

Em um cenário de avaliação técnica com prazo curto e imposição do framework, a **Solução A (Espelhamento)** é a arquitetura mais madura. 

Para defendê-la:
> *"Optei por um padrão de 'Anti-Corruption Layer' com espelhamento. Como o jCompany e o Hibernate dependem fortemente do acoplamento relacional para entregar produtividade de UI (LOVs e Grids), ler a API em tempo real penalizaria a performance da tela e nos forçaria a 'lutar contra' o framework. Portanto, as regras de criação e o domínio pertencem ao REST (atendendo ao requisito), mas o nosso banco hospeda um Read-Model espelhado via sincronizador (atendendo ao Hibernate)."*

## 4. Próximos Passos (Plano de Ação se quiser Refatorar para Solução B)

Caso o avaliador (ou você) decida que a "Solução B" é estritamente necessária para aprovação, o plano de refatoração será:
1. Deletar a `MembroEntity` e o `MembroDAO`.
2. Alterar `Projeto` e `ProjetoMembro` para armazenar `Long idMembro`.
3. Criar os `@Transient MembroDto membroDados`.
4. Alterar as telas `.xhtml` (remover os `plcf:vinculado`) e criar um `<select>` ou Autocomplete via jQuery/Ajax para buscar no endpoint `/soa/membro`.
5. Modificar o `ProjetoAS` para injetar os dados REST nos objetos sempre que fizer um *findBy*.
