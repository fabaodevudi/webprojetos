package br.com.prova.webprojetos.facade;

import br.com.prova.webprojetos.entidade.postgre.SegUsuarioEntity;
import br.com.prova.webprojetos.dto.PortfolioResumoDTO;
import com.powerlogic.jcompany.comuns.PlcException;
import com.powerlogic.jcompany.comuns.facade.IPlcFacade;

/**
 * webprojetos. Interface de persistência.
 */
public interface IAppFacade extends IPlcFacade {
	public SegUsuarioEntity recuperaSegUsuarioPorLogin(String login) throws PlcException;
	PortfolioResumoDTO recuperarPortfolio() throws PlcException;
}
