# Contexto Operacional - WebProjetos / jCompany

Este arquivo orienta a continuidade do trabalho no projeto **WebProjetos**, evitando repetir investigacoes ja feitas.

## Objetivo

O projeto original era o **WebCompras**. Ele foi renomeado e limpo para virar o **WebProjetos**, um esqueleto jCompany/Jaguar para um teste tecnico de gerenciamento de portfolio de projetos.

O requisito principal esta em:

- `Agent.md`

Resumo do desafio:

- CRUD de Projetos.
- Regras de status com fluxo obrigatorio.
- Calculo de risco por orcamento e prazo.
- Associacao de membros via API REST mockada.
- Relatorio consolidado de portfolio.
- Arquitetura MVC2 usando jCompany/Jaguar.
- Java sem Spring Boot como framework principal.
- Persistencia JPA/Hibernate.
- Testes para regras de negocio.

## Workspace e Modulos

Raiz do workspace:

- `/home/fabao/Documentos/Projetos/jCompany`

Modulos Maven principais:

- `Code Group/Ibrowse/Jcompany/webprojetos`
- `Code Group/Ibrowse/Jcompany/webprojetos_comuns`
- `Code Group/Ibrowse/Jcompany/webprojetos_modelo`

Modulo web:

- `Code Group/Ibrowse/Jcompany/webprojetos`

Modulo comum, entidades e enums:

- `Code Group/Ibrowse/Jcompany/webprojetos_comuns`

Modulo modelo/persistencia:

- `Code Group/Ibrowse/Jcompany/webprojetos_modelo`

Arquivos importantes:

- `Code Group/Ibrowse/Jcompany/webprojetos/pom.xml`
- `Code Group/Ibrowse/Jcompany/webprojetos/projeto-pom.xml`
- `Code Group/Ibrowse/Jcompany/webprojetos/src/main/webapp/WEB-INF/web.xml`
- `Code Group/Ibrowse/Jcompany/webprojetos/src/main/resources/META-INF/faces-config.xml`
- `Code Group/Ibrowse/Jcompany/webprojetos/src/main/resources/ApplicationResources.properties`
- `Code Group/Ibrowse/Jcompany/webprojetos_modelo/src/main/resources/hibernate.cfg.xml`

## Docker e Execucao

Compose usado:

- `Code Group/docker/docker-compose.yml`

Containers:

- Tomcat: `jcompany-tomcat`
- Oracle XE: `jcompany-db`

Tomcat:

- `http://localhost:8080`

Aplicacao:

- `http://localhost:8080/webprojetos`

Tela de projetos:

- `http://localhost:8080/webprojetos/f/n/projetosmdt`

Login:

- usuario: `admin`
- senha: `admin`

Arquivo de usuarios Tomcat:

- `Code Group/docker/tomcat-users.xml`

Usuario atual:

```xml
<user username="admin" password="admin" roles="Administrador,Membros"/>
```

O perfil jCompany tambem foi forcado para admin em:

- `Code Group/Ibrowse/Jcompany/webprojetos/src/main/java/br/com/prova/webprojetos/controle/AppUsuarioPerfilService.java`

## Ponto Critico de Deploy

O Maven nao gera diretamente o WAR montado pelo Docker.

O Maven gera:

- `target/webprojetos-1.0.war`

Mas o Docker monta:

- `target/webprojetos.war`

No `docker-compose.yml`:

```yaml
- ../Ibrowse/Jcompany/webprojetos/target/webprojetos.war:/usr/local/tomcat/webapps/webprojetos.war
```

Portanto, rodar somente:

```bash
mvn -Dmaven.test.skip=true clean package
```

nao publica a aplicacao em execucao. Depois do build e necessario montar `target/webprojetos.war`.

## WAR Legado e Overlay

O projeto depende de bibliotecas proprietarias/legadas do jCompany, Trinidad e BIRT recuperadas do WAR original. O deploy atual recompanha o WAR novo usando as libs do WAR original.

Diretorio temporario usado:

- `/tmp/webprojetos-war-overlay`

Subdiretorios esperados:

- `/tmp/webprojetos-war-overlay/original`
- `/tmp/webprojetos-war-overlay/current`

O `original` contem a estrutura/libs extraidas do WAR legado.

Fluxo completo de build/deploy:

```bash
cd "/home/fabao/Documentos/Projetos/jCompany/Code Group/Ibrowse/Jcompany/webprojetos_comuns"
mvn -Dmaven.test.skip=true install

cd "/home/fabao/Documentos/Projetos/jCompany/Code Group/Ibrowse/Jcompany/webprojetos_modelo"
mvn -Dmaven.test.skip=true install

cd "/home/fabao/Documentos/Projetos/jCompany/Code Group/Ibrowse/Jcompany/webprojetos"
mvn -Dmaven.test.skip=true clean package

rm -rf /tmp/webprojetos-war-overlay/current
mkdir -p /tmp/webprojetos-war-overlay/current
unzip -q target/webprojetos-1.0.war -d /tmp/webprojetos-war-overlay/current
cp /tmp/webprojetos-war-overlay/original/WEB-INF/lib/*.jar /tmp/webprojetos-war-overlay/current/WEB-INF/lib/
rm -f /tmp/webprojetos-war-overlay/current/WEB-INF/lib/webcompras_comuns-1.0.jar
rm -f /tmp/webprojetos-war-overlay/current/WEB-INF/lib/webcompras_modelo-1.0.jar
cd /tmp/webprojetos-war-overlay/current
jar cf "/home/fabao/Documentos/Projetos/jCompany/Code Group/Ibrowse/Jcompany/webprojetos/target/webprojetos.war" .

docker exec jcompany-tomcat sh -lc 'rm -rf /usr/local/tomcat/webapps/webprojetos /usr/local/tomcat/work/Catalina/localhost/webprojetos'
docker restart jcompany-tomcat
```

Observacoes:

- Nao assumir que existe script automatizado; ate agora o fluxo foi manual.
- Se alterar CSS/XHTML e nao refizer `target/webprojetos.war`, o Tomcat pode continuar servindo a versao antiga.
- A primeira subida do Tomcat pode demorar alguns segundos.
- O navegador pode manter CSS antigo; usar `Ctrl+F5`.

## Banco de Dados

Banco no container:

- `jcompany-db`

Usuario usado pela aplicacao:

- `SYSTEM`

Senha:

- `samae`

Datasource:

- `java:comp/env/jdbc/webprojetos`

Contexto:

- `Code Group/Ibrowse/Jcompany/webprojetos/src/main/webapp/META-INF/context.xml`

Hibernate:

- `Code Group/Ibrowse/Jcompany/webprojetos_modelo/src/main/resources/hibernate.cfg.xml`

Schema padrao configurado:

- `db_contabilidade`

DDL de projetos criado:

- `Code Group/Ibrowse/Jcompany/webprojetos_modelo/src/main/database/001_webprojetos_projetos_oracle.sql`

Tabelas criadas/confirmadas no Oracle:

- `DB_CONTABILIDADE.MEMBRO`
- `DB_CONTABILIDADE.PROJETO`
- `DB_CONTABILIDADE.PROJETO_MEMBRO`

Sequences criadas/confirmadas:

- `DB_CONTABILIDADE.SE_MEMBRO`
- `DB_CONTABILIDADE.SE_PROJETO`
- `DB_CONTABILIDADE.SE_PROJETO_MEMBRO`

Consulta util:

```bash
docker exec jcompany-db bash -lc "printf '%s\n' \
  \"set pages 100 lines 220\" \
  \"select OID_PROJETO, NM_PROJETO, TP_STATUS, TP_RISCO, VR_ORCAMENTO_TOTAL, DT_INICIO, DT_PREVISAO_TERMINO from DB_CONTABILIDADE.PROJETO order by OID_PROJETO;\" \
  | sqlplus -s SYSTEM/samae@localhost:1521/xe"
```

## Tela de Projetos

Tela:

- `/webprojetos/f/n/projetosmdt`

XHTML:

- `Code Group/Ibrowse/Jcompany/webprojetos/src/main/webapp/WEB-INF/fcls/projetos/projetosMdt.xhtml`

CSS:

- `Code Group/Ibrowse/Jcompany/webprojetos/src/main/webapp/plc/css-w2/webprojetos/jcompany-modern.css`

Imagem de referencia usada pelo usuario:

- `/home/fabao/Documentos/Projetos/jCompany/Imagem colada.png`

Estado atual:

- Layout foi considerado resolvido pelo usuario antes da correcao de gravacao.
- A tela esta centralizada com container/Bootstrap.
- Campos usam componentes nativos do jCompany onde possivel, organizados em grid/flex do Bootstrap.
- Nao usar tabelas de layout.

Estrutura do formulario:

- Linha 1: `Nome` + `Status`
- Linha 2: `Risco` + `Data de Inicio` + `Previsao de Termino` + `Orcamento Total`
- Linha 3: `Descricao`

Componentes usados/pretendidos:

- `plcf:titulo`
- `plcf:texto`
- `plcf:comboEstatico`
- `plcf:numerico`
- `plcf:area`

Datas:

- Ja houve problema com `plcf:data` e popup/calendario do Trinidad antigo.
- Em determinado momento, as datas foram alteradas para `h:inputText` com `f:convertDateTime` usando `dd/MM/yyyy`.
- Antes de mexer novamente, conferir o estado real de `projetosMdt.xhtml`.

Nao usar:

- `plcf:tabela`
- `plcf:linha`
- `plcf:celula`

Motivo:

- Essas tags reintroduziram erro de renderizacao no jCompany antigo, com `ClassCastException` em `PlcTabelaRenderer` e/ou corpo vazio/truncado.

## CSS de Layout

Arquivo:

- `Code Group/Ibrowse/Jcompany/webprojetos/src/main/webapp/plc/css-w2/webprojetos/jcompany-modern.css`

Regras importantes existentes:

- labels jCompany (`span.af_outputLabel`);
- wrappers Trinidad (`af_inputText`, `af_selectOneChoice`, `af_inputDate`);
- reset de spans com `style="float: left"`;
- reset de tabelas internas geradas pelos componentes;
- reserva uniforme de espaco para asterisco de obrigatorio;
- largura menor para datas e valor.

Nao usar:

- `line-height: 0` nos wrappers; isso achatou os campos de data.
- margem negativa global sem testar no HTML renderizado.

Obrigatorio visual:

- As colunas obrigatorias usam `webprojetos-required-field`.
- Todos os labels reservam espaco para `*`, mas apenas os obrigatorios mostram o asterisco vermelho.

## Botao Novo

O botao Novo foi ajustado anteriormente para funcionar sem depender totalmente do mecanismo quebrado do jCompany:

```xml
<input id="botaoAcaoNovo_EXIBE_ALERTA_ALTERACAO"
       name="botaoAcaoNovo_EXIBE_ALERTA_ALTERACAO"
       type="button"
       value="F7-Novo"
       class="botao_menu ui-state-default plc-botao webprojetos-botao-novo"
       onclick="window.location='#{request.contextPath}/f/n/projetosmdt'; return false;" />
```

Antes de mexer em botoes, conferir:

- `Code Group/Ibrowse/Jcompany/webprojetos/src/main/webapp/WEB-INF/fcls/geralAcoesPlc.xhtml`

## Correcao da Gravacao

Problema observado:

- A tela renderizava e o clique no botao Gravar chegava no servidor, mas nao persistia.
- O HTML retornado indicava erro interno do jCompany:

```text
Erro interno. Como a classe de Entidade br.com.prova.webprojetos.entidade.projeto.ProjetoEntity nao segue o padrao de sufixo VO e pacote VO, o Service Locator do jCompany nao foi capaz de localizar um servico de persistencia padrao a partir dela.
```

Causa:

- O jCompany legado tentava localizar o servico/DAO pelo padrao antigo de entidade `VO`.
- As entidades novas seguem o padrao limpo `*Entity`.
- Faltava orientar explicitamente o service locator do jCompany.

Correcao aplicada:

- Adicionado `@PlcIoC` nas entidades concretas do modulo comum.

Arquivos alterados:

- `Code Group/Ibrowse/Jcompany/webprojetos_comuns/src/main/java/br/com/prova/webprojetos/entidade/membro/MembroEntity.java`
- `Code Group/Ibrowse/Jcompany/webprojetos_comuns/src/main/java/br/com/prova/webprojetos/entidade/projeto/ProjetoEntity.java`
- `Code Group/Ibrowse/Jcompany/webprojetos_comuns/src/main/java/br/com/prova/webprojetos/entidade/projeto/ProjetoMembroEntity.java`

Mapeamentos:

```java
@PlcIoC(nomeClasseDAO = "br.com.prova.persistencia.hibernate.membro.MembroDAO")
```

```java
@PlcIoC(nomeClasseDAO = "br.com.prova.persistencia.hibernate.projeto.ProjetoDAO")
```

Observacao:

- `ProjetoMembroEntity` foi apontada para `ProjetoDAO` por enquanto.
- Se uma funcionalidade independente de detalhe exigir persistencia propria, criar `ProjetoMembroDAO`.

Build apos correcao:

- `webprojetos_comuns`: `mvn -Dmaven.test.skip=true install`
- `webprojetos_modelo`: `mvn -Dmaven.test.skip=true install`
- `webprojetos`: `mvn -Dmaven.test.skip=true clean package`
- WAR final: recriado em `target/webprojetos.war` com overlay legado.
- Tomcat: cache limpo e container reiniciado.

Resultado validado:

- A tela retornou `Registro gravado com sucesso`.
- O Oracle confirmou insert em `DB_CONTABILIDADE.PROJETO`.

Registro de teste confirmado:

- `OID_PROJETO = 1`
- `NM_PROJETO = Projeto Teste Curl`
- `TP_STATUS = EM_ANALISE`
- `TP_RISCO = NAO_AVALIADO`
- `VR_ORCAMENTO_TOTAL = 1000`

## Validacao de Gravacao por Curl

Fluxo util para testar login e gravacao:

```bash
rm -f /tmp/wp-cookies.txt /tmp/wp-login-flow.html /tmp/wp-projetos.html /tmp/wp-save.html

curl --max-time 10 -A 'Mozilla/5.0' -s -L \
  -c /tmp/wp-cookies.txt -b /tmp/wp-cookies.txt \
  -o /tmp/wp-login-flow.html \
  http://localhost:8080/webprojetos/f/n/projetosmdt

curl --max-time 15 -A 'Mozilla/5.0' -s -L \
  -c /tmp/wp-cookies.txt -b /tmp/wp-cookies.txt \
  -d 'j_username=admin&j_password=admin' \
  -o /tmp/wp-projetos.html \
  http://localhost:8080/webprojetos/j_security_check

VIEWSTATE=$(sed -n 's/.*name="javax.faces.ViewState" value="\([^"]*\)".*/\1/p' /tmp/wp-projetos.html | head -1)

curl --max-time 20 -A 'Mozilla/5.0' -s -L \
  -c /tmp/wp-cookies.txt -b /tmp/wp-cookies.txt \
  --data-urlencode 'org.apache.myfaces.trinidad.faces.FORM=corpo:formulario' \
  --data-urlencode '_noJavaScript=false' \
  --data-urlencode "javax.faces.ViewState=${VIEWSTATE}" \
  --data-urlencode 'corpo:formulario:nome=Projeto Teste Curl' \
  --data-urlencode 'corpo:formulario:status=0' \
  --data-urlencode 'corpo:formulario:risco=0' \
  --data-urlencode 'corpo:formulario:dataInicio=01/08/2026' \
  --data-urlencode 'corpo:formulario:previsaoTermino=31/08/2026' \
  --data-urlencode 'corpo:formulario:orcamentoTotal=1000,00' \
  --data-urlencode 'corpo:formulario:descricao=Gravacao via curl' \
  --data-urlencode 'source=corpo:formulario:botaoAcaoGravar' \
  --data-urlencode 'event=corpo:formulario:botaoAcaoGravar' \
  --data-urlencode 'partial=true' \
  -o /tmp/wp-save.html \
  -w 'save=%{http_code} %{url_effective} size=%{size_download}\n' \
  http://localhost:8080/webprojetos/f/n/projetosmdt

rg -n "erro|Erro|sucesso|grav|exception|Exception|Service Locator" /tmp/wp-save.html -i -S | head -80
```

## Logs e Warnings Conhecidos

Warning recorrente:

```text
Nao foi possivel determinar o tipo de renderizacao para o botao.
```

Tambem aparecem warnings Trinidad de acionamento parcial:

```text
Nao encontrado acionamento parcial botaoAcaoGravar...
Nao encontrado acionamento parcial botaoAcaoPesquisar...
```

Estado atual:

- Esses warnings nao impediram gravacao.
- Nao havia stack trace critico apos a validacao bem-sucedida.

Erros historicos importantes:

- `ClassCastException` em `PlcTabelaRenderer` ao usar tags de tabela jCompany.
- Corpo branco/truncado em rotas com view handler antigo.
- Calendario Trinidad antigo tentando abrir caminho quebrado.
- Service locator sem `@PlcIoC` para entidades `*Entity`.

## Home e Rotas

Tela segura para teste:

- `/webprojetos/f/n/projetosmdt`

Nao assumir `/f/inicial.xhtml` como home principal enquanto o `PlcViewHandler` continuar podendo retornar corpo vazio.

Rotas/navegacao devem ser conferidas em:

- `Code Group/Ibrowse/Jcompany/webprojetos/src/main/resources/META-INF/faces-config.xml`
- `Code Group/Ibrowse/Jcompany/webprojetos/src/main/webapp/WEB-INF/fcls/geralMenu.xhtml`

## Outros Arquivos de UI

Topo:

- `Code Group/Ibrowse/Jcompany/webprojetos/src/main/webapp/WEB-INF/fcls/geralTopoPlc.xhtml`

Acoes/botoes:

- `Code Group/Ibrowse/Jcompany/webprojetos/src/main/webapp/WEB-INF/fcls/geralAcoesPlc.xhtml`

Menu:

- `Code Group/Ibrowse/Jcompany/webprojetos/src/main/webapp/WEB-INF/fcls/geralMenu.xhtml`

Detalhe de membros:

- `Code Group/Ibrowse/Jcompany/webprojetos/src/main/webapp/WEB-INF/fcls/projetos/projetosDet.xhtml`

## Plano de Implementacao

Documento existente:

- `Code Group/Ibrowse/Jcompany/webprojetos/PLANO_IMPLEMENTACAO.md`

Ele define a modelagem prevista:

- `ProjetoEntity`
- `ProjetoMembroEntity`
- `MembroEntity`
- `StatusProjeto`
- `RiscoProjeto`
- REST para membros e portfolio
- padrao jCompany principal: Manter Agregacao Mestre/Detalhe

## Orientacoes de Colaboracao

- O usuario quer que a IA sempre diga o que esta fazendo.
- Ao investigar, informar a intencao antes de ler, editar, compilar ou publicar.
- Evitar grandes refatoracoes enquanto o foco for uma correcao pontual.
- Antes de editar CSS/XHTML, dizer claramente qual ajuste sera feito.
- Depois de publicar frontend, pedir `Ctrl+F5` por causa de cache de CSS.
- Nao encerrar sem validar build/deploy quando a mudanca afetar runtime.

## Checklist Antes de Continuar

1. Ler `Agent.md`.
2. Ler este `contexto.md`.
3. Conferir estado atual de `projetosMdt.xhtml`.
4. Conferir estado atual de `jcompany-modern.css`.
5. Nao usar `plcf:tabela`, `plcf:linha` ou `plcf:celula`.
6. Nao usar `line-height: 0` nos wrappers.
7. Se alterar entidades, compilar `webprojetos_comuns`, `webprojetos_modelo` e `webprojetos`.
8. Recriar `target/webprojetos.war` com overlay.
9. Limpar deploy expandido/cache do Tomcat.
10. Reiniciar `jcompany-tomcat`.
11. Validar tela em `/webprojetos/f/n/projetosmdt`.
12. Validar gravacao no Oracle quando a mudanca afetar persistencia.

## Atualizacao REST - 2026-08-03

Estado validado:

- servidor de execucao: Tomcat 7 com Java 8;
- banco atual: Oracle XE 11g no container `jcompany-db`;
- mock externo de membros: WireMock no container `jcompany-membro-mock`;
- aplicacao: `http://localhost:8080/webprojetos/`;
- mock local: `http://localhost:8081/membros`;
- URL interna usada pelo Tomcat: `http://membro-mock:8080`.

Comando de build/deploy:

```bash
mvn clean package -Dmaven.test.skip=true -f "Code Group/Ibrowse/Jcompany/webprojetos/projeto-pom.xml"
cd "Code Group/docker"
docker compose up -d --force-recreate
```

Endpoints REST validados:

```text
GET  /webprojetos/soa/app/ping       -> 200
GET  /webprojetos/soa/app/portfolio  -> 200
GET  /webprojetos/soa/membro         -> 200
GET  /webprojetos/soa/membro/1       -> 200
GET  /webprojetos/soa/membro/999     -> 404
POST /webprojetos/soa/membro         -> 201
```

Decisao tecnica vigente:

- nao usar `@SPlcControle` para REST nesta entrega;
- usar resources JAX-RS manuais (`AppResource`, `MembroResource`) registrados no `web.xml`;
- manter `PlcMasterFilter` mapeado tambem para `/soa/*`;
- manter Hibernate alinhado a versao antiga esperada pelo jCompany 5.5.6.

Migration aplicada no Oracle em execucao:

- `Code Group/Ibrowse/Jcompany/webprojetos_modelo/src/main/database/003_membro_id_externo_oracle.sql`

Ela adiciona `MEMBRO.ID_EXTERNO` e `UK_MEMBRO_ID_EXTERNO`, necessarios para o espelho local da API mock.
