# Desafio WebProjetos - Portfólio V2 (Legado jCompany)

## Introdução

Este projeto consiste na modernização e implementação de regras de negócio avançadas para um sistema de gestão de projetos (WebProjetos), desenvolvido sobre a arquitetura do framework legado **jCompany 5.5.6 (Java 5/6, JPA 1, Struts/JSF 1.2, Hibernate 3)**.

Todas as implementações respeitam as rígidas limitações e os hooks de arquitetura do framework, contornando seus problemas conhecidos através de soluções arquiteturais nativas (como injeção de dependência explícita usando getters com `PlcIocModeloUtil`, contorno de `ClassCastException` em coleções Master-Detail com `plcf:iteracao`, etc).

## O que foi desenvolvido

1. **Gestão de Projetos Avançada (`ProjetoEntity`, `ProjetoAS`)**
   - Regras de negócio complexas rodando de forma coesa (validação de orçamento, gerente responsável, máquina de estado).
   - Injeção das regras de negócio através do Application Service `ProjetoAS`, interceptando os eventos de lifecycle do jCompany (`antesPersistencia`, `antesExclusao`).
   - Bloqueios transacionais de exclusão para projetos nos estados Início, Em Andamento e Encerrado.
   
2. **Motor de Risco (`CalculadoraRiscoProjeto`)**
   - Separação de conceitos em Padrões de Projeto (Strategy/Calculation Engine).
   - Criação de Domain Objects imutáveis (`DadosRiscoProjeto`) para garantir que DTOs sejam _Thread-Safe_.
   - Abstração da lógica temporal usando estritamente `java.util.Calendar` (limitação explícita do ambiente sem Java 8).

3. **Integração de Membros (Anti-Corruption Layer e Espelho Local)**
   - Integração com uma "API Legada Externa" de membros controlada através do `MembroRestGateway` e seu contrato `MembroGateway`.
   - Política restrita e assíncrona: membros consultados de fora são espelhados localmente (`MembroEntity`) para a tabela `MEMBRO`, sendo utilizados puramente em modo _Read-Only_ para amarração (relational mapping) de Projetos.
   
4. **Resumo do Portfólio (APIs REST)**
   - Abertura de APIs legadas expondo endpoints via JAX-RS mapeadas pelo `web.xml` (segurança reforçada).
   - Cálculos nativos no PostgreSQL extraindo contagem, orçamento, media temporal em dias dos projetos encerrados e número de membros únicos envolvidos, devolvendo tudo em um payload simplificado (DTO `PortfolioResumoDTO`).
   - `ExceptionMappers` para retornar códigos HTTP adequados caso a API falhe (ex. HTTP 404 e 503).

5. **Ajuste Visões e Segurança (XHTML / `web.xml`)**
   - Criação das roles `ADMIN`, `GESTOR`, `USUARIO`.
   - Limitação de recursos REST para somente leitura e escrita.
   - Refatoração total do `<plcf:tabela>` (que causa crashes silenciosos ao deletar) para `<plcf:iteracao>`.
   
6. **Qualidade e Testes Unitários**
   - Validações configuradas usando JUnit 4.
   - Configuração de rastreabilidade (JaCoCo) nos módulos de núcleo e comuns (Exigindo mais de 70%).
   - Verificações de borda rigorosas de negócio.

## Decisões Técnicas de Contorno de Legado (Limitações Assumidas)
- **`@Version` Herdado:** Para evitar o crash nativo do Hibernate 3 + jCompany em entidades com herança, os campos `VS_VERSAO` de concorrência otimista não foram redeclarados. O `AppBaseEntity` dita as regras.
- **Coleções Master-Detail:** Devido à quebra nativa, toda manutenção de `ProjetoMembro` feita pelas telas migrou de Table UI elements para Iteration Layouts + Bootstrap Grid, permitindo o correto binding das exclusões pontuais.
- **Transação:** Todos os blocos transacionais não geridos por hooks do AS são controlados usando explicitamente a anotação padrão `@PlcTransacaoGravacao`.
- **Cálculo de Média de Tempo:** Foi padronizada em "Dias de Duração Média", porque uma regra baseada em "Média de meses completos" para projetos legados produz flutuações e indefinições bizarras durante anos bissextos. Usamos os dias contados por milissegundos divididos.

## Execução

1. Execute o script PostgreSQL em `src/main/database/001_schema_postgresql.sql`.
2. Garanta a criação das Sequences corretas.
3. Inicie o servidor JBOSS/Tomcat no perfil de Desenvolvimento.
4. Execute Maven `clean install` para verificar os testes e validações JaCoCo.

---

### Equipe responsável: 
Desafio implementado via Pair-Programming automatizado (Assistente AI & Desenvolvedor) - 2026.
