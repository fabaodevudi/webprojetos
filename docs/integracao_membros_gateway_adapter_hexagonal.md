# Integração de Membros — Gateway, Adapter e Arquitetura Hexagonal

## 1. Objetivo

Este documento explica como o WebProjetos integra com o serviço externo de membros.

A integração foi desenhada para que a regra de negócio não dependa diretamente de HTTP, JSON, URL, WireMock ou qualquer detalhe de infraestrutura.

Em uma frase:

> O domínio consulta membros por uma porta (`MembroGateway`), e a implementação HTTP (`MembroRestGateway`) adapta essa porta para a API externa.

## 2. Problema Resolvido

O projeto precisa validar dados de membros durante a gravação:

- o gerente responsável existe?
- o gerente possui atribuição `GERENTE`?
- o gerente está ativo localmente?
- cada membro da equipe existe?
- cada membro da equipe possui atribuição `FUNCIONARIO`?
- a API externa está disponível?

Se a regra chamasse HTTP diretamente, `ProjetoAS` ficaria acoplado a:

- URL da API;
- códigos HTTP;
- formato JSON;
- biblioteca de serialização;
- timeouts;
- exceções de rede;
- WireMock no ambiente local.

Esse acoplamento dificultaria testes e espalharia detalhes de integração dentro da regra de negócio.

## 3. Leitura Hexagonal

Na Arquitetura Hexagonal, a aplicação fica no centro. As tecnologias externas ficam nas bordas.

```text
                    API externa de membros
                             ^
                             |
                    MembroRestGateway
                             ^
                             |
                         MembroGateway
                             ^
                             |
              ProjetoAS / MembroService / regra
```

Outra forma de visualizar:

```text
                  Fora da aplicação
                         |
                         v
              HTTP + JSON + WireMock/API real
                         |
                         v
              Adapter: MembroRestGateway
                         |
                         v
              Porta: MembroGateway
                         |
                         v
              Core: ProjetoAS / MembroService
```

O ponto mais importante:

```text
Regra conhece a porta.
Adapter conhece HTTP.
HTTP não entra na regra.
```

## 4. Porta de Saída: `MembroGateway`

Arquivo:

```text
webprojetos_comuns/src/main/java/br/com/prova/webprojetos/gateway/MembroGateway.java
```

Contrato:

```java
public interface MembroGateway {
    MembroRespostaDTO buscarPorIdExterno(Long idExterno)
        throws MembroNaoEncontradoException, ServicoMembroIndisponivelException;

    MembroRespostaDTO criar(MembroCriacaoDTO dto)
        throws MembroIntegracaoException;

    List<MembroRespostaDTO> listarTodos()
        throws ServicoMembroIndisponivelException;
}
```

Esse contrato representa uma porta de saída porque a aplicação usa essa interface para sair do core e consultar uma dependência externa.

Responsabilidades da porta:

- declarar as operações necessárias para o domínio;
- esconder o protocolo externo;
- expressar falhas de integração em exceções próprias;
- permitir substituição por fake nos testes;
- permitir trocar a implementação HTTP por outra tecnologia no futuro.

O contrato não fala em:

- `HttpURLConnection`;
- `GET`;
- `POST`;
- status `404`;
- JSON;
- WireMock;
- URL base.

Isso é intencional.

## 5. Adapter HTTP: `MembroRestGateway`

Arquivo:

```text
webprojetos_modelo/src/main/java/br/com/prova/webprojetos/gateway/MembroRestGateway.java
```

O adapter implementa a porta:

```java
public class MembroRestGateway implements MembroGateway
```

Responsabilidades:

- montar URLs;
- abrir conexão HTTP;
- configurar método `GET` ou `POST`;
- configurar `Accept` e `Content-Type`;
- aplicar timeouts;
- serializar `MembroCriacaoDTO` para JSON;
- desserializar JSON para `MembroRespostaDTO`;
- traduzir status HTTP para exceções da aplicação;
- fechar conexão no `finally`.

Exemplo de tradução:

```text
HTTP 404
        |
        v
MembroNaoEncontradoException
```

```text
HTTP diferente de 200/201 ou IOException
        |
        v
ServicoMembroIndisponivelException
```

Essa tradução é parte essencial do adapter. O restante da aplicação não precisa saber se o erro veio de HTTP 500, timeout ou falha de rede.

## 6. Por Que `HttpURLConnection`

O adapter usa `HttpURLConnection` e `json-lib`.

Essa escolha é coerente com o stack legado:

- Java 8;
- Tomcat 7;
- jCompany 5.5.6;
- dependências antigas;
- necessidade de baixo risco de compatibilidade.

Em um projeto novo, seria natural usar um client HTTP moderno. Neste projeto, a decisão foi preservar compatibilidade e evitar introduzir dependências modernas desnecessárias em uma aplicação jCompany.

Frase para entrevista:

> Eu não usei um client moderno só para parecer atual. Como o runtime é legado, mantive uma implementação simples e compatível no adapter. A modernização está na separação por contrato, não na biblioteca HTTP escolhida.

## 7. DTO de Integração

Arquivo:

```text
webprojetos_comuns/src/main/java/br/com/prova/webprojetos/dto/MembroRespostaDTO.java
```

Campos:

```text
id
nome
email
atribuicao
```

O DTO representa o dado recebido ou enviado pela integração.

Ele evita que a regra trabalhe diretamente com `JSONObject` ou estruturas de biblioteca externa.

Fluxo:

```text
JSON externo
        |
        v
MembroRestGateway
        |
        v
MembroRespostaDTO
        |
        v
ProjetoAS / MembroService
```

## 8. Mapper e Espelho Local

Arquivo:

```text
webprojetos_modelo/src/main/java/br/com/prova/webprojetos/servico/membro/MembroMapper.java
```

O `MembroMapper` converte o DTO externo para a entidade local `MembroEntity`.

Responsabilidades:

- copiar nome;
- copiar e-mail;
- marcar membro como ativo;
- normalizar atribuição externa;
- aplicar default seguro quando a atribuição vem vazia.

Fluxo de sincronização:

```text
API externa
        |
        v
MembroRespostaDTO
        |
        v
MembroMapper
        |
        v
MembroEntity local
        |
        v
MembroDAO
        |
        v
PostgreSQL
```

Isso cria um espelho local útil para a aplicação jCompany, sem transformar o banco local na fonte oficial do cadastro de membros.

## 9. `MembroService`

Arquivo:

```text
webprojetos_modelo/src/main/java/br/com/prova/webprojetos/servico/membro/MembroService.java
```

O `MembroService` coordena:

- chamada à API externa pelo `MembroGateway`;
- sincronização do espelho local por `MembroDAO`;
- conversão via `MembroMapper`.

Exemplos de operações:

```text
criarESincronizar
buscarESincronizarPorIdExterno
listarTodosESincronizar
```

Fluxo:

```text
MembroService
        |
        +-- MembroGateway -> API externa
        |
        +-- MembroMapper  -> transforma DTO em entidade
        |
        +-- MembroDAO     -> persiste espelho local
```

Esse serviço trata a API externa como fonte de verdade e mantém o banco local sincronizado para uso da aplicação.

## 10. Uso no `ProjetoAS`

Arquivo:

```text
webprojetos_modelo/src/main/java/br/com/prova/webprojetos/servico/projeto/ProjetoAS.java
```

O `ProjetoAS` usa o gateway para validar gerente e equipe.

Na equipe:

```text
validarMembros()
        |
        v
membroGateway.buscarPorIdExterno(membro.getId())
        |
        v
exige atribuição FUNCIONARIO
```

No gerente:

```text
validarGerenteResponsavel()
        |
        v
membroGateway.buscarPorIdExterno(gerente.getId())
        |
        v
exige atribuição GERENTE
```

O ganho arquitetural é que `ProjetoAS` decide regra de negócio, mas não implementa o protocolo de integração.

Separação:

```text
ProjetoAS decide:
    gerente precisa ser GERENTE
    equipe precisa ser FUNCIONARIO
    falha externa bloqueia gravação

MembroRestGateway decide:
    qual URL chamar
    qual método HTTP usar
    como parsear JSON
    como traduzir status HTTP
```

## 11. WireMock no Ambiente Local

No Docker, a API externa é simulada por WireMock.

Arquivos:

```text
docker/wiremock/mappings/
```

Container:

```text
jcompany-membro-mock
```

Porta local:

```text
http://localhost:8081
```

Dentro da rede Docker, o adapter usa a URL padrão:

```text
http://membro-mock:8080
```

Isso permite testar o comportamento da aplicação sem depender de um serviço real.

Importante:

> WireMock não substitui teste unitário. Ele ajuda no ambiente local e em testes de integração. Para regra de negócio, os testes usam fake do `MembroGateway`, evitando rede.

## 12. Testabilidade

Nos testes de `ProjetoAS`, a integração externa é substituída por fake.

Arquivo:

```text
webprojetos_modelo/src/test/java/br/com/prova/webprojetos/servico/projeto/ProjetoASTest.java
```

Ideia:

```text
ProjetoAS
        |
        v
MembroGateway
        |
        v
FakeMembroGateway
```

Benefícios:

- teste rápido;
- sem HTTP;
- sem WireMock;
- sem Docker;
- sem flutuação de rede;
- cenários de erro fáceis de simular;
- validação direta da regra.

Cenários que ficam simples de testar:

- membro inexistente;
- API indisponível;
- gerente com atribuição errada;
- funcionário com atribuição errada;
- membro ativo/inativo;
- gerente separado da equipe;
- equipe com duplicidade.

Essa é a principal vantagem prática de depender de uma interface.

## 13. DIP: Aplicação Parcial

O projeto aplica Dependency Inversion no ponto mais importante:

```text
ProjetoAS depende de MembroGateway
e não diretamente de MembroRestGateway
```

Também há setter:

```java
public void setMembroGateway(MembroGateway membroGateway)
```

Isso permite substituir a integração real por fake nos testes.

Ponto honesto:

> A composição default ainda instancia `new MembroRestGateway()` em alguns pontos, como `ProjetoAS` e `AppFacadeImpl`. Portanto, a inversão de dependência está aplicada no contrato e na testabilidade, mas ainda pode evoluir para injeção externa completa.

Como evolução, seria possível criar:

- factory central de gateways;
- configuração por ambiente;
- injeção pelo container;
- lookup controlado pelo jCompany;
- propriedade externa para URL base.

Frase defensável:

> Eu trataria como DIP parcial. A regra já opera por contrato e os testes conseguem trocar a implementação. O próximo passo seria retirar a composição concreta dos construtores e centralizar a criação do adapter.

## 14. Diferença Entre Gateway e Adapter

No projeto:

| Conceito | Classe | Responsabilidade |
| --- | --- | --- |
| Gateway / Porta | `MembroGateway` | Define o que a aplicação precisa da integração |
| Adapter | `MembroRestGateway` | Implementa a porta usando HTTP e JSON |
| DTO | `MembroRespostaDTO` | Carrega dados da integração |
| Mapper | `MembroMapper` | Converte DTO externo para entidade local |
| Serviço | `MembroService` | Coordena API externa e espelho local |
| Consumidor de regra | `ProjetoAS` | Usa a porta para validar gerente/equipe |

Resumo:

```text
Gateway é contrato.
Adapter é implementação.
DTO é transporte.
Mapper é conversão.
Service coordena caso de uso.
AS aplica regra.
```

## 15. Fluxo de Validação de Projeto

Durante a gravação:

```text
Usuário grava projeto
        |
        v
ProjetoManager.antesPersistencia()
        |
        v
ProjetoAS.validarMembros()
        |
        v
MembroGateway.buscarPorIdExterno()
        |
        v
MembroRestGateway chama API externa
        |
        v
MembroRespostaDTO
        |
        v
ProjetoAS valida FUNCIONARIO
```

Depois:

```text
ProjetoAS.validarGerenteResponsavel()
        |
        v
MembroGateway.buscarPorIdExterno()
        |
        v
MembroRestGateway chama API externa
        |
        v
MembroRespostaDTO
        |
        v
ProjetoAS valida GERENTE
```

Se a API falhar, a gravação é bloqueada com mensagem contextual. Isso é intencional: não é seguro persistir um projeto sem validar gerente e equipe contra a fonte externa.

## 16. Fluxo de Sincronização de Membros

Quando a aplicação consulta ou cria membros:

```text
REST interno / Facade
        |
        v
MembroService
        |
        v
MembroGateway
        |
        v
MembroRestGateway
        |
        v
API externa / WireMock
        |
        v
MembroRespostaDTO
        |
        v
MembroMapper
        |
        v
MembroDAO
        |
        v
MembroEntity local
```

Esse fluxo mantém o espelho local atualizado e permite que a tela jCompany trabalhe com entidades locais.

## 17. Por Que Não Chamar HTTP Direto na Action

Chamar a API diretamente na Action criaria problemas:

- regra ficaria na camada web;
- teste dependeria de JSF;
- falha externa ficaria misturada com navegação;
- código ficaria mais difícil de reaproveitar;
- seria mais fácil burlar regra fora da tela;
- a Action ficaria acoplada a HTTP e JSON.

O desenho atual mantém:

```text
Action
    adapta tela

Manager
    entra no hook do jCompany

AS
    aplica regra

Gateway
    define contrato externo

Adapter
    fala HTTP
```

## 18. O Que Foi Modernizado

Mesmo usando jCompany, a integração usa princípios modernos:

- porta de saída explícita;
- adapter separado;
- exceções de integração próprias;
- DTO de transporte;
- mapper para espelho local;
- testes com fake;
- WireMock para desenvolvimento;
- regra de negócio sem dependência direta de HTTP.

O que foi preservado:

- Java 8;
- Maven multi-módulo;
- jCompany;
- Facade/Manager/AS;
- Tomcat 7;
- compatibilidade com bibliotecas antigas.

Essa é a ideia central da modernização incremental.

## 19. Trade-offs

### Benefícios

- regra mais testável;
- menor acoplamento com HTTP;
- falhas externas traduzidas;
- integração substituível;
- WireMock facilita desenvolvimento local;
- arquitetura defensável em entrevista.

### Limites

- composição concreta ainda existe em alguns construtores;
- URL padrão está no adapter;
- não há retry/backoff;
- não há circuit breaker;
- não há cache controlado;
- não há observabilidade estruturada da chamada externa.

Para o desafio técnico, esses limites são aceitáveis. Para produção, seriam próximos passos naturais.

## 20. Evoluções Possíveis

Melhorias futuras:

- externalizar URL da API por ambiente;
- centralizar criação de `MembroGateway`;
- injetar gateway por container/factory;
- adicionar retry com política limitada;
- adicionar circuit breaker;
- registrar tempo de chamada e status da integração;
- diferenciar melhor erro funcional de erro técnico nas mensagens;
- criar contrato OpenAPI para o serviço externo;
- adicionar testes de integração com WireMock no CI;
- avaliar cache de membros com validade controlada.

## 21. Perguntas de Entrevista

### Por que usar Gateway?

> Para a regra depender de uma abstração e não de HTTP. O `ProjetoAS` precisa saber se o membro existe e qual é a atribuição. Ele não precisa saber URL, status code ou JSON.

### Qual é o Adapter?

> `MembroRestGateway`. Ele adapta o contrato `MembroGateway` para chamadas HTTP reais usando `HttpURLConnection` e JSON.

### Isso é Arquitetura Hexagonal completa?

> É uma aplicação pragmática de princípios hexagonais dentro de um legado jCompany. Existe uma porta de saída e um adapter externo. A inversão ainda pode evoluir porque parte da composição concreta permanece em construtores e Facade.

### Por que WireMock?

> Para simular a API externa no ambiente local, estabilizar desenvolvimento e permitir validar fluxos sem depender de serviço real.

### Por que não chamar a API direto no DAO?

> DAO é persistência. Chamar API externa no DAO misturaria banco, HTTP e regra de negócio. A integração pertence ao serviço/aplicação por meio do Gateway.

### Por que a API indisponível bloqueia a gravação?

> Porque gerente e equipe dependem da fonte externa para validar existência e atribuição. Persistir sem essa validação poderia gravar um projeto inválido.

### Onde aparece DIP?

> `ProjetoAS` trabalha com `MembroGateway`, e os testes substituem a implementação por fake. Eu apresentaria como DIP parcial porque a composição default ainda instancia o adapter concreto.

## 22. Frase Final Para Apresentação

> A integração de membros foi isolada por uma porta de saída chamada `MembroGateway`. A regra de projeto usa essa porta para validar gerente e equipe, enquanto `MembroRestGateway` é o adapter que conhece HTTP, JSON, timeouts e status code. Isso aproxima o projeto de uma arquitetura hexagonal dentro das limitações do jCompany: o centro aplica regra, a borda fala com infraestrutura, e os testes conseguem trocar a API real por fake.

## 23. Resumo Visual

```text
                          +---------------------+
                          | API externa/WireMock |
                          +----------^----------+
                                     |
                                     |
                          +----------+----------+
                          |  MembroRestGateway  |
                          |  Adapter HTTP/JSON  |
                          +----------^----------+
                                     |
                                     |
                          +----------+----------+
                          |    MembroGateway    |
                          |   Porta de saída    |
                          +----------^----------+
                                     |
                  +------------------+------------------+
                  |                                     |
        +---------+----------+              +-----------+----------+
        |     ProjetoAS      |              |     MembroService    |
        | regra gerente/equipe|             | sincronização local  |
        +---------+----------+              +-----------+----------+
                  |                                     |
                  v                                     v
          Validação do projeto                   MembroDAO/PostgreSQL
```

O desenho não reescreve o legado. Ele cria uma fronteira clara entre regra de negócio e integração externa, que é exatamente onde o projeto precisava reduzir acoplamento.
