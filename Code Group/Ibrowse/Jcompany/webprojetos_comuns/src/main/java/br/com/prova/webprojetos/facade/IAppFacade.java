package br.com.prova.webprojetos.facade;

import br.com.prova.webprojetos.entidade.postgre.SegUsuarioEntity;
import br.com.prova.webprojetos.dto.PortfolioResumoDTO;
import br.com.prova.webprojetos.dto.MembroCriacaoDTO;
import br.com.prova.webprojetos.dto.MembroRespostaDTO;
import java.util.List;
import com.powerlogic.jcompany.comuns.PlcException;
import com.powerlogic.jcompany.comuns.facade.IPlcFacade;

/**
 * webprojetos. Interface de persistência.
 */
public interface IAppFacade extends IPlcFacade {
	public SegUsuarioEntity recuperaSegUsuarioPorLogin(String login) throws PlcException;
	PortfolioResumoDTO recuperarPortfolio() throws PlcException;
	MembroRespostaDTO criarMembroSincronizado(MembroCriacaoDTO dto) throws PlcException;
	MembroRespostaDTO buscarMembroSincronizadoPorIdExterno(Long idExterno) throws PlcException;
	List<MembroRespostaDTO> listarMembrosSincronizados() throws PlcException;
}
