@PlcConfigGrupoAgregacao(
	entidade = br.com.prova.webprojetos.entidade.membro.MembroEntity.class,
	padrao = @PlcConfigPadrao(
		logica = PlcConfigPadrao.Logica.CRUDTABULAR,
		complexidade = PlcConfigPadrao.Complexidade.SIMPLES
	)
)
package com.powerlogic.jcompany.config.dominio.app.membrostab;

import com.powerlogic.jcompany.config.dominio.PlcConfigGrupoAgregacao;
import com.powerlogic.jcompany.config.dominio.PlcConfigPadrao;
