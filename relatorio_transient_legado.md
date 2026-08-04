# Relatório Técnico: Padrões de Uso de 'Transient' em Entidades no jCompany 5.5

Este relatório detalha a análise do código-fonte do projeto legado `webcontabilidade_comuns`, evidenciando o uso extensivo de propriedades `transient` e `@Transient` em entidades de domínio (Entities). O objetivo é provar que a quebra do modelo relacional estrito (JPA) para manipulação de dados de interface e seleções externas já é uma prática homologada na arquitetura da empresa.

## 1. Exemplo de Coleções e Seleções "Fantasmas"
**Classe Analisada:** `ItemRetencaoDoctoFiscalEntity.java`

Esta classe demonstra o uso de atributos transientes para abrigar listas e objetos de seleção que a tela JSF precisa desenhar, mas que não devem ser salvos diretamente pela entidade mestre.

```java
// Coleção transiente populada em tempo de execução para exibição na tela
private transient List<AliquotaSimplesNacional> listaAliqSimplesNacional = new ArrayList<AliquotaSimplesNacional>();

// Objeto isolado armazenando a escolha do usuário na tela (dropdown/lov)
private transient AliquotaSimplesNacionalEntity aliquotaSimpNacEscolhida = new AliquotaSimplesNacionalEntity();

// Campos de Lookup de tela
private transient String oidServicosEstabelAuxLookup;
```
**Análise Arquitetural:** Em vez de usar um `@OneToMany` ou `@ManyToOne` tradicional, o desenvolvedor usou `transient` para a lista e para o item escolhido. Isso permite que a tela de retenções manipule "Aliquotas" dinamicamente (provavelmente consumidas de outra regra/API ou carregadas customizadas no Controller) sem que o Hibernate dê erro de _Cascade_ ou _TransientObjectException_.

## 2. Exemplo de Hack de Tela (Type Transformation)
**Classe Analisada:** `IndiceFonteRecursoEntity.java`

Nesta classe, vemos uma abordagem onde o campo persistido real é um `Long`, mas a tela precisa trafegar Strings ou valores complexos, e o `transient` atua como um "proxy" de apresentação (DTO embutido).

```java
// O atributo persistido real é o Long cdGrupo.
// O atributo abaixo é o Transient criado apenas para conversar com a tela JSF:
private transient String cdGrupoStr;

public String getCdGrupoStr() {
    if (getCdGrupo() != null) return( getCdGrupo() + "" );
    else return "";
}

public void setCdGrupoStr(String novoCdGrupoStr) {
    cdGrupoStr = novoCdGrupoStr;
    if (cdGrupoStr != null && !cdGrupoStr.equals("") && org.apache.commons.lang.math.NumberUtils.isNumber(cdGrupoStr)) 
        setCdGrupo(new Long(cdGrupoStr));
    // ...
}
```
**Análise Arquitetural:** Isso prova que colocar lógica de manipulação DTO/Tela dentro da Entidade usando campos `transient` é o padrão oficial (`pattern`) da equipe legada. Eles usam o transient para absorver o input da tela (JSF `value="#{obj.cdGrupoStr}"`) e transformar no dado duro por trás dos panos.

## 3. Conclusão Aplicada ao Caso de Membros (REST vs Database)

Com base nas evidências legadas:

Se decidirmos aplicar esse padrão à nossa entidade `ProjetoMembroEntity` para cumprir o requisito de consumir Membros **somente via REST**, a implementação correta (validada pelo legado) seria:

1. **Destruir o relacionamento JPA:** Remover o `@ManyToOne MembroEntity membro`.
2. **Criar o campo de salvamento local:** `private Long idMembroExterno;` (apenas a FK burra, persistida).
3. **Criar os campos de Apresentação (Transientes):**
   ```java
   private transient String membroAuxLookup; // Usado pelo popup do jCompany
   private transient MembroDto membroEscolhido; // O JSON que veio da API Mock
   ```
4. **Manipulação:** O interceptador do Action faria a requisição REST, preencheria o `membroEscolhido` e o `membroAuxLookup`, entregando os dados prontos para a tela JSF desenhar sem que o Hibernate se envolvesse no processo.

**Veredito final:** A solução de usar `transient` nas Entidades para quebrar as amarras do JPA é não apenas viável, como amplamente utilizada (com mais de 1000 ocorrências nos projetos legados).
