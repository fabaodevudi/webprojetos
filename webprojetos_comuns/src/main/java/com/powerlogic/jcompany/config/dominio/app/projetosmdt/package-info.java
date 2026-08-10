@PlcConfigGrupoAgregacao(
	entidade = br.com.prova.webprojetos.entidade.projeto.ProjetoEntity.class,
	classesDominioDiscreto = {
		br.com.prova.webprojetos.entidade.projeto.StatusProjeto.class,
		br.com.prova.webprojetos.entidade.projeto.RiscoProjeto.class,
		br.com.prova.webprojetos.entidade.projeto.AtribuicaoMembro.class
	},
	padrao = @PlcConfigPadrao(
		logica = PlcConfigPadrao.Logica.MESTRE_DETALHE,
		complexidade = PlcConfigPadrao.Complexidade.SIMPLES,
		exclusaoModo = PlcConfigPadrao.ExclusaoModo.FISICA
	),
	detalhes = {
		@PlcConfigDetalhe(
			classe = br.com.prova.webprojetos.entidade.projeto.ProjetoMembroEntity.class,
			nomeColecao = "membros",
			numNovos = 0,
			cardinalidade = "1..10",
			porDemanda = false,
			propReferenciaDesprezar = "membroId"
		)
	}
)
package com.powerlogic.jcompany.config.dominio.app.projetosmdt;

import com.powerlogic.jcompany.config.dominio.PlcConfigDetalhe;
import com.powerlogic.jcompany.config.dominio.PlcConfigGrupoAgregacao;
import com.powerlogic.jcompany.config.dominio.PlcConfigPadrao;
