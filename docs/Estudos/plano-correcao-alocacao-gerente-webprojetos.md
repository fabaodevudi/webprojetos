# Plano de Correção — Conflito entre Gerente e Equipe

## WebProjetos / jCompany

## 1. Resumo executivo

Existe uma contradição entre duas validações executadas durante a gravação de um projeto:

- todos os integrantes da equipe precisam ter atribuição externa `FUNCIONARIO`;
- o gerente precisa ter atribuição externa `GERENTE`;
- o gerente também precisa estar entre os integrantes da equipe.

Com essas três condições simultâneas, nenhum projeto completo consegue ser validado.

O problema está na implementação das regras. Os testes unitários atuais possuem um ponto cego porque testam equipe e gerente separadamente, criando manualmente um estado que o fluxo real não consegue produzir.

### Solução recomendada

Tratar o gerente como relacionamento próprio do projeto:

```text
Projeto
├── gerenteResponsavel -> membro com atribuição GERENTE
└── equipe              -> 1 a 10 membros com atribuição FUNCIONARIO
```

Portanto:

- manter a equipe restrita a `FUNCIONARIO`;
- manter o gerente restrito a `GERENTE`;
- remover a exigência de que o gerente também esteja na lista da equipe.

Essa solução exige alteração pequena, não muda banco, não muda entidade e está alinhada à estrutura do enunciado, que apresenta o gerente responsável e a associação de membros como conceitos separados.

---

## 2. Severidade e impacto

| Item | Avaliação |
|---|---|
| Severidade | Alta / bloqueadora |
| Tipo | Contradição de regra de negócio |
| Camada principal | Serviço de negócio |
| Fluxo afetado | Inclusão e alteração de projeto |
| Persistência | A gravação é interrompida antes do Hibernate |
| Banco de dados | Não requer alteração de schema |
| Interface | Pode parecer funcionar até a tentativa de gravar |
| Testes | Passam apesar da contradição |

### Impacto funcional

Um projeto que possua:

- gerente válido;
- equipe válida;
- orçamento, datas e status válidos;

ainda assim pode não ser gravado, pois a mesma pessoa não consegue satisfazer simultaneamente as atribuições `FUNCIONARIO` e `GERENTE`.

---

## 3. Explicação simples do bug

Imagine uma empresa com duas listas na portaria:

```text
Lista A: funcionários autorizados a entrar na sala da equipe
Lista B: gerentes autorizados a assumir a responsabilidade do projeto
```

As regras atuais dizem:

1. para entrar na sala da equipe, a pessoa precisa estar na lista de funcionários;
2. para ser gerente, ela precisa estar na lista de gerentes;
3. o gerente obrigatoriamente precisa entrar na sala usando a lista de funcionários.

O problema é que a portaria trata as listas como categorias exclusivas:

```text
GERENTE != FUNCIONARIO
```

Assim, quando o gerente apresenta o crachá `GERENTE`, a primeira catraca recusa porque esperava `FUNCIONARIO`.

Se ele apresentasse o crachá `FUNCIONARIO`, passaria pela equipe, mas seria recusado pela validação de gerente.

### Analogia do time de futebol

Também pode ser explicado assim:

> A implementação exige que o técnico esteja inscrito na lista de jogadores. Porém, para entrar nessa lista ele precisa ter o cargo “jogador”, enquanto para ser reconhecido como técnico precisa ter o cargo “técnico”. O mesmo cadastro não pode ser simultaneamente as duas coisas.

---

## 4. Prova lógica da contradição

O método de equipe produz um conjunto com esta característica:

```text
idsMembroAtivos = IDs dos membros cuja atribuição externa é FUNCIONARIO
```

Depois, o método do gerente exige:

```text
gerente.atribuição == GERENTE
gerente.id pertence a idsMembroAtivos
```

Portanto:

```text
Para gerente.id pertencer a idsMembroAtivos:
    gerente precisa ser FUNCIONARIO

Para passar validarGerenteResponsavel:
    gerente precisa ser GERENTE

Logo:
    gerente precisa ser FUNCIONARIO E GERENTE ao mesmo tempo
```

Se a API fornece uma única atribuição, a interseção é vazia:

```text
{FUNCIONARIO} ∩ {GERENTE} = {}
```

---

## 5. Fluxo atual com o defeito

```text
ProjetoManager.antesPersistencia()
        |
        v
ProjetoAS.validarMembros(projeto)
        |
        +--> percorre ProjetoMembro
        |
        +--> consulta MembroGateway
        |
        +--> exige dto.atribuicao == FUNCIONARIO
        |
        +--> retorna idsAtivos
                |
                | contém somente IDs de FUNCIONARIO
                v
ProjetoAS.validarGerenteResponsavel(projeto, idsAtivos)
        |
        +--> consulta MembroGateway para o gerente
        |
        +--> exige dto.atribuicao == GERENTE
        |
        +--> exige gerente.id dentro de idsAtivos
                |
                v
          CONTRADIÇÃO
```

### Resultado prático

```text
Gerente na equipe com atribuição GERENTE
        -> validarMembros bloqueia

Gerente na equipe com atribuição FUNCIONARIO
        -> validarGerenteResponsavel bloqueia

Gerente GERENTE fora da equipe
        -> validarGerenteResponsavel bloqueia
```

Não existe caminho de sucesso.

---

## 6. Enunciado e interpretação recomendada

O desafio apresenta dois requisitos distintos:

1. o projeto possui um gerente responsável relacionado à entidade membro;
2. somente membros com atribuição `FUNCIONARIO` podem ser associados à equipe.

A interpretação mais simples e menos contraditória é:

```text
gerenteResponsavel = relacionamento singular e específico
membros[]           = equipe operacional de 1 a 10 funcionários
```

O enunciado não exige que o gerente apareça novamente na coleção da equipe.

### Modelo recomendado

```text
ProjetoEntity
|
+-- gerenteResponsavel: MembroEntity
|      |
|      +-- API externa: atribuição GERENTE
|
+-- membros: List<ProjetoMembro>
       |
       +-- API externa: atribuição FUNCIONARIO
       +-- quantidade: 1..10
       +-- sem duplicidade
       +-- máximo de 3 projetos ativos por membro
```

---

## 7. Classes e métodos afetados

## 7.1 `ProjetoAS`

### Caminho

```text
webprojetos_modelo/src/main/java/
br/com/prova/webprojetos/servico/projeto/ProjetoAS.java
```

### Método diretamente defeituoso

```java
public void validarGerenteResponsavel(
        ProjetoEntity projeto,
        Set<Long> idsMembroAtivos) throws PlcException
```

### Trecho que causa a contradição

```java
if (gerente.getId() == null || !idsMembroAtivos.contains(gerente.getId())) {
    throw new AppException("webprojetos.projeto.gerente.fora.equipe");
}
```

O problema não é validar se existe gerente nem verificar a atribuição `GERENTE`.

O problema é exigir que o gerente pertença a um conjunto que, por construção, contém somente `FUNCIONARIO`.

### Método relacionado, mas correto para a interpretação escolhida

```java
public Set<Long> validarMembros(ProjetoEntity projeto)
```

Este método deve continuar:

- aceitando somente `FUNCIONARIO`;
- contando 1 a 10 membros;
- bloqueando duplicados;
- bloqueando inativos;
- aplicando o limite de projetos.

Não é necessário enfraquecer a regra da equipe.

---

## 7.2 `ProjetoManager`

### Caminho

```text
webprojetos_modelo/src/main/java/
br/com/prova/webprojetos/modelo/ProjetoManager.java
```

### Método afetado

```java
protected void antesPersistencia(
        PlcBaseVO entidadeAtual,
        PlcBaseVO entidadeAnterior,
        String modoGravacao) throws PlcException
```

### Fluxo atual

```java
Set<Long> idsAtivos = getProjetoAS().validarMembros(projeto);
getProjetoAS().validarGerenteResponsavel(projeto, idsAtivos);
```

### Fluxo proposto

```java
getProjetoAS().validarMembros(projeto);
getProjetoAS().validarGerenteResponsavel(projeto);
```

O Manager continua orquestrando as duas validações, mas elas passam a representar relacionamentos independentes.

---

## 7.3 `ProjetoASTest`

### Caminho

```text
webprojetos_modelo/src/test/java/
br/com/prova/webprojetos/servico/projeto/ProjetoASTest.java
```

### Teste que hoje mascara o problema

```java
deveValidarGerenteQuandoEstaNaEquipeEAtribuicaoEhGerente()
```

Esse teste cria manualmente:

```java
Set<Long> idsEquipe = new HashSet<Long>();
idsEquipe.add(Long.valueOf(99L));
```

O conjunto não foi produzido por `validarMembros()`.

Assim, o teste fornece ao método um estado que o fluxo real não consegue gerar.

### Teste que deve ser removido ou reformulado

```java
deveBloquearGerenteForaDaEquipe()
```

Com a interpretação recomendada, estar fora da coleção de funcionários deixa de ser erro.

O gerente continua obrigatório e precisa ser válido na API, mas não precisa duplicar seu vínculo dentro de `membros[]`.

---

## 7.4 Artefatos possivelmente afetados por documentação

Verificar referências à regra “gerente deve pertencer à equipe” em:

- README;
- documento de desafios e soluções;
- defesa arquitetural;
- mensagens de validação;
- arquivos de propriedades;
- OpenAPI, caso descreva composição do projeto;
- documentação de regras.

### Mensagem potencialmente obsoleta

```text
webprojetos.projeto.gerente.fora.equipe
```

Se não houver outro uso, a mensagem pode ser removida. Se houver preocupação com compatibilidade, pode permanecer sem utilização até uma limpeza posterior.

---

## 8. Alteração proposta em detalhes

## Passo 1 — criar primeiro um teste que reproduza o bug

Antes de mudar a implementação, criar um teste do fluxo combinado.

Exemplo conceitual:

```java
@Test
public void deveValidarProjetoComGerenteSeparadoDaEquipe() throws Exception {
    FakeProjetoAS projetoAS = criarProjetoAS();
    FakeMembroGateway gateway = obterGateway(projetoAS);

    gateway.registrar(1L, "FUNCIONARIO");
    gateway.registrar(99L, "GERENTE");

    ProjetoEntity projeto = projetoComMembros(
        membroProjeto(1L, "Ana")
    );
    projeto.setGerenteResponsavel(
        membro(99L, "Gerente", PlcSimNao.S)
    );

    projetoAS.validarMembros(projeto);
    projetoAS.validarGerenteResponsavel(projeto);
}
```

### Antes da correção

O teste não compila com a nova assinatura proposta ou, se usar o método antigo, falha porque o gerente não está no conjunto de funcionários.

### Depois da correção

O teste passa e representa um estado realmente produzível pelo fluxo.

---

## Passo 2 — alterar a assinatura da validação do gerente

### Antes

```java
public void validarGerenteResponsavel(
        ProjetoEntity projeto,
        Set<Long> idsMembroAtivos) throws PlcException
```

### Depois

```java
public void validarGerenteResponsavel(
        ProjetoEntity projeto) throws PlcException
```

### Motivo

`idsMembroAtivos` deixa de fazer parte da regra do gerente.

Isso melhora a assinatura:

- reduz acoplamento entre duas validações;
- explicita que gerente e equipe são relacionamentos distintos;
- impede reintroduzir a contradição por engano.

---

## Passo 3 — remover a validação de pertencimento à equipe

Remover:

```java
if (gerente.getId() == null || !idsMembroAtivos.contains(gerente.getId())) {
    throw new AppException("webprojetos.projeto.gerente.fora.equipe");
}
```

Substituir por validações próprias do gerente:

```text
gerente existe?
gerente possui ID externo/local válido?
gerente existe na API?
atribuição externa é GERENTE?
gerente está ativo?
```

### Recomendação de endurecimento

O método atual consulta a API antes de validar explicitamente o ID.

Adicionar:

```java
if (gerente.getId() == null) {
    throw new AppException("webprojetos.projeto.gerente.invalido");
}
```

Também avaliar:

```java
if (gerente.getAtivo() != PlcSimNao.S) {
    throw new AppException("webprojetos.projeto.gerente.inativo");
}
```

Essas duas alterações são coerentes, mas podem ser feitas em commit separado para manter a correção principal pequena.

---

## Passo 4 — simplificar o `ProjetoManager`

### Antes

```java
Set<Long> idsAtivos = getProjetoAS().validarMembros(projeto);
getProjetoAS().validarGerenteResponsavel(projeto, idsAtivos);
```

### Depois

```java
getProjetoAS().validarMembros(projeto);
getProjetoAS().validarGerenteResponsavel(projeto);
```

### Limpeza de imports

O import abaixo pode deixar de ser necessário:

```java
import java.util.Set;
```

Remover apenas se não houver outro uso na classe.

---

## Passo 5 — ajustar os testes unitários

### Manter

- projeto sem membros;
- mais de dez membros;
- membro duplicado;
- membro não funcionário;
- membro inativo;
- membro com três projetos ativos;
- gerente sem atribuição `GERENTE`;
- gerente obrigatório, após adicionar o teste;
- gerente não encontrado/serviço indisponível, após adicionar.

### Reformular

```text
deveValidarGerenteQuandoEstaNaEquipeEAtribuicaoEhGerente
```

Novo nome sugerido:

```text
deveValidarGerenteComAtribuicaoGerente
```

### Remover ou substituir

```text
deveBloquearGerenteForaDaEquipe
```

Substituição recomendada:

```text
devePermitirGerenteSeparadoDaEquipeDeFuncionarios
```

### Adicionar teste combinado

```text
deveValidarProjetoCompletoComGerenteEEquipe
```

Esse é o teste de regressão mais importante porque valida a combinação que estava quebrada.

---

## 9. Fluxo esperado após a correção

```text
ProjetoManager.antesPersistencia()
        |
        +--> validarStatusInicial()
        |
        +--> validarDadosBasicos()
        |
        +--> validarTransicaoStatus()
        |
        +--> validarMembros()
        |       |
        |       +--> 1..10
        |       +--> somente FUNCIONARIO
        |       +--> ativos
        |       +--> sem duplicidade
        |       +--> máximo 3 projetos ativos
        |
        +--> validarGerenteResponsavel()
        |       |
        |       +--> obrigatório
        |       +--> existe na API
        |       +--> atribuição GERENTE
        |       +--> ativo
        |
        +--> calcularEAtualizarRisco()
        |
        v
Hibernate persiste Projeto + equipe
```

### Separação final

```text
                    Projeto
                       |
          +------------+-------------+
          |                          |
          v                          v
 gerenteResponsavel             membros[]
 atribuição GERENTE             atribuição FUNCIONARIO
 vínculo singular               vínculo mestre-detalhe
 não entra no limite 1..10      entra no limite 1..10
```

---

## 10. Cenários de teste obrigatórios

## 10.1 Caminhos felizes

| Cenário | Resultado esperado |
|---|---|
| 1 funcionário + 1 gerente separado | válido |
| 10 funcionários + 1 gerente separado | válido |
| funcionário em 0 projetos ativos | válido |
| funcionário em 2 projetos ativos | válido |
| edição do próprio projeto no limite | válido quando DAO exclui o projeto atual |

## 10.2 Caminhos inválidos da equipe

| Cenário | Resultado esperado |
|---|---|
| nenhuma pessoa na equipe | erro |
| 11 funcionários | erro |
| membro com atribuição GERENTE na equipe | erro |
| membro inativo | erro |
| membro duplicado | erro |
| membro sem papel no projeto | erro |
| membro sem ID | erro |
| membro inexistente na API | erro |
| membro já em 3 projetos ativos antes de nova associação | erro |

## 10.3 Caminhos inválidos do gerente

| Cenário | Resultado esperado |
|---|---|
| gerente nulo | erro |
| gerente sem ID | erro |
| gerente inexistente na API | erro |
| API indisponível | erro técnico contextual |
| gerente com atribuição FUNCIONARIO | erro |
| gerente inativo | erro, se a regra for adicionada |

## 10.4 Regressão principal

| Cenário | Antes | Depois |
|---|---|---|
| gerente GERENTE separado + equipe FUNCIONARIO | bloqueado | permitido |
| gerente GERENTE repetido na equipe | bloqueado em membros | continua bloqueado |
| funcionário usado como gerente | bloqueado | continua bloqueado |

---

## 11. Teste de integração necessário

Os testes unitários usam `FakeProjetoAS` para substituir:

```java
contaProjetosAtivosPorMembro(...)
```

Isso testa a decisão do serviço, mas não o HQL real.

Criar teste de integração do `ProjetoDAO` para validar:

```text
contaProjetosAtivosPorMembro(membroId, projetoIdAtual)
|
+-- conta EM_ANALISE / EM_ANDAMENTO etc.
+-- não conta ENCERRADO
+-- não conta CANCELADO
+-- não conta projetoIdAtual durante edição
+-- usa count distinct
```

### Massa mínima

```text
Membro 1
├── Projeto A - EM_ANDAMENTO
├── Projeto B - PLANEJADO
├── Projeto C - ENCERRADO
├── Projeto D - CANCELADO
└── Projeto E - EM_ANALISE (projeto atual)
```

Resultados esperados:

```text
sem excluir projeto atual -> 3 ativos
excluindo Projeto E       -> 2 ativos
```

---

## 12. Correção do quality gate do JaCoCo

O `webprojetos_modelo/pom.xml` possui configuração contraditória:

```xml
<excludes>
    <exclude>
        br/com/prova/webprojetos/servico/projeto/ProjetoAS.class
    </exclude>
</excludes>
```

Ao mesmo tempo, a regra de 70% inclui:

```xml
<include>
    br.com.prova.webprojetos.servico.projeto.ProjetoAS
</include>
```

### Problema

`ProjetoAS` pode ficar fora da análise usada pelo check, fazendo o gate passar sem garantir a cobertura desejada nessa classe.

### Correção

Remover `ProjetoAS.class` da lista de exclusões.

Depois executar:

```bash
mvn -s infra/nexus/.generated/settings.xml \
    -f webprojetos_modelo/pom.xml \
    clean verify
```

### Critério

O build precisa:

- executar `ProjetoASTest`;
- gerar relatório JaCoCo com `ProjetoAS`;
- exigir cobertura de linha mínima de 70%;
- falhar propositalmente se o teste principal for temporariamente ignorado.

---

## 13. Validação de interface

Confirmar que os popups respeitam a separação:

```text
Campo Gerente
    -> seleção filtrada por GERENTE

Detalhe da Equipe
    -> seleção filtrada por FUNCIONARIO
```

### Casos manuais

1. selecionar um gerente;
2. adicionar um funcionário;
3. gravar;
4. reabrir o projeto;
5. confirmar gerente e equipe;
6. adicionar até 10 funcionários;
7. tentar adicionar o 11º;
8. tentar selecionar gerente como membro da equipe;
9. alterar o projeto sem modificar a equipe;
10. excluir um detalhe sem excluir o mestre.

---

## 14. Banco de dados e migrations

Para a solução recomendada:

- não é necessário alterar tabela;
- não é necessário alterar foreign key;
- não é necessário alterar sequence;
- não é necessário migrar dados apenas por causa do bug.

Isso ocorre porque o modelo já possui:

- relacionamento `gerenteResponsavel`;
- coleção `membros`;
- entidade de vínculo `ProjetoMembro`.

### Verificação preventiva

Consultar se existem projetos onde o mesmo membro aparece:

- como gerente;
- e também como detalhe.

Esses registros não precisam necessariamente ser apagados, mas devem ser avaliados antes de aplicar validações mais rígidas.

---

## 15. Plano de commits

### Commit 1 — teste de reprodução

```text
test: reproduz conflito entre gerente e equipe
```

Conteúdo:

- adicionar teste combinado;
- demonstrar falha antes da correção.

### Commit 2 — regra de negócio

```text
fix: separa gerente responsável da equipe de funcionários
```

Conteúdo:

- alterar assinatura de `validarGerenteResponsavel`;
- remover dependência de `idsMembroAtivos`;
- atualizar `ProjetoManager`;
- ajustar imports.

### Commit 3 — cobertura de cenários

```text
test: amplia cenários de gerente e alocação
```

Conteúdo:

- gerente obrigatório;
- gerente inválido;
- API indisponível;
- limites 1 e 10;
- detalhes excluídos;
- membro sem papel/ID.

### Commit 4 — JaCoCo

```text
build: inclui ProjetoAS no gate de cobertura
```

Conteúdo:

- corrigir `pom.xml`;
- verificar `mvn clean verify`.

### Commit 5 — documentação

```text
docs: esclarece separação entre gerente e equipe
```

Conteúdo:

- README;
- narrativa arquitetural;
- documento de regras;
- mensagens obsoletas, se aplicável.

---

## 16. Critérios de aceite

A correção estará concluída quando:

- [ ] um projeto com gerente `GERENTE` e equipe `FUNCIONARIO` for gravado;
- [ ] o gerente não precisar aparecer em `membros[]`;
- [ ] a equipe continuar aceitando somente `FUNCIONARIO`;
- [ ] o gerente continuar exigindo atribuição `GERENTE`;
- [ ] a equipe continuar limitada de 1 a 10 integrantes;
- [ ] duplicidade continuar bloqueada;
- [ ] membro inativo continuar bloqueado;
- [ ] máximo de três projetos ativos continuar aplicado;
- [ ] edição não contar o próprio projeto;
- [ ] teste combinado falhar antes e passar depois;
- [ ] teste de integração validar o HQL do DAO;
- [ ] `ProjetoAS` aparecer no relatório JaCoCo;
- [ ] o gate de 70% avaliar efetivamente `ProjetoAS`;
- [ ] interface filtrar gerente e equipe corretamente;
- [ ] documentação refletir a regra final.

---

## 17. Riscos da alteração

| Risco | Mitigação |
|---|---|
| Documentação antiga afirmar que gerente integra a equipe | busca textual e atualização |
| UI filtrar gerente incorretamente | teste manual dos dois popups |
| Testes externos chamarem assinatura antiga | compilação completa dos módulos |
| Registros antigos duplicarem gerente no detalhe | consulta preventiva |
| JaCoCo cair abaixo de 70% após corrigir exclusão | ampliar testes reais, não voltar a excluir |
| Regras de limite contarem gerente por engano | confirmar que apenas `membros[]` entra na contagem |

---

## 18. Rollback

A alteração de negócio é pequena e não modifica schema.

Rollback:

1. reverter commit da regra;
2. restaurar assinatura com `Set<Long>`;
3. restaurar chamada do `ProjetoManager`;
4. reexecutar testes.

Não há rollback de banco necessário.

### Observação

O rollback restaura o comportamento contraditório. Portanto, ele serve apenas para recuperação técnica temporária, não como solução funcional.

---

## 19. Alternativa não recomendada

Uma alternativa seria permitir `GERENTE` na coleção da equipe:

```text
equipe aceita FUNCIONARIO ou GERENTE
gerente deve estar na equipe
```

Isso reduziria a contradição, mas enfraqueceria o requisito literal:

> Apenas membros com atribuição “funcionário” podem ser associados.

Também misturaria:

- atribuição organizacional externa;
- papel exercido no projeto;
- relacionamento específico de gerente.

Por isso não é a recomendação principal.

### Quando essa alternativa faria sentido?

Somente se o responsável pelo desafio esclarecer explicitamente que:

- gerente deve compor a equipe;
- `GERENTE` também é uma atribuição permitida na associação;
- o limite de 1 a 10 inclui o gerente.

Sem essa confirmação, a solução do gerente separado é mais fiel e menos invasiva.

---

## 20. Frase para explicar a correção na entrevista

> Eu identifiquei que as validações individualmente pareciam corretas, mas eram contraditórias quando executadas em sequência. A equipe aceitava somente funcionários, enquanto o gerente precisava ser gerente e simultaneamente pertencer à equipe. Os testes não capturavam porque fabricavam manualmente o conjunto de IDs da equipe. Corrigi separando os dois relacionamentos: gerente responsável é um vínculo singular com atribuição gerente; a coleção da equipe mantém de um a dez funcionários. Também adicionei um teste do fluxo combinado para impedir regressão.

---

## 21. Resumo visual final

### Antes

```text
                 GERENTE
                    |
                    v
        precisa estar na equipe
                    |
                    v
     equipe aceita só FUNCIONARIO
                    |
                    v
              IMPOSSÍVEL
```

### Depois

```text
                    PROJETO
                       |
          +------------+-------------+
          |                          |
          v                          v
       GERENTE                    EQUIPE
 atribuição GERENTE       atribuição FUNCIONARIO
 vínculo responsável        associação 1..10
          |                          |
          +------------+-------------+
                       |
                       v
               PROJETO VÁLIDO
```

---

## 22. Ordem prática de execução

```text
1. Criar teste combinado que reproduz o bug
                    |
                    v
2. Confirmar falha pelo motivo esperado
                    |
                    v
3. Alterar ProjetoAS.validarGerenteResponsavel
                    |
                    v
4. Alterar ProjetoManager.antesPersistencia
                    |
                    v
5. Atualizar testes de gerente
                    |
                    v
6. Adicionar casos de fronteira
                    |
                    v
7. Corrigir JaCoCo
                    |
                    v
8. Executar clean verify
                    |
                    v
9. Validar tela e persistência
                    |
                    v
10. Atualizar documentação
```

Essa ordem mantém o bug reproduzível, limita o escopo da mudança e fornece evidência objetiva de que a correção resolveu a contradição sem enfraquecer as demais regras.
