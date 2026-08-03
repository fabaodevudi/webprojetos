package br.com.prova.webprojetos.controle.servlet;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import net.sf.json.JSONObject;

import org.apache.commons.lang.StringUtils;

import br.com.prova.webprojetos.comuns.AppUsuarioPerfilVO;

import com.powerlogic.jcompany.config.comuns.PlcConstantes;

public class LoginRegistroParametrosServlet extends HttpServlet {	
	private static final long serialVersionUID = 1L;

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		resp.setContentType("text/html;charset=UTF-8");
		PrintWriter out = resp.getWriter();
		JSONObject js = new JSONObject();

		String usuLogin = req.getParameter("id_j_username");

		List<String> msg = new ArrayList<String>();
		req.removeAttribute("msgObrigatoria");
		
		req.getSession().setAttribute("id_j_username", usuLogin);

		AppUsuarioPerfilVO usu = (AppUsuarioPerfilVO) req.getSession().getAttribute(PlcConstantes.USER_INFO_KEY);

		req.getSession().setAttribute("loginNome","No Identificado");
		if(null != usu)
			req.getSession().setAttribute("loginNome",(StringUtils.isBlank(usu.getNome())?usu.getLogin():usu.getNome()));
		
		if(msg.size() > 0){
			js.put("msgObrigatoria", msg);
			out.print(js);
		}
		
		out.close();
	}
}
