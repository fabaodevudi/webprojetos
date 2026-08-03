package br.com.prova.webprojetos.controle;

import javax.inject.Inject;

import br.com.prova.webprojetos.dto.MembroCriacaoDTO;
import br.com.prova.webprojetos.gateway.MembroIntegracaoException;
import br.com.prova.webprojetos.gateway.MembroNaoEncontradoException;
import br.com.prova.webprojetos.gateway.ServicoMembroIndisponivelException;
import br.com.prova.webprojetos.servico.membro.MembroService;
import com.powerlogic.jcompany.controle.PlcBaseControle;
import com.powerlogic.jcompany.controle.anotacoes.SPlcControle;
import com.powerlogic.jcompany.controle.anotacoes.QPlcControleNome;

@SPlcControle
@QPlcControleNome("membro")
public class MembroControle extends PlcBaseControle {

    @Inject
    private MembroService membroService;

    public void setMembroService(MembroService membroService) {
        if (membroService == null) {
            throw new IllegalArgumentException("MembroService é obrigatório.");
        }
        this.membroService = membroService;
    }

    @Override
    public Object recuperaColecao() throws ServicoMembroIndisponivelException {
        try {
            return membroService.listarTodosESincronizar();
        } catch (Exception e) {
            throw new ServicoMembroIndisponivelException(e.getMessage(), e);
        }
    }

    @Override
    public Object recupera() throws MembroNaoEncontradoException, ServicoMembroIndisponivelException {
        try {
            Long idExterno = Long.valueOf(getParametroId());
            return membroService.buscarESincronizarPorIdExterno(idExterno);
        } catch (MembroNaoEncontradoException e) {
            throw e;
        } catch (Exception e) {
            throw new ServicoMembroIndisponivelException(e.getMessage(), e);
        }
    }

    @Override
    public Object insere() throws MembroIntegracaoException {
        try {
            MembroCriacaoDTO dto = (MembroCriacaoDTO) getEntidadeRequisicao(MembroCriacaoDTO.class);
            return membroService.criarESincronizar(dto);
        } catch (MembroIntegracaoException e) {
            throw e;
        } catch (Exception e) {
            throw new MembroIntegracaoException(e.getMessage(), e);
        }
    }
}
