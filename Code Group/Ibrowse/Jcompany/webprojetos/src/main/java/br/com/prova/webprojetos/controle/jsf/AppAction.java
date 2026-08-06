package br.com.prova.webprojetos.controle.jsf;

import com.powerlogic.jcompany.comuns.PlcException;
import com.powerlogic.jcompany.config.dominio.PlcConfigPadrao.Logica;
import com.powerlogic.jcompany.controle.PlcConstantes;
import com.powerlogic.jcompany.controle.jsf.PlcBaseLogicaArgumento;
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

	@Override
	public void criaLogicaItensApos() throws PlcException {
		clonarLogicaItensAnterior();
		super.criaLogicaItensApos();
	}

	@Override
	protected void limpaLogicaArgs(PlcBaseLogicaArgumento logicaArgumento) throws PlcException {
		clonarLogicaItensAnterior();
		super.limpaLogicaArgs(logicaArgumento);
	}

	private void clonarLogicaItensAnterior() throws PlcException {
		Logica logica = this.configUrlColaboracaoPlc.getAcao().padrao().logica();

		if (Logica.CRUDTABULAR.equals(logica)) {
			try {
				this.logicaItensAnteriorPlc = this.logicaItensPlc.getClass().newInstance();
			} catch (Exception e) {
				throw new PlcException("Falha ao preparar estado anterior do CRUD tabular.", e);
			}
		}
	}
}
