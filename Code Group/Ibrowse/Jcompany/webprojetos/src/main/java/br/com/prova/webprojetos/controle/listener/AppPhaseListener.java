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

import javax.faces.context.FacesContext;
import javax.faces.event.PhaseEvent;
import javax.faces.event.PhaseId;

import org.apache.log4j.Logger;
import org.apache.myfaces.trinidad.util.ExternalContextUtils;

import com.powerlogic.jcompany.comuns.PlcConstantesComuns;
import com.powerlogic.jcompany.comuns.PlcException;
import com.powerlogic.jcompany.comuns.aop.PlcAopProfilingHelper;
import com.powerlogic.jcompany.config.PlcConfigControleHelper;
import com.powerlogic.jcompany.controle.PlcConstantes;
import com.powerlogic.jcompany.controle.cache.PlcCacheSessaoVO;
import com.powerlogic.jcompany.controle.helper.PlcURLHelper;
import com.powerlogic.jcompany.controle.jsf.PlcConfigUrlColaboracao;
import com.powerlogic.jcompany.controle.jsf.helper.PlcContextHelper;
import com.powerlogic.jcompany.controle.jsf.lifecycle.PlcPhaseListener;

/**
 * Implementao especfica de eventos JSF
 */
public class AppPhaseListener extends PlcPhaseListener {
	private static final long serialVersionUID = 1L;
	private static final Logger logControle = Logger.getLogger(PlcConstantesComuns.LOGGERs.JCOMPANY_CONTROLE);
	
	@Override
	public void beforePhase(PhaseEvent event) {
		
		PlcAopProfilingHelper.getInstance().exibeProfilingIda(this.getClass().getName(), logControle);
		
		try {
			// Cdigo adicionado para controlar o erro de view expirada quando ocorre expirao na sesso de usurio.
			// Esse cdigo garante o controle quando a requisio  parcial. 
			// Para post sem parcial, h um cdigo adicionado no PlcMasterFilter.
			try{
				if (!ExternalContextUtils.isRequestedSessionIdValid(FacesContext.getCurrentInstance().getExternalContext()) &&
						FacesContext.getCurrentInstance().getExternalContext().getUserPrincipal() == null &&
						!FacesContext.getCurrentInstance().getExternalContext().getRequestPathInfo().equals("/fcls/public/loginPlc.xhtml")){
					//Acrescentado para acessar sem passar no Login
					if(!FacesContext.getCurrentInstance().getExternalContext().getRequestPathInfo().equals("/n/autenticidadedocumentotramitanexocon") ) {
						FacesContext.getCurrentInstance().getExternalContext().redirect(FacesContext.getCurrentInstance().getExternalContext().getRequestContextPath());
						FacesContext.getCurrentInstance().responseComplete();
						return;
					}
				}
			} catch (Exception e) {
				log.debug("Requested session ID is not valid");
			}

			// Somente entra se nao for requisicao para imagens e recursos (requisicao HTTP da pgina principal)
			if (PlcURLHelper.getInstance().eRequisicaoPrincipal(PlcContextHelper.getInstance().getRequest())) {

				// Registra modo de teste na sessao
				// TODO verificar porque tem isso aqui, j que tem no RestoreView->getVisaoService().registraModificacaoSessao(...)
				if (PlcContextHelper.getInstance().getRequestParameter(PlcConstantes.QA.MODO_TESTE) != null && !PlcConfigControleHelper.getInstance().get("modoExecucao").equalsIgnoreCase("P")) {
					PlcContextHelper.getInstance().setSessionAttribute(PlcConstantes.QA.MODO_TESTE, "S");
					PlcCacheSessaoVO plcSessao = (PlcCacheSessaoVO) PlcContextHelper.getInstance().getSessionAttribute(PlcConstantes.SESSION_CACHE_KEY);

					//plcSessao.setFormAcaoAjax( "N" );

				}

				// Somente fora uma primeira interpretao da URL para registro de caching de metadados delegados.
				// Nao deve ser retirado
				PlcURLHelper.getInstance().resolveNomeColaboracaoDaURL(PlcContextHelper.getInstance().getRequest());

				PlcConfigUrlColaboracao configUrl = getConfiguracao();

				if (configUrl != null && configUrl.getNomeSubDetalhe() != null) {
					PlcContextHelper.getInstance().getRequest().setAttribute("nomeSubdetalhe", configUrl.getNomeSubDetalhe());
				}

				if (event.getPhaseId().getOrdinal() > PhaseId.RESTORE_VIEW.getOrdinal() && !Boolean.TRUE.equals(PlcContextHelper.getInstance().getRequestAttribute(PLC_PASSOU_SEGUNDA_FASE))) {
					PlcContextHelper.getInstance().setRequestAttribute(PLC_PASSOU_SEGUNDA_FASE, Boolean.TRUE);

					//O "segunda fase" tem que vir antes do switch, pois dever ser executado antes do "antes" da segunda fase.
					faseSegundaAntes(configUrl);
				}

				if (PhaseId.RESTORE_VIEW.equals(event.getPhaseId())) {
					faseRestoreViewAntes(configUrl);
				} else if (PhaseId.APPLY_REQUEST_VALUES.equals(event.getPhaseId())) {
					faseApplyRequestValuesAntes(configUrl);
				} else if (PhaseId.PROCESS_VALIDATIONS.equals(event.getPhaseId())) {
					faseProcessValidationsAntes(configUrl);
				} else if (PhaseId.UPDATE_MODEL_VALUES.equals(event.getPhaseId())) {
					faseUpdateModelValuesAntes(configUrl);
				} else if (PhaseId.INVOKE_APPLICATION.equals(event.getPhaseId())) {
					faseInvokeApplicationAntes(configUrl);
				} else if (PhaseId.RENDER_RESPONSE.equals(event.getPhaseId())) {
					faseRenderResponseAntes(configUrl);
				}

			}
		} catch (Exception e) {
			// Chama tratamento generico pois  "fim-de-linha"
			try {
				// TODO Por enquanto emite stack trace aqui (tem que concentar no tratamento geral a emissao de log e stack trace)
				getExceptionHandlerService().trataErrosControle(e);
				e.printStackTrace();
			} catch (Exception eFatal) {
				log.fatal("Erro ao tentar criar servico de tratamento de excecao " + eFatal);
				eFatal.printStackTrace();
			}

		}
		try {
			PlcAopProfilingHelper.getInstance().exibeProfilingVolta(this.getClass().getName(), logControle);
		} catch (PlcException e) {
			e.printStackTrace();
		}

		//super.beforePhase(event);
	}
}
