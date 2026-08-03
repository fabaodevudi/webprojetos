# Relatório de Code Review

Data: 2026-08-03

Base de revisão:

- Critérios do `Agents.md`.
- Código versionado até o commit `45bcad9`.
- Verificação local:
  - `mvn clean package -Dmaven.test.skip=true -f "Code Group/Ibrowse/Jcompany/webprojetos/projeto-pom.xml"`: passou.
  - `mvn test -f "Code Group/Ibrowse/Jcompany/webprojetos/projeto-pom.xml"`: falhou antes de executar testes por crash da JVM ao carregar o JaCoCo 0.7.9.

## Achados

### Alto - Exclusão permite projeto em andamento

Arquivo: `Code Group/Ibrowse/Jcompany/webprojetos_modelo/src/main/java/br/com/prova/webprojetos/servico/projeto/ProjetoAS.java`

Linhas: 61-67

O enunciado bloqueia exclusão para projetos com status `INICIADO`, `EM_ANDAMENTO` e `ENCERRADO`. A implementação bloqueia apenas `INICIADO` e `ENCERRADO`, deixando `EM_ANDAMENTO` passar.

Impacto: regra de negócio central violada; um projeto ativo pode ser removido.

Correção recomendada: incluir `StatusProjeto.EM_ANDAMENTO` na validação de exclusão e adicionar teste unitário cobrindo os três status bloqueados.

### Alto - Sincronização REST de membros contorna ciclo transacional do jCompany

Arquivos:

- `Code Group/Ibrowse/Jcompany/webprojetos/src/main/java/br/com/prova/webprojetos/rest/MembroResource.java`
- `Code Group/Ibrowse/Jcompany/webprojetos_modelo/src/main/java/br/com/prova/webprojetos/servico/membro/MembroService.java`

Linhas relevantes:

- `MembroResource.java`: 81-90
- `MembroService.java`: 35-63

O endpoint REST instancia `MembroService`, `MembroDAO` e `MembroRestGateway` com `new`. Isso contorna a criação pelo jCompany e tende a deixar o DAO fora do contexto esperado de sessão/transação. Além disso, `@PlcTransacaoGravacao` em `MembroService` só é útil se a classe for chamada por um mecanismo interceptado pelo framework; no fluxo atual ela é instanciada manualmente. A anotação em `sincronizarEspelho` também está em método `private`, que não é um ponto interceptável.

Impacto: os endpoints de membro podem consultar a API externa, mas falhar ou não persistir corretamente o espelho local. Isso compromete a regra "cadastro realizado por API REST externa" e a associação posterior de membros aos projetos.

Correção recomendada: expor as operações de membro por `IAppFacade/AppFacadeImpl` ou por service locator/BO do jCompany, obtendo o DAO via infraestrutura do framework. Manter a transação no método público chamado pelo container/framework.

### Alto - Limite de 3 projetos por membro conta o próprio projeto em alteração

Arquivos:

- `Code Group/Ibrowse/Jcompany/webprojetos_modelo/src/main/java/br/com/prova/persistencia/hibernate/projeto/ProjetoDAO.java`
- `Code Group/Ibrowse/Jcompany/webprojetos_comuns/src/main/java/br/com/prova/webprojetos/entidade/projeto/ProjetoMembroEntity.java`

Linhas relevantes:

- `ProjetoDAO.java`: 16-20
- `ProjetoMembroEntity.java`: 22
- `ProjetoAS.java`: 123-128

`ProjetoAS` passa `projetoIdAtual` para `contaProjetosAtivosPorMembro`, mas o DAO ignora o parâmetro. Ao editar um projeto existente, a contagem pode incluir o próprio projeto atual. Um membro que esteja exatamente em 3 projetos, incluindo o projeto em edição, será bloqueado indevidamente.

Impacto: alteração legítima de projeto pode falhar e prejudicar o fluxo de manutenção.

Correção recomendada: alterar a query para excluir `pm.projeto.id <> :projetoIdAtual` quando houver id válido, ou criar duas queries separadas para inclusão e alteração.

### Médio - Campos obrigatórios do enunciado/DDL não são validados consistentemente antes do cálculo de risco

Arquivos:

- `Code Group/Ibrowse/Jcompany/webprojetos_comuns/src/main/java/br/com/prova/webprojetos/entidade/projeto/Projeto.java`
- `Code Group/Ibrowse/Jcompany/webprojetos_modelo/src/main/java/br/com/prova/webprojetos/servico/projeto/ProjetoAS.java`
- `Code Group/Ibrowse/Jcompany/webprojetos_modelo/src/main/java/br/com/prova/webprojetos/servico/projeto/CalculadoraRiscoProjeto.java`
- `Code Group/Ibrowse/Jcompany/webprojetos_modelo/src/main/database/001_schema_postgresql.sql`

Linhas relevantes:

- `Projeto.java`: 51-64, 76-79
- `ProjetoAS.java`: 69-86
- `CalculadoraRiscoProjeto.java`: 39-44
- `001_schema_postgresql.sql`: 39-43

O DDL e o enunciado tratam `DT_INICIO`, `DT_PREVISAO_TERMINO`, `VR_ORCAMENTO_TOTAL` e `OID_GERENTE` como obrigatórios. Na entidade esses campos estão `nullable = true` ou sem `@NotNull`, e `validarDadosBasicos` não rejeita `null`. Como `ProjetoManager` chama `calcularEAtualizarRisco` depois, dados incompletos podem virar `IllegalArgumentException` da calculadora em vez de mensagem de negócio do jCompany.

Impacto: usuário pode receber erro técnico ou inconsistência entre tela, validação Java e banco.

Correção recomendada: alinhar entidade e validação de serviço ao DDL/enunciado, usando `@NotNull` e mensagens de negócio para datas/orçamento antes de chamar a calculadora.

### Médio - Segurança REST planejada está comentada

Arquivo: `Code Group/Ibrowse/Jcompany/webprojetos/src/main/webapp/WEB-INF/web.xml`

Linhas: 419-465

As roles novas (`USUARIO`, `GESTOR`, `ADMIN`) estão declaradas, mas as restrições REST e de manutenção de projetos estão comentadas. O enunciado pede segurança básica; no estado atual, `/soa/*` fica sem as regras de autorização desenhadas.

Impacto: endpoints REST podem ficar acessíveis sem a política de leitura/escrita prevista.

Correção recomendada: reativar as constraints após confirmar o mapeamento de roles no login Tomcat/jCompany, ou documentar explicitamente que a segurança REST foi desativada apenas para ambiente local.

### Médio - Testes/cobertura não são executáveis no ambiente atual

Arquivos:

- `Code Group/Ibrowse/Jcompany/webprojetos_comuns/pom.xml`
- `Code Group/Ibrowse/Jcompany/webprojetos_modelo/pom.xml`

Linhas relevantes:

- `webprojetos_comuns/pom.xml`: 49-78
- `webprojetos_modelo/pom.xml`: 101-130

`mvn test` falha antes de executar qualquer teste por crash da JVM ao carregar o JaCoCo 0.7.9. Resultado observado: `Tests run: 0`. Isso impede comprovar a exigência de 70% de cobertura. Além disso, o check do módulo modelo inclui `ProjetoAS`, mas não há teste direto para suas validações de membros, gerente, exclusão e status inicial.

Impacto: critério explícito do desafio fica sem evidência executável.

Correção recomendada: atualizar o JaCoCo para uma versão compatível com a JDK usada no build ou fixar o build/teste em JDK 8. Adicionar testes unitários de `ProjetoAS` com DAO fake/stub.

## Pontos Positivos

- O build de empacotamento do WAR passa com `-Dmaven.test.skip=true`.
- O domínio discreto de status e risco está modelado como enum.
- A calculadora de risco está separada de JPA/JSF/jCompany e é testável isoladamente.
- A tela JSF foi mantida no padrão jCompany, com uso de `plcf:vinculado`, `comboEstatico`, `iteracao` e XHTMLs por caso de uso.
- Há scripts de banco e documentação OpenAPI/README, o que atende parte relevante dos critérios de apresentação.

## Recomendações de Prioridade

1. Corrigir `validarExclusao` para bloquear `EM_ANDAMENTO`.
2. Ajustar a contagem de projetos por membro para ignorar o projeto atual na alteração.
3. Recolocar a sincronização REST de membros dentro de um fluxo transacional real do jCompany.
4. Alinhar obrigatoriedade de campos entre entidade, validação e DDL.
5. Resolver a execução dos testes/cobertura em ambiente reprodutível.
6. Reativar ou documentar claramente a segurança REST.

