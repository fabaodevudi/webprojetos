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
		javax.servlet.http.HttpServletRequest request = contextHelperPlc.getRequest();
		ProjetoEntity projeto = (ProjetoEntity) this.entidadePlc;
		
		if (projeto != null && request != null) {
			String idGerente = request.getParameter("corpo:formulario:gerenteResponsavelId");
			String nomeGerente = request.getParameter("corpo:formulario:gerenteResponsavelNomeHidden");
			
			if (idGerente != null && !idGerente.trim().isEmpty()) {
				projeto.setGerenteResponsavelId(Long.valueOf(idGerente));
			}
			if (nomeGerente != null && !nomeGerente.trim().isEmpty()) {
				projeto.setGerenteResponsavelNome(nomeGerente);
			}
		}
		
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
		
		if (projeto.getMembros() == null || projeto.getMembros().isEmpty()) {
			throw new com.powerlogic.jcompany.comuns.PlcException("#O projeto deve possuir pelo menos um membro associado!");
		}

		try {
			projeto.setRisco(new CalculadoraRiscoProjeto().calcular(new DadosRiscoProjeto(
					projeto.getOrcamentoTotal(), projeto.getDataInicio(), projeto.getPrevisaoTermino())));
		} catch (IllegalArgumentException e) {
			throw new AppException("#" + e.getMessage(), e);
		}
	}

	private void limpaMembrosVazios(ProjetoEntity projeto) throws PlcException {
		if (projeto.getMembros() == null) {
			return;
		}

		for (Iterator<ProjetoMembro> it = projeto.getMembros().iterator(); it.hasNext();) {
			ProjetoMembro membro = it.next();
			if (membro == null) {
				it.remove();
				continue;
			}
			
			boolean idVazio = membro.getId() == null;
			boolean membroVazio = membro.getMembro() == null || membro.getMembro().getId() == null;
			boolean papelVazio = membro.getPapel() == null || membro.getPapel().toString().trim().isEmpty();
			
			if (idVazio && membroVazio && papelVazio) {
				it.remove();
			} else {
				if (!membroVazio && papelVazio) {
					throw new com.powerlogic.jcompany.comuns.PlcException("#Papel é obrigatório para o membro selecionado: " + membro.getMembro().getNome());
				}
				membro.setProjeto(projeto);
			}
		}
	}

	public String adicionaMembro() {
		ProjetoEntity projeto = (ProjetoEntity) this.entidadePlc;
		if (projeto != null) {
			if (projeto.getMembros() == null) {
				projeto.setMembros(new java.util.ArrayList<ProjetoMembro>());
			}
			br.com.prova.webprojetos.entidade.projeto.ProjetoMembroEntity novoMembro = new br.com.prova.webprojetos.entidade.projeto.ProjetoMembroEntity();
			novoMembro.setProjeto(projeto);
			projeto.getMembros().add(novoMembro);
		}
		return null;
	}
}
