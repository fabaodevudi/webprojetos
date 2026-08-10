# Uso de IA e Perrengues Técnicos — WebProjetos

## 1. Objetivo

Este documento prepara uma resposta transparente e tecnicamente defensável para perguntas sobre uso de Inteligência Artificial no desenvolvimento do WebProjetos.

Ele também organiza os principais problemas reais registrados em `desafios.md` para demonstrar:

- investigação de causa raiz;
- conhecimento de Java, JSF, jCompany, Maven, Docker e persistência;
- capacidade de validar hipóteses;
- responsabilidade sobre o código entregue;
- uso crítico de IA, sem dependência cega.

## 2. Ideia central

> IA produz hipóteses e acelera tarefas. Engenharia transforma hipóteses em decisões comprovadas.

O ponto principal não é tentar convencer o avaliador de que a IA teve pouca participação. O ponto é demonstrar que:

1. nenhuma sugestão foi aceita somente porque parecia convincente;
2. as decisões foram confrontadas com o comportamento real do sistema;
3. o resultado foi validado por evidências;
4. existe domínio suficiente para explicar, alterar e depurar a solução.

## 3. Resposta principal

### 3.1 Versão curta

> Sim, usei IA como ferramenta de apoio à engenharia, principalmente para organizar hipóteses, revisar código, ampliar cenários de teste e estruturar a documentação. Mas não deleguei a responsabilidade técnica. Validei as sugestões no código real, nos logs, no comportamento do jCompany, no banco e nos testes. Consigo explicar, alterar e depurar todas as partes apresentadas.

### 3.2 Versão completa

> Sim, utilizei IA para acelerar leitura do legado, levantamento de hipóteses, revisão de código, elaboração de cenários de teste e documentação. Mas não tratei a resposta da IA como solução pronta. O projeto utiliza jCompany 5.5.6, JSF e várias convenções antigas; por isso, sugestões modernas ou genéricas frequentemente não se aplicavam ao ambiente.
>
> Meu trabalho foi confrontar cada hipótese com evidências: mensagens de erro, código-fonte, configurações, HTML e JavaScript renderizados, comportamento do ciclo JSF, conteúdo do WAR, consultas ao banco, testes automatizados e pipeline de CI. A decisão final e a responsabilidade sobre a implementação continuaram sendo minhas.
>
> Os perrengues do projeto demonstram isso. Houve casos em que um build verde não significava que o Docker estava executando o novo WAR, uma configuração de chave de negócio fazia membros diferentes parecerem duplicados e o componente incorreto de exclusão fazia o framework apagar o projeto mestre. Esses problemas não foram resolvidos aceitando uma resposta pronta, mas entendendo o contrato real do legado e comprovando a correção.

## 4. Se perguntarem quanto a IA fez

> Ela teve participação relevante como acelerador, principalmente na pesquisa orientada, organização das hipóteses, revisão, testes e documentação. A implementação final passou pela minha análise e por validação objetiva. Quando uma sugestão não era compatível com jCompany 5.5.6, eu descartava ou adaptava. A IA reduziu o tempo de exploração; ela não substituiu o conhecimento necessário para decidir se a solução estava correta.

Uma resposta ainda mais direta:

> A IA ajudou a aumentar velocidade e abrangência. A autoria técnica da decisão continuou comigo.

## 5. Se perguntarem se conseguiria fazer sem IA

> Sim. Eu chegaria às mesmas soluções consultando o código, a documentação disponível, os JARs, os logs e realizando experimentos, mas levaria mais tempo. A IA acelerou pesquisa, comparação e escrita. Ela não eliminou a necessidade de conhecer Java, JSF, Maven, Docker, persistência e o ciclo do jCompany.

Evite responder de forma defensiva. O objetivo não é diminuir a ferramenta, mas explicar a diferença entre velocidade e responsabilidade.

## 6. Como as sugestões foram validadas

O processo utilizado pode ser explicado assim:

```mermaid
flowchart TD
    Problema["Problema observado"] --> Hipotese["Hipótese técnica"]
    Hipotese --> Evidencia["Código, logs e configuração"]
    Evidencia --> Experimento["Correção mínima e experimento"]
    Experimento --> Validacao["Teste, HTTP, banco ou CI"]
    Validacao -->|Falhou| Hipotese
    Validacao -->|Passou| Decisao["Decisão documentada"]
```

Fontes de evidência usadas no projeto:

- stack traces e mensagens do jCompany;
- POMs e árvore de dependências;
- `docker-compose.yml` e volumes montados;
- conteúdo e nomes dos WARs;
- código das Actions, Managers, AS e DAOs;
- HTML e JavaScript gerados pelo JSF/jCompany;
- consultas diretas ao banco;
- testes unitários e de contrato;
- execução da aplicação;
- GitHub Actions e artefato WAR.

## 7. Estrutura para contar qualquer perrengue

Use sempre a sequência:

1. **Contexto:** o que deveria acontecer?
2. **Sintoma:** o que aconteceu de errado?
3. **Investigação:** quais evidências foram analisadas?
4. **Causa:** qual era o mecanismo real do erro?
5. **Decisão:** o que foi alterado e por quê?
6. **Validação:** como foi comprovado que funcionou?
7. **Aprendizado:** qual princípio pode ser reutilizado?

Frase-base:

> O sintoma era X. Eu confrontei a hipótese com Y e descobri que a causa era Z. Corrigi preservando o contrato do framework, validei por W e registrei como aprendizado que...

## 8. Perrengue 1 — Recuperação do build legado

### Contexto

O projeto dependia de jCompany 5.5.6 e bibliotecas antigas que não estavam disponíveis no Maven Central.

### Sintoma

Depois da limpeza do diretório `target`, o projeto deixou de recompilar. O POM pai `powerlogic.jcompany:projeto-plc:5.5.6` e outras dependências proprietárias não eram resolvidos.

### Investigação

- análise dos POMs;
- inspeção do WAR legado;
- identificação das bibliotecas proprietárias presentes no artefato antigo;
- conferência de versões de jCompany, Trinidad e BIRT;
- teste de compatibilidade do processo de build.

### Solução

- recuperação do POM pai;
- extração e catalogação das dependências legadas;
- instalação dos artefatos no repositório Maven utilizado pelo ambiente;
- criação posterior de fluxo reproduzível com Nexus local e CI;
- geração de um novo WAR.

### Validação

- build completo dos módulos;
- geração do WAR;
- execução do pipeline de CI;
- publicação do artefato `webprojetos-1.0.war`.

### O que esse caso demonstra

- Maven e gerenciamento de dependências;
- recuperação de software sem repositório original completo;
- cuidado com compatibilidade de legado;
- evolução de um build artesanal para um build reproduzível.

### Gancho para a pergunta sobre IA

> Uma IA poderia sugerir adicionar uma dependência no POM, mas isso não resolveria um artefato proprietário inexistente no repositório público. Foi necessário descobrir de onde o runtime real carregava aquelas classes, recuperar os JARs, organizar as versões e provar o build no CI.

## 9. Perrengue 2 — Build correto, deploy errado

### Contexto

O Maven gerava:

```text
target/webprojetos-1.0.war
```

O Docker, porém, montava outro caminho e outro nome:

```text
target/webprojetos.war
```

### Sintoma

O build terminava com sucesso, mas as alterações não apareciam no navegador.

### Causa

O artefato compilado não era o mesmo arquivo executado pelo Tomcat no container. Além disso, o deploy expandido e o cache podiam manter conteúdo antigo.

### Solução histórica

- identificar o WAR efetivamente montado;
- padronizar a criação do artefato final;
- incluir as bibliotecas necessárias no overlay legado;
- remover JARs antigos;
- limpar aplicação expandida e cache do Tomcat;
- reiniciar o container.

### Validação

- comparação do artefato gerado com o montado;
- inspeção do conteúdo publicado;
- reinício limpo;
- verificação da alteração pela aplicação executada.

### O que esse caso demonstra

- diferença entre build, empacotamento e deploy;
- leitura de volumes Docker;
- diagnóstico de artefato incorreto;
- validação além da mensagem “BUILD SUCCESS”.

### Gancho para a pergunta sobre IA

> A hipótese inicial poderia ser cache do navegador ou falha de compilação. A causa só ficou clara ao comparar a saída do Maven com o volume realmente montado pelo Docker. Isso mostra que uma resposta plausível não basta; é preciso seguir o artefato até o runtime.

## 10. Perrengue 3 — A armadilha do diretório `target`

### Sintoma

Alterações visuais funcionavam durante os testes, mas desapareciam depois de `mvn clean`.

### Causa

Alguns ajustes rápidos haviam sido feitos diretamente em arquivos de `target`, que é uma saída volátil do build.

### Solução

- editar somente arquivos de origem em `src/main/webapp`;
- reconstruir e republicar o artefato;
- tratar `target` como descartável;
- aceitar um ciclo de build um pouco mais lento em troca de reprodutibilidade.

### Aprendizado

> Se uma correção existe somente dentro do container ou de `target`, ela não existe como código-fonte reproduzível.

### Gancho para a pergunta sobre IA

> Esse foi um aprendizado operacional importante: não basta fazer a tela funcionar uma vez. A solução precisa sobreviver a um build limpo e poder ser reproduzida por outra máquina ou pelo CI.

## 11. Perrengue 4 — Service Locator não encontrava o DAO

### Sintoma

A tela abria, mas a gravação falhava com uma mensagem informando que a entidade não seguia o padrão de sufixo e pacote `VO`, impedindo o Service Locator de encontrar o serviço de persistência.

### Causa

O jCompany esperava convenções antigas para inferir o DAO, enquanto o projeto modernizado utilizava entidades com sufixo `Entity`.

### Solução

Configurar explicitamente os DAOs com `@PlcIoC` nas entidades concretas.

```java
@PlcIoC(nomeClasseDAO = "br.com.prova.persistencia.hibernate.projeto.ProjetoDAO")
```

### Validação

- recompilação dos módulos afetados;
- requisição real de gravação;
- mensagem de sucesso;
- consulta direta ao banco confirmando o registro.

### O que esse caso demonstra

- conhecimento de convenção sobre configuração;
- leitura útil de mensagem de framework;
- entendimento do Service Locator;
- validação ponta a ponta.

### Gancho para a pergunta sobre IA

> Eu não “chutei” uma anotação. A mensagem revelou que a resolução dependia da convenção `VO`; a correção foi tornar o mapeamento explícito e depois comprovar a persistência no banco.

## 12. Perrengue 5 — Tela branca e renderers antigos

### Sintoma

Tags estruturais como `plcf:tabela`, `plcf:linha` e `plcf:celula` causavam `ClassCastException`, corpo truncado ou tela branca.

### Causa

Os renderers antigos do jCompany/Trinidad não se comportavam de forma estável com a estrutura e o layout moderno utilizados na tela.

### Decisão

- manter componentes de campo do jCompany;
- evitar componentes nativos problemáticos de estrutura e tabela;
- usar HTML e Bootstrap para layout;
- preservar o framework nos pontos em que ele era confiável.

### Validação

- renderização da tela;
- funcionamento dos campos e botões;
- testes dos fluxos de gravação e seleção.

### O que esse caso demonstra

- modernização incremental;
- escolha pragmática em vez de dogmática;
- isolamento do risco de componentes legados;
- capacidade de equilibrar estabilidade e melhoria visual.

### Gancho para a pergunta sobre IA

> Uma sugestão genérica seria substituir tudo por componentes modernos ou insistir no componente nativo. A solução real foi híbrida: preservar os campos compatíveis e retirar apenas a parte estrutural que quebrava o renderer.

## 13. Perrengue 6 — `transient` Java versus `@Transient` JPA

### Sintoma

O relacionamento com o membro estava persistido, mas o nome do membro desaparecia ao reabrir o projeto ou durante o ciclo JSF.

### Causa

Os campos auxiliares estavam usando a palavra-chave Java `transient`. Isso os removia da serialização, o que é problemático em um ciclo JSF com postback, restauração ou passivação de estado.

### Solução

- substituir `transient` Java por `@javax.persistence.Transient`;
- manter os campos fora da persistência, mas disponíveis ao estado da tela;
- recompor os nomes nos hooks apropriados da Action e do Manager.

### Validação

- gravar projeto com membros;
- reabrir o registro;
- confirmar o relacionamento no banco;
- confirmar o nome novamente renderizado na tela.

### Explicação simples

| Recurso | Efeito |
| --- | --- |
| `transient` Java | O campo não participa da serialização Java |
| `@Transient` JPA | O campo não participa da persistência JPA |

### O que esse caso demonstra

- domínio do ciclo JSF;
- diferença entre serialização e persistência;
- uso correto de hooks;
- diagnóstico de estado de tela separado do estado do banco.

### Gancho para a pergunta sobre IA

> A diferença parece pequena no código, mas muda completamente o comportamento. Foi necessário entender qual ciclo estava apagando o valor: não era o banco; era a serialização/restauração do estado da tela.

## 14. Perrengue 7 — Duplicidade falsa na equipe

### Sintoma

Ao tentar gravar dois membros diferentes, o jCompany acusava registros duplicados e mostrava o nome do projeto como termo repetido.

### Causa

A configuração de detalhe usava:

```java
propReferenciaDesprezar = "projeto"
```

Todas as linhas pertenciam ao mesmo projeto. Portanto, o framework comparava justamente a referência que era igual em todos os detalhes e concluía que a segunda linha era duplicada.

### Solução

- alterar a propriedade de referência para `membroId`;
- alinhar `@PlcBusinessKey`;
- alinhar `equals()` e `hashCode()` do detalhe;
- preservar o bloqueio apenas para o mesmo membro.

### Validação

- dois membros diferentes passaram a gravar;
- o mesmo membro repetido continuou bloqueado;
- a mensagem passou a identificar o membro, e não o projeto.

### Analogia

> Era como identificar todos os funcionários pelo nome da empresa. Como todos trabalhavam na mesma empresa, o sistema achava que eram a mesma pessoa. A correção foi usar o crachá, representado por `membroId`.

### O que esse caso demonstra

- entendimento de mestre-detalhe;
- chave de negócio;
- igualdade de entidades;
- configuração específica do jCompany;
- teste de caso positivo e negativo.

## 15. Perrengue 8 — Excluir um membro apagava o projeto

### Sintoma

Ao marcar uma linha de membro para exclusão, o sistema podia excluir o projeto mestre inteiro.

### Causa

- o detalhe usava `plcf:caixaMarcacao`, que apenas atualizava um booleano comum;
- o botão de exclusão havia sido sobrescrito com um `confirm()` simples;
- o fluxo nativo `execExclusao()` não era chamado;
- o hidden `indExcDetPlc`, usado para diferenciar detalhe e mestre, não era alimentado corretamente.

### Solução

- trocar para `plcf:caixaExclusao`;
- restaurar `execExclusao()`;
- remover a sobrescrita que bypassava o fluxo nativo;
- remover a mensagem de sucesso artificial da Action.

### Validação

- excluir detalhe e gravar: mestre preservado;
- excluir detalhe pelo botão superior: mestre preservado;
- detalhe removido do banco;
- mensagem correta do framework.

### O que esse caso demonstra

- análise do HTML e JavaScript gerados;
- compreensão de contrato implícito do framework;
- correção de bug com alto impacto de dados;
- cuidado para não substituir comportamentos nativos complexos por JavaScript simplificado.

### Gancho para a pergunta sobre IA

> O checkbox parecia correto visualmente, mas não cumpria o protocolo interno do mestre-detalhe. A solução exigiu comparar os componentes, observar o JavaScript renderizado e restaurar o contrato completo, não apenas trocar uma linha isolada.

## 16. Perrengue 9 — CRUD tabular duplicava registros

### Sintoma

- F7 não adicionava uma nova linha de forma confiável;
- ao gravar uma linha nova, os membros já existentes eram tratados como novos e podiam ser inseridos novamente.

### Causa

O jCompany utiliza `logicaItensAnteriorPlc` como fotografia anterior da lista. Sem esse estado, o framework não diferencia registros carregados de registros adicionados.

### Solução

- adicionar a linha explicitamente pela Action;
- sincronizar `logicaItensAnteriorPlc` após a pesquisa;
- clonar a lista antes de adicionar uma nova linha;
- ajustar hooks comuns em `AppAction`;
- usar comando JSF direto quando o botão nativo não acionava o método esperado.

### Validação

- carregar os membros existentes;
- adicionar uma única linha;
- gravar;
- consultar o PostgreSQL;
- confirmar que somente o novo registro foi inserido;
- confirmar ausência de duplicidades.

### O que esse caso demonstra

- estado conversacional;
- Template Method e hooks da Action;
- diferença entre sucesso visual e persistência correta;
- importância de conferir o banco.

### Gancho para a pergunta sobre IA

> A tela aparentava funcionar depois de adicionar a linha, mas o problema real só aparecia na comparação interna da lista e no banco. A validação precisou atravessar a interface e chegar à persistência.

## 17. Perrengue 10 — Conflito entre gerente e equipe

### Sintoma

Um gerente válido podia ser rejeitado por uma validação destinada aos funcionários da equipe.

### Causa

A validação do gerente estava acoplada ao conjunto de membros, misturando dois papéis diferentes:

- gerente responsável deve ter atribuição `GERENTE`;
- membro da equipe deve ter atribuição `FUNCIONARIO`.

### Solução

- separar `validarMembros(projeto)` de `validarGerenteResponsavel(projeto)`;
- remover dependência indevida entre as duas validações;
- corrigir as massas de teste para representar corretamente gerente e funcionário;
- criar cenários combinados de regressão.

### Validação

- gerente `GERENTE` válido aceito;
- equipe formada por `FUNCIONARIO` aceita;
- gerente com atribuição errada rejeitado;
- funcionário inválido na equipe rejeitado;
- testes e CI aprovados.

### O que esse caso demonstra

- separação de responsabilidades;
- modelagem de papéis distintos;
- correção da implementação e dos testes;
- teste de regressão;
- uso do CI como evidência independente.

### Gancho para a pergunta sobre IA

> Esse caso mostra por que gerar testes não é suficiente. A própria massa de teste precisa representar corretamente o domínio. Eu revisei o encadeamento real, separei as regras, corrigi o fixture e protegi a combinação gerente mais equipe.

## 18. Perrengues complementares

Esses casos podem ser citados se o avaliador aprofundar, mas não precisam aparecer todos na resposta inicial.

### 18.1 Popup e `Target Unreachable`

- configurações do mestre-detalhe estavam no local incorreto;
- componentes nativos dependiam de convenções rígidas;
- parte do retorno do popup precisou de adaptação controlada em JavaScript e campos auxiliares.

### 18.2 Fundo preto causado por `threedlightshadow`

- CSS legado utilizava uma cor de sistema antiga do Windows;
- navegadores modernos renderizavam o valor de forma inadequada;
- a solução exigiu identificar as classes injetadas pelo componente e sobrescrever o tema no arquivo-fonte correto.

Esse caso é bom para demonstrar persistência no diagnóstico, mas é menos forte para arquitetura.

### 18.3 Calendário Trinidad

- o componente apontava para uma rota legada quebrada;
- também havia problemas de máscara;
- foi adotado input de texto com conversão de data para manter estabilidade.

### 18.4 Home com corpo vazio

- a rota nativa apresentava comportamento instável no `PlcViewHandler`;
- a rota mestre-detalhe estável foi priorizada para desenvolvimento e demonstração.

### 18.5 Warnings antigos

- warnings de renderização e acionamento parcial continuaram existindo;
- como não geravam falha funcional nem stack trace crítico, foram registrados como ruído conhecido;
- isso demonstra capacidade de separar warning histórico de defeito que realmente bloqueia a entrega.

## 19. Qual perrengue contar para cada tipo de entrevistador

| Interesse do avaliador | Casos mais fortes |
| --- | --- |
| Arquitetura | Service Locator, separação Action/Manager/AS, gerente versus equipe |
| Java/JSF | `transient` versus `@Transient`, hooks, estado conversacional |
| jCompany | duplicidade no detalhe, exclusão mestre-detalhe, CRUD tabular |
| DevOps | dependências proprietárias, WAR incorreto, `target`, CI |
| Banco/persistência | validação por consulta direta, duplicidade, limite de alocação |
| Testes | gerente/equipe, risco, regressão, fixture corrigido, CI |
| Troubleshooting | WAR montado, Service Locator, exclusão do mestre |
| Modernização de legado | layout híbrido, build reproduzível, Gateway, isolamento de regras |

## 20. Seleção recomendada para uma resposta falada

Não conte dez problemas de uma vez. Use no máximo três, escolhendo variedade:

1. **Deploy:** Maven gerava um WAR, Docker executava outro.
2. **Framework:** `transient` Java apagava estado necessário ao JSF.
3. **Regra e testes:** gerente e equipe estavam indevidamente acoplados.

Essa combinação demonstra:

- infraestrutura;
- conhecimento de framework;
- regra de negócio;
- testes e validação.

## 21. Narrativa pronta com três perrengues

> Sim, usei IA como acelerador para pesquisa, revisão, cenários de teste e documentação, mas mantive a responsabilidade técnica. Como o projeto usa jCompany 5.5.6, eu precisava validar qualquer sugestão no comportamento real do legado.
>
> Um exemplo foi o deploy: o Maven gerava `webprojetos-1.0.war`, enquanto o Docker montava `webprojetos.war`. O build ficava verde, mas o runtime continuava antigo. Eu descobri isso comparando o artefato gerado, o volume do Docker e o conteúdo executado pelo Tomcat.
>
> Outro caso foi o nome do membro desaparecer depois do postback. O relacionamento estava correto no banco, mas o campo auxiliar usava `transient` Java e saía da serialização. Troquei para `@Transient` JPA e recompus os nomes nos hooks adequados.
>
> Também corrigi o conflito entre gerente e equipe. O gerente estava sendo submetido a uma regra de funcionário. Separei as validações no AS, corrigi a massa e criei testes combinados. O pipeline passou depois da correção.
>
> Portanto, a IA ajudou a ampliar e acelerar a investigação, mas as decisões foram tomadas a partir de evidências e validadas por execução, banco, testes e CI. Consigo explicar e modificar todas essas partes.

## 22. Se perguntarem “como sei que você entende o código?”

> Porque consigo explicar o sintoma, a causa, a alternativa escolhida, o trade-off e a forma de validação de cada correção. Também consigo navegar pelo fluxo Action, Manager, AS e DAO e alterar essas regras durante uma revisão técnica.

Uma versão mais firme:

> Código gerado pode até compilar. Domínio aparece quando a pessoa consegue explicar por que aquela solução funciona, onde ela falha e como provaria uma alteração. É essa responsabilidade que eu assumi no projeto.

## 23. Se perguntarem “a IA escreveu código?”

> Ela foi utilizada como apoio também na elaboração e revisão de trechos, mas nenhum código foi incorporado apenas por ter sido gerado. Eu revisei compatibilidade, adaptei às convenções do projeto, executei os testes e assumi integralmente a responsabilidade pelo resultado.

Se a participação em algum trecho específico foi maior, seja preciso e honesto. Não tente reduzir artificialmente o uso da ferramenta.

## 24. Se perguntarem “houve sugestão errada da IA?”

> Sim, especialmente porque o ecossistema atual tende a sugerir soluções de Spring Boot, bibliotecas modernas ou APIs que não são compatíveis com jCompany 5.5.6 e Java 8. Nesses casos, confrontei a proposta com a versão real do framework e mantive somente o que era compatível. O legado tornou a validação ainda mais importante.

Exemplos de incompatibilidade que poderiam ocorrer:

- recomendar APIs inexistentes na versão de Java adotada;
- sugerir componentes JSF modernos incompatíveis com Trinidad;
- bypassar o ciclo de persistência do jCompany;
- colocar regra de negócio na Action;
- substituir hooks oficiais por chamadas diretas ao DAO;
- presumir dependências disponíveis no Maven Central.

## 25. Se perguntarem sobre segurança e confidencialidade

> Eu não trato IA como local adequado para segredos ou dados sensíveis. Tokens, chaves, credenciais, dados pessoais e informações confidenciais não devem ser enviados. O uso deve respeitar as políticas da empresa, licenças e requisitos de proteção de dados.

Também vale mencionar:

- nenhuma credencial deve ser versionada;
- código proprietário só deve ser usado conforme autorização;
- toda saída precisa de revisão de licença, segurança e vulnerabilidades;
- a ferramenta não substitui code review nem pipeline.

## 26. O que não dizer

Evite:

> Não, fiz tudo sozinho.

Além de não ser verdadeiro, isso perde a oportunidade de demonstrar uma competência atual.

Também evite:

- “A IA fez, mas eu entendi depois.”
- “Só copiei e fui corrigindo até compilar.”
- “Se os testes passaram, então está certo.”
- “Usei porque não conhecia jCompany.”
- “Ela fez praticamente tudo.”
- “Não lembro por que essa classe existe.”
- “Esse trecho funciona, mas não sei explicar o ciclo.”

## 27. O que transmitir com postura

- tranquilidade;
- transparência;
- domínio dos exemplos;
- reconhecimento de limitações;
- responsabilidade sobre o resultado;
- capacidade de aprender e validar rapidamente.

Não transforme a resposta em defesa ou pedido de desculpas. Fale da IA como falaria de IDE, debugger, documentação, Stack Overflow ou ferramenta de análise: útil, mas incapaz de assumir responsabilidade profissional.

## 28. Cuidados com o histórico de `desafios.md`

`desafios.md` registra a evolução do projeto, não apenas seu estado final. Portanto, alguns pontos devem ser narrados como etapas históricas:

- houve uma fase de validação com Oracle no legado;
- posteriormente o ambiente foi padronizado para PostgreSQL;
- o overlay manual do WAR foi importante na recuperação inicial;
- posteriormente o build foi tornado reproduzível com dependências catalogadas, Nexus e GitHub Actions.

Na entrevista, diferencie:

```text
“Durante a recuperação inicial...”
“Depois eu evoluí o fluxo para...”
“No estado atual...”
```

Isso evita apresentar uma limitação antiga como se ainda fosse o desenho final.

## 29. Respostas rápidas de aprofundamento

### A IA substituiu code review?

> Não. Ela apoiou a revisão, mas não substituiu análise humana, testes, execução e CI.

### Como você evitou aceitar alucinações?

> Exigindo evidência no código e no comportamento da versão real. Quando a assinatura, anotação ou fluxo não existia, a proposta era descartada.

### O CI prova que o código está correto?

> O CI prova que o processo automatizado de build e os testes definidos são reproduzíveis. Ele é uma evidência importante, mas não prova sozinho toda a correção funcional. Por isso também validei execução e banco.

### Qual foi a maior contribuição da IA?

> Aumentar a velocidade de exploração e a quantidade de cenários considerados.

### Qual foi a maior contribuição humana?

> Entender o contexto, decidir os trade-offs, reconhecer incompatibilidades e assumir responsabilidade pelo resultado.

### O que você faria se a empresa proibisse IA?

> Respeitaria integralmente a política e utilizaria documentação, código, debugger, testes e revisão convencional. A ferramenta acelera; ela não é condição para eu desenvolver.

### Você conseguiria depurar ao vivo?

> Sim. Eu começaria reproduzindo o problema, identificaria a camada envolvida, coletaria evidências e seguiria o fluxo até a causa, como fiz nos casos registrados.

### Por que documentar tantos problemas?

> Porque legado acumula conhecimento operacional implícito. Registrar causa, solução e validação reduz regressão e dependência de memória individual.

## 30. Cartão mental para a entrevista

```text
SIM, USEI IA
- pesquisa orientada
- hipóteses
- revisão
- testes
- documentação

MINHA RESPONSABILIDADE
- validar compatibilidade
- decidir arquitetura
- corrigir sugestões
- executar e testar
- responder pelo resultado

EVIDÊNCIAS
- logs e código
- HTML/JavaScript gerado
- WAR e Docker
- banco
- testes e CI

TRÊS CASOS
- WAR gerado não era o WAR executado
- transient Java apagava estado JSF
- gerente e equipe tinham regras misturadas

FRASE FINAL
- IA acelera hipóteses; engenharia comprova decisões.
```

## 31. Fechamento recomendado

> Eu considero o uso responsável de IA uma competência complementar de engenharia. O valor não está em gerar mais código, mas em investigar mais rápido sem reduzir o rigor. Neste projeto, o legado exigiu justamente o contrário de confiança cega: cada sugestão precisou ser confrontada com jCompany 5.5.6, com o runtime e com testes. A ferramenta aumentou minha velocidade; a responsabilidade técnica permaneceu comigo.
