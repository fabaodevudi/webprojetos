package br.com.prova.webprojetos.controle;

import java.util.ArrayList;
import java.util.List;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import br.com.prova.webprojetos.comuns.AppUsuarioPerfilVO;

import com.powerlogic.jcompany.comuns.PlcBaseUsuarioPerfilVO;
import com.powerlogic.jcompany.comuns.facade.IPlcFacade;
import com.powerlogic.jcompany.controle.service.PlcBaseUsuarioPerfilService;

/**
 * webprojetos. Implementar aqui lógicas de perfil do usuário
 * da aplicação (user profiling)
 */
public class AppUsuarioPerfilService extends PlcBaseUsuarioPerfilService {
	private static final long serialVersionUID = 1L;

	private static final String USUARIO_ADMIN = "admin";

	private static final String[] ROLES_APLICACAO = {
		"Administrador", "Membros"
	};

	@Override
	public PlcBaseUsuarioPerfilVO registraPerfilGenerico(HttpServletRequest request,
			HttpServletResponse response, PlcBaseUsuarioPerfilVO plcPerfilVO) throws Exception {
		AppUsuarioPerfilVO perfil = (AppUsuarioPerfilVO) plcPerfilVO;

		perfil.setLogin(USUARIO_ADMIN);
		perfil.setNome(USUARIO_ADMIN);
		perfil.setIp(request.getRemoteAddr());
		perfil.setRoles(recuperaRoles(request));
		perfil.setGrupos(perfil.getRoles());
		perfil.setProfileCarregadoComSucesso(true);

		request.getSession().setAttribute("loginNome", perfil.getNome());

		return registraPerfilEspecifico(request, response, perfil, getServiceFacade());
	}

	/**
	 * jCompany 5.0: Lógicas de Inicialização de Perfil de Usuário
	 */
	@Override
	public PlcBaseUsuarioPerfilVO registraPerfilEspecifico(HttpServletRequest request,
			 HttpServletResponse response, PlcBaseUsuarioPerfilVO plcPerfilVO, IPlcFacade plcImpl) throws Exception {
		AppUsuarioPerfilVO appUsuarioPerfilVO = (AppUsuarioPerfilVO) plcPerfilVO;

		return plcPerfilVO;
	}

	private List<String> recuperaRoles(HttpServletRequest request) {
		List<String> roles = new ArrayList<String>();
		for (String role : ROLES_APLICACAO) {
			if (request.isUserInRole(role)) {
				roles.add(role);
			}
		}
		return roles;
	}
}
