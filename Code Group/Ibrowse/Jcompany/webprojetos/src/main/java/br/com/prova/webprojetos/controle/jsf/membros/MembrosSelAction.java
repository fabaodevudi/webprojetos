package br.com.prova.webprojetos.controle.jsf.membros;

import java.util.List;

import com.powerlogic.jcompany.comuns.PlcArgVO;
import com.powerlogic.jcompany.comuns.PlcException;
import com.powerlogic.jcompany.controle.PlcConstantes;

import br.com.prova.webprojetos.controle.jsf.AppSelAction;
import br.com.prova.webprojetos.entidade.projeto.AtribuicaoMembro;

public class MembrosSelAction extends AppSelAction {
	private static final long serialVersionUID = 1L;

	private String atribuicao;

	public MembrosSelAction() {
		String atribuicaoParam = contextHelperPlc.getRequestParameter("atribuicao");
		if (atribuicaoParam != null && atribuicaoParam.trim().length() > 0) {
			this.atribuicao = atribuicaoParam.trim().toUpperCase();
		}
	}

	@Override
	protected void trataBotoesConformeLogicaApos() throws PlcException {
		contextHelperPlc.setRequestAttribute(PlcConstantes.ACAO.EXIBE_BT_INCLUIR, "N");
		contextHelperPlc.setRequestAttribute(PlcConstantes.ACAO.EVT_INCLUIR, "N");
		super.trataBotoesConformeLogicaApos();
	}

	@Override
	protected boolean pesquisaAntes(List<PlcArgVO> listaArgumentos) throws PlcException {
		adicionaRestricaoAtribuicao(listaArgumentos);
		return super.pesquisaAntes(listaArgumentos);
	}

	private void adicionaRestricaoAtribuicao(List<PlcArgVO> listaArgumentos) {
		if (!isAtribuicaoPermitida()) {
			return;
		}
		listaArgumentos.add(criarArgumentoLocal("obj", "atribuicao", "Argumento", atribuicao, "string", "="));
	}

	private PlcArgVO criarArgumentoLocal(String alias, String nome, String tipo, String valor, String formato, String operador) {
		PlcArgVO plcArgVO = new PlcArgVO();
		plcArgVO.setAlias(alias);
		plcArgVO.setNome(nome);
		plcArgVO.setTipo(tipo);
		plcArgVO.setValor(valor);
		plcArgVO.setFormato(formato);
		plcArgVO.setOperador(operador);
		return plcArgVO;
	}

	private boolean isAtribuicaoPermitida() {
		return AtribuicaoMembro.GERENTE.name().equals(atribuicao) || AtribuicaoMembro.FUNCIONARIO.name().equals(atribuicao);
	}

	public String getAtribuicao() {
		return atribuicao;
	}

	public void setAtribuicao(String atribuicao) {
		this.atribuicao = atribuicao == null ? null : atribuicao.trim().toUpperCase();
	}
}
