@PlcConfigGrupoControle(
	action = br.com.prova.webprojetos.controle.jsf.membros.MembrostabAction.class,
	tabular = @com.powerlogic.jcompany.config.controle.colaboracao.PlcConfigTabular(
		propReferenciaDesprezar = "nome",
		testaDuplicataFlagDesprezar = false,
		numeroNovos = 1
	),
	selecao = @com.powerlogic.jcompany.config.controle.colaboracao.PlcConfigSelecao(),
	layoutUniversal = @PlcConfigLayoutUniversal(dirBaseFacelets = "/WEB-INF/fcls/membros")
)
package com.powerlogic.jcompany.config.app.membrostab;

import com.powerlogic.jcompany.config.controle.colaboracao.PlcConfigGrupoControle;
import com.powerlogic.jcompany.config.controle.colaboracao.PlcConfigLayoutUniversal;
