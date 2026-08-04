package br.com.prova.webprojetos.facade;

import br.com.prova.persistencia.hibernate.SegUsuarioDAO;
import br.com.prova.persistencia.hibernate.projeto.ProjetoDAO;
import br.com.prova.webprojetos.comuns.AppException;
import br.com.prova.webprojetos.entidade.postgre.SegUsuarioEntity;
import br.com.prova.webprojetos.dto.PortfolioResumoDTO;
import br.com.prova.webprojetos.dto.MembroCriacaoDTO;
import br.com.prova.webprojetos.dto.MembroRespostaDTO;
import br.com.prova.webprojetos.gateway.MembroIntegracaoException;
import br.com.prova.webprojetos.gateway.MembroRestGateway;
import br.com.prova.persistencia.hibernate.membro.MembroDAO;
import br.com.prova.webprojetos.servico.membro.MembroService;
import br.com.prova.webprojetos.servico.projeto.ProjetoAS;
import java.util.List;
import com.powerlogic.jcompany.comuns.PlcException;
import com.powerlogic.jcompany.facade.PlcFacadeImpl;

/**
 * webprojetos. Classe de implementação da interface de persistência.
 */
@SuppressWarnings("serial")
public class AppFacadeImpl extends PlcFacadeImpl implements IAppFacade, IAppFacadeRemote {

	public SegUsuarioEntity recuperaSegUsuarioPorLogin(String login) throws PlcException {
		final SegUsuarioDAO dao = (SegUsuarioDAO) getDAO(SegUsuarioDAO.class);
		return dao.recuperaSegUsuarioPorLogin(login);
	}

	public PortfolioResumoDTO recuperarPortfolio() throws PlcException {
		ProjetoDAO projetoDAO = (ProjetoDAO) getDAO(ProjetoDAO.class);
		ProjetoAS projetoAS = new ProjetoAS(projetoDAO);
		return projetoAS.recuperarPortfolio();
	}

	public MembroRespostaDTO criarMembroSincronizado(MembroCriacaoDTO dto) throws PlcException {
		MembroService servico = new MembroService();
		servico.setGateway(new MembroRestGateway());
		servico.setMembroDAO((MembroDAO) getDAO(MembroDAO.class));
		try {
			return servico.criarESincronizar(dto);
		} catch (MembroIntegracaoException e) {
			throw new AppException("#" + e.getMessage(), e);
		}
	}

	public MembroRespostaDTO buscarMembroSincronizadoPorIdExterno(Long idExterno) throws PlcException {
		MembroService servico = new MembroService();
		servico.setGateway(new MembroRestGateway());
		servico.setMembroDAO((MembroDAO) getDAO(MembroDAO.class));
		try {
			return servico.buscarESincronizarPorIdExterno(idExterno);
		} catch (MembroIntegracaoException e) {
			throw new AppException("#" + e.getMessage(), e);
		}
	}

	public List<MembroRespostaDTO> listarMembrosSincronizados() throws PlcException {
		MembroService servico = new MembroService();
		servico.setGateway(new MembroRestGateway());
		servico.setMembroDAO((MembroDAO) getDAO(MembroDAO.class));
		try {
			return servico.listarTodosESincronizar();
		} catch (MembroIntegracaoException e) {
			throw new AppException("#" + e.getMessage(), e);
		}
	}
}
