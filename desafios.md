# Desafios e Solucoes - WebProjetos / jCompany

Este documento relata o trabalho realizado desde a transformacao do projeto legado **WebCompras** em **WebProjetos**, incluindo os principais desafios encontrados e as solucoes aplicadas.

## 1. Mudanca de Objetivo

O trabalho comecou com uma infraestrutura preparada para executar o sistema legado **WebCompras**. Durante a execucao, o objetivo mudou: em vez de apenas manter ou renomear a aplicacao antiga, a decisao passou a ser transformar o projeto em uma base limpa para um novo sistema chamado **WebProjetos**.

O novo sistema precisa servir como base para um teste tecnico em jCompany/Jaguar, mantendo a infraestrutura do framework e removendo o dominio antigo.

O desafio principal deixou de ser uma troca simples de nome e passou a ser uma limpeza profunda, preservando apenas o que era necessario para o funcionamento da aplicacao.

## 2. Renomeacao Geral do Projeto

Foi feita uma renomeacao ampla da estrutura:

- modulo Maven `webcompras` para `webprojetos`;
- modulo Maven `webcompras_comuns` para `webprojetos_comuns`;
- modulo Maven `webcompras_modelo` para `webprojetos_modelo`;
- pacotes Java removendo `webcompras`;
- referencias ao cliente original removidas;
- pacote final padronizado como `br.com.prova.webprojetos`;
- POMs, XMLs, propriedades, manifestos, Docker, Tomcat/WildFly, JCQA e configuracoes auxiliares atualizados para `WebProjetos`.

Tambem foram eliminadas referencias visuais e textuais ao sistema antigo, incluindo `Web Compras`, PMU, imagens da prefeitura e elementos de login especificos do dominio antigo.

## 3. Limpeza do Dominio Legado

O projeto original possuia muitas funcionalidades e artefatos de negocio que nao faziam sentido para o novo desafio.

Foram removidos ou reduzidos:

- entidades antigas;
- DAOs especificos do dominio WebCompras;
- fachadas;
- servicos;
- regras JSF;
- Tiles;
- modulos como Seguro;
- enums antigos em `webprojetos_comuns`;
- constantes legadas em `AppConstantesComuns`;
- referencias a Empresa quando ficou claro que ela nao seria mais usada no login basico;
- navegacoes e menus apontando para funcionalidades inexistentes.

A meta passou a ser manter somente a infraestrutura minima do jCompany:

- login basico;
- classes-base;
- estrutura MVC2;
- persistencia base;
- configuracoes essenciais do framework.

## 4. Limpeza da Identidade Visual

Tambem foi feita uma limpeza visual para remover a identidade da aplicacao original.

Mudancas realizadas:

- titulo alterado de **Web Compras** para **Web Projetos**;
- logomarca da prefeitura removida;
- imagem de fundo da tela de login removida;
- campos `Exercicio` e `Empresa` removidos da autenticacao;
- referencias PMU removidas de configuracoes, relatorios e imagens;
- tela de login simplificada para usuario/senha.

O login atual ficou com:

- usuario: `admin`
- senha: `admin`

## 5. Recuperacao do Build Legado

Um dos maiores problemas surgiu depois que o diretorio `target` foi removido durante a limpeza.

O projeto dependia de um WAR antigo previamente compilado, que continha bibliotecas proprietarias do jCompany e dependencias legadas que nao estavam disponiveis no Maven Central.

Ao tentar recompilar, o Maven falhou porque o POM pai:

```text
powerlogic.jcompany:projeto-plc:5.5.6
```

nao estava disponivel publicamente.

Solucoes aplicadas:

- criacao manual do POM pai `projeto-plc:5.5.6`;
- extracao das bibliotecas proprietarias do WAR original;
- instalacao de artefatos no repositorio Maven local (`~/.m2`);
- recuperacao de bibliotecas jCompany, Trinidad e BIRT;
- atualizacao do `maven-war-plugin` para compatibilidade com JDK 21;
- geracao de um novo `webprojetos-1.0.war`.

Mesmo assim, o deploy nao era direto, porque o Docker nao usa o WAR gerado pelo Maven.

## 6. Descoberta do Fluxo Real de Deploy

Foi identificado que o Maven gera:

```text
target/webprojetos-1.0.war
```

mas o Docker monta:

```text
target/webprojetos.war
```

No `docker-compose.yml`, o volume aponta para:

```yaml
../Ibrowse/Jcompany/webprojetos/target/webprojetos.war:/usr/local/tomcat/webapps/webprojetos.war
```

Isso explicou por que algumas alteracoes compilavam mas nao apareciam no navegador.

A solucao foi criar manualmente o WAR final com overlay:

1. compilar o Maven;
2. extrair `webprojetos-1.0.war`;
3. copiar as libs proprietarias do WAR original;
4. remover JARs antigos `webcompras_*`;
5. empacotar como `target/webprojetos.war`;
6. limpar a aplicacao expandida e o cache do Tomcat;
7. reiniciar `jcompany-tomcat`.

Esse passou a ser o fluxo correto de publicacao.

## 7. Problema da Home e Tela Branca

Durante os testes, a rota nativa:

```text
/f/inicial.xhtml
```

apresentou comportamento instavel, com o `PlcViewHandler` retornando corpo vazio em alguns cenarios.

Foi decidido nao usar essa rota como home principal enquanto o problema nativo nao estivesse resolvido.

A tela segura para desenvolvimento e teste passou a ser:

```text
/webprojetos/f/n/projetosmdt
```

## 8. Criacao da Tela de Projetos

Com base no desafio tecnico, foi iniciado o cadastro de projetos.

Artefatos envolvidos:

- `ProjetoEntity`;
- `ProjetoMembroEntity`;
- `MembroEntity`;
- enums de status e risco;
- tela `projetosMdt.xhtml`;
- detalhe `projetosDet.xhtml`;
- menu de acesso;
- configuracoes de rota no `faces-config.xml`;
- mapeamentos Hibernate.

Inicialmente a meta foi deixar a tela acessivel e mapeada, ainda sem implementar todas as regras de negocio.

Campos principais:

- nome;
- status;
- risco;
- data de inicio;
- previsao de termino;
- orcamento total;
- descricao.

## 9. Layout e Bootstrap

Outro desafio importante foi modernizar a interface sem quebrar o jCompany antigo.

Foi integrada uma abordagem visual com Bootstrap, mas sem depender de internet para CSS.

Decisoes aplicadas:

- usar container centralizado;
- organizar campos com grid/flex do Bootstrap;
- manter componentes nativos jCompany onde possivel;
- evitar tabelas de layout;
- melhorar foco dos inputs;
- alinhar botoes;
- padronizar largura dos campos;
- reservar espaco visual para asterisco de obrigatorio.

O CSS principal ficou em:

```text
Code Group/Ibrowse/Jcompany/webprojetos/src/main/webapp/plc/css-w2/webprojetos/jcompany-modern.css
```

## 10. Conflito Entre Tags Nativas e Layout Moderno

Foi tentado usar tags nativas estruturais do jCompany:

- `plcf:tabela`;
- `plcf:linha`;
- `plcf:celula`.

Isso reintroduziu problemas graves:

- `ClassCastException` em `PlcTabelaRenderer`;
- corpo branco/truncado;
- renderizacao instavel da tela.

A decisao final foi:

- usar componentes nativos de campo, como `plcf:texto`, `plcf:comboEstatico`, `plcf:numerico` e `plcf:area`;
- nao usar tags nativas de tabela/layout;
- estruturar visualmente com Bootstrap grid/flex.

## 11. Problema do Calendario

O componente antigo de data do Trinidad/jCompany apresentou problema.

O calendario tentava abrir uma rota antiga/quebrada, como:

```text
/webprojetos/f/__ADFv__.xhtml
```

Tambem houve erros de mascara quando a data nao estava explicitamente configurada com:

```xml
mascara="dd/MM/yyyy"
```

Em determinado momento, os campos de data foram tratados com `h:inputText` e `f:convertDateTime`, mantendo a mascara visual esperada e evitando depender do popup antigo do calendario.

Decisao operacional:

- antes de alterar datas novamente, conferir o estado real de `projetosMdt.xhtml`;
- nao reintroduzir calendario Trinidad sem testar renderizacao e rota.

## 12. Ajustes Finos de Layout

A tela passou por varias iteracoes com base em capturas enviadas pelo usuario.

Problemas corrigidos ou mitigados:

- tela descentralizada;
- botoes desalinhados;
- botao Novo com tamanho diferente;
- objeto cinza estranho acima dos botoes;
- campos desalinhados por causa do asterisco de obrigatorio;
- campos de data muito largos;
- descricao desalinhada;
- espaco excessivo entre label e input;
- efeitos de foco dos inputs.

Cuidados registrados:

- nao usar `line-height: 0`, pois achatou campos de data;
- nao aplicar margem negativa global sem conferir HTML renderizado;
- todos os labels reservam espaco para asterisco, mas apenas obrigatorios mostram o `*` vermelho.

Ao final dessa etapa, o usuario informou que o layout estava resolvido.

## 13. Botao Novo

O botao Novo nao funcionava corretamente quando dependia integralmente do mecanismo antigo do jCompany.

Foi feita uma adaptacao para navegar diretamente para a rota do cadastro:

```xml
onclick="window.location='#{request.contextPath}/f/n/projetosmdt'; return false;"
```

Isso deixou o botao funcional sem depender de um fluxo parcial quebrado do framework.

## 14. Problema de Gravacao

Depois que a tela abriu e o layout foi ajustado, surgiu o problema seguinte: a tela nao gravava.

O clique no botao Gravar chegava ao servidor, mas a persistencia falhava.

Foi capturado no HTML retornado o erro:

```text
Erro interno. Como a classe de Entidade br.com.prova.webprojetos.entidade.projeto.ProjetoEntity nao segue o padrao de sufixo VO e pacote VO, o Service Locator do jCompany nao foi capaz de localizar um servico de persistencia padrao a partir dela.
```

Esse erro explicou que o jCompany legado esperava entidades no padrao antigo `VO`, mas o projeto limpo usa entidades `*Entity`.

## 15. Correcao do Service Locator

A solucao foi orientar explicitamente o jCompany sobre qual DAO usar para cada entidade.

Foi adicionada a anotacao `@PlcIoC` nas entidades concretas:

- `MembroEntity`;
- `ProjetoEntity`;
- `ProjetoMembroEntity`.

Mapeamentos aplicados:

```java
@PlcIoC(nomeClasseDAO = "br.com.prova.persistencia.hibernate.membro.MembroDAO")
```

```java
@PlcIoC(nomeClasseDAO = "br.com.prova.persistencia.hibernate.projeto.ProjetoDAO")
```

Arquivos alterados:

- `Code Group/Ibrowse/Jcompany/webprojetos_comuns/src/main/java/br/com/prova/webprojetos/entidade/membro/MembroEntity.java`
- `Code Group/Ibrowse/Jcompany/webprojetos_comuns/src/main/java/br/com/prova/webprojetos/entidade/projeto/ProjetoEntity.java`
- `Code Group/Ibrowse/Jcompany/webprojetos_comuns/src/main/java/br/com/prova/webprojetos/entidade/projeto/ProjetoMembroEntity.java`

Observacao:

- `ProjetoMembroEntity` foi apontada para `ProjetoDAO` por enquanto.
- Se o detalhe precisar de persistencia independente, criar `ProjetoMembroDAO`.

## 16. Criacao e Validacao do Banco

Antes da gravacao funcionar, tambem foi necessario garantir que as estruturas de banco existissem.

Foi criado o script:

```text
Code Group/Ibrowse/Jcompany/webprojetos_modelo/src/main/database/001_webprojetos_projetos_oracle.sql
```

Estruturas confirmadas em `DB_CONTABILIDADE`:

- tabela `MEMBRO`;
- tabela `PROJETO`;
- tabela `PROJETO_MEMBRO`;
- sequence `SE_MEMBRO`;
- sequence `SE_PROJETO`;
- sequence `SE_PROJETO_MEMBRO`.

Mesmo que o desafio mencione PostgreSQL, a infraestrutura legada atual esta executando Oracle XE no Docker. A prioridade neste momento foi manter o jCompany legado funcionando na infraestrutura disponivel.

## 17. Build e Validacao Final da Gravacao

Apos a correcao com `@PlcIoC`, foi necessario recompilar todos os modulos afetados:

```bash
cd webprojetos_comuns
mvn -Dmaven.test.skip=true install

cd webprojetos_modelo
mvn -Dmaven.test.skip=true install

cd webprojetos
mvn -Dmaven.test.skip=true clean package
```

Depois disso, o WAR final foi recriado com overlay legado e o Tomcat foi reiniciado.

Validacao realizada:

- login via HTTP com `admin/admin`;
- POST real na tela `/webprojetos/f/n/projetosmdt`;
- resposta da tela com `Registro gravado com sucesso`;
- consulta direta no Oracle confirmando insert.

Registro confirmado:

```text
OID_PROJETO = 1
NM_PROJETO = Projeto Teste Curl
TP_STATUS = EM_ANALISE
TP_RISCO = NAO_AVALIADO
VR_ORCAMENTO_TOTAL = 1000
```

## 18. Warnings Conhecidos

Ainda aparecem warnings antigos do jCompany/Trinidad:

```text
Nao foi possivel determinar o tipo de renderizacao para o botao.
```

E tambem:

```text
Nao encontrado acionamento parcial botaoAcaoGravar...
Nao encontrado acionamento parcial botaoAcaoPesquisar...
```

Estado atual:

- esses warnings nao impediram a gravacao;
- nao havia stack trace critico apos a validacao;
- devem ser tratados como ruido conhecido ate que algum comportamento real seja afetado.

## 19. Resultado Atual

O projeto chegou ao seguinte estado:

- WebCompras foi convertido para WebProjetos;
- referencias ao dominio antigo foram amplamente removidas;
- identidade visual antiga foi eliminada;
- login basico funciona com `admin/admin`;
- menu e rota de projetos estao acessiveis;
- tela de projetos foi criada e ajustada visualmente;
- layout Bootstrap esta aplicado sem depender de internet;
- entidades de projetos/membros estao mapeadas;
- tabelas e sequences existem no Oracle;
- jCompany consegue localizar os DAOs via `@PlcIoC`;
- cadastro de projeto grava no banco.
- RESTEasy 2.3.6 esta ativo no Tomcat em `/webprojetos/soa/*`;
- WireMock externo de membros esta configurado no Docker em `membro-mock`;
- endpoints REST validados:
  - `GET /webprojetos/soa/app/ping`;
  - `GET /webprojetos/soa/app/portfolio`;
  - `GET /webprojetos/soa/membro`;
  - `GET /webprojetos/soa/membro/1`;
  - `GET /webprojetos/soa/membro/999`;
  - `POST /webprojetos/soa/membro`;
- coluna `MEMBRO.ID_EXTERNO` foi adicionada no Oracle para sincronizar o espelho local.

## 20. Proximos Passos Naturais

Com a infraestrutura estabilizada, os proximos passos tecnicos sao:

- implementar regras de negocio de status;
- implementar calculo automatico de risco;
- ajustar obrigatoriedade completa dos campos conforme `Agent.md`;
- validar associacao de membros na tela de projetos;
- endurecer seguranca dos endpoints REST, se necessario;
- validar relatorio de portfolio com massa de dados maior;
- manter PostgreSQL como referencia de portabilidade, pois o ambiente validado atual usa Oracle XE;
- criar testes unitarios para regras de negocio;
- documentar execucao e versoes no README.

## 22. Popups, `Target Unreachable` e a Luta pelo Mestre-Detalhe Tabular

Durante a implementação do grid Tabular de Membros (Mestre-Detalhe), a invocação do popup de vinculação (`membrosSel.xhtml`) apresentou diversos erros críticos:
- **Target Unreachable / HashMap:** O jCompany não encontrava as propriedades do objeto porque as anotações essenciais (`@PlcConfigAgregacao`) estavam fora do `package-info.java` ou foram colocadas indevidamente em classes de Action, quebrando a visibilidade do módulo web.
- **Conflito de Tags vs Javascript:** Substituir o componente de tabela nativo por tabelas puras HTML tornava o layout bonito, porém quebrava o script interno do jCompany (`devolveSelecao`) necessário para o funcionamento do popup `plcf:linhaSelecao`. Optar por voltar a tabela ao HTML exigiu recriar o Javascript na mão (`webprojetosSelecionaMembro`) com suporte a custom data attributes.

## 23. O Fantasma do Fundo Preto (`threedlightshadow`)

Um dos maiores desafios visuais na finalização do popup de seleção foi uma insistente quebra de layout onde as linhas da tabela apareciam com fundo preto sólido em navegadores modernos, prejudicando totalmente a legibilidade.

Diagnóstico da pegadinha:
- A tag `<plcf:linhaSelecao>` do jCompany injeta automaticamente as classes CSS `linhapar` e `linhaimpar`.
- O CSS nativo antigo do framework (`plc.geral.css`) mapeia essas classes para a cor base do Windows clássico: `background: threedlightshadow;`.
- Como navegadores web modernos (WebKit/Blink) não possuem mais o mapeamento de cores de sistema nativas antigas do Windows, a cor era convertida (ou interpretada em renderização de erro) como `#000000` (preto sólido).

Solução Final:
- Foi necessário abandonar a edição pelo `target` (que era esmagada a cada `mvn clean`).
- Restaurou-se o `membrosSel.xhtml` original da tabela HTML com `plcf:linhaSelecao`.
- Injetou-se um bloco hiperagressivo de `<style>` no próprio template `membrosSel.xhtml` utilizando `!important` em classes estratégicas (`tr.linhapar`, `tr.linhaimpar`, etc) para sobrepor a engine do framework, devolvendo as cores brancas/cinzas do novo tema (Bootstrap-like).

## 24. A Luta contra o `plcf:vinculado` e o Uso de Campos Transientes

A implementação dos campos de seleção com lupa (Gerente e Membros) na tela principal do Projeto encontrou a resistência dos componentes nativos de domínio.
- **O Problema:** O uso da tag nativa `<plcf:vinculado>` exigia uma estrutura de pacotes e anotações rígidas do jCompany que frequentemente quebravam a renderização ou a comunicação de retorno (a tela não atualizava o nome do membro ao fechar o popup).
- **A Solução "Na Raça":** Foi preciso abandonar o mecanismo 100% mágico do jCompany e partir para uma solução semi-manual. Os vinculados foram substituídos por campos não-persistentes mapeados com `@Transient` na `ProjetoEntity` (ex: `gerenteTransient`), combinados com inputs escondidos (hidden) e uma integração manual do Javascript `selecaoModal` padrão do framework. Isso permitiu o controle total sobre o tráfego da chave-primária e da descrição sem depender do estado oculto do JSF.

## 25. A Ilusão do Hot Deploy e a Armadilha do Diretório `target`

Durante o ciclo de tentativa e erro (especialmente na formatação do layout CSS e ajustes nos `.xhtml`), lidamos com a "síndrome do código que some".
- **O Problema:** Para testar rápido e ver as atualizações na tela sem precisar rodar o build inteiro do Maven, os arquivos `.xhtml` e `.css` começaram a ser editados diretamente no diretório do servidor em execução (`webprojetos/target/...`). 
- **A Consequência:** A falsa sensação de progresso foi cobrada na primeira execução do comando `mvn clean`. Tudo o que foi alterado apenas na pasta `target` (que é uma pasta volátil de entrega) foi destruído para sempre, exigindo o refatoramento do trabalho.
- **A Solução:** Padronizou-se a regra de ouro de realizar edições exclusivas nos arquivos sob o diretório base (`src/main/webapp/...`) e tolerar os poucos segundos adicionais do comando de build e restart do container Tomcat pelo Docker para evitar perdas catastróficas.

## 26. Nome do Banco Herdado do Legado

Durante a criacao da massa de testes de membros, foi identificado que o ambiente Docker ainda usava o banco:

```text
db_contabilidade
```

Esse nome era um resquicio direto do sistema legado usado como base para o WebProjetos.

Arquivos afetados:

- `Code Group/docker/docker-compose.yml`
- `Code Group/docker/context.xml`

Problema:

- a aplicacao nova ja se chamava WebProjetos;
- as tabelas de projeto e membro funcionavam, mas dentro de um banco com nome antigo;
- isso confundia a leitura operacional do ambiente e poderia induzir manutencao errada no futuro.

Solucao aplicada:

- `POSTGRES_DB` foi alterado para `webprojetos`;
- a URL JDBC do Tomcat passou a apontar para `jdbc:postgresql://db:5432/webprojetos`;
- os containers foram recriados com `docker compose down -v`;
- a massa de membros de teste foi reinserida no banco novo.

Observacao importante:

- ao recriar o volume com `down -v`, os dados antigos sao descartados;
- a massa de homologacao precisa ser reinserida depois da recriacao.

## 27. Massa de Teste de Membros

Para validar a tela de Projetos com associacao de equipe, foi criada uma massa com 15 membros diretamente no PostgreSQL.

Objetivo:

- permitir testes com varios membros no detalhe;
- separar perfis de gerente e funcionario;
- validar selecao modal, gravacao, recuperacao e exclusao.

Cuidados registrados:

- confirmar sempre o nome real do banco antes de inserir massa;
- no ambiente atual, o banco correto e `webprojetos`;
- a tabela usada e `public.membro`;
- os ids de teste mais usados foram `1001`, `1006` e `1007`.

## 28. Campo de Membro Perdia o Texto ao Abrir Registro

Depois de gravar um projeto com membros, o registro era recuperado corretamente no banco, mas o texto do campo `Membro` sumia na tela ao abrir novamente.

Diagnostico:

- o relacionamento persistido guarda o membro real;
- a tela exibe campos auxiliares `membroId` e `membroNome`;
- esses campos nao devem ir para o banco, mas precisam sobreviver ao ciclo JSF;
- a keyword Java `transient` fazia o valor desaparecer durante serializacao/postback;
- o jCompany tambem recria objetos em alguns pontos do ciclo de tela, dificultando confiar apenas em `@PostLoad`.

Solucoes aplicadas:

- trocar campos auxiliares de `transient` Java para `@javax.persistence.Transient`;
- manter `membroId` e `membroNome` fora do banco, mas vivos no JSF;
- hidratar nomes apos recuperacao em pontos da Action/Manager quando necessario;
- usar o mesmo espirito do legado documentado: preencher os auxiliares depois que o framework monta o objeto para a tela.

Licao:

- em JSF legado, `transient` Java e `@Transient` JPA nao sao equivalentes;
- para campo de tela que nao persiste, mas precisa sobreviver ao postback, preferir `@javax.persistence.Transient`.

## 29. Duplicidade Falsa no Detalhe de Membros

Ao tentar gravar um projeto novo com dois membros diferentes, o jCompany exibia:

```text
Tentativa de inserir registros duplicados. Termo informado: <nome do projeto>
```

O erro era grave porque impedia salvar uma equipe com mais de um membro.

Diagnostico:

- a validacao de duplicidade do jCompany para `@PlcConfigDetalhe` usa a propriedade indicada em `propReferenciaDesprezar`;
- a configuracao estava com:

```java
propReferenciaDesprezar = "projeto"
```

- como todas as linhas do detalhe apontam para o mesmo projeto mestre, o framework concluia que qualquer segunda linha era duplicada;
- o termo informado era o nome do projeto porque `ProjetoEntity.toString()` era usado como texto da chave comparada.

Solucao aplicada em:

```text
Code Group/Ibrowse/Jcompany/webprojetos_comuns/src/main/java/com/powerlogic/jcompany/config/dominio/app/projetosmdt/package-info.java
```

Configuracao final:

```java
propReferenciaDesprezar = "membroId"
```

Complementos aplicados:

- `@PlcBusinessKey(props = {"membroId"})` em `ProjetoMembro`;
- `@PlcBusinessKey(props = {"membroId"})` em `ProjetoMembroEntity`;
- `equals()` e `hashCode()` no detalhe usando `id` quando existir e `membroId` para objetos novos.

Validacao:

- dois membros diferentes gravam corretamente;
- o mesmo membro repetido continua bloqueado;
- a mensagem de duplicidade passou a informar o `membroId`, nao mais o nome do projeto.

## 30. Ajustes Visuais do Detalhe Depois da Correcao de Postback

Ao tentar preservar a referencia do input no detalhe, alguns ajustes quebraram o visual da tela.

Problemas observados:

- contador `1.` apareceu no card do detalhe;
- os campos foram empurrados para a direita;
- o input de membro ficou curto;
- o botao de vinculado ficou desalinhado;
- o campo `Papel` ficou colado no botao da lupa quando o input foi aumentado.

Causas:

- o `<plcf:contador>` renderizou como `af_outputLabel`, mesmo dentro de `display:none`;
- a classe `webprojetos-vinculado-field` foi aplicada no card inteiro da linha, mas ela foi criada para o conjunto pequeno `input + botao`;
- o grid da linha precisava de colunas e espacamento proprios.

Solucoes aplicadas:

- remover o contador visual do detalhe;
- trocar a classe do card para `webprojetos-member-card`;
- usar `webprojetos-member-row` para controlar a linha;
- manter `webprojetos-vinculado-field` somente no conjunto `membroId + membroNome + botao`;
- aumentar `membroNome` para `tamanho="60"`;
- ajustar o CSS da linha com:

```css
column-gap: 32px !important;
grid-template-columns: 680px 340px 80px;
```

Arquivos envolvidos:

- `projetosDet.xhtml`;
- `jcompany-modern.css`.

Licao:

- antes de aplicar uma classe CSS reaproveitada no container, conferir qual contrato visual ela assume;
- no jCompany/Trinidad, mesmo elementos aparentemente escondidos podem renderizar wrappers que afetam o layout.

## 31. Exclusao de Detalhe Apagava o Projeto Mestre

Foi encontrado um bug critico: ao marcar uma linha do detalhe para exclusao, o sistema excluia o projeto inteiro.

Diagnostico:

- o checkbox do detalhe estava usando:

```xml
<plcf:caixaMarcacao id="indExcPlc" value="#{item.indExcPlc}" />
```

- esse componente marca um booleano comum, mas nao aciona o contrato nativo de exclusao de detalhe do jCompany;
- o botao `Excluir` da tela tambem havia sido sobrescrito com um `confirm()` simples;
- essa sobrescrita bypassava `execExclusao()`, que e a rotina JavaScript nativa que diferencia:
  - exclusao do mestre;
  - exclusao de detalhes marcados.

Solucoes aplicadas:

1. No detalhe, trocar para o componente correto:

```xml
<plcf:caixaExclusao id="indExcPlc" />
```

Esse componente renderiza:

```text
onclick="marcarExclusao(this,event)"
```

e alimenta o hidden:

```text
indExcDetPlc
```

2. Remover o override customizado de `plc-acao-excluir` em `projetosMdt.xhtml`, deixando o botao geral voltar ao padrao:

```text
execExclusao()
```

3. Remover o override `exclui()` em `ProjetosAction`, que adicionava a mensagem falsa:

```text
Projeto excluido com sucesso!
```

Validacoes realizadas:

- marcar detalhe e gravar com F12: projeto permanece e detalhe e removido;
- marcar detalhe e clicar no botao superior `Excluir`: projeto permanece e detalhe e removido;
- mensagem final correta:

```text
Registro gravado com sucesso. Detalhes e/ou SubDetalhes foram excluidos.
```

Licao:

- para exclusao de detalhe em mestre-detalhe jCompany, usar sempre `plcf:caixaExclusao`;
- nao substituir `execExclusao()` por `confirm()` simples;
- `indExcPlc` sozinho nao basta: o framework precisa do `indExcDetPlc` alimentado corretamente.

## 32. Cadastro Tabular de Membros Nao Carregava

A tela de cadastro de membros no menu existia, mas nao carregava corretamente e nao conseguia ser usada como cadastro tabular.

Principais problemas encontrados:

- a rota `/webprojetos/f/n/membrostab` carregava de forma inconsistente;
- o template universal do CRUD tabular procurava includes pelo alias plural `membros`, mas a tela criada estava no alias `membrostab`;
- o `MembrostabAction.grava()` havia sido sobrescrito retornando `null`, impedindo o ciclo normal de persistencia;
- a tela usava `plcf:tabela`, `plcf:linha` e `plcf:celula`, reabrindo problemas de renderer do jCompany;
- `plcf:titulo` dentro de `plcf:iteracao` causou `ClassCastException` no Trinidad:

```text
PlcTitulo cannot be cast to javax.faces.component.EditableValueHolder
```

Solucoes aplicadas:

- criados os aliases Facelets `membrosCrudTab.xhtml` e `membrosCrudTabArg.xhtml`;
- removido o override de `grava()` que bloqueava a persistencia;
- a tela foi reescrita com HTML simples para layout e componentes jCompany apenas para campos;
- labels dentro da iteracao passaram a ser `<label>` HTML, nao `plcf:titulo`;
- o auto-carregamento da lista passou a acionar F9 com seletor por `id`, evitando escape fragil de `:` no JS:

```javascript
jQuery("[id='corpo:formulario:botaoAcaoPesquisar']").click();
```

## 33. F7 e Gravar no Cadastro Tabular de Membros

Depois que a tela passou a carregar, surgiram dois bugs mais graves:

- F7 nao criava linha nova quando a tela ja tinha membros pesquisados;
- ao gravar uma nova linha, o jCompany duplicava os registros existentes porque tratava a lista inteira como nova.

Diagnostico:

- o `plcf:botaoAcao acao="novo"` nao acionava a customizacao da Action nessa tela tabular;
- trocar para um `h:commandButton` JSF puro foi necessario para chamar diretamente `#{plcAction.adicionaLinha}`;
- o `gravaTabular` depende de `logicaItensAnteriorPlc` preenchido com um clone da lista carregada;
- sem essa lista anterior, o framework nao compara corretamente os itens existentes e tenta inseri-los novamente.

Solucoes aplicadas:

- `MembrostabAction.adicionaLinha()` adiciona explicitamente uma `MembroEntity` vazia;
- o botao F7 em `membrostab` foi especial-cased em `geralAcoesPlc.xhtml` para usar `h:commandButton`;
- `MembrostabAction.pesquisaApos()` sincroniza `logicaItensAnteriorPlc`;
- antes de adicionar uma nova linha, a Action clona a lista atual para manter o estado anterior correto;
- o patch legado de CRUD tabular foi trazido para `AppAction.criaLogicaItensApos()` e `limpaLogicaArgs()`.

Validacoes realizadas:

- abrir `/webprojetos/f/n/membrostab` via Chrome headless;
- auto-F9 carregar 15 membros;
- F7 mudar de 15 para 16 cards;
- preencher a linha em branco e gravar com F12;
- confirmar no PostgreSQL que apenas a linha nova foi inserida;
- confirmar que nao havia e-mails duplicados apos a gravacao.

Licoes:

- em CRUD tabular jCompany, validar banco depois de F12 e nao confiar apenas na tela;
- `logicaItensAnteriorPlc` e parte essencial do contrato de gravacao tabular;
- quando `plcf:botaoAcao` ignora uma action customizada, um `h:commandButton` direto pode ser a solucao mais previsivel;
- testes automatizados que submetem formularios JSF incompletos podem poluir a base: sempre limpar a massa depois.

## 34. Licoes Operacionais

Pontos importantes para continuidade:

- Sempre explicar o que esta sendo feito antes de investigar, editar, compilar ou publicar.
- Nao confiar apenas no `mvn package`; o Docker usa `target/webprojetos.war`.
- Sempre recriar o WAR final com overlay quando alterar runtime.
- Sempre limpar o deploy expandido/cache do Tomcat antes de validar.
- Nao usar tags jCompany de tabela/layout.
- Conferir HTML renderizado antes de CSS fino.
- Validar persistencia no banco, nao apenas pela mensagem da tela.
- Tratar o jCompany legado como framework sensivel a convencoes antigas.
- Em detalhe tabular, preservar o contrato nativo: `plcf:caixaExclusao`, `indExcDetPlc` e `execExclusao()`.
- Para duplicidade de detalhe, conferir `propReferenciaDesprezar` antes de mexer em `equals()`/`hashCode()`.
- Para campos auxiliares de tela, preferir `@javax.persistence.Transient` em vez de `transient` Java.
