# WebProjetos - jCompany 5.5.6 / PostgreSQL

Sistema de gestão de projetos implementado sobre jCompany 5.5.6, JSF 1.2, Trinidad, Struts/Seam, Hibernate 3 e Tomcat 7 com Java 8.
Este projeto foi modernizado e portado para **PostgreSQL**, com testes unitários, integração com WireMock e API REST via RESTEasy.

## Como Subir o Ambiente

Na raiz do projeto (`Code Group`), suba a infraestrutura do banco de dados e do mock de membros:

```bash
cd "Code Group/docker"
docker compose up -d --force-recreate
```

O compose subirá:

- `jcompany-db`: PostgreSQL 15 na porta local `5432`, database `webprojetos`, schema `public`.
- `jcompany-tomcat`: Tomcat 7 na porta local `8080`.
- `jcompany-membro-mock`: WireMock (Membros Externos) na porta local `8081`.

### Banco de Dados

A migração para PostgreSQL já está configurada. Os schemas podem ser consultados em:

- `webprojetos_modelo/src/main/database/001_schema_postgresql.sql`

## Build Completo com Nexus Local

Para uma máquina sem as dependências legadas no `~/.m2`, use o fluxo automatizado da raiz do repositório:

```bash
bash build-with-nexus-and-run.sh
```

Esse script sobe um Nexus local em `http://localhost:8082`, cria o repositório Maven `jcompany-releases`, publica os JARs legados versionados em `third-party/jars`, compila os módulos Maven e sobe o Docker da aplicação.

Detalhes da automação:

- `infra/nexus/README.md`
- `plano_dependencias_jcompany.md`

## Como Compilar e Testar

O projeto possui testes unitários para regras puras de domínio, especialmente transição de status, cálculo de risco e pontos isoláveis da validação de projeto.

Rode os testes dos módulos de regra:

```bash
cd "Code Group/Ibrowse/Jcompany/webprojetos_comuns"
mvn test

cd "../webprojetos_modelo"
mvn test
```

Para empacotar o WAR da aplicação web:

```bash
cd "Code Group/Ibrowse/Jcompany/webprojetos"
mvn clean package -DskipTests
```

Observação: o ambiente Docker monta `webprojetos/target/webprojetos-1.0.war` em `/usr/local/tomcat/webapps/webprojetos.war`.

## Status de Cobertura

O desafio pede 70%+ de cobertura das regras de negócio. O projeto já contém testes unitários relevantes, mas a cobertura total ainda deve ser ampliada principalmente para:

- validação de 1 a 10 membros por projeto;
- somente `FUNCIONARIO` no detalhe;
- gerente obrigatório e pertencente à equipe;
- limite de 3 projetos simultâneos;
- exclusão por status;
- filtros REST/popup de membros.

## Endpoints REST e Documentação

A API REST foi desenvolvida com JAX-RS / RESTEasy, mapeada em `/webprojetos/soa/*`.

A especificação OpenAPI equivalente está em:

- `docs/openapi.yaml`

### 1. Sistema & Health

- `GET /webprojetos/soa/app/ping`
  - **Retorno:** `200 OK` (String simples indicando que a API está no ar).

### 2. Portfolio de Projetos

- `GET /webprojetos/soa/app/portfolio`
  - **Descrição:** Retorna os indicadores do portfólio de projetos para o Dashboard, contendo totalizadores por status, orçamentos, média de dias e quantidade de membros alocados.
  - **Retorno (`200 OK`):**
    ```json
    {
      "quantidadePorStatus": { "EM_ANALISE": 5, "REALIZADO": 1 },
      "totalOrcadoPorStatus": { "EM_ANALISE": 150000.00 },
      "mediaDuracaoEncerradosEmDias": 45,
      "totalMembrosUnicosAlocados": 12
    }
    ```

### 3. Sincronização e Gestão de Membros

*Estes endpoints sincronizam em tempo real com a API Mock externa (Wiremock).*

- `GET /webprojetos/soa/membro`
  - **Descrição:** Consulta a API mock externa e sincroniza todos os membros para a base local do PostgreSQL.
  - **Retorno:** Lista em JSON de `MembroRespostaDTO`.

- `GET /webprojetos/soa/membro/{id}`
  - **Descrição:** Sincroniza um membro específico a partir do seu ID Externo.
  - **Retorno (`200 OK`):** Dados do membro.
  - **Retorno (`404 Not Found`):** Se o membro não existir na base externa.

- `POST /webprojetos/soa/membro`
  - **Descrição:** Cadastra um novo membro na base externa e espelha localmente.
  - **Corpo da Requisição (JSON):**
    ```json
    {
      "nome": "João Silva",
      "email": "joao@email.com"
    }
    ```
  - **Retorno (`201 Created`):** `MembroRespostaDTO` contendo o ID Externo gerado e a atribuição simulada.

## Acesso Web (JSF)

Acesse a interface administrativa (sistema monolítico) via navegador:

- **URL:** `http://localhost:8080/webprojetos/`
- **Credenciais de Desenvolvimento:** `admin` / `admin`

Telas principais:

- Projetos: `http://localhost:8080/webprojetos/f/n/projetosmdt`
- Cadastro tabular de membros: `http://localhost:8080/webprojetos/f/n/membrostab`
- Seleção de membros: `http://localhost:8080/webprojetos/f/n/membrossel`

Caso queira limpar os caches temporários do Tomcat antes de rodar o projeto, remova a pasta expandida `/usr/local/tomcat/webapps/webprojetos` dentro do container.
