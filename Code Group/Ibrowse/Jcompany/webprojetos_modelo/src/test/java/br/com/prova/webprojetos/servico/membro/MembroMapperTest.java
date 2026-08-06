package br.com.prova.webprojetos.servico.membro;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import br.com.prova.webprojetos.entidade.projeto.AtribuicaoMembro;

public class MembroMapperTest {

    @Test
    public void deveUsarFuncionarioQuandoApiNaoInformarAtribuicao() {
        MembroMapper mapper = new MembroMapper();

        assertEquals(AtribuicaoMembro.FUNCIONARIO, mapper.resolverAtribuicao(null));
        assertEquals(AtribuicaoMembro.FUNCIONARIO, mapper.resolverAtribuicao(""));
        assertEquals(AtribuicaoMembro.FUNCIONARIO, mapper.resolverAtribuicao("   "));
    }

    @Test
    public void deveNormalizarAtribuicaoInformadaPelaApi() {
        MembroMapper mapper = new MembroMapper();

        assertEquals(AtribuicaoMembro.GERENTE, mapper.resolverAtribuicao("gerente"));
        assertEquals(AtribuicaoMembro.FUNCIONARIO, mapper.resolverAtribuicao(" funcionario "));
    }
}
