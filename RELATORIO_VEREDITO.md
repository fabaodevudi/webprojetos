# Relatório de Análise — Veredito v4.0

Este documento registra as correções identificadas na avaliação da versão 4.0 do plano, a serem incorporadas na versão 5.0.

---

## Nota de estado atual - 2026-08-03

Este relatorio e historico. O estado validado atual diverge de algumas conclusoes da v4.0:

- Oracle XE no Docker e o banco validado da entrega atual; PostgreSQL ficou como referencia de portabilidade.
- REST funciona no Tomcat com RESTEasy 2.3.6 e resources manuais (`AppResource`, `MembroResource`).
- Nao foram usados `@SPlcControle` nem `ExceptionMapper` separado para os endpoints atuais.
- A API externa mockada de membros foi implementada com WireMock em container separado.
- O espelho local de membros usa `MEMBRO.ID_EXTERNO`, criado pela migration Oracle `003_membro_id_externo_oracle.sql`.

## Pontos corrigidos da v3.0 → v4.0 (historico)

- PostgreSQL foi planejado como alvo de portabilidade, mas o ambiente validado atual usa Oracle XE.
- Vínculo e papel foram separados em dois Enums.
- Transição de status saiu do `ordinal()` para máquina de estados explícita.
- Consultas passaram a considerar exclusão lógica e projeto atual.
- DAO deixou de montar DTO e calcular média.
- DTOs introduzidos na API REST.
- Testes cobrem valores de fronteira.
- Calculadora de risco ficou simples, isolada e testável.

**Avaliação v4.0: 8,5/10**

---

## Correções críticas para v5.0

### 1. Cálculo de média de meses ainda impreciso
- O método `calcularMesesEntre` ainda usa aritmética de diferença de campos (ano/mês), ignorando o dia.
- Exemplo: 31/01 até 01/04 retorna 3, embora 3 meses completos não tenham transcorrido.
- **Solução:** Usar cursor iterativo `Calendar.add(MONTH, 1)` até ultrapassar a data fim.
- Alternativa: calcular em dias (`(fim - inicio) / MS_POR_DIA`) e documentar a unidade no README/OpenAPI.

### 2. DadosRiscoProjeto não é realmente imutável
- `Date` é mutável. Campos `final` com referência mutável não garantem imutabilidade.
- **Solução:** Cópias defensivas no construtor e nos getters (`new Date(data.getTime())`).
- **Correção de nomenclatura:** `prazoultrapassaMeses` → `prazoUltrapassaMeses`.

### 3. Java 5 já tem Set e Generics — comentário incorreto
- O plano usava `List<Long>` com comentário "Java 5: sem Set genérico", o que é falso.
- **Solução:** `Set<Long> membrosVistos = new HashSet<Long>()` + `if (!membrosVistos.add(id))` para verificar duplicata em O(1).
- Adicionar validação de `membro.getId() == null`.

### 4. Membro nulo sendo silenciosamente ignorado
- `if (membro == null) continue;` pode salvar projetos com associações incompletas.
- **Solução:** `if (membro == null) throw new AppException(...)`.
- Adicionar também validação de `pm.getPapel() == null`.

### 5. Gerente responsável não validado no código
- O campo aparece na tela mas `validarMembros()` não o verifica.
- **Solução:** Método `validarGerenteResponsavel()` separado que valida obrigatoriedade e tipo de vínculo.
- **Decisão de domínio:** gerente deve estar entre os 1–10 membros da equipe.

### 6. Ambiguidade da regra de cancelamento — necessita documentação
- "qualquer momento" vs. ENCERRADO como terminal.
- A decisão de tornar ENCERRADO terminal é defensável (evita contornar restrição de exclusão), mas deve estar **registrada como interpretação intencional** no README e na apresentação.

### 7. Status inicial não validado no código
- O plano declara "sempre EM_ANALISE", mas `ProjetoManager` não implementa a regra.
- **Solução:** Rejeitar (não silenciosamente sobrescrever) se `entidadeAnterior == null && status != EM_ANALISE`.

### 8. Datas iguais proibidas sem justificativa de negócio
- `!previsaoTermino.after(dataInicio)` proíbe projetos de um único dia.
- **Solução:** Usar `previsaoTermino.before(dataInicio)` — permite igualdade. Documentar no README se a intenção for diferente.

### 9. ProjetoAS descrita incorretamente como "pura Java"
- Herda de `PlcBaseAS`, usa `PlcException` e DAOs do framework.
- **Correção de descrição:** "Serviço de aplicação testável sem contêiner JSF/JEE, com dependência mínima das abstrações do jCompany."

### 10. ProjetoManager causaria NullPointerException
- `projetoAS` instanciado como `null` no construtor vazio sem injeção concreta.
- **Solução:** O TODO deve desaparecer da versão entregue. A prova de ambiente deve resultar em uma decisão concreta (`@Inject`, Service Locator ou factory).

### 11. MembroGateway não representa API externa real
- A implementação mock grava no mesmo banco/aplicação — não simula HTTP.
- **Solução:** `MembroRestGateway` deve realizar chamada HTTP real para um servidor mock separado (módulo WAR, JSON Server ou similar compatível com o ambiente legado).

### 12. Controller instancia Gateway diretamente — viola DIP
- `new MembroApiMockGateway()` no campo do controller.
- **Solução:** Injetar via construtor, setter ou factory. O controller só conhece a interface.

### 13. `throws Exception` genérico na interface do Gateway
- **Solução:** Criar `MembroIntegracaoException extends Exception` com `(String mensagem, Throwable causa)`.

### 14. Tratamento de exceções REST converte tudo em 500
- **Estado atual:** o tratamento foi feito diretamente no `MembroResource`: `MembroNaoEncontradoException` → 404, falhas de integracao/configuracao → 503, erro inesperado → 500. Nao foi usado `ExceptionMapper` separado para reduzir risco no RESTEasy legado.

### 15. Segurança básica sem implementação
- **Solução:** Seção dedicada com roles (`CONSULTA`, `GESTOR`, `ADMIN`), endpoints protegidos, externalização de credenciais e ausência de senhas em texto puro.

### 16. Frase incorreta na seção de visão
- "editável somente para FUNCIONARIO" confunde vínculo de membro com papel de usuário autenticado.
- **Correção:** "editável para usuários com papel GESTOR ou ADMIN; transições validadas no servidor independentemente."

### 17. Schema de banco com ajustes necessários
- **Estado atual:** Oracle XE validado. Foi criada a migration `003_membro_id_externo_oracle.sql` para adicionar `MEMBRO.ID_EXTERNO` e `UK_MEMBRO_ID_EXTERNO`.
- `GERENTE_ID` deve ser `NOT NULL` se o campo for obrigatório.
- Falta coluna de controle otimista (`VERSAO INTEGER NOT NULL DEFAULT 0`).
- `UNIQUE (PROJETO_ID, MEMBRO_ID)` impede readmissão de membro removido logicamente → usar índice único parcial `WHERE ind_exc IS NULL OR ind_exc <> 'S'`.
- Faltam índices nas chaves estrangeiras (`ix_projeto_gerente`, `ix_projeto_membro_projeto`, `ix_projeto_membro_membro`).

### 18. PortfolioResumoDTO não é totalmente imutável
- Mapas `final` ainda são mutáveis externamente.
- **Solução:** `Collections.unmodifiableMap(new HashMap<>(mapa))` no construtor.
- **Melhoria:** Usar `Map<StatusProjeto, Long>` internamente; converter para String apenas na camada REST.

### 19. Gate de cobertura não inclui StatusProjeto e CalculadoraRiscoProjeto
- A máquina de estados está em `entidade.projeto.StatusProjeto`, fora do pacote `servico.*`.
- **Solução:** Listar explicitamente as classes de negócio no gate do JaCoCo. Verificar compatibilidade da versão do JaCoCo com o JDK real na prova de ambiente.
