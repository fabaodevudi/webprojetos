# Regras de Negócio — WebProjetos

## 1. Objetivo

O WebProjetos gerencia o ciclo de vida dos projetos de uma empresa, incluindo planejamento, orçamento, risco, gerente responsável, equipe e acompanhamento do portfólio.

Este documento resume as regras implementadas e serve como material de consulta para apresentação técnica e entrevista.

## 2. Cadastro de projeto

O projeto possui os seguintes dados:

- nome;
- data de início;
- previsão de término;
- data real de término;
- orçamento total, representado por `BigDecimal`;
- descrição;
- gerente responsável;
- status atual;
- risco calculado;
- equipe de membros.

### 2.1 Validações básicas

- O orçamento deve ser maior que zero.
- A previsão de término não pode ser anterior à data de início.
- A data real de término não pode ser anterior à data de início.
- Um projeto com status `ENCERRADO` deve possuir data real de término.
- O status inicial de um novo projeto deve ser `EM_ANALISE`.

## 3. Fluxo de status

Os status são fixos e devem respeitar a sequência definida pelo domínio.

```mermaid
stateDiagram-v2
    [*] --> EM_ANALISE
    EM_ANALISE --> ANALISE_REALIZADA
    ANALISE_REALIZADA --> ANALISE_APROVADA
    ANALISE_APROVADA --> INICIADO
    INICIADO --> PLANEJADO
    PLANEJADO --> EM_ANDAMENTO
    EM_ANDAMENTO --> ENCERRADO
    EM_ANALISE --> CANCELADO
    ANALISE_REALIZADA --> CANCELADO
    ANALISE_APROVADA --> CANCELADO
    INICIADO --> CANCELADO
    PLANEJADO --> CANCELADO
    EM_ANDAMENTO --> CANCELADO
```

Regras de transição:

- Não é permitido pular etapas.
- Manter o mesmo status é aceito como uma operação sem mudança, ou *no-op*.
- Qualquer status não terminal pode mudar para `CANCELADO`.
- `ENCERRADO` e `CANCELADO` são estados terminais.
- Um estado terminal não pode sofrer nova transição.

## 4. Exclusão de projeto

O projeto não pode ser excluído quando estiver nos seguintes status:

- `INICIADO`;
- `EM_ANDAMENTO`;
- `ENCERRADO`.

Nos demais status, a exclusão é permitida.

Essa validação ocorre antes da exclusão, evitando que a operação chegue à camada de persistência quando o estado do projeto a proíbe.

## 5. Classificação de risco

O risco é calculado dinamicamente com base no orçamento e no prazo planejado.

| Classificação | Regra |
| --- | --- |
| Alto | Orçamento acima de R$ 500.000 **ou** prazo superior a 6 meses |
| Médio | Orçamento acima de R$ 100.000 **ou** prazo superior a 3 meses |
| Baixo | Orçamento até R$ 100.000 **e** prazo de até 3 meses |

A avaliação segue esta precedência:

1. verificar alto risco;
2. verificar médio risco;
3. classificar os demais casos como baixo risco.

Essa ordem é necessária porque as regras utilizam o operador **ou**. Um projeto com orçamento baixo e prazo superior a seis meses, por exemplo, deve ser classificado como alto risco.

### 5.1 Exemplos

| Orçamento | Prazo | Resultado |
| ---: | ---: | --- |
| R$ 80.000 | 2 meses | Baixo |
| R$ 80.000 | 5 meses | Médio |
| R$ 300.000 | 2 meses | Médio |
| R$ 600.000 | 2 meses | Alto |
| R$ 50.000 | 8 meses | Alto |

## 6. Gerente responsável

Todo projeto deve possuir um gerente responsável.

O gerente:

- deve estar previamente cadastrado;
- deve existir na API externa de membros;
- deve estar ativo;
- deve possuir a atribuição `GERENTE` na API.

A validação do gerente é independente da validação da equipe. Isso evita misturar a regra do responsável pelo projeto com as regras aplicáveis aos funcionários alocados.

## 7. Equipe do projeto

Cada projeto deve possuir:

- no mínimo 1 membro ativo;
- no máximo 10 membros ativos.

Para ser associado à equipe, o membro:

- deve estar previamente cadastrado;
- deve existir na API externa;
- deve estar ativo;
- deve possuir a atribuição `FUNCIONARIO`;
- deve ter um papel informado no projeto;
- não pode estar duplicado na mesma equipe.

Linhas marcadas para exclusão no detalhe não entram na contagem da equipe ativa.

## 8. Limite de alocações simultâneas

Um funcionário pode participar de, no máximo, três projetos simultaneamente.

Não entram nessa contagem os projetos com status:

- `ENCERRADO`;
- `CANCELADO`.

Na atualização, o projeto atual é desconsiderado pela consulta para que a própria alocação não seja contada novamente.

### 8.1 Exemplo

| Situação do funcionário | Nova alocação |
| --- | --- |
| Alocado em 2 projetos ativos | Permitida |
| Alocado em 3 projetos ativos | Bloqueada |
| Alocado em 3 projetos, sendo 1 encerrado | Permitida |
| Alocado em 3 projetos, sendo 1 cancelado | Permitida |

## 9. Cadastro e consulta de membros

O cadastro de membros não é realizado diretamente pelo CRUD de projetos.

Uma API REST externa mockada disponibiliza operações para:

- criar membro;
- consultar membro por identificador;
- listar membros.

A aplicação consulta essa API para validar a existência e a atribuição do gerente e dos funcionários.

Na separação inspirada em Arquitetura Hexagonal:

- `MembroGateway` representa a porta de saída;
- `MembroRestGateway` adapta essa porta para HTTP e JSON.

## 10. Relatório do portfólio

O relatório resumido contém:

- quantidade de projetos por status;
- total orçado por status;
- média de duração dos projetos encerrados;
- total de membros únicos alocados.

### 10.1 Média de duração

- Considera somente projetos encerrados com datas válidas.
- Utiliza a data de início e a data real de término.
- O resultado é calculado em dias, com duas casas decimais.
- Quando não existem projetos válidos, o resultado é zero.

## 11. Ordem das validações na persistência

Antes de inserir ou atualizar, o `ProjetoManager` coordena as regras na seguinte ordem:

1. validar o status inicial, quando for inclusão;
2. validar orçamento e datas;
3. validar a transição de status, quando for atualização;
4. validar a equipe;
5. validar o gerente responsável;
6. calcular e atualizar o risco.

O `ProjetoManager` integra o ciclo de vida do jCompany, enquanto o `ProjetoAS` executa as regras de negócio.

## 12. Resumo para revisão rápida

| Área | Regra principal |
| --- | --- |
| Dados | Orçamento positivo e datas coerentes |
| Status inicial | Todo projeto começa em análise |
| Transição | Avança uma etapa por vez |
| Cancelamento | Permitido a partir de qualquer estado não terminal |
| Exclusão | Bloqueada para iniciado, em andamento e encerrado |
| Risco baixo | Até R$ 100 mil e até 3 meses |
| Risco médio | Acima de R$ 100 mil ou acima de 3 meses |
| Risco alto | Acima de R$ 500 mil ou acima de 6 meses |
| Gerente | Obrigatório, ativo e com atribuição `GERENTE` |
| Equipe | Entre 1 e 10 funcionários ativos |
| Duplicidade | Mesmo funcionário não pode aparecer duas vezes |
| Alocação | Máximo de 3 projetos não encerrados ou cancelados |
| Relatório | Status, orçamento, duração média e membros únicos |

## 13. Resposta curta para entrevista

> As regras centrais controlam o ciclo completo do projeto. O status deve começar em análise e avançar sem pular etapas, com cancelamento permitido antes dos estados terminais. O risco é calculado automaticamente por orçamento e prazo. Cada projeto exige um gerente ativo com atribuição de gerente e uma equipe de um a dez funcionários ativos, sem duplicidade. Um funcionário pode participar de até três projetos simultâneos, desconsiderando os encerrados e cancelados. As validações ficam no `ProjetoAS`, são acionadas pelo `ProjetoManager` antes da persistência e possuem cobertura por testes unitários.
