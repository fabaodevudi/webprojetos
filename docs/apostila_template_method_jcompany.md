# Apostila — Template Method

## Do conceito ao uso no jCompany

## 1. Objetivo

Esta apostila explica o padrao de projeto **Template Method** de forma pratica, conectando:

- conceito teorico;
- exemplo Java simples;
- relacao com frameworks;
- uso no jCompany;
- aplicacao no WebProjetos.

A ideia e voce conseguir defender em entrevista por que usar hooks do jCompany e melhor do que chamar DAO direto da Action ou tentar controlar tudo manualmente.

## 2. Definicao Curta

**Template Method** e um padrao comportamental em que uma classe base define a estrutura de um algoritmo, mas permite que subclasses customizem alguns passos.

Em outras palavras:

```text
Classe base controla a ordem
Subclasse customiza pontos especificos
```

## 3. Problema Que O Padrao Resolve

Imagine que varias operacoes seguem sempre a mesma sequencia:

```text
1. Validar entrada
2. Preparar dados
3. Executar operacao principal
4. Registrar resultado
5. Retornar resposta
```

Se cada classe implementar tudo do zero, aparecem problemas:

- duplicacao;
- ordem inconsistente;
- validacoes esquecidas;
- comportamento comum espalhado;
- dificuldade de manutencao.

O Template Method resolve isso colocando a sequencia em uma classe base.

## 4. Ideia Central

```text
Classe abstrata
  |
  +-- metodo template: define a sequencia fixa
  |
  +-- metodos abstratos/hooks: pontos de customizacao
```

Exemplo visual:

```text
processar()
  |
  +-- validar()
  +-- antesExecutar()
  +-- executarOperacao()
  +-- depoisExecutar()
  +-- finalizar()
```

A subclasse nao decide a ordem. Ela apenas implementa partes.

## 5. Exemplo Java Simples

```java
public abstract class ImportadorArquivo {

    public final void importar(String caminho) {
        validarArquivo(caminho);
        abrirArquivo(caminho);
        lerConteudo();
        processarLinhas();
        fecharArquivo();
    }

    protected void validarArquivo(String caminho) {
        if (caminho == null || caminho.trim().isEmpty()) {
            throw new IllegalArgumentException("Arquivo obrigatorio");
        }
    }

    protected void abrirArquivo(String caminho) {
        System.out.println("Abrindo arquivo: " + caminho);
    }

    protected abstract void lerConteudo();

    protected abstract void processarLinhas();

    protected void fecharArquivo() {
        System.out.println("Fechando arquivo");
    }
}
```

Subclasse:

```java
public class ImportadorCsv extends ImportadorArquivo {

    @Override
    protected void lerConteudo() {
        System.out.println("Lendo CSV");
    }

    @Override
    protected void processarLinhas() {
        System.out.println("Processando linhas CSV");
    }
}
```

Uso:

```java
ImportadorArquivo importador = new ImportadorCsv();
importador.importar("clientes.csv");
```

O metodo `importar` define a ordem. O `ImportadorCsv` preenche os detalhes.

## 6. Hook Method

Um **hook** e um metodo opcional que a subclasse pode sobrescrever para interferir em algum ponto do fluxo.

Exemplo:

```java
public abstract class Processo {

    public final void executar() {
        antes();
        executarPrincipal();
        depois();
    }

    protected void antes() {
        // hook opcional
    }

    protected abstract void executarPrincipal();

    protected void depois() {
        // hook opcional
    }
}
```

Subclasse:

```java
public class ProcessoDePagamento extends Processo {

    @Override
    protected void antes() {
        System.out.println("Validando pagamento");
    }

    @Override
    protected void executarPrincipal() {
        System.out.println("Pagando");
    }
}
```

Aqui `antes()` e `depois()` sao hooks.

## 7. Diferenca Entre Template Method E Hook

```text
Template Method
  -> metodo que define o algoritmo geral

Hook Method
  -> metodo chamado dentro do algoritmo para customizacao
```

No exemplo:

```text
executar() = Template Method
antes()    = Hook
depois()   = Hook
```

## 8. Por Que Frameworks Usam Template Method?

Frameworks precisam controlar o fluxo geral.

Exemplos:

- ciclo de vida de tela;
- transacao;
- validacao;
- navegacao;
- seguranca;
- persistencia;
- tratamento de erro;
- mensagens.

Se cada aplicacao controlar tudo manualmente, o framework perde valor.

Por isso frameworks costumam dizer:

```text
Eu controlo o fluxo.
Voce implementa os pontos de extensao.
```

Isso e Template Method.

## 9. Inversao De Controle

Template Method tambem se relaciona com **Inversion of Control**.

Em codigo procedural comum:

```text
Meu codigo chama a biblioteca
```

Em framework:

```text
O framework chama meu codigo
```

No jCompany:

```text
jCompany controla o ciclo
jCompany chama minha Action
jCompany chama hooks da Action
jCompany chama Manager
jCompany chama hooks do Manager
```

Isso e conhecido como:

```text
Hollywood Principle:
"Don't call us, we'll call you"
```

Ou, em portugues:

```text
Nao chame o framework por fora.
Implemente os pontos que ele chama.
```

## 10. Template Method No jCompany

O jCompany trabalha fortemente com ciclo de vida e hooks.

Fluxo simplificado:

```text
Usuario clica Gravar
        |
        v
PlcBaseJsfAction.grava()
        |
        +-- gravaValidarAntes()
        +-- gravaSimplesAntes()
        +-- chama Facade
        +-- chama Manager
        +-- persiste
        +-- gravaApos()
```

O metodo da classe base define a ordem.

Sua Action sobrescreve pontos especificos.

## 11. Hooks Comuns Na Action

Exemplos:

```text
gravaValidarAntes()
gravaSimplesAntes()
editaApos()
gravaApos()
abreAntes()
```

Papel:

- preparar dados de tela;
- preencher campos auxiliares;
- ajustar estado do VO;
- tratar retorno visual;
- preservar conversacao.

O que nao deveria ficar aqui:

- regra central de negocio;
- HQL;
- chamada direta de DAO;
- validacoes transacionais;
- calculo de dominio importante.

## 12. Hooks Comuns No Manager

Exemplos:

```text
antesPersistencia()
excluiAntes()
recuperaApos()
```

Papel:

- validar antes de persistir;
- impedir exclusao;
- preparar dados apos recuperar;
- chamar AS;
- respeitar transacao e ciclo do framework.

## 13. Exemplo Conceitual Do jCompany

Classe base do framework:

```java
public abstract class PlcBaseJsfAction {

    public String grava() throws PlcException {
        if (!gravaValidarAntes()) {
            return "mesmaPagina";
        }

        if (!gravaSimplesAntes()) {
            return "mesmaPagina";
        }

        facade.gravaObjeto(entidadePlc);

        return gravaApos();
    }

    protected boolean gravaValidarAntes() throws PlcException {
        return true;
    }

    protected boolean gravaSimplesAntes() throws PlcException {
        return true;
    }

    protected String gravaApos() {
        return "mesmaPagina";
    }
}
```

Sua Action:

```java
public class ProjetosAction extends AppAction {

    @Override
    protected boolean gravaValidarAntes() throws PlcException {
        preparaProjetoParaGravacao();
        return super.gravaValidarAntes();
    }

    @Override
    protected String gravaApos() {
        String retorno = super.gravaApos();
        preencheTransientesMembros();
        return retorno;
    }
}
```

O framework controla. A aplicacao customiza.

## 14. Exemplo No WebProjetos

No WebProjetos, a `ProjetosAction` usa hooks para adaptar a tela:

```java
@Override
protected boolean gravaValidarAntes() throws PlcException {
    HttpServletRequest request = contextHelperPlc.getRequest();
    ProjetoEntity projeto = (ProjetoEntity) this.entidadePlc;

    if (projeto != null && request != null) {
        String idGerente = request.getParameter("corpo:formulario:gerenteResponsavelId");
        String nomeGerente = request.getParameter("corpo:formulario:gerenteResponsavelNomeHidden");

        if (idGerente != null && !idGerente.trim().isEmpty()) {
            projeto.setGerenteResponsavelId(Long.valueOf(idGerente));
        }
        if (nomeGerente != null && !nomeGerente.trim().isEmpty()) {
            projeto.setGerenteResponsavelNome(nomeGerente);
        }
    }

    preparaProjetoParaGravacao();
    return super.gravaValidarAntes();
}
```

Papel desse hook:

- pegar valores vindos do formulario;
- preparar campos auxiliares;
- deixar o VO consistente para o ciclo do jCompany.

Ele nao valida a regra final do gerente.

Essa regra fica no AS.

## 15. Manager No WebProjetos

No `ProjetoManager`:

```java
@Override
protected void antesPersistencia(PlcBaseVO entidadeAtual,
                                  PlcBaseVO entidadeAnterior,
                                  String modoGravacao) throws PlcException {
    ProjetoEntity projeto  = (ProjetoEntity) entidadeAtual;
    boolean inclusao = (entidadeAnterior == null);

    getProjetoAS().validarStatusInicial(projeto, inclusao);
    getProjetoAS().validarDadosBasicos(projeto);

    if (!inclusao) {
        ProjetoEntity anterior = (ProjetoEntity) entidadeAnterior;
        getProjetoAS().validarTransicaoStatus(anterior.getStatus(), projeto.getStatus());
    }

    getProjetoAS().validarMembros(projeto);
    getProjetoAS().validarGerenteResponsavel(projeto);
    getProjetoAS().calcularEAtualizarRisco(projeto);
}
```

Aqui o Manager usa o hook oficial para chamar regras antes da persistencia.

Defesa:

> O Manager nao implementa a regra. Ele entra no ponto correto do ciclo do jCompany e delega ao AS.

## 16. O Que Seria Trabalhar Contra O Framework

Um anti-pattern comum em jCompany:

```java
public String grava() {
    ProjetoEntity projeto = (ProjetoEntity) entidadePlc;

    // regra de negocio direto na Action
    if (projeto.getMembros().size() > 10) {
        return PlcConstantes.PlcJsfConstantes.NAVEGACAO.IND_MESMA_PAGINA;
    }

    // DAO chamado direto
    ProjetoDAO dao = new ProjetoDAO();
    dao.gravar(projeto);

    return PlcConstantes.PlcJsfConstantes.NAVEGACAO.IND_MESMA_PAGINA;
}
```

Problemas:

- Action vira classe de negocio;
- DAO fica acoplado na camada web;
- transacao pode ficar errada;
- ciclo de conversacao pode ser quebrado;
- testes ficam mais dificeis;
- hooks do framework sao ignorados;
- manutencao fica mais arriscada.

## 17. Como Falar Isso Em Entrevista

Resposta forte:

> No jCompany existem basicamente duas formas de evoluir uma funcionalidade: trabalhar a favor do framework ou tentar contornar o framework. Eu ja vi muito codigo em jCompany concentrando regra na Action, chamando DAO diretamente, sobrescrevendo hooks da tela para fazer tudo ali e retornando `NAVEGACAO.IND_MESMA_PAGINA` como solucao geral. Funciona no curto prazo, mas costuma gerar acoplamento, quebra o ciclo de conversacao, dificulta testes e espalha regra de negocio pela camada web.
>
> Neste projeto eu preferi usar o jCompany a meu favor. A Action ficou responsavel pela adaptacao da tela e pelo ciclo JSF; o Manager ficou como ponto de integracao com os hooks oficiais de persistencia; o AS concentrou as regras de negocio; e o DAO ficou com consultas. Isso respeita o ciclo de vida do framework, preserva conversacao de estado entre as camadas e torna a solucao mais testavel e sustentavel.

Versao curta:

> Eu evitei chamar DAO direto da Action porque isso e trabalhar contra o jCompany. O framework ja oferece ciclo de vida, conversacao e hooks proprios. Quando a Action faz tudo, a aplicacao ate funciona, mas fica acoplada, dificil de testar e facil de quebrar. Aqui eu preferi usar o framework a favor: Action adapta a tela, Manager entra nos hooks, AS aplica regra e DAO acessa dados.

## 18. Template Method Vs Strategy

Template Method:

```text
Heranca
Classe base define o algoritmo
Subclasse customiza passos
```

Strategy:

```text
Composicao
Classe recebe uma estrategia
Algoritmo pode ser trocado em runtime
```

Exemplo:

```text
Template Method:
  jCompany chama grava(), antesPersistencia(), gravaApos()

Strategy:
  Calculadora usa uma politica de calculo de risco injetada
```

No WebProjetos, jCompany usa Template Method. A calculadora de risco poderia evoluir para Strategy se existissem varios algoritmos de risco por tipo de projeto.

## 19. Template Method Vs Callback

Callback:

```text
Passo uma funcao ou objeto para ser chamado depois
```

Template Method:

```text
Subclasse sobrescreve metodo chamado pela classe base
```

Frameworks antigos Java usam muito Template Method por heranca.

Frameworks modernos usam mais composicao, anotacoes, eventos e callbacks.

## 20. Vantagens Do Template Method

- padroniza a ordem do algoritmo;
- evita duplicacao;
- concentra comportamento comum;
- permite extensao controlada;
- combina bem com frameworks;
- reduz chance de esquecer etapas obrigatorias;
- facilita manutencao quando usado com disciplina.

## 21. Desvantagens Do Template Method

- aumenta acoplamento por heranca;
- pode criar hierarquias rigidas;
- subclasses podem ficar dificeis de entender;
- hooks demais tornam o fluxo pouco obvio;
- se usado sem criterio, vira "classe base magica".

No jCompany, esse risco existe. Por isso e importante documentar o fluxo e manter regra fora da Action sempre que possivel.

## 22. Quando Usar

Use Template Method quando:

- existe uma sequencia fixa;
- alguns passos variam;
- voce quer preservar uma ordem comum;
- subclasses precisam customizar pontos especificos;
- o framework ja oferece hooks.

Evite quando:

- a variacao e muito grande;
- a hierarquia ficaria artificial;
- composicao resolveria melhor;
- voce precisa trocar comportamento em runtime.

## 23. Template Method No Fluxo De Gravacao

Fluxo no WebProjetos:

```text
Usuario
  |
  v
ProjetosAction.grava()
  |
  v
PlcBaseJsfAction.grava()
  |
  +-- ProjetosAction.gravaValidarAntes()
  +-- ProjetosAction.gravaSimplesAntes()
  +-- Facade.gravaObjeto()
          |
          v
      ProjetoManager.antesPersistencia()
          |
          v
      ProjetoAS
          |
          v
      ProjetoDAO / MembroGateway
  |
  +-- ProjetosAction.gravaApos()
```

Ponto de defesa:

> A Action participa do fluxo, mas nao toma posse do fluxo.

## 24. Perguntas Comuns

### Template Method e SOLID?

Pode ser. Ele ajuda a aplicar SRP quando separa fluxo comum de passos especificos. Mas pode ferir composicao e criar acoplamento forte por heranca se usado em excesso.

### Template Method e melhor que Strategy?

Nao necessariamente. Template Method e melhor quando existe ciclo fixo controlado por classe base. Strategy e melhor quando o algoritmo precisa ser trocado por composicao.

### O jCompany usa Template Method por que e antigo?

Em parte, sim. Frameworks Java mais antigos usavam muita heranca. Mas o padrao continua valido quando existe um ciclo de vida controlado pelo framework.

### Por que nao chamar `super` no final?

Depende do hook. Em geral, chamar `super` preserva comportamento padrao do framework. No WebProjetos, quando sobrescrevemos hooks da Action, chamamos `super` para nao quebrar o ciclo esperado.

### Posso colocar regra no hook?

Pode, mas precisa escolher o hook certo e a camada certa. No WebProjetos, hooks da Action cuidam da tela; hooks do Manager chamam AS para regra de negocio.

### Hook pode chamar AS?

Sim, especialmente no Manager. A Action tambem poderia chamar AS para consultas auxiliares de tela, mas regra transacional de gravacao deve ficar no fluxo de Manager/AS.

## 25. Frase Final Para Memorizar

> Template Method e o padrao em que a classe base define a ordem do jogo e a subclasse joga apenas nas posicoes permitidas. No jCompany, usar hooks corretamente e aceitar essa ordem em vez de tentar controlar tudo pela Action.
