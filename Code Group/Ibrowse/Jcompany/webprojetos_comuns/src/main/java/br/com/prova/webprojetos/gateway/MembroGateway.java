package br.com.prova.webprojetos.gateway;

import br.com.prova.webprojetos.dto.MembroCriacaoDTO;
import br.com.prova.webprojetos.dto.MembroRespostaDTO;
import java.util.List;

public interface MembroGateway {
    MembroRespostaDTO buscarPorIdExterno(Long idExterno)
        throws MembroNaoEncontradoException, ServicoMembroIndisponivelException;
    MembroRespostaDTO criar(MembroCriacaoDTO dto)
        throws MembroIntegracaoException;
    List<MembroRespostaDTO> listarTodos()
        throws ServicoMembroIndisponivelException;
}
