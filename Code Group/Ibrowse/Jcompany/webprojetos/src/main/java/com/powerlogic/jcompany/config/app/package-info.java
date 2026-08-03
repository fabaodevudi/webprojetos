@PlcConfigGrupoControleAplicacao(
	navegacaoPadraoOtimizada = "S",
	definicao = @PlcConfigAplicacaoDefinicao(
		grupoTecnologico = PlcConfigAplicacaoDefinicao.GrupoTecnologicoControleVisao.JSF_TRINIDAD_SEAM_FACELETS_JQUERY,
		nome = "Web Projetos",
		sigla = "WebProjetos",
		versao = 1,
		release = 0
	),
	controleIoC = @PlcConfigControleIoC(
		facadeImplementacaoPadrao = "br.com.prova.webprojetos.facade.AppFacadeImpl",
		contextPadrao = "",
		perfilUsuario = @PlcConfigPerfilUsuario(
			voPadrao = br.com.prova.webprojetos.comuns.AppUsuarioPerfilVO.class,
			implementacaoPadrao = br.com.prova.webprojetos.controle.AppUsuarioPerfilService.class
		)
	),
	classesDominioDiscreto = {
		com.powerlogic.jcompany.dominio.tipo.PlcSimNao.class,
		br.com.prova.webprojetos.entidade.projeto.StatusProjeto.class,
		br.com.prova.webprojetos.entidade.projeto.RiscoProjeto.class,
		br.com.prova.webprojetos.entidade.projeto.AtribuicaoMembro.class,
		br.com.prova.webprojetos.entidade.projeto.PapelMembroProjeto.class
	},
	classesLookup = {}
)
package com.powerlogic.jcompany.config.app;

import com.powerlogic.jcompany.config.controle.geral.PlcConfigAplicacaoDefinicao;
import com.powerlogic.jcompany.config.controle.geral.PlcConfigControleIoC;
import com.powerlogic.jcompany.config.controle.geral.PlcConfigGrupoControleAplicacao;
import com.powerlogic.jcompany.config.controle.geral.PlcConfigPerfilUsuario;
