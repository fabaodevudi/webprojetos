package br.com.prova.webprojetos.facade;

import br.com.prova.persistencia.hibernate.SegUsuarioDAO;
import br.com.prova.persistencia.hibernate.projeto.ProjetoDAO;
import br.com.prova.webprojetos.entidade.postgre.SegUsuarioEntity;
import br.com.prova.webprojetos.dto.PortfolioResumoDTO;
import br.com.prova.webprojetos.servico.projeto.ProjetoAS;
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
}
