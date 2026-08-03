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
package br.com.prova.jcompanyqa;

//import com.powerlogic.jcompany.qa.junit.SuiteFuncional;
import junit.framework.Test;
import junit.framework.TestSuite;

/**
 * 
 * Suite de testes funcionais
 * Para rodar os testes funcionais,  necessrio que esteja no classpath do aplicativo referencia  biblioteca
 * jCompany QA: jcompany_qa_funcional, jcompany_qa_funcional_xml e jcompany_qa_funcional_modelo.
 *  necessrio tambm que seja adicionada a dependencia para o projeto jcompany_qa_funcional no pom.xml do projeto.
 * Caso tenha sido preenchido o campo de "Amostra Teste" junto com a criao do caso de uso, as aoes acima j
 * tero sido automaticamente executadas, caso contrario, tero que ser feitas manualmente.
 * Para maiores informaes cosulte o manual jCompany QA Functional Tests.
 * 
 * Para rodar os testes funcionais em uma suite de testes, utilize o cdigo comentado no metodo estatico suite.
 * Cada teste funcional ter que ser adicionado a suite utilizando o mtodo addTestSuite.
 * 
 */
public class AppGeralWebTestSuite {

	public static Test suite() {
		
		//SuiteFuncional suite = new SuiteFuncional();

		//suite.addTestSuite(MeuWebTest1.class);
		//suite.addTestSuite(MeuWebTest2.class);
		
		//return suite;
		return null;
	}
}
