# Plano de Implementacao - WebProjetos

## Objetivo

Implementar o sistema WebProjetos como um caso de uso jCompany/Jaguar para gerenciamento de portfolio de projetos, preservando a infraestrutura do framework ja recuperada e evitando reintroduzir dependencias funcionais de sistemas anteriores.

O primeiro caso de uso principal sera o cadastro e manutencao de Projetos com seus Membros. O padrao mais adequado e o **Manter Agregacao Mestre/Detalhe**, porque Projeto e a entidade mestre e a lista de membros alocados e o detalhe operacional da agregacao.

## Referencias usadas

- `Agent.md`: requisitos do desafio tecnico.
- `Code Group/manual/Cap_8_-_Implementando_o_Padrao_-Manter_Agregacao_MestreDetalhe-.pdf`: padrao jCompany para manter agregacao mestre/detalhe.
- `Code Group/manual/Cap_12_-_Implementando_o_Padrao_-Consulta_Mestre-Mantem_Detalhe-.pdf`: alternativa para consultas que abrem manutencao do detalhe.
- `Code Group/manual/Cap_17_-_Regras_de_Negocio_&_Batch.pdf`: regras de negocio.
- `Code Group/manual/Cap_18_-_Regras_de_Negocio_MVC_Interativas.pdf`: validacoes interativas no MVC.
- `Code Group/manual/Cap_26_-_RESTful_com_JAX-RS_e_jCompany_Service.pdf`: API REST para membros e relatorio.
- Estrutura jCompany/Jaguar ja incorporada ao esqueleto local.

## Decisao de modelagem do caso de uso

### Caso principal

Usar o padrao **Manter Agregacao Mestre/Detalhe** para:

- Mestre: `Projeto`
- Detalhe: `ProjetoMembro`
- Referencia externa/mockada: `Membro`

Esse padrao e mais apropriado que um CRUD simples porque cada projeto deve possuir de 1 a 10 membros e as validacoes dependem da colecao completa.

### Casos auxiliares

- `Membros`: cadastro/consulta via API REST mockada.
- `ProjetosSel`: consulta paginada/filtro para projetos.
- `Portfolio`: endpoint/relatorio consolidado.
- `StatusProjetos`: acao de transicao de status, se ficar separado do formulario principal.

## Estrutura alvo de pacotes

### Modulo `webprojetos_comuns`

Entidades e objetos compartilhados:

- `br.com.prova.webprojetos.entidade.projeto.ProjetoEntity`
- `br.com.prova.webprojetos.entidade.projeto.ProjetoMembroEntity`
- `br.com.prova.webprojetos.entidade.membro.MembroEntity`
- `br.com.prova.webprojetos.entidade.projeto.StatusProjeto`
- `br.com.prova.webprojetos.entidade.projeto.RiscoProjeto`
- DTOs REST:
  - `MembroDTO`
  - `ProjetoDTO`
  - `PortfolioResumoDTO`

### Modulo `webprojetos_modelo`

Persistencia e regras transacionais:

- DAO/repositorio para `ProjetoEntity`.
- DAO/repositorio para `MembroEntity`, se o mock persistir em banco.
- Servicos de negocio:
  - `ProjetoService`
  - `MembroService`
  - `PortfolioService`
  - `StatusProjetoService`

### Modulo `webprojetos`

Controle, JSF e REST:

- Actions:
  - `br.com.prova.webprojetos.controle.jsf.projetos.ProjetosAction`
  - `br.com.prova.webprojetos.controle.jsf.projetos.ProjetosManAction`
  - `br.com.prova.webprojetos.controle.jsf.projetos.ProjetosSelAction`
- REST:
  - `br.com.prova.webprojetos.controle.rest.MembroRest`
  - `br.com.prova.webprojetos.controle.rest.PortfolioRest`
- Facelets:
  - `WEB-INF/fcls/projetos/projetosMdt.xhtml`
  - `WEB-INF/fcls/projetos/projetosDet.xhtml`
  - `WEB-INF/fcls/projetos/projetosSel.xhtml`
  - `WEB-INF/fcls/projetos/projetosArg.xhtml`

## Modelo de dados inicial

### `ProjetoEntity`

Campos:

- `id`
- `nome`
- `dataInicio`
- `previsaoTermino`
- `dataRealTermino`
- `orcamentoTotal`
- `descricao`
- `gerenteResponsavel`
- `statusAtual`
- `risco`
- `membros`

Relacionamentos:

- `ProjetoEntity 1:N ProjetoMembroEntity`
- `ProjetoMembroEntity N:1 MembroEntity`
- `ProjetoEntity N:1 MembroEntity` para gerente responsavel

### `ProjetoMembroEntity`

Campos:

- `id`
- `projeto`
- `membro`
- `dataEntrada`
- `dataSaida`
- `papel`

### `MembroEntity`

Campos:

- `id`
- `nome`
- `atribuicao`
- `email`
- `ativo`

Regra: somente membros com atribuicao `funcionario` podem ser vinculados a projetos.

## Configuracao jCompany prevista

Criar um pacote de configuracao semelhante ao `requisicoesexternasmdt`:

```java
@PlcConfigGrupoControle(
    action = br.com.prova.webprojetos.controle.jsf.projetos.ProjetosManAction.class,
    layoutUniversal = @PlcConfigLayoutUniversal(
        dirBaseFacelets = "/WEB-INF/fcls/projetos"
    ),
    tabFolder = @PlcConfigTabFolder(
        tabFolderUsa = true,
        tabFolderLayout = "automatico",
        tabFolderCamposFoco = {
            "corpo:formulario:nome",
            "corpo:formulario:membros:0:membro"
        }
    )
)
package com.powerlogic.jcompany.config.app.projetosmdt;
```

Criar tambem configuracao de consulta:

- `com.powerlogic.jcompany.config.app.projetossel`
- `dirBaseFacelets = "/WEB-INF/fcls/projetos"`
- action `ProjetosSelAction`

## Telas previstas

### `projetosMdt.xhtml`

Mestre do projeto:

- Nome
- Data de inicio
- Previsao de termino
- Data real de termino
- Orcamento total
- Descricao
- Gerente responsavel
- Status atual
- Risco calculado, preferencialmente somente leitura

### `projetosDet.xhtml`

Detalhe da colecao de membros:

- Membro
- Atribuicao do membro
- Papel no projeto
- Data de entrada
- Data de saida
- Marcacao de exclusao do item

Usar estrutura baseada em `requisicoesexternasDet.xhtml`:

- `plcf:iteracao`
- `plcf:contador`
- `plcf:caixaExclusao`
- `plcf:vinculado` para selecionar membro
- `plcf:tabela`, `plcf:linha`, `plcf:celula`

### `projetosSel.xhtml`

Consulta com filtros:

- Nome
- Status
- Gerente
- Risco
- Periodo de inicio

## Regras de negocio

### Risco

Calcular automaticamente:

- Baixo risco: orcamento ate 100000 e prazo ate 3 meses.
- Medio risco: orcamento entre 100001 e 500000 ou prazo entre 3 e 6 meses.
- Alto risco: orcamento acima de 500000 ou prazo acima de 6 meses.

### Status

Sequencia obrigatoria:

1. Em analise
2. Analise realizada
3. Analise aprovada
4. Iniciado
5. Planejado
6. Em andamento
7. Encerrado

`Cancelado` pode ser aplicado em qualquer momento.

Nao permitir pular etapas.

### Exclusao

Nao permitir excluir projetos com status:

- Iniciado
- Em andamento
- Encerrado

### Membros

- Projeto deve possuir entre 1 e 10 membros.
- Apenas membros com atribuicao `funcionario` podem ser associados.
- Um membro pode participar de no maximo 3 projetos simultaneos, desconsiderando projetos encerrados ou cancelados.
- Gerente responsavel deve ser um membro valido.

## REST validado

Base conforme configuracao atual em `web.xml` para `/webprojetos/soa/*`, usando RESTEasy 2.3.6 e resources JAX-RS manuais.

### Membros

- `POST /webprojetos/soa/membro`
- `GET /webprojetos/soa/membro`
- `GET /webprojetos/soa/membro/{idExterno}`

### Portfolio

- `GET /webprojetos/soa/app/portfolio`
- `GET /webprojetos/soa/app/ping`

Retorno:

- quantidade de projetos por status
- total orcado por status
- media de duracao dos projetos encerrados
- total de membros unicos alocados

## Ordem de implementacao

1. **Concluido:** consolidar o layout inicial no fluxo nativo do jCompany (`/f/inicial.xhtml` via `FacesServlet` e `PlcFaceletsViewHandler`), manter o menu sem apontar para funcionalidades antigas e servir Bootstrap/Bootstrap Icons localmente em `src/main/webapp/plc/vendor`.
2. Criar enums `StatusProjeto`, `RiscoProjeto` e atribuicoes de membro.
3. Criar entidades `MembroEntity`, `ProjetoEntity` e `ProjetoMembroEntity`.
4. Criar mapeamentos JPA/Hibernate e validar tabelas.
5. Criar services de regra de negocio sem dependencia de JSF.
6. Criar testes unitarios das regras de status, risco, exclusao e membros.
7. Criar actions JSF do caso `projetosmdt`.
8. Criar facelets `projetosMdt.xhtml` e `projetosDet.xhtml` seguindo o padrao mestre/detalhe do jCompany.
9. Criar consulta `projetossel`.
10. Criar endpoints REST de membros.
11. Criar endpoint REST de resumo de portfolio.
12. Atualizar menu para ativar os links conforme cada caso estiver funcional.
13. Atualizar README com versoes, execucao, framework, servidor e instalacao das bibliotecas legadas.

## Cuidados tecnicos

- Manter `/f/inicial.xhtml` como home principal nativa do jCompany, sem servlet de redirect, desde que a pagina continue baseada em `/fcls/template/PlcGeralTemplate.xhtml`.
- Nao reintroduzir pacotes ou referencias a sistemas e dominios antigos.
- Evitar reaproveitar entidades de compra, requisicao, fluxo ou certificado.
- Usar apenas os padroes do jCompany/Jaguar como referencia estrutural, sem reaproveitar regras antigas.
- Manter regras de negocio em servicos testaveis, nao dentro de XHTML.
- Preservar o WAR overlay do jCompany ao empacotar.

## Criterios de aceite da primeira entrega funcional

- Login acessa a home Bootstrap via `/f/inicial.xhtml`.
- Menu exibe o grupo `Cadastro > Projetos`.
- Caso `Projetos` abre tela mestre/detalhe.
- Projeto pode ser criado com ao menos um membro.
- Validacoes de status, risco e membros funcionam.
- Testes unitarios cobrem as regras principais.
- Endpoint de resumo do portfolio retorna JSON.
