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

## 21. Licoes Operacionais

Pontos importantes para continuidade:

- Sempre explicar o que esta sendo feito antes de investigar, editar, compilar ou publicar.
- Nao confiar apenas no `mvn package`; o Docker usa `target/webprojetos.war`.
- Sempre recriar o WAR final com overlay quando alterar runtime.
- Sempre limpar o deploy expandido/cache do Tomcat antes de validar.
- Nao usar tags jCompany de tabela/layout.
- Conferir HTML renderizado antes de CSS fino.
- Validar persistencia no banco, nao apenas pela mensagem da tela.
- Tratar o jCompany legado como framework sensivel a convencoes antigas.
