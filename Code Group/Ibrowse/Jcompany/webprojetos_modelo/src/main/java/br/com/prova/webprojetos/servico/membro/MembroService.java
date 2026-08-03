package br.com.prova.webprojetos.servico.membro;

import javax.inject.Inject;

import br.com.prova.persistencia.hibernate.membro.MembroDAO;
import br.com.prova.webprojetos.dto.MembroCriacaoDTO;
import br.com.prova.webprojetos.dto.MembroRespostaDTO;
import br.com.prova.webprojetos.entidade.membro.MembroEntity;
import br.com.prova.webprojetos.gateway.MembroGateway;
import br.com.prova.webprojetos.gateway.MembroIntegracaoException;
import br.com.prova.webprojetos.gateway.MembroNaoEncontradoException;
import br.com.prova.webprojetos.gateway.ServicoMembroIndisponivelException;
import com.powerlogic.jcompany.comuns.PlcException;
import com.powerlogic.jcompany.modelo.anotacoes.QPlcDefault;
import com.powerlogic.jcompany.modelo.util.PlcIocModeloUtil;
import com.powerlogic.jcompany.comuns.anotacao.PlcTransacaoGravacao;

/**
 * Ponto de entrada para operações de membro.
 * Coordena a API externa (fonte oficial) com o espelho local.
 * Política: gravação de projeto usa SEMPRE o espelho local, sem chamar a API.
 */
public class MembroService {

    @Inject
    private MembroGateway gateway;
    
    @Inject
    @QPlcDefault
    private PlcIocModeloUtil ioc;

    private MembroDAO getMembroDAO() {
        return (MembroDAO) ioc.getObjetoPersistencia(MembroDAO.class);
    }
    
    @Inject
    private MembroMapper mapper;

    @PlcTransacaoGravacao
    public MembroRespostaDTO criarESincronizar(MembroCriacaoDTO dto)
            throws MembroIntegracaoException, PlcException {
        MembroRespostaDTO resposta = gateway.criar(dto);
        sincronizarEspelho(resposta);
        return resposta;
    }

    @PlcTransacaoGravacao
    public MembroRespostaDTO buscarESincronizarPorIdExterno(Long idExterno)
            throws MembroNaoEncontradoException, ServicoMembroIndisponivelException, PlcException {
        MembroRespostaDTO resposta = gateway.buscarPorIdExterno(idExterno);
        sincronizarEspelho(resposta);
        return resposta;
    }

    @PlcTransacaoGravacao
    private MembroEntity sincronizarEspelho(MembroRespostaDTO dto) throws PlcException {
        MembroEntity local = getMembroDAO().buscarPorIdExterno(dto.getId());

        if (local == null) {
            local = new MembroEntity();
            local.setIdExterno(dto.getId());
        }

        mapper.atualizarEntidade(dto, local);

        getMembroDAO().salvaOuAtualiza(local);
        return local;
    }

    public java.util.List<MembroRespostaDTO> listarTodosESincronizar()
            throws ServicoMembroIndisponivelException, PlcException {
        java.util.List<MembroRespostaDTO> lista = gateway.listarTodos();
        for (int i = 0; i < lista.size(); i++) {
            sincronizarEspelho((MembroRespostaDTO) lista.get(i));
        }
        return lista;
    }
}
