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
	protected boolean gravaSimplesAntes() throws PlcException {
		preparaProjetoParaGravacao();
		return super.gravaSimplesAntes();
	}

	@Override
	protected String editaApos() throws PlcException {
		String ret = super.editaApos();
		hidrataTransientesMembros();
		return ret;
	}

	@Override
	protected String gravaApos() {
		String ret = super.gravaApos();
		hidrataTransientesMembros();
		return ret;
	}

	private void hidrataTransientesMembros() {
		if (this.entidadePlc instanceof ProjetoEntity) {
			ProjetoEntity projeto = (ProjetoEntity) this.entidadePlc;
			
			// Força a cópia dos nomes do Hibernate para os Transientes do JSF!
			if (projeto.getGerenteResponsavel() != null) {
				projeto.setGerenteResponsavelNome(projeto.getGerenteResponsavel().getNome());
			}
			if (projeto.getMembros() != null) {
				for (br.com.prova.webprojetos.entidade.projeto.ProjetoMembro membroDetalhe : projeto.getMembros()) {
					if (membroDetalhe.getMembro() != null) {
						membroDetalhe.setMembroNome(membroDetalhe.getMembro().getNome());
					}
				}
			}
		}
	}

	private void preparaProjetoParaGravacao() throws PlcException {
		ProjetoEntity projeto = (ProjetoEntity) this.entidadePlc;

		if (projeto.getStatus() == null) {
			projeto.setStatus(StatusProjeto.EM_ANALISE);
		}
		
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

		return com.powerlogic.jcompany.config.comuns.PlcConstantes.PlcJsfConstantes.NAVEGACAO.IND_MESMA_PAGINA;
	}
}
