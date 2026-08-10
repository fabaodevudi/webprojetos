package br.com.prova.webprojetos.controle.jsf.projetos;

import java.util.ArrayList;

import javax.servlet.http.HttpServletRequest;

import com.powerlogic.jcompany.comuns.PlcException;
import com.powerlogic.jcompany.config.comuns.PlcConstantes;

import br.com.prova.webprojetos.comuns.AppException;
import br.com.prova.webprojetos.controle.jsf.AppAction;
import br.com.prova.webprojetos.entidade.projeto.ProjetoEntity;
import br.com.prova.webprojetos.entidade.projeto.ProjetoMembro;
import br.com.prova.webprojetos.entidade.projeto.ProjetoMembroEntity;
import br.com.prova.webprojetos.entidade.projeto.StatusProjeto;

public class ProjetosAction extends AppAction {
	private static final long serialVersionUID = 1L;

	@Override
	protected boolean gravaValidarAntes() throws PlcException {
		HttpServletRequest request = contextHelperPlc.getRequest();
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
		validaMembroObrigatorio(projeto);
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
		preencheTransientesMembros();
		return ret;
	}

	@Override
	protected String gravaApos() {
		String ret = super.gravaApos();
		preencheTransientesMembros();
		return ret;
	}

	private void preencheTransientesMembros() {
		if (this.entidadePlc instanceof ProjetoEntity) {
			ProjetoEntity projeto = (ProjetoEntity) this.entidadePlc;
			
			// Força a cópia dos nomes do Hibernate para os Transientes do JSF!
			if (projeto.getGerenteResponsavel() != null) {
				projeto.setGerenteResponsavelNome(projeto.getGerenteResponsavel().getNome());
			}
			if (projeto.getMembros() != null) {
				for (ProjetoMembro membroDetalhe : projeto.getMembros()) {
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
		
	}

	private void validaMembroObrigatorio(ProjetoEntity projeto) throws PlcException {
		if (projeto == null || projeto.getMembros() == null || projeto.getMembros().isEmpty()) {
			throw new AppException("webprojetos.projeto.membro.limite.projeto",
				new Object[] { Integer.valueOf(0) });
		}

		int membrosAtivos = 0;
		for (ProjetoMembro membro : projeto.getMembros()) {
			if (membro != null && !"S".equals(membro.getIndExcPlc())) {
				membrosAtivos++;
			}
		}

		if (membrosAtivos == 0) {
			throw new AppException("webprojetos.projeto.membro.limite.projeto",
				new Object[] { Integer.valueOf(0) });
		}
	}

	public String adicionaMembro() {
		ProjetoEntity projeto = (ProjetoEntity) this.entidadePlc;
		
		if (projeto != null) {
			if (projeto.getMembros() == null) {
				projeto.setMembros(new ArrayList<ProjetoMembro>());
			}
			ProjetoMembroEntity novoMembro = new ProjetoMembroEntity();
			novoMembro.setProjeto(projeto);
			projeto.getMembros().add(novoMembro);
		}

		return PlcConstantes.PlcJsfConstantes.NAVEGACAO.IND_MESMA_PAGINA;
	}
}
