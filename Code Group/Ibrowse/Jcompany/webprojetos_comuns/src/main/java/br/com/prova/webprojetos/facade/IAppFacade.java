package br.com.prova.webprojetos.facade;

import br.com.prova.webprojetos.entidade.postgre.SegUsuarioEntity;
import com.powerlogic.jcompany.comuns.PlcException;
import com.powerlogic.jcompany.comuns.facade.IPlcFacade;

/**
 * webprojetos. Interface de persistência.
 */
public interface IAppFacade extends IPlcFacade {
	public SegUsuarioEntity recuperaSegUsuarioPorLogin(String login) throws PlcException;
}
