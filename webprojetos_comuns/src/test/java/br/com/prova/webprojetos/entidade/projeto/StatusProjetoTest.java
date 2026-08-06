package br.com.prova.webprojetos.entidade.projeto;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class StatusProjetoTest {

    @Test
    public void testPodeMudarPara() {
        // Fluxo feliz
        assertTrue(StatusProjeto.EM_ANALISE.podeMudarPara(StatusProjeto.ANALISE_REALIZADA));
        
        // Pular etapas
        assertFalse(StatusProjeto.EM_ANALISE.podeMudarPara(StatusProjeto.ANALISE_APROVADA));
        
        // Cancelar pode vir de qualquer lugar (exceto terminal)
        assertTrue(StatusProjeto.EM_ANALISE.podeMudarPara(StatusProjeto.CANCELADO));
        
        // Andamento para encerrado
        assertTrue(StatusProjeto.EM_ANDAMENTO.podeMudarPara(StatusProjeto.ENCERRADO));
        
        // Encerrado eh terminal
        assertFalse(StatusProjeto.ENCERRADO.podeMudarPara(StatusProjeto.CANCELADO));
        
        // Cancelado eh terminal
        assertFalse(StatusProjeto.CANCELADO.podeMudarPara(StatusProjeto.EM_ANALISE));
        
        // Mesmo status
        assertTrue(StatusProjeto.PLANEJADO.podeMudarPara(StatusProjeto.PLANEJADO));
        
        // Null
        assertFalse(StatusProjeto.INICIADO.podeMudarPara(null));
    }
}
