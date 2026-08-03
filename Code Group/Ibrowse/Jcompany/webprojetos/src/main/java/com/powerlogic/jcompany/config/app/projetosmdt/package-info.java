@PlcConfigGrupoControle(
	action = br.com.prova.webprojetos.controle.jsf.projetos.ProjetosManAction.class,
	layoutUniversal = @PlcConfigLayoutUniversal(dirBaseFacelets = "/WEB-INF/fcls/projetos"),
	tabFolder = @PlcConfigTabFolder(
		tabFolderUsa = true,
		tabFolderLayout = "automatico",
		tabFolderCamposFoco = {"corpo:formulario:nome"}
	)
)
package com.powerlogic.jcompany.config.app.projetosmdt;

import com.powerlogic.jcompany.config.controle.colaboracao.PlcConfigGrupoControle;
import com.powerlogic.jcompany.config.controle.colaboracao.PlcConfigLayoutUniversal;
import com.powerlogic.jcompany.config.controle.colaboracao.PlcConfigTabFolder;
