# Opinioes Sinceras sobre jCompany, Legado e Aprendizados

Este documento resume uma leitura opinativa sobre o trabalho com jCompany/WebProjetos e sobre o que essa experiencia ensina para entrevistas tecnicas.

## 1. Minha leitura geral

O jCompany nao deve ser julgado apenas com os olhos de hoje.

Comparado a frameworks modernos, ele parece pesado, rigido e pouco transparente. Mas, olhando para os anos 2000, ele fazia bastante sentido. Naquela epoca, desenvolver aplicacoes Java web corporativas era trabalhoso, cheio de XML, configuracao manual, padroes repetitivos, pouca automacao e varias decisoes arquiteturais que cada equipe precisava resolver sozinha.

O jCompany tentou empacotar uma resposta completa para esse problema: MVC2, JSF, persistencia, seguranca, CRUD, validacao, componentes visuais e convencoes de projeto.

Essa era uma proposta ambiciosa e, para sistemas administrativos grandes, tinha valor real.

## 2. jCompany nos anos 2000

Nos anos 2000, eu consideraria o jCompany uma escolha defensavel para sistemas corporativos CRUD.

Ele ajudava em pontos importantes:

- padronizar a estrutura dos projetos;
- reduzir codigo repetitivo;
- acelerar criacao de CRUDs;
- impor convencoes de pacotes, telas e camadas;
- integrar JSF, Hibernate, DAOs e seguranca;
- criar um jeito comum de trabalhar em equipes maiores.

Para orgaos publicos, fabricas de software e sistemas administrativos com muitas telas parecidas, isso era uma vantagem concreta.

A grande virtude do jCompany era entender que produtividade corporativa nao vem apenas de bibliotecas. Ela vem de convencao, fluxo pronto, exemplos, geracao, estrutura repetivel e padrao de equipe.

## 3. jCompany contra JSF nativo

Se a comparacao fosse entre jCompany e JSF nativo na epoca, para um sistema administrativo grande eu provavelmente escolheria jCompany.

JSF puro dava mais controle, mas exigia construir muita coisa na mao:

- navegacao;
- padrao de CRUD;
- mensagens;
- validacoes;
- integracao com persistencia;
- seguranca;
- componentes reutilizaveis;
- layout;
- convencoes internas.

O jCompany ja entregava uma opiniao pronta sobre tudo isso.

Eu escolheria jCompany quando:

- o sistema fosse majoritariamente CRUD;
- o prazo fosse importante;
- a equipe precisasse de padrao forte;
- houvesse muitas telas administrativas;
- o cliente aceitasse dependencia do framework.

Eu escolheria JSF nativo quando:

- a interface precisasse ser muito customizada;
- a equipe fosse pequena e experiente;
- controle arquitetural fosse mais importante que velocidade;
- houvesse preocupacao forte com independencia de framework.

Resumo: para produtividade corporativa na epoca, jCompany era atraente. Para liberdade tecnica, JSF nativo.

## 4. Onde o jCompany envelheceu mal

O jCompany envelheceu mal principalmente por causa do alto acoplamento e da quantidade de magica.

Problemas que ficam claros hoje:

- dependencia forte de convencoes antigas, como entidades `VO`;
- service locator pouco transparente;
- erros dificeis de diagnosticar;
- componentes JSF/Trinidad pesados;
- build fragil;
- dependencias proprietarias ou dificeis de recuperar;
- documentacao e comunidade paradas;
- forte acoplamento entre tela, entidade, DAO e framework;
- pouca clareza sobre o que acontece entre request, action, service e DAO.

Esses problemas nao sao apenas inconvenientes. Eles aumentam o custo de manutencao, dificultam onboarding, tornam testes mais dificeis e fazem pequenas mudancas virarem investigacoes longas.

## 5. O que o jCompany ensinou de valioso

Apesar dos problemas, ha varias ideias boas que continuam atuais.

### Convencao reduz custo

Quando todo caso de uso segue um padrao, o time ganha velocidade. Isso continua verdadeiro em Rails, Django, Laravel, Spring Boot, NestJS e em stacks internos bem desenhados.

O erro nao esta em ter convencao. O erro esta em ter convencao opaca, fragil e dificil de diagnosticar.

### CRUD corporativo precisa de padrao

Sistemas administrativos repetem muitos fluxos:

- pesquisar;
- listar;
- incluir;
- editar;
- excluir;
- validar;
- paginar;
- filtrar;
- mostrar mensagens;
- controlar acesso.

Vale a pena padronizar isso. Hoje eu faria com componentes reutilizaveis, templates, geradores, design system e servicos bem testados.

### Produtividade e arquitetura precisam andar juntas

O jCompany tentava acelerar entrega sem abandonar camadas. A ideia e boa.

O cuidado moderno e manter a regra de negocio em codigo limpo, testavel e menos dependente do framework.

### Framework precisa explicar seus erros

Uma abstracao so e boa se ajuda tambem quando algo quebra.

No jCompany, varios erros aparecem como consequencia indireta de convencoes internas. Isso ensina que frameworks e bibliotecas internas devem ter mensagens claras, logs bons e diagnostico direto.

### O dominio deve sobreviver ao framework

Essa talvez seja a maior licao.

Frameworks passam. Regra de negocio fica.

Se a regra esta presa em JSF, action, managed bean, renderer ou service locator, a manutencao fica cara. O ideal e manter o dominio e as regras em classes Java simples, testaveis e portaveis.

## 6. O que eu falaria em entrevista

Uma forma boa de explicar essa experiencia:

> Trabalhei em cima de um legado jCompany/Jaguar, originalmente WebCompras, e transformei a base em um novo projeto chamado WebProjetos. O maior desafio nao foi criar uma tela ou uma entidade, mas recuperar e estabilizar um ecossistema antigo: dependencias proprietarias, WAR legado, convencoes do framework, Docker, Tomcat, JSF/Trinidad e persistencia.

Outro ponto importante:

> A experiencia mostrou que o jCompany tinha uma proposta forte para a epoca: padronizar CRUD corporativo e acelerar desenvolvimento em um ambiente Java web que era bem mais manual. Ao mesmo tempo, tambem ficou claro o custo de longo prazo de frameworks muito acoplados e dependentes de convencoes opacas.

E uma conclusao madura:

> Eu nao descartaria o valor historico do jCompany. Ele resolvia problemas reais da epoca. Mas, em um projeto novo hoje, eu carregaria as boas ideias, como convencao, scaffolding e padronizacao, sem repetir o acoplamento forte e a magica dificil de diagnosticar.

## 7. Como eu posicionaria tecnicamente o trabalho

O trabalho feito no WebProjetos mostra algumas competencias importantes:

- leitura e estabilizacao de legado;
- recuperacao de build antigo;
- entendimento de classpath, WAR, Docker e Tomcat;
- diagnostico de framework legado;
- limpeza de dominio sem quebrar infraestrutura;
- criacao de nova funcionalidade respeitando convencoes antigas;
- integracao de UI moderna sem destruir o fluxo JSF;
- resolucao de persistencia via anotacoes do jCompany;
- validacao real no banco, nao apenas pela tela.

Isso e relevante em entrevista porque muitos sistemas reais nao comecam em projeto novo. Eles comecam em legado, com documentacao incompleta, build fragil e decisoes antigas que ainda precisam ser respeitadas.

## 8. Minha opiniao final

Para a epoca, o jCompany foi uma ferramenta interessante e ambiciosa.

Para hoje, eu nao escolheria jCompany para um projeto novo.

Mas eu levaria adiante algumas ideias:

- convencao acima de improviso;
- CRUD corporativo padronizado;
- geracao/scaffolding quando reduz repeticao;
- arquitetura de camadas;
- documentacao operacional clara;
- regra de negocio isolada e testavel;
- framework como acelerador, nao como prisao.

O principal aprendizado e este:

> Framework bom nao e o que esconde tudo. Framework bom e o que acelera o comum, deixa o importante claro e permite diagnosticar rapidamente quando algo sai do caminho esperado.

## 9. Frase curta para entrevista

Uma resposta curta e forte:

> O jCompany era uma boa resposta para o Java corporativo dos anos 2000: padronizava CRUD, camadas e produtividade em uma epoca de muita configuracao manual. Hoje eu nao o escolheria para projeto novo, mas carregaria suas boas ideias: convencao, scaffolding e padronizacao. O que eu evitaria e o acoplamento forte, a magica opaca e regra de negocio presa ao framework.
