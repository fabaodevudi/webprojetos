# Code Review Alinhado aos Requisitos

Data: 2026-08-06

## Escopo

Revisao do estado atual do WebProjetos apos os ajustes na tela de projetos, popup de membros, cadastro tabular de membros, banco PostgreSQL `webprojetos` e correcoes de fluxo do jCompany.

Requisitos usados como referencia:

- CRUD de projetos em MVC2 com jCompany/Jaguar.
- Calculo de risco por orcamento e prazo.
- Fluxo obrigatorio de status.
- Restricao de exclusao por status.
- Cadastro/consulta de membros por API REST mockada.
- Apenas membros com atribuicao `FUNCIONARIO` podem ser associados ao projeto.
- Cada projeto deve possuir de 1 a 10 membros.
- Um membro pode participar de no maximo 3 projetos simultaneos, exceto encerrados ou cancelados.
- Relatorio consolidado de portfolio.

## Achados

### 1. Alto - Membro de equipe ainda aceita GERENTE no backend

Arquivo:

- `Code Group/Ibrowse/Jcompany/webprojetos_modelo/src/main/java/br/com/prova/webprojetos/servico/projeto/ProjetoAS.java`

Trecho relevante:

- `validarMembros`, validacao de `dto.getAtribuicao()`.

Problema:

A regra atual aceita `FUNCIONARIO` ou `GERENTE` como membro de equipe. Isso conflita com o requisito: apenas membros com atribuicao `FUNCIONARIO` podem ser associados ao projeto.

Impacto:

Mesmo que a tela abra o popup com filtro `atribuicao=FUNCIONARIO`, uma chamada manipulada, dado inconsistente da API ou sincronizacao manual pode permitir gerente como membro comum da equipe.

Recomendacao:

Alterar a validacao para aceitar somente `FUNCIONARIO` no detalhe. O gerente responsavel deve continuar sendo validado em `validarGerenteResponsavel`.

### 2. Alto - Limite de 3 projetos pode contar o proprio projeto

Arquivos:

- `Code Group/Ibrowse/Jcompany/webprojetos_modelo/src/main/java/br/com/prova/persistencia/hibernate/projeto/ProjetoDAO.java`
- `Code Group/Ibrowse/Jcompany/webprojetos_comuns/src/main/java/br/com/prova/webprojetos/entidade/projeto/ProjetoMembroEntity.java`

Problema:

`ProjetoDAO.contaProjetosAtivosPorMembro(Long membroId, Long projetoIdAtual)` recebe o ID do projeto atual, mas nao usa esse parametro. A NamedQuery tambem nao exclui o projeto atual da contagem.

Impacto:

Na alteracao de um projeto existente, o membro pode ser contado dentro do proprio projeto, bloqueando indevidamente alteracoes quando ele ja participa de 3 projetos ativos incluindo o atual.

Recomendacao:

Adicionar filtro `pm.projeto.id <> :projetoIdAtual` quando o projeto atual existir. Para inclusao, usar parametro nulo ou valor sentinela de forma explicita.

### 3. Medio - Campos transientes de exibicao alteram entidade persistida

Arquivos:

- `Code Group/Ibrowse/Jcompany/webprojetos_comuns/src/main/java/br/com/prova/webprojetos/entidade/projeto/Projeto.java`
- `Code Group/Ibrowse/Jcompany/webprojetos_comuns/src/main/java/br/com/prova/webprojetos/entidade/projeto/ProjetoMembro.java`

Problema:

Os setters `setGerenteResponsavelNome` e `setMembroNome` tambem chamam `setNome` na entidade `MembroEntity` associada.

Impacto:

Campo visual/transiente pode alterar o objeto de dominio persistido. Como o cadastro de membros deve vir da API REST mockada, a tela de projeto nao deveria alterar nome de membro indiretamente.

Recomendacao:

Manter os nomes transientes apenas como apresentacao. A associacao deve ser governada pelo ID do membro e a fonte oficial do nome deve ser a API/sincronizacao local.

### 4. Medio - Filtro do popup de membros falha aberto quando atribuicao vem vazia

Arquivo:

- `Code Group/Ibrowse/Jcompany/webprojetos/src/main/java/br/com/prova/webprojetos/controle/jsf/membros/MembrosSelAction.java`

Problema:

Quando o popup recebe `atribuicao=FUNCIONARIO` ou `atribuicao=GERENTE`, registros da API com atribuicao nula ou vazia ainda sao exibidos.

Impacto:

O usuario pode selecionar registro sem classificacao suficiente para cumprir a regra de negocio.

Recomendacao:

Quando houver filtro de atribuicao, aceitar somente igualdade exata. Valor nulo/vazio deve ser descartado.

### 5. Medio - Auto-pesquisa do cadastro tabular pode repetir em base vazia

Arquivo:

- `Code Group/Ibrowse/Jcompany/webprojetos/src/main/webapp/WEB-INF/fcls/membros/membrostabCrudTab.xhtml`

Problema:

O JavaScript clica automaticamente em Pesquisar quando nao encontra cards. Se a base estiver vazia, a tela volta sem cards e pode repetir a pesquisa a cada render.

Impacto:

Em base limpa, pode haver comportamento de loop visual ou requisicoes repetidas.

Recomendacao:

Controlar a auto-pesquisa com flag de pagina/sessao ou hidden marker, executando apenas uma vez por carregamento inicial.

### 6. Baixo/Medio - Excecoes de sincronizacao do CRUD tabular sao ignoradas

Arquivos:

- `Code Group/Ibrowse/Jcompany/webprojetos/src/main/java/br/com/prova/webprojetos/controle/jsf/AppAction.java`
- `Code Group/Ibrowse/Jcompany/webprojetos/src/main/java/br/com/prova/webprojetos/controle/jsf/membros/MembrostabAction.java`

Problema:

Falhas de clone/sincronizacao de `logicaItensAnteriorPlc` sao capturadas com `catch (Exception e) {}`.

Impacto:

Se esse ponto voltar a falhar, os sintomas aparecem como duplicacao, perda de linha ou exclusao errada, sem log nem mensagem util.

Recomendacao:

Registrar log tecnico ou relancar `PlcException` com mensagem contextual. Pelo menos no fluxo de cadastro tabular, falhar silenciosamente dificulta muito manutencao.

### 7. Medio - Calculo de risco esta duplicado fora do padrao jCompany

Arquivos:

- `Code Group/Ibrowse/Jcompany/webprojetos/src/main/java/br/com/prova/webprojetos/controle/jsf/projetos/ProjetosAction.java`
- `Code Group/Ibrowse/Jcompany/webprojetos_modelo/src/main/java/br/com/prova/webprojetos/modelo/ProjetoManager.java`
- `Code Group/Ibrowse/Jcompany/webprojetos_modelo/src/main/java/br/com/prova/webprojetos/servico/projeto/ProjetoAS.java`

Problema:

A `ProjetosAction` ainda chama diretamente `CalculadoraRiscoProjeto` em `preparaProjetoParaGravacao`. Isso duplica a responsabilidade que ja esta no fluxo correto do jCompany, pois `ProjetoManager.antesPersistencia` delega para `ProjetoAS.calcularEAtualizarRisco`.

Impacto:

A Action passa a conter regra de negocio, dificultando testes, manutencao e reutilizacao por outros pontos de entrada, como Facade/REST. Tambem aumenta o risco de divergencia se a regra de risco mudar em um ponto e nao no outro.

Padrao jCompany recomendado:

`Action JSF -> Facade -> Manager/BO -> AS -> regra de negocio`

Nesse desenho:

- Action deve adaptar apenas o ciclo JSF/jCompany e campos transientes/hidden da tela.
- Manager/BO deve interceptar os hooks transacionais do framework.
- AS deve concentrar validacoes e calculo de risco.
- `CalculadoraRiscoProjeto` deve continuar como classe pura e testavel, chamada pelo AS.

Recomendacao:

Remover o calculo de risco da Action e manter apenas `ProjetoAS.calcularEAtualizarRisco` como ponto oficial da regra. Se a tela precisar exibir risco antes de gravar, criar um fluxo explicito de consulta/calculo via AS, nao instanciar a calculadora diretamente na Action.

### 8. Baixo - Tela inicial tinha pequenos pontos de review

Arquivo:

- `Code Group/Ibrowse/Jcompany/webprojetos/src/main/webapp/inicial.xhtml`

Problemas encontrados:

- Link da API de membros apontava para `/soa/membros`, mas o resource real e `@Path("/membro")`.
- Link externo do LinkedIn usava `target="_blank"` sem `rel="noopener noreferrer"`.
- Texto alternativo da foto e chip de stack tinham pequenos ajustes de acentuacao.
- A copia local `fabao.jpeg` na raiz poderia entrar por engano no Git, embora a copia deployavel esteja em `webapp/plc/midia`.

Acao executada:

- Corrigido link para `/soa/membro`.
- Adicionado `rel="noopener noreferrer"` ao LinkedIn.
- Ajustada acentuacao em `alt` e `Microsserviços`.
- Adicionado `/fabao.jpeg` ao `.gitignore`.

Status:

- Resolvido.

## Matriz de Escopo

| Requisito | Status | Evidencia / Observacao |
|---|---|---|
| Arquitetura MVC2 usando jCompany/Jaguar | Implementado | Telas JSF/jCompany preservadas, Actions e Managers usados no ciclo do framework. |
| Java sem Spring Boot como framework principal | Implementado | Aplicacao principal segue jCompany/JSF/RESTEasy legado. |
| PostgreSQL | Implementado | Docker e datasource apontam para banco `webprojetos` em PostgreSQL. |
| CRUD de Projetos | Implementado parcialmente | Tela `projetosmdt` funcional, mas ainda ha achados de arquitetura/regra no CR. |
| Campos obrigatorios de Projeto | Implementado parcialmente | Existem anotacoes e validacoes, mas a Action ainda faz parte de preparacao que deveria ficar mais enxuta. |
| Calculo de risco | Implementado parcialmente | Calculadora e testes existem, mas calculo esta duplicado na Action e no AS. |
| Sequencia obrigatoria de status | Implementado | `StatusProjeto` possui regra de transicao e teste unitario. |
| Cancelamento em qualquer momento nao-terminal | Implementado | Regra contemplada no enum de status. |
| Exclusao bloqueada para iniciado, em andamento e encerrado | Implementado | `ProjetoAS.validarExclusao` chamado por `ProjetoManager.excluiAntes`. |
| Cadastro/consulta de membros por API REST mockada | Implementado parcialmente | Endpoints REST e WireMock existem; cadastro tabular funciona, mas ha uso de espelho local e pontos a revisar. |
| Apenas `FUNCIONARIO` associado ao projeto | Pendente | Backend ainda aceita `GERENTE` no detalhe. |
| Projeto com 1 a 10 membros | Implementado parcialmente | Validacao existe no AS, mas precisa de teste automatizado e cuidado com itens marcados para exclusao. |
| Membro em no maximo 3 projetos simultaneos | Implementado parcialmente | Validacao existe, mas DAO ignora o projeto atual na alteracao. |
| Relatorio de portfolio | Implementado parcialmente | Endpoint `/soa/app/portfolio` existe; falta validação final de aderencia/cobertura dos numeros. |
| DTOs e mapeamento | Implementado parcialmente | DTOs de membro e portfolio existem; ainda ha JSON manual em resources. |
| Tratamento global de excecoes | Implementado parcialmente | Recursos REST tratam excecoes localmente; nao ha `ExceptionMapper` global. |
| Swagger/OpenAPI ou README equivalente | Implementado parcialmente | `docs/openapi.yaml` existe; precisa confirmar sincronia com endpoints atuais. |
| Testes unitarios com 70%+ de cobertura de regras | Pendente | Existem testes de risco/status, mas faltam membros, gerente, exclusao e cobertura comprovada. |
| Paginacao e filtros | Implementado parcialmente | jCompany fornece estrutura de consulta/selecao; filtros REST/popup ainda precisam fechamento. |
| Seguranca basica | Implementado parcialmente | Login/Tomcat/jCompany ativo; revisar protecao dos endpoints `/soa/*`. |
| README com versoes e instrucoes | Implementado parcialmente | README existe, mas precisa revisar se reflete PostgreSQL, Docker, endpoints e limitacoes atuais. |

## Execucao do CR da Tela Inicial

Correcoes aplicadas:

- Link `API de Membros` corrigido para `/soa/membro`.
- Link externo do LinkedIn protegido com `rel="noopener noreferrer"`.
- Texto alternativo da foto ajustado para `Fábio Vasconcelos`.
- Chip `Microsserviços` ajustado com acentuacao.
- Copia local `/fabao.jpeg` adicionada ao `.gitignore`; a copia versionavel fica em `webapp/plc/midia/fabao.jpeg`.

Validacoes executadas:

- `git diff --check`: sem problemas.
- `mvn test` em `webprojetos_comuns`: 1 teste, 0 falhas.
- `mvn test` em `webprojetos_modelo`: 7 testes, 0 falhas.
- `mvn clean package -DskipTests` em `webprojetos`: build com sucesso.
- Deploy local no Tomcat: `/webprojetos/soa/app/ping` retornou HTTP 200.
- Links REST da home validados:
  - `/webprojetos/soa/app/ping`: HTTP 200.
  - `/webprojetos/soa/app/portfolio`: HTTP 200.
  - `/webprojetos/soa/membro`: HTTP 200.
- Validacao visual mobile via Chrome headless:
  - foto carregada;
  - LinkedIn e telefone presentes;
  - link da API de membros apontando para `/webprojetos/soa/membro`;
  - sem erro JSF/jCompany;
  - sem overflow horizontal.

## Pontos Positivos

- O projeto preserva a arquitetura MVC2/jCompany, sem substituir o framework principal.
- O banco foi alinhado para PostgreSQL com nome `webprojetos`.
- A tela de projetos opera com mestre-detalhe e popup manual, aderente ao padrao legado encontrado.
- O problema de perda de texto nos vinculados foi tratado com campos `@Transient` e hidratacao no ciclo de vida.
- O cadastro tabular de membros carrega, inclui, grava e exclui registros.
- A exclusao do primeiro registro do cadastro tabular foi validada com navegador automatizado e banco.
- Botoes sem sentido para o cadastro tabular foram removidos/ocultados sem quebrar a auto-pesquisa.
- A tela inicial foi transformada em uma capa tecnica profissional com perfil, contato, stack e atalhos uteis.

## Lacunas de Teste

Testes automatizados existentes cobrem principalmente:

- calculo de risco;
- transicao de status.

Ainda faltam testes automatizados para:

- validacao de 1 a 10 membros por projeto;
- somente `FUNCIONARIO` no detalhe;
- gerente obrigatoriamente `GERENTE`;
- gerente pertencente a equipe;
- limite de 3 projetos simultaneos;
- edicao de projeto sem contar o proprio projeto;
- exclusao de detalhe em tela tabular;
- popup de selecao filtrado por atribuicao.

## Prioridade Recomendada

1. Corrigir backend para aceitar somente `FUNCIONARIO` como membro de equipe.
2. Corrigir contagem de projetos ativos excluindo o projeto atual.
3. Remover mutacao de `MembroEntity` pelos setters transientes.
4. Fechar filtro do popup para descartar atribuicao vazia quando houver filtro.
5. Blindar auto-pesquisa do `membrostab` para rodar uma unica vez.
6. Substituir `catch` silencioso por log ou erro contextual.
7. Remover calculo de risco da Action e deixar a regra concentrada no AS.
8. Revisar README/OpenAPI para refletir exatamente o estado atual.
