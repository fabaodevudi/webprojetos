@PlcConfigGrupoControle(
	action = br.com.prova.webprojetos.controle.jsf.membros.MembrosSelAction.class,
	layoutUniversal = @PlcConfigLayoutUniversal(dirBaseFacelets = "/WEB-INF/fcls/membros"),
	selecao = @PlcConfigSelecao(
		navegador = @PlcConfigNavegador(numPorPagina = 20, dinamicoTipo = PlcConfigNavegador.DinamicoTipo.DINAMICO_PAGINA),
		argumentos = {
			@PlcConfigArgumento(propriedade = "id", operador = Operador.IGUAL_A, formato = Formato.LONG),
			@PlcConfigArgumento(propriedade = "nome", operador = Operador.LIKE_PERC_TOTAL, formato = Formato.STRING),
			@PlcConfigArgumento(propriedade = "email", operador = Operador.LIKE_PERC_TOTAL, formato = Formato.STRING),
			@PlcConfigArgumento(propriedade = "atribuicao", operador = Operador.IGUAL_A, formato = Formato.STRING)
		}
	)
)
package com.powerlogic.jcompany.config.app.membrossel;

import com.powerlogic.jcompany.config.controle.colaboracao.PlcConfigArgumento;
import com.powerlogic.jcompany.config.controle.colaboracao.PlcConfigArgumento.Formato;
import com.powerlogic.jcompany.config.controle.colaboracao.PlcConfigArgumento.Operador;
import com.powerlogic.jcompany.config.controle.colaboracao.PlcConfigGrupoControle;
import com.powerlogic.jcompany.config.controle.colaboracao.PlcConfigLayoutUniversal;
import com.powerlogic.jcompany.config.controle.colaboracao.PlcConfigNavegador;
import com.powerlogic.jcompany.config.controle.colaboracao.PlcConfigSelecao;
