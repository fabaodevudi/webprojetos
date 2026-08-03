package br.com.prova.webprojetos.controle.jsf;

import com.powerlogic.jcompany.comuns.PlcException;
import com.powerlogic.jcompany.controle.PlcConstantes;
import com.powerlogic.jcompany.controle.jsf.PlcBaseJsfAction;

public class AppAction extends PlcBaseJsfAction {
	private static final long serialVersionUID = 1L;

	@Override
	protected void trataBotoesConformeLogicaApos() throws PlcException {
		contextHelperPlc.setRequestAttribute(PlcConstantes.ACAO.EXIBE_BT_VISUALIZA_DOCUMENTO, "N");
		contextHelperPlc.setRequestAttribute(PlcConstantes.ACAO.EXIBE_BT_CLONAR, "N");
		contextHelperPlc.setRequestAttribute(PlcConstantes.ACAO.EXIBE_BT_IMPRIMIR, "N");
		super.trataBotoesConformeLogicaApos();
	}
}
