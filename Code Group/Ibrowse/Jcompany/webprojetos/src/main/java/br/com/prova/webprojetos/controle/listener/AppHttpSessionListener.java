/*  																													
	    				   jCompany Developer Suite																		
			    		Copyright (C) 2008  Powerlogic																	
	 																													
	    Este programa  licenciado com todos os seus cdigos fontes. Voc pode modific-los e							
	    utiliz-los livremente, inclusive distribu-los para terceiros quando fizerem parte de algum aplicativo 		
	    sendo cedido, segundo os termos de licenciamento gerenciado de cdigo aberto da Powerlogic, definidos			
	    na licena 'Powerlogic Open-Source Licence 2.0 (POSL 2.0)'.    													
	  																													
	    A Powerlogic garante o acerto de erros eventualmente encontrados neste cdigo, para os clientes licenciados, 	
	    desde que todos os cdigos do programa sejam mantidos intactos, sem modificaes por parte do licenciado. 		
	 																													
	    Voc deve ter recebido uma cpia da licena POSL 2.0 juntamente com este programa.								
	    Se no recebeu, veja em <http://www.powerlogic.com.br/licencas/posl20/>.										
	 																													
	    Contatos: plc@powerlogic.com.br - www.powerlogic.com.br 														
																														
 */ 
package br.com.prova.webprojetos.controle.listener;

import javax.servlet.http.HttpSessionEvent;

import org.apache.log4j.Logger;

import com.powerlogic.jcompany.controle.PlcConstantes;
import com.powerlogic.jcompany.controle.cache.PlcCacheSessaoVO;
import com.powerlogic.jcompany.controle.listener.PlcHttpSessionListener;

/**
 * rhdemofcls. Classe que implementa o DP "Listener" para Sesso
 */
public class AppHttpSessionListener extends PlcHttpSessionListener {
	/**
	 * rhdemofcls: Realiza procedimentos no momento de encerramento de cada Sesso 
	 */
    @Override
	public void aoEncerrarSessao (HttpSessionEvent event) {
		
		log.debug("Aplicacao: Encerrando Sessao");
	}
	
	/**
	 *  rhdemofcls: Realiza procedimentos no momento de inicializao de cada Sesso 
	 */
    @Override
	public void aoInicializarSessao (HttpSessionEvent event,PlcCacheSessaoVO plcSessao) {
						
		Logger log = Logger.getLogger(this.getClass());
		
		log.debug("Aplicacao: Iniciando Sessao");
		plcSessao.setPele("webprojetos");
		
		// Coloca Javascript do jcompany
		event.getSession().setAttribute(PlcConstantes.JAVASCRIPT.JAVASCRIPT_JCOMPANY,"/plc/javascript/PlcGeral.js?v=2");
		// Coloca Javascript complementar da aplicao
		event.getSession().setAttribute(PlcConstantes.JAVASCRIPT.JAVASCRIPT_ESPECIFICO,"/plc/javascript/AppGeral.js");
		// Coloca CSS default
		event.getSession().setAttribute(PlcConstantes.GUI.PELE.CSS_ESPECIFICO,"/plc/css-w2/" + plcSessao.getPele() +"/PlcPele.css");
		// Coloca CSS default para 256 cores, ou seja, mquinas com monitores com baixa resoluo
		// Os layouts do jCompany iro comutar automaticamente entre um e outro
		event.getSession().setAttribute(PlcConstantes.GUI.PELE.CSS_ESPECIFICO_256,"/plc/css-w2/" + plcSessao.getPele() +"/PlcPele256.css");
		
		// JSF - Coloca informacoes de leiaute na sessao
		event.getSession().setAttribute(PlcConstantes.SESSION_CACHE_KEY,plcSessao);
		
		// Auxiliar provisorio para manter compatibilidade
		event.getSession().setAttribute("contextPathPlc","./../");

	}
}
