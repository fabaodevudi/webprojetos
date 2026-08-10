# Testes — WebProjetos

## 1. Objetivo

Este documento explica a estratégia de testes do WebProjetos.

O foco principal da suíte é proteger as regras de negócio do módulo `webprojetos_modelo`, especialmente:

- status do projeto;
- validações de datas e orçamento;
- gerente responsável;
- equipe de membros;
- limite de alocação;
- cálculo de risco;
- resumo de portfólio;
- contrato de consulta do DAO;
- normalização de membros vindos da API externa.

Em uma frase:

> Os testes priorizam a camada de negócio porque é nela que ficam as decisões críticas do projeto, sem depender de JSF, Tomcat, banco real ou API externa.

## 2. Onde Estão os Testes

Os testes estão no módulo:

```text
webprojetos_modelo/src/test/java
```

Arquivos principais:

```text
br/com/prova/webprojetos/servico/projeto/ProjetoASTest.java
br/com/prova/webprojetos/servico/projeto/CalculadoraRiscoProjetoTest.java
br/com/prova/webprojetos/servico/membro/MembroMapperTest.java
br/com/prova/persistencia/hibernate/projeto/ProjetoDAOTest.java
```

Há também uma classe auxiliar para compatibilidade de teste:

```text
org/hibernate/exception/NestableRuntimeException.java
```

## 3. Quantidade Atual

A suíte atual do módulo `webprojetos_modelo` possui 50 testes:

| Classe | Quantidade | Papel |
| --- | ---: | --- |
| `ProjetoASTest` | 39 | Regras principais de projeto |
| `CalculadoraRiscoProjetoTest` | 7 | Cálculo puro de risco |
| `MembroMapperTest` | 2 | Normalização de atribuição externa |
| `ProjetoDAOTest` | 2 | Contrato da HQL de alocação |

Essa distribuição é intencional: a maior parte dos testes está na classe que concentra as regras de negócio.

## 4. Como Executar

Antes de executar, o Nexus local precisa estar preparado:

```bash
bash infra/nexus/bootstrap-nexus.sh
```

Executar a suíte do modelo:

```bash
mvn -s infra/nexus/.generated/settings.xml \
    -f webprojetos_modelo/pom.xml \
    clean test
```

Executar testes e JaCoCo:

```bash
mvn -s infra/nexus/.generated/settings.xml \
    -f webprojetos_modelo/pom.xml \
    clean verify
```

Fluxo completo equivalente ao CI:

```bash
mvn -s infra/nexus/.generated/settings.xml -f webprojetos_comuns/pom.xml clean install -DskipTests
mvn -s infra/nexus/.generated/settings.xml -f webprojetos_modelo/pom.xml clean install
mvn -s infra/nexus/.generated/settings.xml -f webprojetos/pom.xml clean package -DskipTests
```

## 5. Estratégia Geral

O projeto usa testes rápidos e focados.

O objetivo não é subir toda a aplicação jCompany para cada cenário. O objetivo é validar a regra onde ela está implementada.

Camadas testadas:

```text
ProjetoAS
        |
        +-- regras de negócio
        +-- fake de MembroGateway
        +-- fake de contagens do DAO

CalculadoraRiscoProjeto
        |
        +-- cálculo puro

MembroMapper
        |
        +-- conversão de DTO externo

ProjetoDAO
        |
        +-- contrato da HQL por proxy
```

O desenho evita dependências desnecessárias:

- sem Tomcat;
- sem JSF;
- sem WireMock;
- sem PostgreSQL real;
- sem HTTP;
- sem container.

Isso deixa a suíte mais rápida, estável e adequada ao CI.

## 6. Testes de `ProjetoAS`

Arquivo:

```text
webprojetos_modelo/src/test/java/br/com/prova/webprojetos/servico/projeto/ProjetoASTest.java
```

`ProjetoAS` é a classe central da regra de projeto.

Os testes cobrem:

- status inicial `EM_ANALISE`;
- transições válidas e inválidas;
- bloqueio de exclusão por status;
- orçamento maior que zero;
- previsão de término posterior ao início;
- data real obrigatória para projeto encerrado;
- data real posterior ao início;
- cálculo e atualização do risco;
- equipe com funcionário ativo;
- lista de membros nula ou vazia;
- limite máximo de 10 membros;
- detalhe marcado para exclusão;
- membro duplicado;
- detalhe sem membro;
- membro sem ID;
- membro inexistente na API;
- falha de API;
- membro sem papel;
- membro com atribuição diferente de `FUNCIONARIO`;
- membro inativo;
- membro já alocado em três projetos ativos;
- gerente obrigatório;
- gerente sem ID;
- gerente com atribuição diferente de `GERENTE`;
- gerente inativo;
- falha de API ao validar gerente;
- gerente separado da equipe;
- projeto completo com gerente e equipe;
- resumo de portfólio;
- média de duração de projetos encerrados.

O teste mais importante de regressão é:

```text
deveValidarProjetoCompletoComGerenteEEquipe
```

Ele protege a correção da contradição entre gerente e equipe:

```text
gerenteResponsavel -> GERENTE
membros[]          -> FUNCIONARIO
```

## 7. Fake de Gateway

Os testes de `ProjetoAS` não chamam a API real.

Eles usam um fake interno:

```text
FakeMembroGateway implements MembroGateway
```

Papel:

- registrar membros por ID;
- simular atribuição `FUNCIONARIO`;
- simular atribuição `GERENTE`;
- simular membro não encontrado;
- simular indisponibilidade da API.

Fluxo:

```text
ProjetoASTest
        |
        v
FakeProjetoAS
        |
        v
setMembroGateway(FakeMembroGateway)
        |
        v
ProjetoAS valida regra sem rede
```

Benefício:

> A regra é testada contra o contrato `MembroGateway`, não contra HTTP. Isso reduz fragilidade e permite criar cenários de erro com precisão.

## 8. Fake de DAO e Consultas

`ProjetoAS` precisa saber quantos projetos ativos um membro já possui.

Em produção, isso vem de:

```text
ProjetoDAO.contaProjetosAtivosPorMembro(...)
```

Nos testes de `ProjetoAS`, esse ponto é substituído por fake:

```text
registrarProjetosAtivos(membroId, total)
```

Assim é possível testar a decisão de negócio:

```text
0, 1 ou 2 projetos ativos -> nova alocação permitida
3 projetos ativos         -> nova alocação bloqueada
```

O teste do AS não precisa subir banco para provar essa regra.

## 9. Testes da Calculadora de Risco

Arquivo:

```text
webprojetos_modelo/src/test/java/br/com/prova/webprojetos/servico/projeto/CalculadoraRiscoProjetoTest.java
```

A calculadora é uma regra pura.

Ela testa:

- risco baixo;
- risco médio por prazo;
- risco médio por orçamento;
- risco alto por orçamento;
- risco alto por prazo;
- orçamento zero;
- previsão anterior ao início.

Exemplos de regra:

```text
até R$ 100.000 e até 3 meses -> BAIXO
acima de R$ 100.000 ou acima de 3 meses -> MEDIO
acima de R$ 500.000 ou acima de 6 meses -> ALTO
```

Por ser cálculo puro, esse teste não depende de jCompany, Hibernate ou API externa.

## 10. Testes do `MembroMapper`

Arquivo:

```text
webprojetos_modelo/src/test/java/br/com/prova/webprojetos/servico/membro/MembroMapperTest.java
```

O mapper normaliza a atribuição recebida pela API externa.

Cenários:

- atribuição nula ou vazia vira `FUNCIONARIO`;
- atribuição com letras minúsculas ou espaços é normalizada;
- `gerente` vira `GERENTE`;
- ` funcionario ` vira `FUNCIONARIO`.

Esses testes protegem a entrada da integração, evitando que pequenas diferenças de texto da API quebrem a regra.

## 11. Testes do `ProjetoDAO`

Arquivo:

```text
webprojetos_modelo/src/test/java/br/com/prova/persistencia/hibernate/projeto/ProjetoDAOTest.java
```

Esse teste valida o contrato da HQL usada para contar projetos ativos por membro.

Ele verifica que a consulta:

- usa `count(distinct pm.projeto.id)`;
- filtra por `pm.membro.id`;
- exclui projetos `ENCERRADO`;
- exclui projetos `CANCELADO`;
- exclui o projeto atual durante edição;
- não adiciona filtro de projeto atual quando o ID não é informado;
- envia os parâmetros corretos ao Hibernate.

Importante:

> Este não é um teste de integração com PostgreSQL real. Ele usa proxies de `Session` e `Query` para capturar HQL e parâmetros. Ele valida o contrato da consulta, não o plano de execução nem a compatibilidade completa com banco real.

Essa distinção é importante para entrevista.

## 12. JaCoCo

O JaCoCo está configurado em:

```text
webprojetos_modelo/pom.xml
```

Plugin:

```text
org.jacoco:jacoco-maven-plugin:0.8.11
```

O papel dele no projeto é criar uma evidência objetiva de que as classes centrais de regra foram realmente exercitadas pela suíte automatizada.

Ele não substitui análise de qualidade, mas impede um problema comum em legado:

```text
"tem teste no projeto"
        |
        v
mas a classe principal de regra quase não é executada
```

No WebProjetos, o JaCoCo é usado como gate de cobertura no módulo `webprojetos_modelo`, justamente onde ficam as regras de negócio.

### 12.1 Como o JaCoCo roda no Maven

O plugin possui duas etapas importantes:

```text
prepare-agent
        |
        v
instrumenta a execução dos testes
        |
        v
testes JUnit rodam normalmente
        |
        v
check na fase verify
        |
        v
build passa ou falha conforme o gate
```

Na prática:

```bash
mvn -s infra/nexus/.generated/settings.xml \
    -f webprojetos_modelo/pom.xml \
    clean test
```

roda os testes.

Já:

```bash
mvn -s infra/nexus/.generated/settings.xml \
    -f webprojetos_modelo/pom.xml \
    clean verify
```

roda os testes e executa o `jacoco:check`.

No CI, o comando usado é:

```bash
mvn -s infra/nexus/.generated/settings.xml -f webprojetos_modelo/pom.xml clean install
```

Como `install` passa pela fase `verify`, o JaCoCo também é executado.

### 12.2 Classes Avaliadas

Classes avaliadas pelo gate:

```text
br.com.prova.webprojetos.servico.projeto.ProjetoAS
br.com.prova.webprojetos.servico.projeto.CalculadoraRiscoProjeto
```

Essas duas classes foram escolhidas porque representam o núcleo mais testável e mais crítico da regra:

| Classe | Por que entra no gate |
| --- | --- |
| `ProjetoAS` | Concentra validações de status, datas, orçamento, gerente, equipe, alocação e portfólio |
| `CalculadoraRiscoProjeto` | Contém o algoritmo puro de classificação de risco |

O critério não foi medir tudo indiscriminadamente. Foi medir o que tem maior valor de negócio e menor dependência de infraestrutura.

### 12.3 Regra de Cobertura

Critério:

```text
LINE COVEREDRATIO >= 0.70
```

Isso significa que cada classe incluída na regra precisa ter pelo menos 70% de cobertura de linhas.

Leitura prática:

```text
ProjetoAS
        |
        v
precisa atingir no mínimo 70% de linhas cobertas

CalculadoraRiscoProjeto
        |
        v
precisa atingir no mínimo 70% de linhas cobertas
```

Se uma dessas classes cair abaixo do mínimo, o build falha.

Essa decisão transforma cobertura em critério de aceite automatizado, não apenas relatório visual.

### 12.4 Classes Excluídas

Classes excluídas do gate:

```text
MembroService
ProjetoManager
AppFacadeImpl
MembroRestGateway
```

Motivo:

- `ProjetoAS` e `CalculadoraRiscoProjeto` concentram regra testável;
- `MembroRestGateway` fala HTTP e deve ser validado por outro tipo de teste;
- `ProjetoManager` e `AppFacadeImpl` dependem mais fortemente do ciclo jCompany;
- `MembroService` coordena integração e persistência, exigindo teste mais próximo de integração.

Ponto importante:

> `ProjetoAS` está incluído no gate. Isso evita cobertura meramente cosmética, porque a classe central de regra realmente entra na validação.

### 12.5 Por Que Não Medir Tudo

Em projetos legados, medir cobertura de todo o código sem critério pode gerar ruído.

Algumas classes exigem ambiente mais pesado:

- container jCompany;
- Facade do framework;
- JNDI;
- Hibernate real;
- Tomcat;
- HTTP;
- WireMock;
- banco de dados.

Forçar cobertura unitária nessas classes pode levar a testes frágeis ou artificiais.

A estratégia adotada foi:

```text
Regra pura ou quase pura
        |
        v
entra no gate de JaCoCo

Infraestrutura / framework / HTTP
        |
        v
fica fora do gate unitário
        |
        v
deve ser coberta por testes de integração ou smoke tests futuros
```

Essa separação é importante para não transformar cobertura em incentivo ruim.

### 12.6 O Que o JaCoCo Mede

O JaCoCo mede execução de código durante os testes.

No projeto, o gate usa:

```text
counter = LINE
value   = COVEREDRATIO
```

Ou seja, ele mede a proporção de linhas executadas.

Ele não mede automaticamente:

- se o cenário testado faz sentido;
- se asserções são fortes;
- se a regra de negócio está correta;
- se há bug de concorrência;
- se a query performa bem no PostgreSQL;
- se a tela JSF funciona;
- se a API externa está disponível.

Por isso, a leitura correta é:

> JaCoCo prova que os testes exercitam uma parte mínima do código configurado. A qualidade vem da combinação entre cobertura e cenários relevantes.

### 12.7 Por Que `ProjetoAS` no Gate é Importante

`ProjetoAS` é a classe onde ficam regras como:

- status inicial;
- transição de status;
- exclusão por status;
- datas;
- orçamento;
- equipe obrigatória;
- limite de 1 a 10 membros;
- duplicidade;
- validação de funcionário;
- limite de três projetos ativos;
- gerente obrigatório;
- validação de gerente;
- cálculo de risco;
- resumo de portfólio.

Se essa classe ficasse fora do gate, o projeto poderia passar no CI mesmo com baixa cobertura sobre a regra central.

O ponto forte para entrevista:

> O JaCoCo não está ali só para gerar badge ou número bonito. Ele foi configurado para avaliar `ProjetoAS`, que é a classe principal de regra de negócio.

### 12.8 Por Que `CalculadoraRiscoProjeto` no Gate é Importante

A calculadora contém uma regra pura e determinística.

Ela é boa candidata a gate porque:

- não depende de jCompany;
- não depende de banco;
- não depende de API;
- possui entradas e saídas claras;
- tem fronteiras fáceis de testar;
- tem impacto direto no valor exibido ao usuário.

Cenários cobertos:

```text
baixo risco
médio por orçamento
médio por prazo
alto por orçamento
alto por prazo
entrada inválida
datas inválidas
```

Se a regra de risco mudar, os testes e o gate ajudam a detectar regressão.

### 12.9 Como Explicar o Gate de 70%

O mínimo de 70% foi escolhido como um ponto pragmático.

Ele é alto o bastante para impedir que a classe central fique praticamente sem teste, mas não tenta fingir que cobertura de linha é garantia absoluta.

Defesa:

> Eu usei 70% como gate inicial porque o projeto é legado e precisava de uma barreira objetiva sem forçar testes artificiais. O foco foi cobrir os cenários de maior risco em `ProjetoAS` e na calculadora. Em uma evolução, eu aumentaria o gate gradualmente conforme adicionasse testes de integração e removesse acoplamentos do legado.

O mais importante não é o número isolado. É a combinação:

```text
gate mínimo
        +
cenários de regra relevantes
        +
CI executando em ambiente limpo
```

### 12.10 Como o Build Falha

Quando a cobertura fica abaixo do mínimo, a fase `verify` falha.

Efeito:

```text
mvn clean install
        |
        v
testes rodam
        |
        v
jacoco:check executa
        |
        v
cobertura abaixo de 70%
        |
        v
build falha
        |
        v
WAR não deve ser tratado como validado
```

No GitHub Actions, isso impede que o pipeline conclua com sucesso e evita publicar um artifact como se a regra estivesse validada.

### 12.11 Como Defender em Entrevista

Resposta curta:

> O JaCoCo está configurado no módulo de modelo para medir as classes centrais de regra: `ProjetoAS` e `CalculadoraRiscoProjeto`. O gate exige pelo menos 70% de cobertura de linha. Isso não prova qualidade sozinho, mas impede que a regra principal fique sem teste e faz o CI falhar se a cobertura cair.

Resposta mais completa:

> Eu usei JaCoCo como mecanismo de controle, não como métrica cosmética. Em vez de medir indiscriminadamente classes acopladas ao jCompany, foquei nas classes mais importantes e testáveis: `ProjetoAS`, onde estão as validações de negócio, e `CalculadoraRiscoProjeto`, onde está o cálculo puro de risco. O CI executa `clean install`, passa pela fase `verify` e aplica o gate. Se a cobertura mínima cair, o build falha antes de gerar o WAR como entrega confiável.

### 12.12 Limites do JaCoCo no Projeto

Mesmo com JaCoCo, ainda podem existir bugs em:

- HTML/JSF;
- JavaScript de popup;
- exclusão de detalhe;
- configuração JNDI;
- deploy no Tomcat;
- SQL executado contra PostgreSQL real;
- latência ou indisponibilidade da API externa;
- concorrência no limite de alocações.

Por isso, os próximos passos de teste não são “aumentar cobertura por aumentar”. O caminho melhor é complementar o gate com:

- teste de integração de DAO com PostgreSQL;
- teste de adapter com WireMock;
- smoke test HTTP no Tomcat;
- teste de interface para fluxo mestre-detalhe;
- validação de deploy.

### 12.13 Frase Final Sobre JaCoCo

> JaCoCo não garante que o sistema está correto. Ele garante que uma parte configurada do código foi exercitada pelos testes. No WebProjetos, eu usei esse gate onde ele tem mais valor: nas regras de negócio. Para o restante, o caminho correto é complementar com testes de integração e smoke tests.

## 13. GitHub Actions

O CI executa os testes no módulo de modelo.

Arquivo:

```text
.github/workflows/ci.yml
```

Etapa relevante:

```bash
mvn -s infra/nexus/.generated/settings.xml -f webprojetos_modelo/pom.xml clean install
```

Essa etapa faz:

```text
compilação
        |
        v
testes JUnit
        |
        v
JaCoCo check
        |
        v
install do módulo para o build web
```

Por isso o CI não apenas compila. Ele valida regras e cobertura antes de gerar o WAR.

## 14. Por Que Testar a Regra Fora da Tela

A tela jCompany é importante, mas é cara para testar automaticamente.

Se a regra estivesse na Action/XHTML, os testes dependeriam de:

- JSF;
- estado conversacional;
- postback;
- componentes Trinidad;
- Tomcat;
- HTML gerado;
- scripts do jCompany.

Ao manter regra em `ProjetoAS`, os testes ficam:

- mais rápidos;
- mais legíveis;
- mais estáveis;
- mais fáceis de rodar no CI;
- menos acoplados à interface.

Frase para entrevista:

> A tela guia o usuário, mas a regra real precisa estar testável fora da tela. Por isso as validações críticas estão no `ProjetoAS` e são exercitadas com fake de Gateway e fake de DAO.

## 15. Regressões Protegidas

Principais bugs ou riscos protegidos:

| Risco | Teste/Grupo |
| --- | --- |
| Pular etapa de status | Transição de status no `ProjetoASTest` |
| Excluir projeto em estado proibido | Exclusão no `ProjetoASTest` |
| Gravar orçamento inválido | Dados básicos no `ProjetoASTest` |
| Gravar datas incoerentes | Dados básicos no `ProjetoASTest` |
| Gerente tratado como funcionário | Teste combinado gerente/equipe |
| Equipe aceitar gerente | Validação de `FUNCIONARIO` |
| Projeto sem equipe | Limite mínimo de membros |
| Projeto com 11 membros | Limite máximo de membros |
| Mesmo membro duas vezes | Duplicidade |
| Membro sem papel | Papel obrigatório |
| API externa fora | Falha de API no fake |
| Membro em três projetos ativos | Limite de alocação |
| Risco calculado errado | `CalculadoraRiscoProjetoTest` |
| Atribuição externa mal normalizada | `MembroMapperTest` |
| HQL contar projeto encerrado/cancelado | `ProjetoDAOTest` |

## 16. Limites da Suíte Atual

A suíte atual é forte para regra de negócio, mas não cobre tudo.

Não há ainda:

- teste automatizado de interface JSF;
- teste Selenium/Playwright;
- teste de integração real com PostgreSQL;
- teste de integração com WireMock no CI;
- smoke test HTTP subindo Tomcat no GitHub Actions;
- teste de deploy;
- teste de performance da HQL com massa real.

Esses pontos são evolução natural.

Não devem ser apresentados como já implementados.

## 17. Evoluções Recomendadas

Próximos testes úteis:

1. Teste de integração com PostgreSQL real para `ProjetoDAO`.
2. Smoke test com Docker Compose no CI.
3. Teste HTTP simples para `/webprojetos/soa/app/ping`.
4. Teste WireMock para `MembroRestGateway`.
5. Teste de interface para cadastro de projeto com gerente e equipe.
6. Teste de exclusão de detalhe sem excluir mestre.
7. Teste de reabertura do projeto preservando nomes auxiliares.

Ordem recomendada:

```text
Regra atual
        |
        v
DAO com PostgreSQL real
        |
        v
WireMock + adapter HTTP
        |
        v
Smoke test Tomcat
        |
        v
Interface JSF
```

Essa ordem expande cobertura sem começar pela parte mais instável do legado.

## 18. Perguntas de Entrevista

### Quantos testes existem?

> No módulo de modelo, a suíte atual tem 50 testes: 39 em `ProjetoAS`, 7 na calculadora de risco, 2 no mapper de membros e 2 no contrato do DAO.

### Qual é o teste mais importante?

> O teste combinado de gerente e equipe, porque ele protege a correção da contradição em que o gerente precisava ser `GERENTE`, mas também era tratado como membro `FUNCIONARIO`.

### Por que usar fake em vez de WireMock nos testes do AS?

> Porque o AS testa regra de negócio. O fake permite simular membros, atribuições e falhas sem rede. WireMock é mais adequado para teste do adapter HTTP ou integração.

### O teste do DAO usa banco real?

> Não. Ele valida o contrato da HQL e os parâmetros por proxies de Hibernate. Um próximo passo seria complementar com PostgreSQL real para validar comportamento contra banco.

### O JaCoCo prova qualidade?

> Não sozinho. Ele prova cobertura mínima de linhas nas classes configuradas. A qualidade vem dos cenários escolhidos, especialmente os testes de regra combinada.

### Por que o módulo web não roda testes?

> O módulo web concentra JSF/jCompany e empacotamento. No estado atual, a validação automatizada mais valiosa está no modelo, onde ficam as regras. Testes web automatizados são uma evolução planejada.

## 19. Frase Final Para Apresentação

> A estratégia de testes prioriza a regra de negócio em vez da tela. `ProjetoAS` é testado com fake de Gateway e fake de contagens do DAO, a calculadora de risco é testada como regra pura, o mapper protege a integração externa e o DAO tem teste de contrato da HQL. O GitHub Actions executa essa suíte, aplica JaCoCo em `ProjetoAS` e `CalculadoraRiscoProjeto` e só depois gera o WAR.

## 20. Resumo Visual

```text
ProjetoASTest
        |
        +-- regras de projeto
        +-- fake MembroGateway
        +-- fake contagem DAO

CalculadoraRiscoProjetoTest
        |
        +-- regra pura de risco

MembroMapperTest
        |
        +-- normalização da API externa

ProjetoDAOTest
        |
        +-- contrato HQL e parâmetros

GitHub Actions
        |
        +-- roda testes
        +-- valida JaCoCo
        +-- gera WAR
```

O resultado é uma suíte enxuta, rápida e alinhada ao risco principal do projeto: garantir que as regras centrais continuem corretas enquanto a aplicação jCompany evolui.
