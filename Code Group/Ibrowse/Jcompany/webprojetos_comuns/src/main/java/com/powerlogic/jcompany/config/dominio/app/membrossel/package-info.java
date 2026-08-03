@PlcConfigGrupoAgregacao(
	entidade = br.com.prova.webprojetos.entidade.membro.MembroEntity.class,
	classesDominioDiscreto = {
		br.com.prova.webprojetos.entidade.projeto.AtribuicaoMembro.class
	},
	padrao = @PlcConfigPadrao(
		logica = PlcConfigPadrao.Logica.SELECAO,
		complexidade = PlcConfigPadrao.Complexidade.SIMPLES,
		exclusaoModo = PlcConfigPadrao.ExclusaoModo.FISICA
	)
)
package com.powerlogic.jcompany.config.dominio.app.membrossel;

import com.powerlogic.jcompany.config.dominio.PlcConfigGrupoAgregacao;
import com.powerlogic.jcompany.config.dominio.PlcConfigPadrao;
