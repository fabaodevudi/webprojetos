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
package br.com.prova.webprojetos.entidade;

import java.util.Date;

import javax.persistence.Column;
import javax.persistence.MappedSuperclass;
import javax.persistence.Temporal;
import javax.persistence.TemporalType;
import javax.persistence.Version;

import com.powerlogic.jcompany.comuns.PlcBaseVO;
/**
 * @since jCompany 3.2 Ancestral para todas as classes da aplicao, 
 * com pre-mapeamentos para OID, versao e auditoria minima herdados.
 */
@MappedSuperclass
public abstract class AppBaseEntity extends PlcBaseVO {
	private static final long serialVersionUID = 7040382430604493900L;

	@Version
	@Column (name = "VS_VERSAO",nullable=false)
	private int versao;	
	
	@Column (name = "DT_ULT_ALTER",nullable=false)
	@Temporal(TemporalType.TIMESTAMP)
	private Date dataUltAlteracao = new Date();
	
	@Column (name = "DS_USU_ALTER",nullable=false,length=150)
	private String usuarioUltAlteracao = "";

	public Date getDataUltAlteracao() {
		return dataUltAlteracao;
	}

	public void setDataUltAlteracao(Date dataUltAlteracao) {
		this.dataUltAlteracao = dataUltAlteracao;
	}

	public String getUsuarioUltAlteracao() {
		return usuarioUltAlteracao;
	}

	public void setUsuarioUltAlteracao(String usuarioUltAlteracao) {
		this.usuarioUltAlteracao = usuarioUltAlteracao;
	}

	public int getVersao() {
		return versao;
	}

	public void setVersao(int versao) {
		this.versao = versao;
	}

}
