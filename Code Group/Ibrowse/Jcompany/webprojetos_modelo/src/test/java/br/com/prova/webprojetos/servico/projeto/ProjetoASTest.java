package br.com.prova.webprojetos.servico.projeto;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ProjetoASTest {

    @Test
    public void deveAceitarSomenteFuncionarioComoMembroDeEquipe() {
        ProjetoAS projetoAS = new ProjetoAS(null);

        assertTrue(projetoAS.isAtribuicaoFuncionario("FUNCIONARIO"));
        assertFalse(projetoAS.isAtribuicaoFuncionario("GERENTE"));
        assertFalse(projetoAS.isAtribuicaoFuncionario("TERCEIRIZADO"));
        assertFalse(projetoAS.isAtribuicaoFuncionario(null));
        assertFalse(projetoAS.isAtribuicaoFuncionario(""));
    }
}
