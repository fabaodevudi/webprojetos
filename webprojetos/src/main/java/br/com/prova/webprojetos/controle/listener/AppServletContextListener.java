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

import javax.servlet.ServletContextEvent;

import org.apache.log4j.Logger;

import com.powerlogic.jcompany.comuns.PlcException;
import com.powerlogic.jcompany.controle.listener.PlcServletContextListener;

/**
 * Classe destinada a programaes em tempo de inicializao  da aplicao
 */
public class AppServletContextListener extends PlcServletContextListener {
	
	protected static final Logger log = Logger.getLogger(AppServletContextListener.class);

	@Override
	public void contextInitialized(ServletContextEvent event) {
		super.contextInitialized(event);
		event.getServletContext().removeAttribute("startupPlc");
	}

	@Override
	public void cdAoEncerrarAplicacao(ServletContextEvent event)
			throws PlcException {
		log.info("Encerrando a Aplicacao");

	}

	@Override
	public void ciAoInicializarAplicacao(ServletContextEvent event)
			throws PlcException {
		log.info("Tratamento da Aplicacao: Inicializando a Aplicacao");
	}
	
}
