package br.com.prova.webprojetos.comuns;

import br.com.prova.webprojetos.entidade.postgre.SegUsuarioEntity;
import com.powerlogic.jcompany.comuns.PlcBaseUsuarioPerfilVO;

/**
 * webprojetos. Implementar aqui atributos de personalização especifícos do usuário.
 */
public class AppUsuarioPerfilVO extends PlcBaseUsuarioPerfilVO {
	private static final long serialVersionUID = 1L;
	
	private SegUsuarioEntity segUsuario;

	public SegUsuarioEntity getSegUsuario() {
		return segUsuario;
	}

	public void setSegUsuario(SegUsuarioEntity segUsuario) {
		this.segUsuario = segUsuario;
	}
}
