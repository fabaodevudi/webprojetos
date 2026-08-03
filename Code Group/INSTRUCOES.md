# Instruções de Uso: Projeto Base Webprojetos (jCompany)

Este repositório contém o esqueleto limpo (skeleton) do projeto **Webprojetos**, estruturado em jCompany 5.5 e integrado a um ambiente Docker com **Oracle 11g XE** e **Tomcat 7**.

Toda a lógica de negócios e telas adicionais do sistema legado foram removidas, restando apenas a infraestrutura básica necessária para a autenticação e carregamento inicial do sistema.

---

## 1. Estrutura do Projeto

*   **`docker/`**: Pasta com o ambiente local de contêineres:
    *   `docker-compose.yml`: Definição dos serviços `db` (Oracle) e `tomcat` (Tomcat 7).
    *   `context.xml` e `tomcat-users.xml`: Configurações de JNDI e credenciais do Tomcat.
*   **`Ibrowse/Jcompany/`**: Código-fonte dos módulos Maven:
    *   `webprojetos`: Módulo da aplicação Web (contém Servlets, JSP/XHTML e arquivos WEB-INF).
    *   `webprojetos_comuns`: Módulo comum contendo classes de entidade base (`EmpresasEntity` e `SegUsuarioEntity`).
    *   `webprojetos_modelo`: Módulo de persistência e negócio contendo os DAOs e o Facade (`AppFacadeImpl`).

---

## 2. Lançamento do Ambiente Local

Para subir o banco de dados Oracle e o servidor Tomcat, execute dentro da pasta `docker/`:

```bash
docker compose up -d
```

---

## 3. Fluxo de Autenticação Disponível

O sistema já possui um fluxo de login integrado e funcional. Para testar o ambiente recém-criado, acesse o endereço no navegador:
*   **URL**: [http://localhost:8080/webprojetos/](http://localhost:8080/webprojetos/)
*   **Exercício**: `2026`
*   **Empresa**: Selecione `10 - PMU` (ou a empresa configurada)
*   **Usuário**: `1`
*   **Senha**: `admin`

---

## 4. Como Desenvolver do Zero

Para implementar seu teste técnico na arquitetura jCompany:

1.  **Criar Novas Entidades**:
    Adicione suas classes de entidade no módulo `webprojetos_comuns` sob o pacote `br.gov.mg.prova.webprojetos.entidade`.
2.  **Mapear as Entidades**:
    Adicione o elemento `<mapping class="sua.classe.Entidade" />` no arquivo `webprojetos_modelo/src/main/resources/hibernate.cfg.xml`.
3.  **Criar os DAOs**:
    Crie as classes de persistência específicas no módulo `webprojetos_modelo` sob o pacote `br.gov.mg.prova.persistencia.hibernate`.
4.  **Registrar no Facade**:
    Declare e implemente suas regras de negócio e consultas personalizadas na interface `IAppFacade` e na classe `AppFacadeImpl`.
5.  **Criar as Telas (JSP/XHTML)**:
    Crie as pastas de fluxos de telas sob `webprojetos/src/main/webapp/WEB-INF/fcls/` e as respectivas regras de navegação no `faces-config.xml`.

---

## 5. Compilação e Deploy Local

Para compilar o projeto e gerar o WAR atualizado mapeado no Tomcat, execute no módulo do projeto Maven:

```bash
mvn clean package -DskipTests
```
*O Tomcat fará o hot-deploy automático do arquivo WAR gerado na pasta `target/`.*
