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
package br.com.prova.webprojetos.comuns;

import com.powerlogic.jcompany.comuns.PlcException;

/**
 * webprojetos. Implementar aqui tratamento de excees especficas da Aplicao
 */
public class AppException extends PlcException {
	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	
    public AppException()
    {
        super();
    }
    
    public AppException(String message) {
        super(message);
    }
    
    public AppException(String message, Object[] args) {
        super(message, args);
    }
    
    public AppException(String message, Exception cause) {
        super(message, cause);
    }
}
