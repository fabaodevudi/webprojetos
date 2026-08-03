# Desafio Técnico -- Processo Seletivo para Desenvolvedor Java

> Conteúdo convertido do PDF enviado pelo usuário.

## Definições Iniciais

-   **Prazo:** 5 dias a partir do recebimento deste documento.
-   Não é necessário desenvolver todos os requisitos; priorize o que
    considerar mais importante.
-   É permitido entrar em contato para tirar dúvidas ou negociar o
    prazo.
-   A solução deverá ser apresentada.
-   O projeto deve ser enviado por e-mail contendo o link para o
    repositório GitHub pessoal.
-   O projeto **não deve conter referências à empresa contratante**.

## Contexto

Desenvolver um sistema para gerenciar o portfólio de projetos de uma
empresa, acompanhando todo o ciclo de vida dos projetos.

### Regras de Negócio

#### CRUD de Projetos

Campos obrigatórios:

-   Nome
-   Data de início
-   Previsão de término
-   Data real de término
-   Orçamento total (`BigDecimal`)
-   Descrição
-   Gerente responsável (relacionamento com membro)
-   Status atual

#### Classificação de risco

-   **Baixo risco:** orçamento até R\$ 100.000 e prazo ≤ 3 meses
-   **Médio risco:** orçamento entre R\$ 100.001 e R\$ 500.000 ou prazo
    entre 3 e 6 meses
-   **Alto risco:** orçamento acima de R\$ 500.000 ou prazo superior a 6
    meses

#### Status dos projetos

Sequência obrigatória:

1.  Em análise
2.  Análise realizada
3.  Análise aprovada
4.  Iniciado
5.  Planejado
6.  Em andamento
7.  Encerrado

-   **Cancelado** pode ser aplicado em qualquer momento.
-   Não é permitido pular etapas.

#### Exclusão

Projetos com status:

-   Iniciado
-   Em andamento
-   Encerrado

não podem ser excluídos.

#### Membros

-   Cadastro realizado por API REST externa (mockada).
-   API deve permitir criar e consultar membros.
-   Apenas membros com atribuição **funcionário** podem ser associados.
-   Cada projeto deve possuir entre **1 e 10 membros**.
-   Um membro pode participar de no máximo **3 projetos simultâneos**
    (exceto encerrados ou cancelados).

#### Relatório do portfólio

Endpoint contendo:

-   Quantidade de projetos por status
-   Total orçado por status
-   Média de duração dos projetos encerrados
-   Total de membros únicos alocados

## Regras de Implementação

-   Arquitetura MVC2 utilizando jCompany/Jaguar
-   Java (sem Spring Boot como framework principal)
-   Persistência com JPA + Hibernate (preferencialmente)
-   PostgreSQL
-   Clean Code e SOLID
-   DTOs e mapeamento
-   Documentação via Swagger/OpenAPI (ou README equivalente)
-   Tratamento global de exceções
-   Testes unitários (mínimo de 70% de cobertura das regras de negócio)
-   Separação das camadas MVC2, serviço e persistência
-   Paginação e filtros
-   Segurança básica
-   README contendo:
    -   versão do Java
    -   distribuição
    -   versão do jCompany/Jaguar
    -   servidor de aplicação
    -   instruções de execução
-   Endpoints REST utilizando recursos do framework ou JAX-RS compatível
-   Não substituir o framework principal.

## Obtenção do Framework

Referências:

-   https://softwarepublico.gov.br/social/jaguar
-   https://sourceforge.net/projects/jcompany/
-   https://jcompany.sourceforge.net/

Registrar no README:

-   versão utilizada
-   URL utilizada
-   procedimento de instalação
-   compatibilidade entre Java, servidor e framework

## Critérios de Avaliação

-   Arquitetura MVC2
-   Uso correto do jCompany/Jaguar
-   Convenções e componentes do framework
-   Clareza do README
-   Persistência compatível
-   PostgreSQL
-   Clean Code
-   SOLID
-   DTOs
-   Swagger/OpenAPI
-   Tratamento global de exceções
-   Testes unitários (70%+)
-   Separação das camadas
-   Paginação e filtros
-   Segurança básica
