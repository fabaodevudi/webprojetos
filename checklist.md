# Checklist de Andamento - WebProjetos

Baseado no `Agents.md`, o andamento geral estimado esta em aproximadamente **30% da entrega final**.

## Resumo por Area

| Area | Estado | Andamento |
|---|---|---:|
| Infra jCompany/Jaguar | ambiente recompila, empacota e executa | 70% |
| Limpeza/renomeacao WebProjetos | projeto amplamente limpo e renomeado | 80% |
| Login basico | funcional para desenvolvimento | 70% |
| CRUD de Projetos | tela abre e grava, mas CRUD ainda parcial | 35% |
| Persistencia JPA/Hibernate | entidades, DAOs, tabelas e sequences funcionando | 45% |
| Regras de status | nao implementado | 0% |
| Calculo de risco | nao implementado | 0% |
| Exclusao com restricao | nao implementado | 0% |
| Membros/API REST mockada | entidades iniciadas, API e regras pendentes | 10% |
| Relatorio de portfolio | nao implementado | 0% |
| DTOs/mapeamento | nao implementado | 0% |
| Swagger/OpenAPI ou README final | documentacao interna existe, README final pendente | 15% |
| Testes unitarios 70%+ | nao implementado | 0% |
| PostgreSQL | ambiente atual usa Oracle XE legado | 0% |

## Leitura Geral

- Base tecnica/infraestrutura: aproximadamente **60% a 65%**.
- Entrega funcional do desafio: aproximadamente **30%**.
- Entrega pronta para avaliacao: ainda pendente.

O projeto saiu da fase de recuperacao do legado e entrou na fase de produto: a aplicacao abre, autentica, mostra a tela de projetos e grava no banco.

## Login Basico - 70%

### Feito

- Tela de login abre.
- Autenticacao funciona com:
  - usuario: `admin`
  - senha: `admin`
- Campos legados `Empresa` e `Exercicio` foram removidos da autenticacao.
- Usuario `admin` esta configurado no Tomcat.
- Perfil jCompany foi ajustado para admin.
- Tela protegida `/webprojetos/f/n/projetosmdt` e acessada apos autenticacao.

### Falta para 100%

- Revisar residuos antigos de seguranca/perfil.
- Validar logout.
- Validar acesso negado para usuario sem perfil.
- Confirmar que nenhuma tela sensivel abre sem autenticacao.
- Documentar no README o login padrao e o modelo de seguranca.
- Opcional: criar um segundo usuario de teste sem permissao para demonstrar seguranca basica.

## CRUD de Projetos - 35%

### Feito

- Tela `/webprojetos/f/n/projetosmdt` acessivel.
- Menu/rota de projetos funcionando.
- Layout ajustado com Bootstrap/grid.
- Entidades de projeto criadas/mapeadas.
- DAO de projeto configurado.
- `@PlcIoC` adicionado para o jCompany localizar o DAO.
- Gravacao de projeto validada no Oracle.

### Falta

- Validar edicao de projeto existente.
- Validar exclusao.
- Implementar tela/listagem de pesquisa de forma completa.
- Ajustar todos os campos obrigatorios conforme `Agents.md`.
- Incluir gerente responsavel com relacionamento com membro.
- Implementar detalhe de membros do projeto.
- Tratar mensagens de erro/validacao de forma consistente.

## Persistencia - 45%

### Feito

- Entidades principais criadas:
  - `ProjetoEntity`
  - `ProjetoMembroEntity`
  - `MembroEntity`
- DAOs criados:
  - `ProjetoDAO`
  - `MembroDAO`
- Tabelas criadas:
  - `PROJETO`
  - `PROJETO_MEMBRO`
  - `MEMBRO`
- Sequences criadas:
  - `SE_PROJETO`
  - `SE_PROJETO_MEMBRO`
  - `SE_MEMBRO`
- Insert validado em banco.

### Falta

- Validar relacionamentos completos.
- Validar update/delete.
- Criar DAO especifico para `ProjetoMembroEntity`, se necessario.
- Revisar constraints conforme regras do desafio.
- Avaliar migracao ou compatibilidade com PostgreSQL.

## Regras de Negocio - 0%

### Falta

- Fluxo obrigatorio de status:
  1. Em analise
  2. Analise realizada
  3. Analise aprovada
  4. Iniciado
  5. Planejado
  6. Em andamento
  7. Encerrado
- Permitir `Cancelado` em qualquer momento.
- Impedir pular etapas.
- Impedir exclusao de projetos:
  - Iniciado
  - Em andamento
  - Encerrado
- Calcular risco automaticamente:
  - baixo risco;
  - medio risco;
  - alto risco.

## Membros e API REST - 10%

### Feito

- Entidade `MembroEntity` iniciada.
- Entidade de associacao `ProjetoMembroEntity` iniciada.
- DAO `MembroDAO` criado.
- Tabela `MEMBRO` criada.

### Falta

- Criar API REST mockada para membros.
- Permitir criar membro via API.
- Permitir consultar membro via API.
- Permitir associar membros a projetos.
- Garantir que apenas membros com atribuicao funcionario possam ser associados.
- Validar limite de 1 a 10 membros por projeto.
- Validar limite de no maximo 3 projetos simultaneos por membro.

## Relatorio de Portfolio - 0%

### Falta

- Criar endpoint de relatorio.
- Retornar quantidade de projetos por status.
- Retornar total orcado por status.
- Retornar media de duracao dos projetos encerrados.
- Retornar total de membros unicos alocados.

## Documentacao - 15%

### Feito

- `contexto.md` criado.
- `desafios.md` criado.
- `PLANO_IMPLEMENTACAO.md` existe.

### Falta

- Criar ou atualizar README final.
- Documentar:
  - versao do Java;
  - distribuicao;
  - versao do jCompany/Jaguar;
  - servidor de aplicacao;
  - instrucoes de execucao;
  - login padrao;
  - procedimento de build/deploy;
  - obtencao/recuperacao do framework;
  - uso do Oracle legado ou plano para PostgreSQL.
- Adicionar Swagger/OpenAPI ou README equivalente para endpoints REST.

## Testes - 0%

### Estado Atual

- Existe apenas uma suite antiga/vazia de jCompany.
- Nao ha testes relevantes das regras do desafio.

### Falta

- Criar testes unitarios para:
  - fluxo de status;
  - calculo de risco;
  - restricao de exclusao;
  - limite de membros por projeto;
  - limite de projetos por membro;
  - relatorio de portfolio.
- Buscar cobertura minima de 70% das regras de negocio.

## Prioridade Recomendada

1. Implementar regras de negocio de Projeto.
2. Completar CRUD de Projeto.
3. Implementar membros e associacao ao projeto.
4. Criar API REST mockada de membros.
5. Criar relatorio de portfolio.
6. Adicionar testes unitarios.
7. Finalizar README/documentacao de entrega.
8. Avaliar PostgreSQL ou documentar claramente a decisao temporaria por Oracle XE legado.

## Plano Realista para Dois Dias

E possivel chegar a uma entrega defensavel em dois dias, desde que o escopo seja pragmatico.

Nao e realista prometer, nesse prazo, uma entrega perfeita com:

- 70%+ de cobertura real;
- Swagger/OpenAPI completo;
- migracao completa para PostgreSQL;
- UI totalmente polida;
- todas as camadas refinadas com DTOs e tratamento global completo.

Mas e realista entregar uma solucao boa se o foco sair de layout e for para regra de negocio, persistencia, testes principais e README.

### Dia 1

Objetivo: fechar o nucleo de Projeto.

- Completar CRUD de Projeto:
  - listar/pesquisar;
  - editar;
  - excluir.
- Implementar regras centrais:
  - fluxo obrigatorio de status;
  - cancelamento a qualquer momento;
  - bloqueio de exclusao para status proibidos;
  - calculo automatico de risco.
- Criar testes unitarios das regras principais.
- Ajustar validacoes obrigatorias mais importantes.

### Dia 2

Objetivo: fechar integracoes, relatorio e documentacao.

- Implementar membros de forma simples:
  - API REST mockada para criar membros;
  - API REST mockada para consultar membros;
  - associar membros ao projeto.
- Validar regras de membros:
  - apenas funcionario pode ser associado;
  - projeto deve ter entre 1 e 10 membros;
  - membro pode participar de no maximo 3 projetos simultaneos.
- Criar relatorio de portfolio:
  - quantidade de projetos por status;
  - total orcado por status;
  - media de duracao dos projetos encerrados;
  - total de membros unicos alocados.
- Escrever README final com:
  - versao do Java;
  - servidor de aplicacao;
  - versao/procedimento do jCompany/Jaguar;
  - instrucoes de execucao;
  - login padrao;
  - build/deploy;
  - observacao sobre Oracle XE legado versus requisito PostgreSQL;
  - como testar os principais fluxos.
- Rodar build final.
- Validar gravacao e endpoints.

### Estrategia Recomendada

- Nao gastar mais tempo com layout, exceto se algo bloquear o uso.
- Priorizar regras de negocio, testes e README.
- Manter a UI simples e funcional.
- Registrar claramente limitacoes tecnicas herdadas do jCompany legado.
- Se o PostgreSQL nao for migrado, explicar a decisao no README e destacar que a persistencia esta isolada em JPA/Hibernate.

### Estimativa

- Entrega minima boa em dois dias: **viavel**.
- Entrega perfeita em dois dias: **nao viavel**.
- Maior ganho de avaliacao: regras de negocio + persistencia funcionando + README claro.
