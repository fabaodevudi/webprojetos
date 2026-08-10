package br.com.prova.webprojetos.entidade.projeto;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import br.com.prova.webprojetos.entidade.membro.MembroEntity;

public class ProjetoTransientTest {

    @Test
    public void projetoNovoDeveNascerComRiscoBaixo() {
        ProjetoEntity projeto = new ProjetoEntity();

        assertEquals(RiscoProjeto.BAIXO, projeto.getRisco());
    }

    @Test
    public void nomeTransienteDoGerenteNaoAlteraMembroPersistido() {
        MembroEntity gerente = new MembroEntity();
        gerente.setId(10L);
        gerente.setNome("Nome oficial");

        ProjetoEntity projeto = new ProjetoEntity();
        projeto.setGerenteResponsavel(gerente);
        projeto.setGerenteResponsavelNome("Nome exibido");

        assertEquals("Nome exibido", projeto.getGerenteResponsavelNome());
        assertEquals("Nome oficial", gerente.getNome());
    }

    @Test
    public void nomeTransienteDoDetalheNaoAlteraMembroPersistido() {
        MembroEntity membro = new MembroEntity();
        membro.setId(20L);
        membro.setNome("Nome oficial");

        ProjetoMembroEntity detalhe = new ProjetoMembroEntity();
        detalhe.setMembro(membro);
        detalhe.setMembroNome("Nome exibido");

        assertEquals("Nome exibido", detalhe.getMembroNome());
        assertEquals("Nome oficial", membro.getNome());
    }
}
