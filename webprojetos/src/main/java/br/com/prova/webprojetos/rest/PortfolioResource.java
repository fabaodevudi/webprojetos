package br.com.prova.webprojetos.rest;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import br.com.prova.persistencia.hibernate.projeto.ProjetoDAO;
import br.com.prova.webprojetos.dto.PortfolioResumoDTO;
import br.com.prova.webprojetos.servico.projeto.ProjetoAS;
import net.sf.json.JSONObject;

@Path("/portfolio")
public class PortfolioResource {

	@GET
	@Produces(MediaType.APPLICATION_JSON)
	public Response recuperarPortfolio() {
		try {
			ProjetoDAO dao = new ProjetoDAO();
			ProjetoAS as = new ProjetoAS(dao);
			PortfolioResumoDTO dto = as.recuperarPortfolio();
			return Response.ok(dtoToJson(dto), MediaType.APPLICATION_JSON).build();
		} catch (Exception e) {
			String json = "{\"erro\":\"" + escape(e.getClass().getName()) + "\",\"mensagem\":\"" + escape(e.getMessage()) + "\"}";
			return Response.status(Response.Status.INTERNAL_SERVER_ERROR).entity(json).type(MediaType.APPLICATION_JSON).build();
		}
	}

	private String dtoToJson(PortfolioResumoDTO dto) {
		JSONObject json = new JSONObject();
		json.put("quantidadePorStatus", dto.getQuantidadePorStatus());
		json.put("totalOrcadoPorStatus", dto.getTotalOrcadoPorStatus());
		json.put("mediaDuracaoEncerradosEmDias", dto.getMediaDuracaoEncerradosEmDias());
		json.put("totalMembrosUnicosAlocados", dto.getTotalMembrosUnicosAlocados());
		return json.toString();
	}

	private String escape(String value) {
		if (value == null) {
			return "";
		}
		return value.replace("\\", "\\\\").replace("\"", "\\\"");
	}
}
