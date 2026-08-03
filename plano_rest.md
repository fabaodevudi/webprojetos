# Plano REST - WebProjetos no Tomcat

## Estado validado em 2026-08-03

- O Tomcat sobe a aplicacao `webprojetos`.
- O login programatico funciona e o caso de uso `Cadastro de Projetos` abre em `/webprojetos/f/n/projetosmdt`.
- O RESTEasy 2.3.6 esta ativo em `/webprojetos/soa/*`.
- O endpoint `/webprojetos/soa/app/ping` responde `200 OK`.
- O endpoint `/webprojetos/soa/app/portfolio` responde `200 OK` usando `IAppFacade.recuperarPortfolio()`.

## Causa raiz corrigida

O REST falhava ao acessar a fachada do jCompany porque o WAR estava usando `hibernate-core:3.6.10.Final`, mas o jCompany 5.5.6 espera classes antigas do Hibernate, como `org.hibernate.exception.NestableRuntimeException` e `org.hibernate.cfg.AnnotationConfiguration`.

A correcao aplicada foi alinhar o WAR com a pilha antiga:

- `hibernate-core:3.3.0.SP1`
- `hibernate-annotations:3.2.0.ga`
- `hibernate-commons-annotations:3.0.0.ga`
- RESTEasy 2.3.6 registrado manualmente no `web.xml`
- `PlcMasterFilter` tambem mapeado para `/soa/*`

## Decisao tecnica

Nao usar `@SPlcControle` ou controladores REST automaticos do jCompany para esta entrega. No projeto atual, essa rota trouxe classes/assinaturas inconsistentes e quebrou a compilacao.

Usar recursos JAX-RS explicitos, pequenos e controlados, registrados via `resteasy.resources` no `web.xml`.

## Ordem de implementacao

1. Manter `/soa/app/ping` como prova de vida do REST.
2. Manter `/soa/app/portfolio` como primeiro endpoint real, ja validado.
3. Criar `MembroResource` em `/soa/membro` chamando `MembroService`.
4. Mapear erros de membro diretamente no resource:
   - `MembroNaoEncontradoException` para HTTP 404.
   - `ServicoMembroIndisponivelException` para HTTP 503.
   - `MembroIntegracaoException` para HTTP 502 ou 503, conforme a causa.
5. Atualizar `docs/openapi.yaml` para refletir os paths reais:
   - servidor `/webprojetos/soa`
   - `/app/ping`
   - `/app/portfolio`
   - `/membro`
   - `/membro/{idExterno}`
6. Retestar sempre nesta sequencia:
   - `mvn clean package -Dmaven.test.skip=true -f Code\ Group/Ibrowse/Jcompany/webprojetos/projeto-pom.xml`
   - recriar Tomcat com `docker compose up -d --force-recreate tomcat`
   - `GET /webprojetos/soa/app/ping`
   - `GET /webprojetos/soa/app/portfolio`
   - login e abertura de `/webprojetos/f/n/projetosmdt`
   - endpoints novos de membro

## Fora do escopo imediato

- REST generico automatico de CRUD de projetos.
- Reativacao de security-constraints para `/soa/*`.
- Substituicao do fluxo JSF/jSecurity.
- Troca estrutural do container Tomcat.

Esses pontos so devem entrar depois que os endpoints manuais estiverem estaveis e com testes de regressao do login.
