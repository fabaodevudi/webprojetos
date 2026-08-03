@PlcConfigGrupoAgregacao(
	entidade = br.com.prova.webprojetos.entidade.projeto.ProjetoEntity.class,
	classesDominioDiscreto = {
		br.com.prova.webprojetos.entidade.projeto.StatusProjeto.class,
		br.com.prova.webprojetos.entidade.projeto.RiscoProjeto.class
	},
	padrao = @PlcConfigPadrao(
		logica = PlcConfigPadrao.Logica.SELECAO,
		complexidade = PlcConfigPadrao.Complexidade.SIMPLES,
		exclusaoModo = PlcConfigPadrao.ExclusaoModo.FISICA
	)
)
package com.powerlogic.jcompany.config.dominio.app.projetossel;

import com.powerlogic.jcompany.config.dominio.PlcConfigGrupoAgregacao;
import com.powerlogic.jcompany.config.dominio.PlcConfigPadrao;
