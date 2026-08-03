# Plano REST - WebProjetos no Tomcat

## Estado validado em 2026-08-03

- O Tomcat sobe a aplicacao `webprojetos`.
- O login programatico funciona e o caso de uso `Cadastro de Projetos` abre em `/webprojetos/f/n/projetosmdt`.
- O RESTEasy 2.3.6 esta ativo em `/webprojetos/soa/*`.
- O endpoint `/webprojetos/soa/app/ping` responde `200 OK`.
- O endpoint `/webprojetos/soa/app/portfolio` responde `200 OK` usando `IAppFacade.recuperarPortfolio()`.
- O endpoint `/webprojetos/soa/membro` responde `200 OK`, consumindo WireMock externo.
- O endpoint `/webprojetos/soa/membro/1` responde `200 OK`.
- O endpoint `/webprojetos/soa/membro/999` responde `404`.
- O endpoint `POST /webprojetos/soa/membro` responde `201`.
- O mock externo roda no servico Docker `membro-mock`, exposto localmente em `http://localhost:8081`.
- O Tomcat acessa o mock por `http://membro-mock:8080`, configurado em `membro.api.urlBase`.

## Causa raiz corrigida

O REST falhava ao acessar a fachada do jCompany porque o WAR estava usando `hibernate-core:3.6.10.Final`, mas o jCompany 5.5.6 espera classes antigas do Hibernate, como `org.hibernate.exception.NestableRuntimeException` e `org.hibernate.cfg.AnnotationConfiguration`.

A correcao aplicada foi alinhar o WAR com a pilha antiga:

- `hibernate-core:3.3.0.SP1`
- `hibernate-annotations:3.2.0.ga`
- `hibernate-commons-annotations:3.0.0.ga`
- RESTEasy 2.3.6 registrado manualmente no `web.xml`
- `PlcMasterFilter` tambem mapeado para `/soa/*`
- WireMock adicionado ao `docker-compose.yml`
- `MEMBRO.ID_EXTERNO` criado no Oracle pela migration `003_membro_id_externo_oracle.sql`

## Decisao tecnica

Nao usar `@SPlcControle` ou controladores REST automaticos do jCompany para esta entrega. No projeto atual, essa rota trouxe classes/assinaturas inconsistentes e quebrou a compilacao.

Usar recursos JAX-RS explicitos, pequenos e controlados, registrados via `resteasy.resources` no `web.xml`.

## Implementado

1. `/soa/app/ping` mantido como prova de vida do REST.
2. `/soa/app/portfolio` implementado usando a fachada padrao do jCompany.
3. `MembroResource` criado em `/soa/membro`, chamando `MembroService`.
4. Erros de membro mapeados diretamente no resource:
   - `MembroNaoEncontradoException` para HTTP 404.
   - `ServicoMembroIndisponivelException` para HTTP 503.
   - `MembroIntegracaoException` para HTTP 503.
5. `docs/openapi.yaml` atualizado para refletir os paths reais:
   - servidor `/webprojetos/soa`
   - `/app/ping`
   - `/app/portfolio`
   - `/membro`
   - `/membro/{idExterno}`

## Reteste Padrao

Retestar sempre nesta sequencia:

   - `mvn clean package -Dmaven.test.skip=true -f Code\ Group/Ibrowse/Jcompany/webprojetos/projeto-pom.xml`
   - recriar containers com `docker compose up -d --force-recreate`
   - `GET /webprojetos/soa/app/ping`
   - `GET /webprojetos/soa/app/portfolio`
   - `GET /webprojetos/soa/membro`
   - `GET /webprojetos/soa/membro/1`
   - `GET /webprojetos/soa/membro/999`
   - `POST /webprojetos/soa/membro`
   - login e abertura de `/webprojetos/f/n/projetosmdt`

## Fora do escopo imediato

- REST generico automatico de CRUD de projetos.
- Reativacao de security-constraints para `/soa/*`.
- Substituicao do fluxo JSF/jSecurity.
- Troca estrutural do container Tomcat.

Esses pontos so devem entrar depois que os endpoints manuais estiverem estaveis e com testes de regressao do login.
