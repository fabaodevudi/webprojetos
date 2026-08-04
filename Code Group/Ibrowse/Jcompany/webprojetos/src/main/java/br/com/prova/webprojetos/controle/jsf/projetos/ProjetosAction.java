package br.com.prova.webprojetos.controle.jsf.projetos;

import com.powerlogic.jcompany.comuns.PlcException;

import br.com.prova.webprojetos.comuns.AppException;
import br.com.prova.webprojetos.controle.jsf.AppAction;
import br.com.prova.webprojetos.entidade.projeto.ProjetoEntity;
import br.com.prova.webprojetos.entidade.projeto.StatusProjeto;
import br.com.prova.webprojetos.servico.projeto.CalculadoraRiscoProjeto;
import br.com.prova.webprojetos.servico.projeto.DadosRiscoProjeto;

public class ProjetosAction extends AppAction {
	private static final long serialVersionUID = 1L;

	@Override
	protected boolean gravaSimplesAntes() throws PlcException {
		ProjetoEntity projeto = (ProjetoEntity) this.entidadePlc;

		if (projeto.getStatus() == null) {
			projeto.setStatus(StatusProjeto.EM_ANALISE);
		}

		try {
			projeto.setRisco(new CalculadoraRiscoProjeto().calcular(new DadosRiscoProjeto(
					projeto.getOrcamentoTotal(), projeto.getDataInicio(), projeto.getPrevisaoTermino())));
		} catch (IllegalArgumentException e) {
			throw new AppException("#" + e.getMessage(), e);
		}

		return super.gravaSimplesAntes();
	}
}
