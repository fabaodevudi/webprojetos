package br.com.prova.webprojetos.controle.jsf.projetos;

import java.util.Iterator;

import com.powerlogic.jcompany.comuns.PlcException;

import br.com.prova.webprojetos.comuns.AppException;
import br.com.prova.webprojetos.controle.jsf.AppAction;
import br.com.prova.webprojetos.entidade.projeto.ProjetoEntity;
import br.com.prova.webprojetos.entidade.projeto.ProjetoMembro;
import br.com.prova.webprojetos.entidade.projeto.StatusProjeto;
import br.com.prova.webprojetos.servico.projeto.CalculadoraRiscoProjeto;
import br.com.prova.webprojetos.servico.projeto.DadosRiscoProjeto;

public class ProjetosAction extends AppAction {
	private static final long serialVersionUID = 1L;

	@Override
	protected boolean gravaValidarAntes() throws PlcException {
		preparaProjetoParaGravacao();
		return super.gravaValidarAntes();
	}

	@Override
	public String grava() throws PlcException {
		preparaProjetoParaGravacao();
		return super.grava();
	}

	@Override
	public String exclui() throws PlcException {
		super.exclui();
		javax.faces.context.FacesContext.getCurrentInstance().addMessage(null, 
			new javax.faces.application.FacesMessage(javax.faces.application.FacesMessage.SEVERITY_INFO, 
				"Projeto excluído com sucesso!", "Projeto excluído com sucesso!"));
		return null;
	}

	@Override
	protected boolean gravaSimplesAntes() throws PlcException {
		preparaProjetoParaGravacao();
		return super.gravaSimplesAntes();
	}

	private void preparaProjetoParaGravacao() throws PlcException {
		ProjetoEntity projeto = (ProjetoEntity) this.entidadePlc;
		if (projeto == null) {
			return;
		}

		if (projeto.getStatus() == null) {
			projeto.setStatus(StatusProjeto.EM_ANALISE);
		}

		limpaMembrosVazios(projeto);

		try {
			projeto.setRisco(new CalculadoraRiscoProjeto().calcular(new DadosRiscoProjeto(
					projeto.getOrcamentoTotal(), projeto.getDataInicio(), projeto.getPrevisaoTermino())));
		} catch (IllegalArgumentException e) {
			throw new AppException("#" + e.getMessage(), e);
		}
	}

	private void limpaMembrosVazios(ProjetoEntity projeto) {
		if (projeto.getMembros() == null) {
			return;
		}

		for (Iterator<ProjetoMembro> it = projeto.getMembros().iterator(); it.hasNext();) {
			ProjetoMembro membro = it.next();
			if (membro == null || (membro.getId() == null && membro.getMembro() == null && membro.getPapel() == null)) {
				it.remove();
			} else {
				membro.setProjeto(projeto);
			}
		}
	}
}
