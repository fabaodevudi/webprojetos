# WebProjetos - jCompany 5.5.6 (PostgreSQL)

Sistema de gestão de projetos implementado sobre jCompany 5.5.6, JSF 1.2, Trinidad, Struts/Seam, Hibernate 3 e Tomcat 7 com Java 8.
Este projeto foi modernizado e portado para **PostgreSQL**, ganhando testes unitários, integração com Mock e API RESTful nativa.

## 🚀 Como Subir o Ambiente (Docker)

Na raiz do projeto (`Code Group`), suba a infraestrutura do banco de dados e do mock de membros:

```bash
cd "Code Group/docker"
docker compose up -d --force-recreate
```

O compose subirá:
- `jcompany-db`: PostgreSQL 12 na porta local `5432` (schema `public`, database `jcompany`).
- `jcompany-tomcat`: Tomcat 7 na porta local `8080`.
- `jcompany-membro-mock`: WireMock (Membros Externos) na porta local `8081`.

### Banco de Dados
A migração para PostgreSQL já está configurada. Os schemas podem ser consultados em:
- `webprojetos_modelo/src/main/database/001_schema_postgresql.sql`

## 🛠️ Como Compilar e Testar

O projeto conta com cobertura de Testes Unitários (Jacoco) validando regras de negócio e cálculo de riscos.

Para rodar o build completo, execute o Maven na pasta do projeto:

```bash
cd "Code Group/Ibrowse/Jcompany/webprojetos"
mvn clean verify -f projeto-pom.xml
```

Este comando fará:
1. Compilação do código (`compile`).
2. Execução da Suíte de Testes Unitários.
3. Checagem de cobertura do Jacoco (mínimo de 70% nas classes de negócio).
4. Geração do empacotamento (`.war`).

## 🌐 Endpoints REST e Documentação (Swagger Equivalent)

A API RESTFoi desenvolvida com JAX-RS / RESTEasy, mapeada em `/webprojetos/soa/*`.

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

## 🖥️ Acesso Web (JSF)

Acesse a interface administrativa (sistema monolítico) via navegador:
- **URL:** `http://localhost:8080/webprojetos/`
- **Credenciais de Desenvolvimento:** `admin` / `admin`

Caso queira limpar os caches temporários do Tomcat antes de rodar o projeto, apague a pasta `webprojetos` na raiz.
